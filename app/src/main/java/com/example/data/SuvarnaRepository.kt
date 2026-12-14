package com.example.data

import android.content.Context
import com.example.R
import com.example.domain.BillingCalculator
import com.example.domain.GoldCalculatorEngine
import com.example.domain.generateReferenceCode
import com.example.domain.toCanonicalString
import com.example.domain.toSafeBigDecimal
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.math.BigDecimal

class SuvarnaRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUid: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        if (expectedUid != null) {
            check(uid == expectedUid) { "Authenticated user mismatch; refusing cross-user operation." }
        }
        return uid
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private fun <T> observeCollection(
        uid: String,
        subcollection: String,
        clazz: Class<T>,
    ): Flow<List<T>> = flow {
        val activeUid = requireUserId(uid)
        val path = "users/$activeUid/$subcollection"
        emitAll(
            userDoc(activeUid).collection(subcollection)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == activeUid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeShopProfile(uid: String): Flow<ShopProfile?> = flow {
        val activeUid = requireUserId(uid)
        val path = "users/$activeUid"
        emitAll(
            userDoc(activeUid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            ShopProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == activeUid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeMakers(uid: String): Flow<List<Maker>> =
        observeCollection(uid, "makers", Maker::class.java)

    fun observeCustomers(uid: String): Flow<List<Customer>> =
        observeCollection(uid, "customers", Customer::class.java)

    fun observeInventory(uid: String): Flow<List<InventoryItem>> =
        observeCollection(uid, "inventory", InventoryItem::class.java)

    fun observeSales(uid: String): Flow<List<SaleInvoice>> =
        observeCollection(uid, "sales", SaleInvoice::class.java)

    fun observeReturns(uid: String): Flow<List<ReturnRecord>> =
        observeCollection(uid, "returns", ReturnRecord::class.java)

    fun observeLedger(uid: String): Flow<List<LedgerEntry>> =
        observeCollection(uid, "ledger", LedgerEntry::class.java)

    suspend fun ensureShopProfile(uid: String, defaultOwnerName: String): Result<Unit> {
        val path = "users/$uid"
        return try {
            val activeUid = requireUserId(uid)
            val docRef = userDoc(activeUid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val cleanOwner = defaultOwnerName.trim().ifBlank { "Shop Owner" }.take(120)
                val payload = mapOf(
                    "userId" to activeUid,
                    "shopName" to "Suvarna Jewellers",
                    "ownerName" to cleanOwner,
                    "phone" to "",
                    "address" to "",
                    "defaultGoldRate" to "7650.00",
                    "weightPrecision" to 3L,
                    "currencyPrecision" to 2L,
                    "roundingMode" to "HALF_UP",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateShopProfile(
        uid: String,
        shopName: String,
        ownerName: String,
        phone: String,
        address: String,
        defaultGoldRate: String,
        weightPrecision: Int,
        currencyPrecision: Int,
        roundingMode: String,
    ): Result<Unit> {
        val path = "users/$uid"
        return try {
            val activeUid = requireUserId(uid)
            val cleanShop = shopName.trim().take(120)
            val cleanOwner = ownerName.trim().take(120)
            require(cleanShop.isNotEmpty()) { "Shop name cannot be empty." }
            require(cleanOwner.isNotEmpty()) { "Owner name cannot be empty." }
            val rate = defaultGoldRate.toSafeBigDecimal()
            require(rate > BigDecimal.ZERO) { "Default gold rate must be greater than zero." }
            val docRef = userDoc(activeUid)
            val exists = docRef.get().await().exists()
            if (exists) {
                docRef.update(
                    mapOf(
                        "shopName" to cleanShop,
                        "ownerName" to cleanOwner,
                        "phone" to phone.trim().take(40),
                        "address" to address.trim().take(300),
                        "defaultGoldRate" to rate.toCanonicalString(2),
                        "weightPrecision" to weightPrecision.coerceIn(2, 4).toLong(),
                        "currencyPrecision" to currencyPrecision.coerceIn(0, 2).toLong(),
                        "roundingMode" to roundingMode,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to activeUid,
                        "shopName" to cleanShop,
                        "ownerName" to cleanOwner,
                        "phone" to phone.trim().take(40),
                        "address" to address.trim().take(300),
                        "defaultGoldRate" to rate.toCanonicalString(2),
                        "weightPrecision" to weightPrecision.coerceIn(2, 4).toLong(),
                        "currencyPrecision" to currencyPrecision.coerceIn(0, 2).toLong(),
                        "roundingMode" to roundingMode,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addMaker(
        uid: String,
        name: String,
        phone: String,
        address: String,
        startingGoldGrams: String,
        startingCashInr: String,
        notes: String,
    ): Result<String> {
        var path = "users/$uid/makers"
        return try {
            val activeUid = requireUserId(uid)
            val cleanName = name.trim().take(120)
            require(cleanName.isNotEmpty()) { "Maker name is required." }
            val startGold = startingGoldGrams.toSafeBigDecimal()
            val startCash = startingCashInr.toSafeBigDecimal()
            val docRef = userDoc(activeUid).collection("makers").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to activeUid,
                "name" to cleanName,
                "phone" to phone.trim().take(40),
                "address" to address.trim().take(300).ifBlank { null },
                "startingGoldGrams" to startGold.toCanonicalString(4),
                "startingCashInr" to startCash.toCanonicalString(2),
                "notes" to notes.trim().take(500).ifBlank { null },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun addCustomer(
        uid: String,
        fullName: String,
        phone: String,
        address: String,
        notes: String,
        customCode: String? = null,
    ): Result<String> {
        var path = "users/$uid/customers"
        return try {
            val activeUid = requireUserId(uid)
            val cleanName = fullName.trim().take(120)
            require(cleanName.isNotEmpty()) { "Customer name is required." }
            val code = customCode?.trim()?.take(40)?.ifBlank { null }
                ?: generateReferenceCode("CUST")
            val docRef = userDoc(activeUid).collection("customers").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to activeUid,
                "customerCode" to code,
                "fullName" to cleanName,
                "phone" to phone.trim().take(40),
                "address" to address.trim().take(300).ifBlank { null },
                "notes" to notes.trim().take(500).ifBlank { null },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun addInventoryItem(
        uid: String,
        itemCode: String,
        name: String,
        category: String,
        imageUri: String,
        grossWeightGrams: String,
        netWeightGrams: String,
        purityTouch: String,
        makingChargesInr: String,
        purchaseCostInr: String,
        status: InventoryStatus,
        makerOrSupplierRef: String,
    ): Result<String> {
        var path = "users/$uid/inventory"
        return try {
            val activeUid = requireUserId(uid)
            val cleanName = name.trim().take(140)
            require(cleanName.isNotEmpty()) { "Item name is required." }
            val gross = grossWeightGrams.toSafeBigDecimal()
            val net = netWeightGrams.toSafeBigDecimal().let { if (it <= BigDecimal.ZERO) gross else it }
            val touch = purityTouch.toSafeBigDecimal(BigDecimal("91.60"))
            require(gross >= BigDecimal.ZERO && net >= BigDecimal.ZERO) { "Weights cannot be negative." }
            require(touch > BigDecimal.ZERO && touch <= BigDecimal("100")) { "Purity must be between 0% and 100%." }
            val fineGold = GoldCalculatorEngine.calculateFineGold(net, touch)
            val making = makingChargesInr.toSafeBigDecimal()
            val cost = purchaseCostInr.toSafeBigDecimal()
            val code = itemCode.trim().take(48).ifBlank { generateReferenceCode("SUV") }

            val docRef = userDoc(activeUid).collection("inventory").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to activeUid,
                "itemCode" to code,
                "name" to cleanName,
                "category" to category.trim().ifBlank { "Other" }.take(60),
                "imageUri" to imageUri.trim().take(1000).ifBlank { null },
                "grossWeightGrams" to gross.toCanonicalString(4),
                "netWeightGrams" to net.toCanonicalString(4),
                "purityTouch" to touch.toCanonicalString(2),
                "fineGoldGrams" to fineGold.toCanonicalString(4),
                "makingChargesInr" to making.toCanonicalString(2),
                "purchaseCostInr" to cost.toCanonicalString(2),
                "status" to status.name,
                "makerOrSupplierRef" to makerOrSupplierRef.trim().take(140).ifBlank { null },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateInventoryStatus(
        uid: String,
        itemId: String,
        newStatus: InventoryStatus,
    ): Result<Unit> {
        val path = "users/$uid/inventory/$itemId"
        return try {
            val activeUid = requireUserId(uid)
            require(itemId.isNotBlank()) { "Item ID is required." }
            userDoc(activeUid).collection("inventory").document(itemId)
                .update(
                    mapOf(
                        "status" to newStatus.name,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordLedgerEntry(
        uid: String,
        entryType: LedgerEntryType,
        personId: String,
        personName: String,
        personRole: String,
        jobReference: String,
        goldWeightGrams: BigDecimal,
        purityTouch: BigDecimal,
        cashAmountInr: BigDecimal,
        paymentMethod: String,
        expenseCategory: String = "",
        notes: String = "",
        linkedRecordId: String = "",
        reversedEntryId: String = "",
        entryDateMillis: Long = System.currentTimeMillis(),
        categoryOverride: String? = null,
    ): Result<String> {
        var path = "users/$uid/ledger"
        return try {
            val activeUid = requireUserId(uid)
            val cleanPerson = personName.trim().ifBlank { "Shop Account" }.take(120)
            val fineGold = if (goldWeightGrams.compareTo(BigDecimal.ZERO) != 0 && purityTouch > BigDecimal.ZERO) {
                GoldCalculatorEngine.calculateFineGold(goldWeightGrams.abs(), purityTouch)
                    .let { if (goldWeightGrams < BigDecimal.ZERO) it.negate() else it }
            } else {
                goldWeightGrams
            }
            val docRef = userDoc(activeUid).collection("ledger").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to activeUid,
                "referenceCode" to generateReferenceCode("TXN"),
                "category" to (categoryOverride ?: entryType.defaultCategory),
                "entryType" to entryType.name,
                "personId" to personId.trim().take(128).ifBlank { null },
                "personName" to cleanPerson,
                "personRole" to personRole,
                "jobReference" to jobReference.trim().take(80).ifBlank { null },
                "goldWeightGrams" to goldWeightGrams.toCanonicalString(4),
                "purityTouch" to purityTouch.toCanonicalString(2),
                "fineGoldGrams" to fineGold.toCanonicalString(4),
                "cashAmountInr" to cashAmountInr.toCanonicalString(2),
                "paymentMethod" to paymentMethod,
                "expenseCategory" to expenseCategory.trim().take(60).ifBlank { null },
                "status" to LedgerStatus.POSTED.name,
                "notes" to notes.trim().take(500).ifBlank { null },
                "linkedRecordId" to linkedRecordId.trim().take(128).ifBlank { null },
                "reversedEntryId" to reversedEntryId.trim().take(128).ifBlank { null },
                "entryDateMillis" to entryDateMillis,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    /**
     * Atomic sale recording:
     * 1. Creates immutable SaleInvoice document
     * 2. Marks any linked InventoryItems as SOLD
     * 3. Writes traceable CUSTOMER_SALE entry into centralized ledger
     */
    suspend fun recordSaleInvoice(
        uid: String,
        customerId: String,
        customerName: String,
        goldRatePerGram: BigDecimal,
        items: List<SaleLineItem>,
        amountPaidInr: BigDecimal,
        paymentMethod: PaymentMethod,
        notes: String,
        saleDateMillis: Long = System.currentTimeMillis(),
    ): Result<SaleInvoice> {
        var path = "users/$uid/sales"
        return try {
            val activeUid = requireUserId(uid)
            require(customerId.isNotBlank() && customerName.isNotBlank()) { "Please select a customer." }
            require(items.isNotEmpty() && items.size <= 30) { "Invoice must contain 1 to 30 jewellery items." }
            require(goldRatePerGram > BigDecimal.ZERO) { "Gold rate must be greater than zero." }
            require(amountPaidInr >= BigDecimal.ZERO) { "Paid amount cannot be negative." }

            val subtotal = items.fold(BigDecimal.ZERO) { acc, item ->
                acc.add(item.finalPriceInr.toSafeBigDecimal())
            }
            val pending = subtotal.subtract(amountPaidInr).let {
                if (it < BigDecimal.ZERO) BigDecimal.ZERO else it
            }
            val invoiceStatus = when {
                pending.compareTo(BigDecimal.ZERO) == 0 -> "PAID"
                amountPaidInr > BigDecimal.ZERO -> "PARTIAL"
                else -> "UNPAID"
            }
            val invoiceNumber = generateReferenceCode("INV")
            val saleDoc = userDoc(activeUid).collection("sales").document()
            path = saleDoc.path
            val ledgerDoc = userDoc(activeUid).collection("ledger").document()

            val totalNetWeight = items.fold(BigDecimal.ZERO) { acc, i ->
                acc.add(i.netWeightGrams.toSafeBigDecimal())
            }
            val totalFineWeight = items.fold(BigDecimal.ZERO) { acc, i ->
                acc.add(
                    GoldCalculatorEngine.calculateFineGold(
                        i.netWeightGrams.toSafeBigDecimal(),
                        i.purityTouch.toSafeBigDecimal(),
                    )
                )
            }

            val batch = db.batch()
            val salePayload = mapOf(
                "userId" to activeUid,
                "invoiceNumber" to invoiceNumber,
                "customerId" to customerId,
                "customerName" to customerName.trim().take(120),
                "saleDateMillis" to saleDateMillis,
                "goldRatePerGram" to goldRatePerGram.toCanonicalString(2),
                "items" to items.map { it.toFirestoreMap() },
                "subtotalInr" to subtotal.toCanonicalString(2),
                "amountPaidInr" to amountPaidInr.toCanonicalString(2),
                "pendingAmountInr" to pending.toCanonicalString(2),
                "paymentMethod" to paymentMethod.name,
                "status" to invoiceStatus,
                "notes" to notes.trim().take(500).ifBlank { null },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            batch.set(saleDoc, salePayload)

            // Mark linked inventory items as SOLD
            items.map { it.inventoryItemId }.filter { it.isNotBlank() }.distinct().forEach { invId ->
                val invRef = userDoc(activeUid).collection("inventory").document(invId)
                batch.update(
                    invRef,
                    mapOf(
                        "status" to InventoryStatus.SOLD.name,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }

            // Traceable ledger entry
            val ledgerPayload = mapOf(
                "userId" to activeUid,
                "referenceCode" to invoiceNumber,
                "category" to "SALE",
                "entryType" to LedgerEntryType.CUSTOMER_SALE.name,
                "personId" to customerId,
                "personName" to customerName.trim().take(120),
                "personRole" to "CUSTOMER",
                "jobReference" to invoiceNumber,
                "goldWeightGrams" to totalNetWeight.toCanonicalString(4),
                "purityTouch" to (items.firstOrNull()?.purityTouch ?: "91.60"),
                "fineGoldGrams" to totalFineWeight.toCanonicalString(4),
                "cashAmountInr" to subtotal.toCanonicalString(2),
                "paymentMethod" to paymentMethod.name,
                "status" to LedgerStatus.POSTED.name,
                "notes" to "${items.size} item(s) · Paid ₹${amountPaidInr.toCanonicalString(2)}".take(500),
                "linkedRecordId" to saleDoc.id,
                "entryDateMillis" to saleDateMillis,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            batch.set(ledgerDoc, ledgerPayload)

            batch.commit().await()

            Result.success(
                SaleInvoice(
                    id = saleDoc.id,
                    userId = activeUid,
                    invoiceNumber = invoiceNumber,
                    customerId = customerId,
                    customerName = customerName,
                    saleDateMillis = saleDateMillis,
                    goldRatePerGram = goldRatePerGram.toCanonicalString(2),
                    items = items,
                    subtotalInr = subtotal.toCanonicalString(2),
                    amountPaidInr = amountPaidInr.toCanonicalString(2),
                    pendingAmountInr = pending.toCanonicalString(2),
                    paymentMethod = paymentMethod.name,
                    status = invoiceStatus,
                    notes = notes,
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    /**
     * Atomic Return & Exchange workflow:
     * Never deletes original sale! Creates ReturnRecord linked to originalSaleId,
     * updates linked inventory item disposition, and posts traceable CUSTOMER_RETURN ledger entry.
     */
    suspend fun recordReturnOrExchange(
        uid: String,
        originalSale: SaleInvoice,
        item: SaleLineItem,
        reason: String,
        refundAmountInr: BigDecimal,
        exchangeValueInr: BigDecimal,
        disposition: ReturnDisposition,
        returnDateMillis: Long = System.currentTimeMillis(),
    ): Result<String> {
        var path = "users/$uid/returns"
        return try {
            val activeUid = requireUserId(uid)
            val cleanReason = reason.trim().take(300)
            require(cleanReason.isNotEmpty()) { "Return reason is required." }
            require(refundAmountInr >= BigDecimal.ZERO && exchangeValueInr >= BigDecimal.ZERO) {
                "Refund and exchange values cannot be negative."
            }
            val settlement = BillingCalculator.calculateReturnSettlement(refundAmountInr, exchangeValueInr)
            val returnCode = generateReferenceCode("RET")
            val retDoc = userDoc(activeUid).collection("returns").document()
            path = retDoc.path
            val ledgerDoc = userDoc(activeUid).collection("ledger").document()

            val batch = db.batch()
            val retPayload = mapOf(
                "userId" to activeUid,
                "returnCode" to returnCode,
                "originalSaleId" to originalSale.id,
                "originalInvoiceNumber" to originalSale.invoiceNumber,
                "customerId" to originalSale.customerId,
                "customerName" to originalSale.customerName,
                "itemName" to item.itemName.take(140),
                "inventoryItemId" to item.inventoryItemId.ifBlank { null },
                "originalWeightGrams" to item.netWeightGrams.toSafeBigDecimal().toCanonicalString(4),
                "originalPurityTouch" to item.purityTouch.toSafeBigDecimal().toCanonicalString(2),
                "returnDateMillis" to returnDateMillis,
                "reason" to cleanReason,
                "refundAmountInr" to refundAmountInr.toCanonicalString(2),
                "exchangeValueInr" to exchangeValueInr.toCanonicalString(2),
                "finalSettlementInr" to settlement.toCanonicalString(2),
                "itemDisposition" to disposition.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            batch.set(retDoc, retPayload)

            // Update linked inventory status if item came from inventory
            if (item.inventoryItemId.isNotBlank()) {
                val invRef = userDoc(activeUid).collection("inventory").document(item.inventoryItemId)
                batch.update(
                    invRef,
                    mapOf(
                        "status" to disposition.mappedInventoryStatus.name,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }

            // Traceable ledger entry
            val fineGold = GoldCalculatorEngine.calculateFineGold(
                item.netWeightGrams.toSafeBigDecimal(),
                item.purityTouch.toSafeBigDecimal(),
            )
            val ledgerPayload = mapOf(
                "userId" to activeUid,
                "referenceCode" to returnCode,
                "category" to "RETURN",
                "entryType" to LedgerEntryType.CUSTOMER_RETURN.name,
                "personId" to originalSale.customerId,
                "personName" to originalSale.customerName,
                "personRole" to "CUSTOMER",
                "jobReference" to originalSale.invoiceNumber,
                "goldWeightGrams" to item.netWeightGrams.toSafeBigDecimal().toCanonicalString(4),
                "purityTouch" to item.purityTouch.toSafeBigDecimal().toCanonicalString(2),
                "fineGoldGrams" to fineGold.toCanonicalString(4),
                "cashAmountInr" to refundAmountInr.add(exchangeValueInr).toCanonicalString(2),
                "paymentMethod" to "OTHER",
                "status" to LedgerStatus.POSTED.name,
                "notes" to "${disposition.label} · $cleanReason".take(500),
                "linkedRecordId" to retDoc.id,
                "entryDateMillis" to returnDateMillis,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            batch.set(ledgerDoc, ledgerPayload)

            batch.commit().await()
            Result.success(retDoc.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    /**
     * Audit-safe reversal: Never deletes the original transaction.
     * Marks original status -> REVERSED (terminal lock) and writes an offsetting REVERSAL record.
     */
    suspend fun reverseLedgerEntry(
        uid: String,
        original: LedgerEntry,
        reason: String,
    ): Result<Unit> {
        val path = "users/$uid/ledger/${original.id}"
        return try {
            val activeUid = requireUserId(uid)
            require(original.id.isNotBlank()) { "Invalid transaction ID." }
            require(original.status == LedgerStatus.POSTED.name) { "This entry has already been reversed." }
            val cleanReason = reason.trim().ifBlank { "Correction / Reversal" }.take(400)

            val originalRef = userDoc(activeUid).collection("ledger").document(original.id)
            val reversalRef = userDoc(activeUid).collection("ledger").document()

            val batch = db.batch()
            batch.update(
                originalRef,
                mapOf(
                    "status" to LedgerStatus.REVERSED.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )

            val negatedGold = original.goldWeightGrams.toSafeBigDecimal().negate()
            val negatedFine = original.fineGoldGrams.toSafeBigDecimal().negate()
            val negatedCash = original.cashAmountInr.toSafeBigDecimal().negate()

            val reversalPayload = mapOf(
                "userId" to activeUid,
                "referenceCode" to generateReferenceCode("REV"),
                "category" to original.category,
                "entryType" to LedgerEntryType.REVERSAL.name,
                "personId" to original.personId.ifBlank { null },
                "personName" to original.personName,
                "personRole" to original.personRole,
                "jobReference" to original.referenceCode,
                "goldWeightGrams" to negatedGold.toCanonicalString(4),
                "purityTouch" to original.purityTouch,
                "fineGoldGrams" to negatedFine.toCanonicalString(4),
                "cashAmountInr" to negatedCash.toCanonicalString(2),
                "paymentMethod" to original.paymentMethod,
                "status" to LedgerStatus.POSTED.name,
                "notes" to "Reversal of ${original.referenceCode}: $cleanReason".take(500),
                "linkedRecordId" to original.id,
                "reversedEntryId" to original.id,
                "entryDateMillis" to System.currentTimeMillis(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            batch.set(reversalRef, reversalPayload)

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Explicitly labeled Demo Workspace loader (opt-in from Settings only; production starts clean).
     */
    suspend fun loadDemoWorkspaceData(uid: String): Result<Unit> {
        val path = "users/$uid"
        return try {
            val activeUid = requireUserId(uid)
            val now = System.currentTimeMillis()
            val day = 86_400_000L

            val makerRef = userDoc(activeUid).collection("makers").document("demo_maker_ramesh")
            val custRef = userDoc(activeUid).collection("customers").document("demo_cust_meera")
            val item1Ref = userDoc(activeUid).collection("inventory").document("demo_item_haar")
            val item2Ref = userDoc(activeUid).collection("inventory").document("demo_item_bangles")
            val saleRef = userDoc(activeUid).collection("sales").document("demo_sale_001")
            val led1Ref = userDoc(activeUid).collection("ledger").document("demo_led_gold_issued")
            val led2Ref = userDoc(activeUid).collection("ledger").document("demo_led_sale_001")
            val led3Ref = userDoc(activeUid).collection("ledger").document("demo_led_rent")

            val batch = db.batch()
            batch.set(
                makerRef,
                mapOf(
                    "userId" to activeUid,
                    "name" to "Ramesh Soni (Demo)",
                    "phone" to "+91 98201 44510",
                    "address" to "Workshop 12, Johari Lane",
                    "startingGoldGrams" to "10.000",
                    "startingCashInr" to "5000.00",
                    "notes" to "Sample demo karigar account",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.set(
                custRef,
                mapOf(
                    "userId" to activeUid,
                    "customerCode" to "CUST-DEMO-01",
                    "fullName" to "Meera Deshmukh (Demo)",
                    "phone" to "+91 98111 77890",
                    "address" to "Pali Hill, Mumbai",
                    "notes" to "Sample demo customer",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.set(
                item1Ref,
                mapOf(
                    "userId" to activeUid,
                    "itemCode" to "SUV-DEMO-01",
                    "name" to "22K Filigree Temple Haar",
                    "category" to "Necklace",
                    "grossWeightGrams" to "34.250",
                    "netWeightGrams" to "32.800",
                    "purityTouch" to "91.60",
                    "fineGoldGrams" to "30.0448",
                    "makingChargesInr" to "19500.00",
                    "purchaseCostInr" to "238000.00",
                    "status" to InventoryStatus.AVAILABLE.name,
                    "makerOrSupplierRef" to "Ramesh Soni (Demo)",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.set(
                item2Ref,
                mapOf(
                    "userId" to activeUid,
                    "itemCode" to "SUV-DEMO-02",
                    "name" to "22K Kundan Bridal Bangles (Pair)",
                    "category" to "Bangles",
                    "grossWeightGrams" to "26.500",
                    "netWeightGrams" to "25.000",
                    "purityTouch" to "91.60",
                    "fineGoldGrams" to "22.9000",
                    "makingChargesInr" to "14500.00",
                    "purchaseCostInr" to "182000.00",
                    "status" to InventoryStatus.SOLD.name,
                    "makerOrSupplierRef" to "Ramesh Soni (Demo)",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            val lineItem = SaleLineItem(
                inventoryItemId = "demo_item_bangles",
                itemName = "22K Kundan Bridal Bangles (Pair)",
                category = "Bangles",
                grossWeightGrams = "26.500",
                netWeightGrams = "25.000",
                purityTouch = "91.60",
                goldRatePerGram = "7650.00",
                makingChargesInr = "14500.00",
                stoneChargesInr = "3200.00",
                finalPriceInr = "192885.00",
            )
            batch.set(
                saleRef,
                mapOf(
                    "userId" to activeUid,
                    "invoiceNumber" to "INV-DEMO-001",
                    "customerId" to "demo_cust_meera",
                    "customerName" to "Meera Deshmukh (Demo)",
                    "saleDateMillis" to (now - day),
                    "goldRatePerGram" to "7650.00",
                    "items" to listOf(lineItem.toFirestoreMap()),
                    "subtotalInr" to "192885.00",
                    "amountPaidInr" to "160000.00",
                    "pendingAmountInr" to "32885.00",
                    "paymentMethod" to PaymentMethod.UPI.name,
                    "status" to "PARTIAL",
                    "notes" to "Demo sample sale invoice",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.set(
                led1Ref,
                mapOf(
                    "userId" to activeUid,
                    "referenceCode" to "TXN-DEMO-01",
                    "category" to "MAKER",
                    "entryType" to LedgerEntryType.GOLD_ISSUED_TO_MAKER.name,
                    "personId" to "demo_maker_ramesh",
                    "personName" to "Ramesh Soni (Demo)",
                    "personRole" to "MAKER",
                    "jobReference" to "JOB-DEMO-12",
                    "goldWeightGrams" to "45.000",
                    "purityTouch" to "99.90",
                    "fineGoldGrams" to "44.955",
                    "cashAmountInr" to "0",
                    "paymentMethod" to "GOLD",
                    "status" to LedgerStatus.POSTED.name,
                    "notes" to "Fine 24K bar issued for bridal necklace order",
                    "entryDateMillis" to (now - 2 * day),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.set(
                led2Ref,
                mapOf(
                    "userId" to activeUid,
                    "referenceCode" to "INV-DEMO-001",
                    "category" to "SALE",
                    "entryType" to LedgerEntryType.CUSTOMER_SALE.name,
                    "personId" to "demo_cust_meera",
                    "personName" to "Meera Deshmukh (Demo)",
                    "personRole" to "CUSTOMER",
                    "jobReference" to "INV-DEMO-001",
                    "goldWeightGrams" to "25.000",
                    "purityTouch" to "91.60",
                    "fineGoldGrams" to "22.900",
                    "cashAmountInr" to "192885.00",
                    "paymentMethod" to PaymentMethod.UPI.name,
                    "status" to LedgerStatus.POSTED.name,
                    "notes" to "1 item · Paid ₹160000.00",
                    "linkedRecordId" to "demo_sale_001",
                    "entryDateMillis" to (now - day),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.set(
                led3Ref,
                mapOf(
                    "userId" to activeUid,
                    "referenceCode" to "TXN-DEMO-03",
                    "category" to "EXPENSE",
                    "entryType" to LedgerEntryType.EXPENSE.name,
                    "personName" to "Showroom Lease",
                    "personRole" to "SHOP",
                    "goldWeightGrams" to "0",
                    "purityTouch" to "0",
                    "fineGoldGrams" to "0",
                    "cashAmountInr" to "42000.00",
                    "paymentMethod" to PaymentMethod.BANK_TRANSFER.name,
                    "expenseCategory" to "Shop Rent",
                    "status" to LedgerStatus.POSTED.name,
                    "notes" to "Monthly showroom rent (demo sample)",
                    "entryDateMillis" to (now - 3 * day),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
