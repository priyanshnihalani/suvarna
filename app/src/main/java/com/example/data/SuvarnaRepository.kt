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

    fun observeRepairs(uid: String): Flow<List<RepairItem>> =
        observeCollection(uid, "repairs", RepairItem::class.java)

    fun observeSales(uid: String): Flow<List<SaleInvoice>> =
        observeCollection(uid, "sales", SaleInvoice::class.java)

    fun observeOrders(uid: String): Flow<List<CustomerOrder>> =
        observeCollection(uid, "orders", CustomerOrder::class.java)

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
                    "defaultSilverRate" to "96.00",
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
        defaultSilverRate: String = "96.00",
        weightPrecision: Int,
        currencyPrecision: Int,
        roundingMode: String,
        logoUri: String? = null,
    ): Result<Unit> {
        val path = "users/$uid"
        return try {
            val activeUid = requireUserId(uid)
            val cleanShop = shopName.trim().take(120)
            val cleanOwner = ownerName.trim().take(120)
            require(cleanShop.isNotEmpty()) { "Shop name cannot be empty." }
            require(cleanOwner.isNotEmpty()) { "Owner name cannot be empty." }
            val rate = defaultGoldRate.toSafeBigDecimal()
            val silverRate = defaultSilverRate.toSafeBigDecimal(BigDecimal("96.00"))
            require(rate > BigDecimal.ZERO) { "Default gold rate must be greater than zero." }
            require(silverRate > BigDecimal.ZERO) { "Default silver rate must be greater than zero." }
            val docRef = userDoc(activeUid)
            val exists = docRef.get().await().exists()
            if (exists) {
                val updates = mutableMapOf<String, Any>(
                    "shopName" to cleanShop,
                    "ownerName" to cleanOwner,
                    "phone" to phone.trim().take(40),
                    "address" to address.trim().take(300),
                    "defaultGoldRate" to rate.toCanonicalString(2),
                    "defaultSilverRate" to silverRate.toCanonicalString(2),
                    "weightPrecision" to weightPrecision.coerceIn(2, 4).toLong(),
                    "currencyPrecision" to currencyPrecision.coerceIn(0, 2).toLong(),
                    "roundingMode" to roundingMode,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                if (logoUri != null) {
                    updates["logoUri"] = logoUri.trim().take(1000)
                }
                docRef.update(updates).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to activeUid,
                        "shopName" to cleanShop,
                        "ownerName" to cleanOwner,
                        "phone" to phone.trim().take(40),
                        "address" to address.trim().take(300),
                        "logoUri" to (logoUri?.trim()?.take(1000) ?: ""),
                        "defaultGoldRate" to rate.toCanonicalString(2),
                        "defaultSilverRate" to silverRate.toCanonicalString(2),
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

    suspend fun updateShopLogo(uid: String, logoUri: String): Result<Unit> {
        val path = "users/$uid"
        return try {
            val activeUid = requireUserId(uid)
            val docRef = userDoc(activeUid)
            if (docRef.get().await().exists()) {
                docRef.update(
                    mapOf(
                        "logoUri" to logoUri.trim().take(1000),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to activeUid,
                        "shopName" to "Suvarna Jewellers",
                        "ownerName" to "Shop Owner",
                        "phone" to "",
                        "address" to "",
                        "logoUri" to logoUri.trim().take(1000),
                        "defaultGoldRate" to "7650.00",
                        "weightPrecision" to 3L,
                        "currencyPrecision" to 2L,
                        "roundingMode" to "HALF_UP",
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

    suspend fun updateMaker(
        uid: String,
        makerId: String,
        name: String,
        phone: String,
        address: String,
        startingGoldGrams: String,
        startingCashInr: String,
        notes: String,
    ): Result<Unit> {
        val path = "users/$uid/makers/$makerId"
        return try {
            val activeUid = requireUserId(uid)
            require(makerId.isNotBlank()) { "Maker ID is required." }
            val cleanName = name.trim().take(120)
            require(cleanName.isNotEmpty()) { "Maker name is required." }
            val startGold = startingGoldGrams.toSafeBigDecimal()
            val startCash = startingCashInr.toSafeBigDecimal()
            userDoc(activeUid).collection("makers").document(makerId)
                .update(
                    mapOf(
                        "name" to cleanName,
                        "phone" to phone.trim().take(40),
                        "address" to address.trim().take(300),
                        "startingGoldGrams" to startGold.toCanonicalString(4),
                        "startingCashInr" to startCash.toCanonicalString(2),
                        "notes" to notes.trim().take(500),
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

    suspend fun deleteMaker(uid: String, makerId: String): Result<Unit> {
        val path = "users/$uid/makers/$makerId"
        return try {
            val activeUid = requireUserId(uid)
            require(makerId.isNotBlank()) { "Maker ID is required." }
            userDoc(activeUid).collection("makers").document(makerId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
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

    suspend fun updateCustomer(
        uid: String,
        customerId: String,
        fullName: String,
        phone: String,
        address: String,
        notes: String,
    ): Result<Unit> {
        val path = "users/$uid/customers/$customerId"
        return try {
            val activeUid = requireUserId(uid)
            require(customerId.isNotBlank()) { "Customer ID is required." }
            val cleanName = fullName.trim().take(120)
            require(cleanName.isNotEmpty()) { "Customer name is required." }
            userDoc(activeUid).collection("customers").document(customerId)
                .update(
                    mapOf(
                        "fullName" to cleanName,
                        "phone" to phone.trim().take(40),
                        "address" to address.trim().take(300),
                        "notes" to notes.trim().take(500),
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

    suspend fun deleteCustomer(uid: String, customerId: String): Result<Unit> {
        val path = "users/$uid/customers/$customerId"
        return try {
            val activeUid = requireUserId(uid)
            require(customerId.isNotBlank()) { "Customer ID is required." }
            userDoc(activeUid).collection("customers").document(customerId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun addInventoryItem(
        uid: String,
        itemCode: String,
        name: String,
        category: String,
        metalType: MetalType = MetalType.GOLD,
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
            val touch = purityTouch.toSafeBigDecimal(BigDecimal(metalType.defaultTouch))
            require(gross >= BigDecimal.ZERO && net >= BigDecimal.ZERO) { "Weights cannot be negative." }
            require(touch > BigDecimal.ZERO && touch <= BigDecimal("100")) { "Purity must be between 0% and 100%." }
            val fineWeight = GoldCalculatorEngine.calculateFineGold(net, touch)
            val making = makingChargesInr.toSafeBigDecimal()
            val cost = purchaseCostInr.toSafeBigDecimal()
            val prefix = if (metalType == MetalType.SILVER) "SLV" else "SUV"
            val code = itemCode.trim().take(48).ifBlank { generateReferenceCode(prefix) }

            val docRef = userDoc(activeUid).collection("inventory").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to activeUid,
                "itemCode" to code,
                "name" to cleanName,
                "category" to category.trim().ifBlank { "Other" }.take(60),
                "metalType" to metalType.name,
                "imageUri" to imageUri.trim().take(1000).ifBlank { null },
                "grossWeightGrams" to gross.toCanonicalString(4),
                "netWeightGrams" to net.toCanonicalString(4),
                "purityTouch" to touch.toCanonicalString(2),
                "fineGoldGrams" to fineWeight.toCanonicalString(4),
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

    suspend fun updateInventoryItem(
        uid: String,
        itemId: String,
        name: String,
        category: String,
        metalType: MetalType = MetalType.GOLD,
        imageUri: String,
        grossWeightGrams: String,
        netWeightGrams: String,
        purityTouch: String,
        makingChargesInr: String,
        purchaseCostInr: String,
        status: InventoryStatus,
        makerOrSupplierRef: String,
    ): Result<Unit> {
        val path = "users/$uid/inventory/$itemId"
        return try {
            val activeUid = requireUserId(uid)
            require(itemId.isNotBlank()) { "Item ID is required." }
            val cleanName = name.trim().take(140)
            require(cleanName.isNotEmpty()) { "Item name is required." }
            val gross = grossWeightGrams.toSafeBigDecimal()
            val net = netWeightGrams.toSafeBigDecimal().let { if (it <= BigDecimal.ZERO) gross else it }
            val touch = purityTouch.toSafeBigDecimal(BigDecimal(metalType.defaultTouch))
            require(gross >= BigDecimal.ZERO && net >= BigDecimal.ZERO) { "Weights cannot be negative." }
            require(touch > BigDecimal.ZERO && touch <= BigDecimal("100")) { "Purity must be between 0% and 100%." }
            val fineWeight = GoldCalculatorEngine.calculateFineGold(net, touch)
            val making = makingChargesInr.toSafeBigDecimal()
            val cost = purchaseCostInr.toSafeBigDecimal()
            userDoc(activeUid).collection("inventory").document(itemId)
                .update(
                    mapOf(
                        "name" to cleanName,
                        "category" to category.trim().ifBlank { "Other" }.take(60),
                        "metalType" to metalType.name,
                        "imageUri" to imageUri.trim().take(1000),
                        "grossWeightGrams" to gross.toCanonicalString(4),
                        "netWeightGrams" to net.toCanonicalString(4),
                        "purityTouch" to touch.toCanonicalString(2),
                        "fineGoldGrams" to fineWeight.toCanonicalString(4),
                        "makingChargesInr" to making.toCanonicalString(2),
                        "purchaseCostInr" to cost.toCanonicalString(2),
                        "status" to status.name,
                        "makerOrSupplierRef" to makerOrSupplierRef.trim().take(140),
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

    suspend fun deleteInventoryItem(uid: String, itemId: String): Result<Unit> {
        val path = "users/$uid/inventory/$itemId"
        return try {
            val activeUid = requireUserId(uid)
            require(itemId.isNotBlank()) { "Item ID is required." }
            userDoc(activeUid).collection("inventory").document(itemId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Repair Jobs CRUD ---

    suspend fun addRepairItem(
        uid: String,
        itemName: String,
        category: String,
        customerId: String,
        customerName: String,
        customerPhone: String,
        makerId: String,
        makerName: String,
        receivedWeightGrams: String,
        returnedWeightGrams: String,
        purityTouch: String,
        customerChargeInr: String,
        customerPaidInr: String,
        makerChargeInr: String,
        makerPaidInr: String,
        status: RepairStatus,
        issueDescription: String,
        notes: String,
        imageUri: String,
    ): Result<String> {
        var path = "users/$uid/repairs"
        return try {
            val activeUid = requireUserId(uid)
            val cleanName = itemName.trim().take(140)
            val cleanCustomer = customerName.trim().take(120)
            require(cleanName.isNotEmpty()) { "Repair item name is required." }
            require(cleanCustomer.isNotEmpty()) { "Customer name is required." }

            val recWeight = receivedWeightGrams.toSafeBigDecimal()
            val retWeight = returnedWeightGrams.toSafeBigDecimal()
            val touch = purityTouch.toSafeBigDecimal(BigDecimal("91.60"))
            val custCharge = customerChargeInr.toSafeBigDecimal()
            val custPaid = customerPaidInr.toSafeBigDecimal()
            val makerCharge = makerChargeInr.toSafeBigDecimal()
            val makerPaid = makerPaidInr.toSafeBigDecimal()
            require(recWeight >= BigDecimal.ZERO && retWeight >= BigDecimal.ZERO) { "Weight cannot be negative." }
            require(custCharge >= BigDecimal.ZERO && custPaid >= BigDecimal.ZERO && makerCharge >= BigDecimal.ZERO && makerPaid >= BigDecimal.ZERO) {
                "Prices cannot be negative."
            }

            val now = System.currentTimeMillis()
            val docRef = userDoc(activeUid).collection("repairs").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to activeUid,
                "repairCode" to generateReferenceCode("REP"),
                "itemName" to cleanName,
                "category" to category.trim().ifBlank { "Chain" }.take(60),
                "customerId" to customerId.trim().take(128),
                "customerName" to cleanCustomer,
                "customerPhone" to customerPhone.trim().take(40),
                "makerId" to makerId.trim().take(128),
                "makerName" to makerName.trim().take(120),
                "receivedWeightGrams" to recWeight.toCanonicalString(4),
                "returnedWeightGrams" to retWeight.toCanonicalString(4),
                "purityTouch" to touch.toCanonicalString(2),
                "customerChargeInr" to custCharge.toCanonicalString(2),
                "customerPaidInr" to custPaid.toCanonicalString(2),
                "makerChargeInr" to makerCharge.toCanonicalString(2),
                "makerPaidInr" to makerPaid.toCanonicalString(2),
                "status" to status.name,
                "issueDescription" to issueDescription.trim().take(500),
                "notes" to notes.trim().take(500),
                "imageUri" to imageUri.trim().take(1000),
                "receivedDateMillis" to now,
                "givenToMakerMillis" to if (status == RepairStatus.GIVEN_TO_MAKER || status == RepairStatus.RECEIVED_FROM_MAKER || status == RepairStatus.RETURNED_TO_CUSTOMER) now else 0L,
                "receivedFromMakerMillis" to if (status == RepairStatus.RECEIVED_FROM_MAKER || status == RepairStatus.RETURNED_TO_CUSTOMER) now else 0L,
                "returnedToCustomerMillis" to if (status == RepairStatus.RETURNED_TO_CUSTOMER || status == RepairStatus.CANCELLED_RETURNED) now else 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateRepairItem(
        uid: String,
        repairId: String,
        itemName: String,
        category: String,
        customerId: String,
        customerName: String,
        customerPhone: String,
        makerId: String,
        makerName: String,
        receivedWeightGrams: String,
        returnedWeightGrams: String,
        purityTouch: String,
        customerChargeInr: String,
        customerPaidInr: String,
        makerChargeInr: String,
        makerPaidInr: String,
        status: RepairStatus,
        issueDescription: String,
        notes: String,
        imageUri: String,
        existing: RepairItem,
    ): Result<Unit> {
        val path = "users/$uid/repairs/$repairId"
        return try {
            val activeUid = requireUserId(uid)
            require(repairId.isNotBlank()) { "Repair ID is required." }
            val cleanName = itemName.trim().take(140)
            val cleanCustomer = customerName.trim().take(120)
            require(cleanName.isNotEmpty()) { "Repair item name is required." }
            require(cleanCustomer.isNotEmpty()) { "Customer name is required." }

            val recWeight = receivedWeightGrams.toSafeBigDecimal()
            val retWeight = returnedWeightGrams.toSafeBigDecimal()
            val touch = purityTouch.toSafeBigDecimal(BigDecimal("91.60"))
            val custCharge = customerChargeInr.toSafeBigDecimal()
            val custPaid = customerPaidInr.toSafeBigDecimal()
            val makerCharge = makerChargeInr.toSafeBigDecimal()
            val makerPaid = makerPaidInr.toSafeBigDecimal()

            val now = System.currentTimeMillis()
            val givenMillis = when {
                existing.givenToMakerMillis > 0L -> existing.givenToMakerMillis
                status == RepairStatus.GIVEN_TO_MAKER || status == RepairStatus.RECEIVED_FROM_MAKER || status == RepairStatus.RETURNED_TO_CUSTOMER -> now
                else -> 0L
            }
            val fromMakerMillis = when {
                existing.receivedFromMakerMillis > 0L -> existing.receivedFromMakerMillis
                status == RepairStatus.RECEIVED_FROM_MAKER || status == RepairStatus.RETURNED_TO_CUSTOMER -> now
                else -> 0L
            }
            val returnedMillis = when {
                existing.returnedToCustomerMillis > 0L -> existing.returnedToCustomerMillis
                status == RepairStatus.RETURNED_TO_CUSTOMER || status == RepairStatus.CANCELLED_RETURNED -> now
                else -> 0L
            }

            userDoc(activeUid).collection("repairs").document(repairId)
                .update(
                    mapOf(
                        "itemName" to cleanName,
                        "category" to category.trim().ifBlank { "Chain" }.take(60),
                        "customerId" to customerId.trim().take(128),
                        "customerName" to cleanCustomer,
                        "customerPhone" to customerPhone.trim().take(40),
                        "makerId" to makerId.trim().take(128),
                        "makerName" to makerName.trim().take(120),
                        "receivedWeightGrams" to recWeight.toCanonicalString(4),
                        "returnedWeightGrams" to retWeight.toCanonicalString(4),
                        "purityTouch" to touch.toCanonicalString(2),
                        "customerChargeInr" to custCharge.toCanonicalString(2),
                        "customerPaidInr" to custPaid.toCanonicalString(2),
                        "makerChargeInr" to makerCharge.toCanonicalString(2),
                        "makerPaidInr" to makerPaid.toCanonicalString(2),
                        "status" to status.name,
                        "issueDescription" to issueDescription.trim().take(500),
                        "notes" to notes.trim().take(500),
                        "imageUri" to imageUri.trim().take(1000),
                        "givenToMakerMillis" to givenMillis,
                        "receivedFromMakerMillis" to fromMakerMillis,
                        "returnedToCustomerMillis" to returnedMillis,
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

    suspend fun updateRepairStatus(
        uid: String,
        repair: RepairItem,
        newStatus: RepairStatus,
        makerId: String? = null,
        makerName: String? = null,
        returnedWeightGrams: String? = null,
        customerPaidInr: String? = null,
        makerPaidInr: String? = null,
    ): Result<Unit> {
        val path = "users/$uid/repairs/${repair.id}"
        return try {
            val activeUid = requireUserId(uid)
            require(repair.id.isNotBlank()) { "Repair ID is required." }
            val now = System.currentTimeMillis()
            val updates = mutableMapOf<String, Any>(
                "status" to newStatus.name,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (makerId != null) updates["makerId"] = makerId.trim().take(128)
            if (makerName != null) updates["makerName"] = makerName.trim().take(120)
            if (returnedWeightGrams != null) {
                updates["returnedWeightGrams"] = returnedWeightGrams.toSafeBigDecimal().toCanonicalString(4)
            }
            if (customerPaidInr != null) {
                updates["customerPaidInr"] = customerPaidInr.toSafeBigDecimal().toCanonicalString(2)
            }
            if (makerPaidInr != null) {
                updates["makerPaidInr"] = makerPaidInr.toSafeBigDecimal().toCanonicalString(2)
            }
            when (newStatus) {
                RepairStatus.GIVEN_TO_MAKER -> updates["givenToMakerMillis"] = now
                RepairStatus.RECEIVED_FROM_MAKER -> updates["receivedFromMakerMillis"] = now
                RepairStatus.RETURNED_TO_CUSTOMER, RepairStatus.CANCELLED_RETURNED -> updates["returnedToCustomerMillis"] = now
                RepairStatus.RECEIVED_FROM_CUSTOMER -> Unit
            }
            userDoc(activeUid).collection("repairs").document(repair.id).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteRepairItem(uid: String, repairId: String): Result<Unit> {
        val path = "users/$uid/repairs/$repairId"
        return try {
            val activeUid = requireUserId(uid)
            require(repairId.isNotBlank()) { "Repair ID is required." }
            userDoc(activeUid).collection("repairs").document(repairId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSaleInvoice(
        uid: String,
        sale: SaleInvoice,
        amountPaidInr: BigDecimal,
        paymentMethod: PaymentMethod,
        notes: String,
    ): Result<Unit> {
        val path = "users/$uid/sales/${sale.id}"
        return try {
            val activeUid = requireUserId(uid)
            require(sale.id.isNotBlank()) { "Sale ID is required." }
            require(amountPaidInr >= BigDecimal.ZERO) { "Paid amount cannot be negative." }
            val subtotal = sale.subtotalInr.toSafeBigDecimal()
            val exchangeCredit = sale.exchangeValueInr.toSafeBigDecimal()
            val pending = subtotal.subtract(exchangeCredit).subtract(amountPaidInr).let {
                if (it < BigDecimal.ZERO) BigDecimal.ZERO else it
            }
            val status = when {
                pending.compareTo(BigDecimal.ZERO) == 0 -> "PAID"
                amountPaidInr.add(exchangeCredit) > BigDecimal.ZERO -> "PARTIAL"
                else -> "UNPAID"
            }
            userDoc(activeUid).collection("sales").document(sale.id)
                .update(
                    mapOf(
                        "amountPaidInr" to amountPaidInr.toCanonicalString(2),
                        "pendingAmountInr" to pending.toCanonicalString(2),
                        "paymentMethod" to paymentMethod.name,
                        "status" to status,
                        "notes" to notes.trim().take(500),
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

    suspend fun deleteSaleInvoice(uid: String, saleId: String): Result<Unit> {
        val path = "users/$uid/sales/$saleId"
        return try {
            val activeUid = requireUserId(uid)
            require(saleId.isNotBlank()) { "Sale ID is required." }
            userDoc(activeUid).collection("sales").document(saleId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun updateLedgerEntry(
        uid: String,
        entry: LedgerEntry,
        personName: String,
        jobReference: String,
        goldWeightGrams: BigDecimal,
        purityTouch: BigDecimal,
        cashAmountInr: BigDecimal,
        paymentMethod: String,
        expenseCategory: String,
        notes: String,
    ): Result<Unit> {
        val path = "users/$uid/ledger/${entry.id}"
        return try {
            val activeUid = requireUserId(uid)
            require(entry.id.isNotBlank()) { "Entry ID is required." }
            require(entry.status == LedgerStatus.POSTED.name) { "Reversed entries cannot be edited." }
            val cleanPerson = personName.trim().ifBlank { entry.personName }.take(120)
            val fineGold = if (goldWeightGrams.compareTo(BigDecimal.ZERO) != 0 && purityTouch > BigDecimal.ZERO) {
                GoldCalculatorEngine.calculateFineGold(goldWeightGrams.abs(), purityTouch)
                    .let { if (goldWeightGrams < BigDecimal.ZERO) it.negate() else it }
            } else {
                goldWeightGrams
            }
            userDoc(activeUid).collection("ledger").document(entry.id)
                .update(
                    mapOf(
                        "personName" to cleanPerson,
                        "jobReference" to jobReference.trim().take(80),
                        "goldWeightGrams" to goldWeightGrams.toCanonicalString(4),
                        "purityTouch" to purityTouch.toCanonicalString(2),
                        "fineGoldGrams" to fineGold.toCanonicalString(4),
                        "cashAmountInr" to cashAmountInr.toCanonicalString(2),
                        "paymentMethod" to paymentMethod,
                        "expenseCategory" to expenseCategory.trim().take(60),
                        "notes" to notes.trim().take(500),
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

    suspend fun deleteLedgerEntry(uid: String, entryId: String): Result<Unit> {
        val path = "users/$uid/ledger/$entryId"
        return try {
            val activeUid = requireUserId(uid)
            require(entryId.isNotBlank()) { "Entry ID is required." }
            userDoc(activeUid).collection("ledger").document(entryId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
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
        silverRatePerGram: BigDecimal = BigDecimal("96.00"),
        items: List<SaleLineItem>,
        amountPaidInr: BigDecimal,
        paymentMethod: PaymentMethod,
        notes: String,
        exchangeMetalType: String = "",
        exchangeDescription: String = "",
        exchangeWeightGrams: BigDecimal = BigDecimal.ZERO,
        exchangePurityTouch: BigDecimal = BigDecimal.ZERO,
        exchangeRatePerGram: BigDecimal = BigDecimal.ZERO,
        exchangeValueInr: BigDecimal = BigDecimal.ZERO,
        exchangeItems: List<ExchangeOrnamentItem> = emptyList(),
        saleDateMillis: Long = System.currentTimeMillis(),
    ): Result<SaleInvoice> {
        var path = "users/$uid/sales"
        return try {
            val activeUid = requireUserId(uid)
            require(customerId.isNotBlank() && customerName.isNotBlank()) { "Please select a customer." }
            require(items.isNotEmpty() && items.size <= 30) { "Invoice must contain 1 to 30 jewellery items." }
            require(exchangeItems.size <= 30) { "At most 30 exchange ornaments can be added per invoice." }
            require(goldRatePerGram > BigDecimal.ZERO) { "Gold rate must be greater than zero." }

            val exchSummary = if (exchangeItems.isNotEmpty()) {
                BillingCalculator.summarizeExchangeOrnaments(exchangeItems)
            } else null

            val resolvedExchValue = exchSummary?.totalExchangeValueInr ?: exchangeValueInr
            val resolvedExchMetal = exchSummary?.dominantMetalType?.ifBlank { exchangeMetalType } ?: exchangeMetalType
            val resolvedExchWeight = exchSummary?.totalWeightGrams ?: exchangeWeightGrams
            val resolvedExchTouch = if (exchSummary != null) {
                BillingCalculator.effectiveAverageTouch(exchSummary.totalFineWeightGrams, exchSummary.totalWeightGrams)
            } else {
                exchangePurityTouch
            }
            val resolvedExchRate = if (exchSummary != null) {
                if (resolvedExchMetal == MetalType.SILVER.name) silverRatePerGram else goldRatePerGram
            } else {
                exchangeRatePerGram
            }
            val resolvedExchDesc = if (exchangeItems.isNotEmpty()) {
                exchangeDescription.ifBlank {
                    exchangeItems.joinToString(", ") {
                        "${it.ornamentName.ifBlank { it.category }} (${it.purityTouch}%)"
                    }.take(200)
                }
            } else {
                exchangeDescription
            }

            require(amountPaidInr >= BigDecimal.ZERO && resolvedExchValue >= BigDecimal.ZERO) { "Amounts cannot be negative." }

            val subtotal = items.fold(BigDecimal.ZERO) { acc, item ->
                acc.add(item.finalPriceInr.toSafeBigDecimal())
            }
            val pending = subtotal.subtract(resolvedExchValue).subtract(amountPaidInr).let {
                if (it < BigDecimal.ZERO) BigDecimal.ZERO else it
            }
            val invoiceStatus = when {
                pending.compareTo(BigDecimal.ZERO) == 0 -> "PAID"
                amountPaidInr.add(resolvedExchValue) > BigDecimal.ZERO -> "PARTIAL"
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
                "silverRatePerGram" to silverRatePerGram.toCanonicalString(2),
                "items" to items.map { it.toFirestoreMap() },
                "subtotalInr" to subtotal.toCanonicalString(2),
                "exchangeMetalType" to resolvedExchMetal.takeIf { it == "GOLD" || it == "SILVER" },
                "exchangeDescription" to resolvedExchDesc.trim().take(200).ifBlank { null },
                "exchangeWeightGrams" to if (resolvedExchValue > BigDecimal.ZERO || exchangeItems.isNotEmpty()) resolvedExchWeight.toCanonicalString(4) else null,
                "exchangePurityTouch" to if (resolvedExchValue > BigDecimal.ZERO || exchangeItems.isNotEmpty()) resolvedExchTouch.toCanonicalString(2) else null,
                "exchangeRatePerGram" to if (resolvedExchValue > BigDecimal.ZERO || exchangeItems.isNotEmpty()) resolvedExchRate.toCanonicalString(2) else null,
                "exchangeValueInr" to resolvedExchValue.toCanonicalString(2),
                "exchangeItems" to exchangeItems.takeIf { it.isNotEmpty() }?.map { it.toFirestoreMap() },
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
            val exchangeSummary = if (resolvedExchValue > BigDecimal.ZERO) {
                val countSuffix = if (exchangeItems.size > 1) " ${exchangeItems.size} pcs" else ""
                " · Exch(${resolvedExchMetal.ifBlank { "OLD" }}$countSuffix) ₹${resolvedExchValue.toCanonicalString(2)}"
            } else ""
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
                "notes" to "${items.size} item(s) · Paid ₹${amountPaidInr.toCanonicalString(2)}$exchangeSummary".take(500),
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
                    silverRatePerGram = silverRatePerGram.toCanonicalString(2),
                    items = items,
                    subtotalInr = subtotal.toCanonicalString(2),
                    exchangeMetalType = resolvedExchMetal,
                    exchangeDescription = resolvedExchDesc,
                    exchangeWeightGrams = resolvedExchWeight.toCanonicalString(4),
                    exchangePurityTouch = resolvedExchTouch.toCanonicalString(2),
                    exchangeRatePerGram = resolvedExchRate.toCanonicalString(2),
                    exchangeValueInr = resolvedExchValue.toCanonicalString(2),
                    exchangeItems = exchangeItems,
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

    // --- Custom Ornament Orders CRUD (Gold & Silver + Dual Pricing + Advance + Exchange) ---

    suspend fun addCustomerOrder(
        uid: String,
        customerId: String,
        customerName: String,
        customerPhone: String,
        expectedDeliveryMillis: Long,
        goldRatePerGram: BigDecimal,
        silverRatePerGram: BigDecimal,
        items: List<OrderLineItem>,
        advancePaidInr: BigDecimal,
        advancePaymentMethod: PaymentMethod,
        exchangeMetalType: String,
        exchangeDescription: String,
        exchangeWeightGrams: BigDecimal,
        exchangePurityTouch: BigDecimal,
        exchangeRatePerGram: BigDecimal,
        exchangeValueInr: BigDecimal,
        assignedMakerName: String,
        notes: String,
        status: OrderStatus = OrderStatus.BOOKED,
        exchangeItems: List<ExchangeOrnamentItem> = emptyList(),
    ): Result<CustomerOrder> {
        var path = "users/$uid/orders"
        return try {
            val activeUid = requireUserId(uid)
            val cleanCustomer = customerName.trim().take(120)
            require(cleanCustomer.isNotEmpty()) { "Customer name is required." }
            require(items.isNotEmpty() && items.size <= 30) { "Add at least one ornament item to the order." }
            require(exchangeItems.size <= 30) { "At most 30 exchange ornaments can be added per order." }

            val exchSummary = if (exchangeItems.isNotEmpty()) {
                BillingCalculator.summarizeExchangeOrnaments(exchangeItems)
            } else null

            val resolvedExchValue = exchSummary?.totalExchangeValueInr ?: exchangeValueInr
            val resolvedExchMetal = exchSummary?.dominantMetalType?.ifBlank { exchangeMetalType } ?: exchangeMetalType
            val resolvedExchWeight = exchSummary?.totalWeightGrams ?: exchangeWeightGrams
            val resolvedExchTouch = if (exchSummary != null) {
                BillingCalculator.effectiveAverageTouch(exchSummary.totalFineWeightGrams, exchSummary.totalWeightGrams)
            } else {
                exchangePurityTouch
            }
            val resolvedExchRate = if (exchSummary != null) {
                if (resolvedExchMetal == MetalType.SILVER.name) silverRatePerGram else goldRatePerGram
            } else {
                exchangeRatePerGram
            }
            val resolvedExchDesc = if (exchangeItems.isNotEmpty()) {
                exchangeDescription.ifBlank {
                    exchangeItems.joinToString(", ") {
                        "${it.ornamentName.ifBlank { it.category }} (${it.purityTouch}%)"
                    }.take(200)
                }
            } else {
                exchangeDescription
            }

            require(advancePaidInr >= BigDecimal.ZERO && resolvedExchValue >= BigDecimal.ZERO) {
                "Advance and exchange amounts cannot be negative."
            }

            val subtotal = items.fold(BigDecimal.ZERO) { acc, item ->
                acc.add(item.estimatedTotalInr.toSafeBigDecimal())
            }
            val balance = subtotal.subtract(advancePaidInr).subtract(resolvedExchValue).let {
                if (it < BigDecimal.ZERO) BigDecimal.ZERO else it
            }
            val now = System.currentTimeMillis()
            val orderNumber = generateReferenceCode("ORD")
            val orderDoc = userDoc(activeUid).collection("orders").document()
            path = orderDoc.path

            val batch = db.batch()
            val payload = mapOf(
                "userId" to activeUid,
                "orderNumber" to orderNumber,
                "customerId" to customerId.trim().take(128),
                "customerName" to cleanCustomer,
                "customerPhone" to customerPhone.trim().take(40),
                "orderDateMillis" to now,
                "expectedDeliveryMillis" to expectedDeliveryMillis.coerceAtLeast(0L),
                "goldRatePerGram" to goldRatePerGram.toCanonicalString(2),
                "silverRatePerGram" to silverRatePerGram.toCanonicalString(2),
                "items" to items.map { it.toFirestoreMap() },
                "estimatedSubtotalInr" to subtotal.toCanonicalString(2),
                "advancePaidInr" to advancePaidInr.toCanonicalString(2),
                "advancePaymentMethod" to advancePaymentMethod.name,
                "exchangeMetalType" to (resolvedExchMetal.takeIf { it == "GOLD" || it == "SILVER" } ?: ""),
                "exchangeDescription" to resolvedExchDesc.trim().take(200),
                "exchangeWeightGrams" to resolvedExchWeight.toCanonicalString(4),
                "exchangePurityTouch" to resolvedExchTouch.toCanonicalString(2),
                "exchangeRatePerGram" to resolvedExchRate.toCanonicalString(2),
                "exchangeValueInr" to resolvedExchValue.toCanonicalString(2),
                "exchangeItems" to exchangeItems.map { it.toFirestoreMap() },
                "balancePayableInr" to balance.toCanonicalString(2),
                "status" to status.name,
                "assignedMakerName" to assignedMakerName.trim().take(120),
                "notes" to notes.trim().take(500),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            batch.set(orderDoc, payload)

            // Post traceable customer advance entry to ledger if cash advance was received
            if (advancePaidInr > BigDecimal.ZERO) {
                val ledDoc = userDoc(activeUid).collection("ledger").document()
                val exchNote = if (resolvedExchValue > BigDecimal.ZERO) {
                    val countSuffix = if (exchangeItems.size > 1) " ${exchangeItems.size} pcs" else ""
                    " · Exchange(${resolvedExchMetal.ifBlank { "Metal" }}$countSuffix) ₹${resolvedExchValue.toCanonicalString(2)}"
                } else ""
                batch.set(
                    ledDoc,
                    mapOf(
                        "userId" to activeUid,
                        "referenceCode" to orderNumber,
                        "category" to "ORDER",
                        "entryType" to LedgerEntryType.CUSTOMER_ADVANCE.name,
                        "personId" to customerId.trim().take(128).ifBlank { null },
                        "personName" to cleanCustomer,
                        "personRole" to "CUSTOMER",
                        "jobReference" to orderNumber,
                        "goldWeightGrams" to "0",
                        "purityTouch" to "0",
                        "fineGoldGrams" to "0",
                        "cashAmountInr" to advancePaidInr.toCanonicalString(2),
                        "paymentMethod" to advancePaymentMethod.name,
                        "status" to LedgerStatus.POSTED.name,
                        "notes" to "Order advance for ${items.size} ornament(s)$exchNote".take(500),
                        "linkedRecordId" to orderDoc.id,
                        "entryDateMillis" to now,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ).filterValues { it != null }
                )
            }

            batch.commit().await()

            Result.success(
                CustomerOrder(
                    id = orderDoc.id,
                    userId = activeUid,
                    orderNumber = orderNumber,
                    customerId = customerId,
                    customerName = cleanCustomer,
                    customerPhone = customerPhone,
                    orderDateMillis = now,
                    expectedDeliveryMillis = expectedDeliveryMillis,
                    goldRatePerGram = goldRatePerGram.toCanonicalString(2),
                    silverRatePerGram = silverRatePerGram.toCanonicalString(2),
                    items = items,
                    estimatedSubtotalInr = subtotal.toCanonicalString(2),
                    advancePaidInr = advancePaidInr.toCanonicalString(2),
                    advancePaymentMethod = advancePaymentMethod.name,
                    exchangeMetalType = resolvedExchMetal,
                    exchangeDescription = resolvedExchDesc,
                    exchangeWeightGrams = resolvedExchWeight.toCanonicalString(4),
                    exchangePurityTouch = resolvedExchTouch.toCanonicalString(2),
                    exchangeRatePerGram = resolvedExchRate.toCanonicalString(2),
                    exchangeValueInr = resolvedExchValue.toCanonicalString(2),
                    exchangeItems = exchangeItems,
                    balancePayableInr = balance.toCanonicalString(2),
                    status = status.name,
                    assignedMakerName = assignedMakerName,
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

    suspend fun updateCustomerOrder(
        uid: String,
        orderId: String,
        customerId: String,
        customerName: String,
        customerPhone: String,
        expectedDeliveryMillis: Long,
        goldRatePerGram: BigDecimal,
        silverRatePerGram: BigDecimal,
        items: List<OrderLineItem>,
        advancePaidInr: BigDecimal,
        advancePaymentMethod: PaymentMethod,
        exchangeMetalType: String,
        exchangeDescription: String,
        exchangeWeightGrams: BigDecimal,
        exchangePurityTouch: BigDecimal,
        exchangeRatePerGram: BigDecimal,
        exchangeValueInr: BigDecimal,
        assignedMakerName: String,
        notes: String,
        status: OrderStatus,
        exchangeItems: List<ExchangeOrnamentItem> = emptyList(),
    ): Result<Unit> {
        val path = "users/$uid/orders/$orderId"
        return try {
            val activeUid = requireUserId(uid)
            require(orderId.isNotBlank()) { "Order ID is required." }
            val cleanCustomer = customerName.trim().take(120)
            require(cleanCustomer.isNotEmpty()) { "Customer name is required." }
            require(items.isNotEmpty() && items.size <= 30) { "Order must contain at least one item." }
            require(exchangeItems.size <= 30) { "At most 30 exchange ornaments can be added per order." }

            val exchSummary = if (exchangeItems.isNotEmpty()) {
                BillingCalculator.summarizeExchangeOrnaments(exchangeItems)
            } else null

            val resolvedExchValue = exchSummary?.totalExchangeValueInr ?: exchangeValueInr
            val resolvedExchMetal = exchSummary?.dominantMetalType?.ifBlank { exchangeMetalType } ?: exchangeMetalType
            val resolvedExchWeight = exchSummary?.totalWeightGrams ?: exchangeWeightGrams
            val resolvedExchTouch = if (exchSummary != null) {
                BillingCalculator.effectiveAverageTouch(exchSummary.totalFineWeightGrams, exchSummary.totalWeightGrams)
            } else {
                exchangePurityTouch
            }
            val resolvedExchRate = if (exchSummary != null) {
                if (resolvedExchMetal == MetalType.SILVER.name) silverRatePerGram else goldRatePerGram
            } else {
                exchangeRatePerGram
            }
            val resolvedExchDesc = if (exchangeItems.isNotEmpty()) {
                exchangeDescription.ifBlank {
                    exchangeItems.joinToString(", ") {
                        "${it.ornamentName.ifBlank { it.category }} (${it.purityTouch}%)"
                    }.take(200)
                }
            } else {
                exchangeDescription
            }

            val subtotal = items.fold(BigDecimal.ZERO) { acc, item ->
                acc.add(item.estimatedTotalInr.toSafeBigDecimal())
            }
            val balance = subtotal.subtract(advancePaidInr).subtract(resolvedExchValue).let {
                if (it < BigDecimal.ZERO) BigDecimal.ZERO else it
            }

            userDoc(activeUid).collection("orders").document(orderId)
                .update(
                    mapOf(
                        "customerId" to customerId.trim().take(128),
                        "customerName" to cleanCustomer,
                        "customerPhone" to customerPhone.trim().take(40),
                        "expectedDeliveryMillis" to expectedDeliveryMillis.coerceAtLeast(0L),
                        "goldRatePerGram" to goldRatePerGram.toCanonicalString(2),
                        "silverRatePerGram" to silverRatePerGram.toCanonicalString(2),
                        "items" to items.map { it.toFirestoreMap() },
                        "estimatedSubtotalInr" to subtotal.toCanonicalString(2),
                        "advancePaidInr" to advancePaidInr.toCanonicalString(2),
                        "advancePaymentMethod" to advancePaymentMethod.name,
                        "exchangeMetalType" to (resolvedExchMetal.takeIf { it == "GOLD" || it == "SILVER" } ?: ""),
                        "exchangeDescription" to resolvedExchDesc.trim().take(200),
                        "exchangeWeightGrams" to resolvedExchWeight.toCanonicalString(4),
                        "exchangePurityTouch" to resolvedExchTouch.toCanonicalString(2),
                        "exchangeRatePerGram" to resolvedExchRate.toCanonicalString(2),
                        "exchangeValueInr" to resolvedExchValue.toCanonicalString(2),
                        "exchangeItems" to exchangeItems.map { it.toFirestoreMap() },
                        "balancePayableInr" to balance.toCanonicalString(2),
                        "status" to status.name,
                        "assignedMakerName" to assignedMakerName.trim().take(120),
                        "notes" to notes.trim().take(500),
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

    suspend fun updateOrderStatus(
        uid: String,
        orderId: String,
        newStatus: OrderStatus,
    ): Result<Unit> {
        val path = "users/$uid/orders/$orderId"
        return try {
            val activeUid = requireUserId(uid)
            require(orderId.isNotBlank()) { "Order ID is required." }
            userDoc(activeUid).collection("orders").document(orderId)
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

    suspend fun deleteCustomerOrder(uid: String, orderId: String): Result<Unit> {
        val path = "users/$uid/orders/$orderId"
        return try {
            val activeUid = requireUserId(uid)
            require(orderId.isNotBlank()) { "Order ID is required." }
            userDoc(activeUid).collection("orders").document(orderId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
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
            val repairRef = userDoc(activeUid).collection("repairs").document("demo_repair_chain")
            batch.set(
                repairRef,
                mapOf(
                    "userId" to activeUid,
                    "repairCode" to "REP-DEMO-01",
                    "itemName" to "22K Rope Chain Clasp & Polish",
                    "category" to "Chain",
                    "customerId" to "demo_cust_meera",
                    "customerName" to "Meera Deshmukh (Demo)",
                    "customerPhone" to "+91 98111 77890",
                    "makerId" to "demo_maker_ramesh",
                    "makerName" to "Ramesh Soni (Demo)",
                    "receivedWeightGrams" to "18.450",
                    "returnedWeightGrams" to "0",
                    "purityTouch" to "91.60",
                    "customerChargeInr" to "1450.00",
                    "customerPaidInr" to "500.00",
                    "makerChargeInr" to "750.00",
                    "makerPaidInr" to "0.00",
                    "status" to RepairStatus.GIVEN_TO_MAKER.name,
                    "issueDescription" to "Replace broken S-hook clasp and ultrasonic polish",
                    "notes" to "Customer delivery promised in 2 days",
                    "imageUri" to "",
                    "receivedDateMillis" to (now - day),
                    "givenToMakerMillis" to now,
                    "receivedFromMakerMillis" to 0L,
                    "returnedToCustomerMillis" to 0L,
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
