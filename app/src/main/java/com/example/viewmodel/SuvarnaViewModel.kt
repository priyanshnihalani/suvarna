package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.Customer
import com.example.data.InventoryItem
import com.example.data.InventoryStatus
import com.example.data.LedgerEntry
import com.example.data.LedgerEntryType
import com.example.data.Maker
import com.example.data.PaymentMethod
import com.example.data.ReturnDisposition
import com.example.data.ReturnRecord
import com.example.data.SaleInvoice
import com.example.data.SaleLineItem
import com.example.data.ShopProfile
import com.example.data.SuvarnaRepository
import com.example.domain.BillingCalculator
import com.example.domain.DisplayPrecisionConfig
import com.example.domain.ShopRoundingMode
import com.example.domain.formatDateShort
import com.example.domain.formatGrams
import com.example.domain.formatInr
import com.example.domain.toSafeBigDecimal
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal

data class SuvarnaUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val profile: ShopProfile = ShopProfile(),
    val displayConfig: DisplayPrecisionConfig = DisplayPrecisionConfig(),
    val makers: List<Maker> = emptyList(),
    val makerSummaries: List<BillingCalculator.MakerAccountSummary> = emptyList(),
    val customers: List<Customer> = emptyList(),
    val customerSummaries: List<BillingCalculator.CustomerAccountSummary> = emptyList(),
    val inventory: List<InventoryItem> = emptyList(),
    val sales: List<SaleInvoice> = emptyList(),
    val returns: List<ReturnRecord> = emptyList(),
    val ledger: List<LedgerEntry> = emptyList(),
    val overview: BillingCalculator.BusinessOverview = BillingCalculator.BusinessOverview(
        goldAvailableGrams = BigDecimal.ZERO,
        goldIssuedToMakersGrams = BigDecimal.ZERO,
        customerOutstandingInr = BigDecimal.ZERO,
        makerOutstandingInr = BigDecimal.ZERO,
        monthlySalesInr = BigDecimal.ZERO,
        monthlyExpensesInr = BigDecimal.ZERO,
        totalInventoryCount = 0,
        activeMakersCount = 0,
        totalCustomersCount = 0,
    ),
)

class SuvarnaViewModel(
    private val repository: SuvarnaRepository,
    private val currentUserId: String,
    initialOwnerName: String = "Shop Owner",
) : ViewModel() {

    private val _streamError = MutableStateFlow<String?>(null)
    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureShopProfile(currentUserId, initialOwnerName)
        }
    }

    private fun <T> Flow<T>.safeStream(fallback: T, label: String): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Stream failure ($label)", rootError)
            _streamError.value = rootError.localizedMessage ?: "Failed to sync $label"
            emit(fallback)
        }

    private val profileFlow = repository.observeShopProfile(currentUserId)
        .safeStream(null, "profile")
    private val makersFlow = repository.observeMakers(currentUserId)
        .safeStream(emptyList(), "makers")
    private val customersFlow = repository.observeCustomers(currentUserId)
        .safeStream(emptyList(), "customers")
    private val inventoryFlow = repository.observeInventory(currentUserId)
        .safeStream(emptyList(), "inventory")
    private val salesFlow = repository.observeSales(currentUserId)
        .safeStream(emptyList(), "sales")
    private val returnsFlow = repository.observeReturns(currentUserId)
        .safeStream(emptyList(), "returns")
    private val ledgerFlow = repository.observeLedger(currentUserId)
        .safeStream(emptyList(), "ledger")

    private val coreCollectionsFlow = combine(
        profileFlow,
        makersFlow,
        customersFlow,
        inventoryFlow,
    ) { profile, makers, customers, inventory ->
        CoreDataBundle(profile, makers, customers, inventory)
    }

    private val financialCollectionsFlow = combine(
        salesFlow,
        returnsFlow,
        ledgerFlow,
        _streamError,
    ) { sales, returns, ledger, error ->
        FinancialDataBundle(sales, returns, ledger, error)
    }

    val uiState: StateFlow<SuvarnaUiState> = combine(
        coreCollectionsFlow,
        financialCollectionsFlow,
    ) { core, fin ->
        val profile = core.profile ?: ShopProfile(userId = currentUserId)
        val displayConfig = DisplayPrecisionConfig(
            weightDecimals = profile.weightPrecision.toInt().coerceIn(2, 4),
            currencyDecimals = profile.currencyPrecision.toInt().coerceIn(0, 2),
            roundingMode = ShopRoundingMode.fromRaw(profile.roundingMode),
        )
        val sortedLedger = fin.ledger.sortedByDescending { it.entryDateMillis }
        val sortedSales = fin.sales.sortedByDescending { it.saleDateMillis }
        val sortedReturns = fin.returns.sortedByDescending { it.returnDateMillis }

        val makerSummaries = core.makers
            .sortedBy { it.name.lowercase() }
            .map { BillingCalculator.summarizeMaker(it, sortedLedger) }
        val customerSummaries = core.customers
            .sortedBy { it.fullName.lowercase() }
            .map { BillingCalculator.summarizeCustomer(it, sortedSales, sortedReturns, sortedLedger) }

        val overview = BillingCalculator.computeBusinessOverview(
            makers = core.makers,
            customers = core.customers,
            inventory = core.inventory,
            sales = sortedSales,
            returns = sortedReturns,
            ledger = sortedLedger,
        )

        SuvarnaUiState(
            isLoading = false,
            errorMessage = fin.error,
            profile = profile,
            displayConfig = displayConfig,
            makers = core.makers.sortedBy { it.name.lowercase() },
            makerSummaries = makerSummaries,
            customers = core.customers.sortedBy { it.fullName.lowercase() },
            customerSummaries = customerSummaries,
            inventory = core.inventory.sortedByDescending { it.createdAt?.seconds ?: 0L },
            sales = sortedSales,
            returns = sortedReturns,
            ledger = sortedLedger,
            overview = overview,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = SuvarnaUiState(isLoading = true),
    )

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun clearStreamError() {
        _streamError.value = null
    }

    fun updateShopProfile(
        shopName: String,
        ownerName: String,
        phone: String,
        address: String,
        defaultGoldRate: String,
        weightPrecision: Int,
        currencyPrecision: Int,
        roundingMode: ShopRoundingMode,
    ) = runMutation("Shop settings saved") {
        repository.updateShopProfile(
            uid = currentUserId,
            shopName = shopName,
            ownerName = ownerName,
            phone = phone,
            address = address,
            defaultGoldRate = defaultGoldRate,
            weightPrecision = weightPrecision,
            currencyPrecision = currencyPrecision,
            roundingMode = roundingMode.name,
        )
    }

    fun addMaker(
        name: String,
        phone: String,
        address: String,
        startingGoldGrams: String,
        startingCashInr: String,
        notes: String,
        onCreated: () -> Unit = {},
    ) = runMutation("Maker account created", onCreated) {
        repository.addMaker(currentUserId, name, phone, address, startingGoldGrams, startingCashInr, notes)
    }

    fun addCustomer(
        fullName: String,
        phone: String,
        address: String,
        notes: String,
        onCreated: (String) -> Unit = {},
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.addCustomer(currentUserId, fullName, phone, address, notes)
            _isBusy.value = false
            result.onSuccess { newId ->
                _statusBanner.value = "Customer profile saved"
                onCreated(newId)
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Unable to save customer"
            }
        }
    }

    fun addInventoryItem(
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
        onCreated: () -> Unit = {},
    ) = runMutation("Jewellery added to inventory", onCreated) {
        repository.addInventoryItem(
            uid = currentUserId,
            itemCode = itemCode,
            name = name,
            category = category,
            imageUri = imageUri,
            grossWeightGrams = grossWeightGrams,
            netWeightGrams = netWeightGrams,
            purityTouch = purityTouch,
            makingChargesInr = makingChargesInr,
            purchaseCostInr = purchaseCostInr,
            status = status,
            makerOrSupplierRef = makerOrSupplierRef,
        )
    }

    fun updateInventoryStatus(itemId: String, newStatus: InventoryStatus) =
        runMutation("Inventory status updated to ${newStatus.label}") {
            repository.updateInventoryStatus(currentUserId, itemId, newStatus)
        }

    fun recordMakerTransaction(
        maker: Maker,
        entryType: LedgerEntryType,
        goldWeightGrams: String,
        purityTouch: String,
        cashAmountInr: String,
        paymentMethod: String,
        jobReference: String,
        notes: String,
        onSaved: () -> Unit = {},
    ) = runMutation("${entryType.label} recorded", onSaved) {
        repository.recordLedgerEntry(
            uid = currentUserId,
            entryType = entryType,
            personId = maker.id,
            personName = maker.name,
            personRole = "MAKER",
            jobReference = jobReference,
            goldWeightGrams = goldWeightGrams.toSafeBigDecimal(),
            purityTouch = purityTouch.toSafeBigDecimal(BigDecimal("99.90")),
            cashAmountInr = cashAmountInr.toSafeBigDecimal(),
            paymentMethod = paymentMethod,
            notes = notes,
        )
    }

    fun recordCustomerPaymentOrAdvance(
        customer: Customer,
        isAdvance: Boolean,
        amountInr: String,
        paymentMethod: PaymentMethod,
        notes: String,
        onSaved: () -> Unit = {},
    ) = runMutation(if (isAdvance) "Customer advance recorded" else "Customer payment recorded", onSaved) {
        val entryType = if (isAdvance) LedgerEntryType.CUSTOMER_ADVANCE else LedgerEntryType.CUSTOMER_PAYMENT
        repository.recordLedgerEntry(
            uid = currentUserId,
            entryType = entryType,
            personId = customer.id,
            personName = customer.fullName,
            personRole = "CUSTOMER",
            jobReference = customer.customerCode,
            goldWeightGrams = BigDecimal.ZERO,
            purityTouch = BigDecimal.ZERO,
            cashAmountInr = amountInr.toSafeBigDecimal(),
            paymentMethod = paymentMethod.name,
            notes = notes,
        )
    }

    fun recordExpenseOrIncome(
        isExpense: Boolean,
        title: String,
        category: String,
        amountInr: String,
        paymentMethod: PaymentMethod,
        notes: String,
        onSaved: () -> Unit = {},
    ) = runMutation(if (isExpense) "Expense recorded" else "Income recorded", onSaved) {
        repository.recordLedgerEntry(
            uid = currentUserId,
            entryType = if (isExpense) LedgerEntryType.EXPENSE else LedgerEntryType.OTHER_INCOME,
            personId = "",
            personName = title.ifBlank { category },
            personRole = "SHOP",
            jobReference = "",
            goldWeightGrams = BigDecimal.ZERO,
            purityTouch = BigDecimal.ZERO,
            cashAmountInr = amountInr.toSafeBigDecimal(),
            paymentMethod = paymentMethod.name,
            expenseCategory = category,
            notes = notes,
        )
    }

    fun recordSale(
        customerId: String,
        customerName: String,
        goldRatePerGram: BigDecimal,
        items: List<SaleLineItem>,
        amountPaidInr: BigDecimal,
        paymentMethod: PaymentMethod,
        notes: String,
        onSaved: (SaleInvoice) -> Unit = {},
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.recordSaleInvoice(
                uid = currentUserId,
                customerId = customerId,
                customerName = customerName,
                goldRatePerGram = goldRatePerGram,
                items = items,
                amountPaidInr = amountPaidInr,
                paymentMethod = paymentMethod,
                notes = notes,
            )
            _isBusy.value = false
            res.onSuccess { invoice ->
                _statusBanner.value = "Invoice ${invoice.invoiceNumber} recorded"
                onSaved(invoice)
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Failed to record sale"
            }
        }
    }

    fun recordReturn(
        originalSale: SaleInvoice,
        item: SaleLineItem,
        reason: String,
        refundAmountInr: BigDecimal,
        exchangeValueInr: BigDecimal,
        disposition: ReturnDisposition,
        onSaved: () -> Unit = {},
    ) = runMutation("Return & exchange recorded", onSaved) {
        repository.recordReturnOrExchange(
            uid = currentUserId,
            originalSale = originalSale,
            item = item,
            reason = reason,
            refundAmountInr = refundAmountInr,
            exchangeValueInr = exchangeValueInr,
            disposition = disposition,
        )
    }

    fun reverseLedgerEntry(entry: LedgerEntry, reason: String, onDone: () -> Unit = {}) =
        runMutation("Reversal entry posted", onDone) {
            repository.reverseLedgerEntry(currentUserId, entry, reason)
        }

    fun loadDemoWorkspace() = runMutation("Demo sample records loaded") {
        repository.loadDemoWorkspaceData(currentUserId)
    }

    fun formatInvoiceForSharing(invoice: SaleInvoice): String {
        val state = uiState.value
        val cfg = state.displayConfig
        val sb = StringBuilder()
        sb.appendLine("SUVARNA — JEWELLERY INVOICE")
        sb.appendLine(state.profile.shopName)
        if (state.profile.phone.isNotBlank()) sb.appendLine("Ph: ${state.profile.phone}")
        if (state.profile.address.isNotBlank()) sb.appendLine(state.profile.address)
        sb.appendLine("--------------------------------")
        sb.appendLine("Invoice: ${invoice.invoiceNumber}")
        sb.appendLine("Date: ${formatDateShort(invoice.saleDateMillis)}")
        sb.appendLine("Customer: ${invoice.customerName}")
        sb.appendLine("24K Gold Rate: ${formatInr(invoice.goldRatePerGram.toSafeBigDecimal(), cfg)}/g")
        sb.appendLine("--------------------------------")
        invoice.items.forEachIndexed { idx, item ->
            sb.appendLine("${idx + 1}. ${item.itemName} (${item.category})")
            sb.appendLine(
                "   Net: ${formatGrams(item.netWeightGrams.toSafeBigDecimal(), cfg)} | " +
                    "Touch: ${item.purityTouch}% | Making: ${formatInr(item.makingChargesInr.toSafeBigDecimal(), cfg)}"
            )
            if (item.stoneChargesInr.toSafeBigDecimal() > BigDecimal.ZERO) {
                sb.appendLine("   Stone: ${formatInr(item.stoneChargesInr.toSafeBigDecimal(), cfg)}")
            }
            sb.appendLine("   Price: ${formatInr(item.finalPriceInr.toSafeBigDecimal(), cfg)}")
        }
        sb.appendLine("--------------------------------")
        sb.appendLine("Total Bill: ${formatInr(invoice.subtotalInr.toSafeBigDecimal(), cfg)}")
        sb.appendLine("Paid (${PaymentMethod.fromRaw(invoice.paymentMethod).label}): ${formatInr(invoice.amountPaidInr.toSafeBigDecimal(), cfg)}")
        sb.appendLine("Pending Balance: ${formatInr(invoice.pendingAmountInr.toSafeBigDecimal(), cfg)}")
        if (invoice.notes.isNotBlank()) sb.appendLine("Notes: ${invoice.notes}")
        return sb.toString()
    }

    fun buildBackupExportJson(): String {
        val s = uiState.value
        val root = JSONObject()
        root.put("exportedAtMillis", System.currentTimeMillis())
        root.put("shopName", s.profile.shopName)
        root.put("ownerName", s.profile.ownerName)
        root.put("defaultGoldRate", s.profile.defaultGoldRate)
        root.put("makersCount", s.makers.size)
        root.put("customersCount", s.customers.size)
        root.put("inventoryCount", s.inventory.size)
        root.put("salesCount", s.sales.size)
        root.put("returnsCount", s.returns.size)
        root.put("ledgerEntriesCount", s.ledger.size)

        val makersArr = JSONArray()
        s.makers.forEach { m ->
            makersArr.put(JSONObject().apply {
                put("id", m.id); put("name", m.name); put("phone", m.phone)
                put("startingGoldGrams", m.startingGoldGrams); put("startingCashInr", m.startingCashInr)
            })
        }
        root.put("makers", makersArr)

        val custArr = JSONArray()
        s.customers.forEach { c ->
            custArr.put(JSONObject().apply {
                put("id", c.id); put("customerCode", c.customerCode)
                put("fullName", c.fullName); put("phone", c.phone)
            })
        }
        root.put("customers", custArr)

        val salesArr = JSONArray()
        s.sales.forEach { inv ->
            salesArr.put(JSONObject().apply {
                put("invoiceNumber", inv.invoiceNumber); put("customerName", inv.customerName)
                put("subtotalInr", inv.subtotalInr); put("amountPaidInr", inv.amountPaidInr)
                put("pendingAmountInr", inv.pendingAmountInr); put("status", inv.status)
            })
        }
        root.put("sales", salesArr)

        val ledgerArr = JSONArray()
        s.ledger.forEach { e ->
            ledgerArr.put(JSONObject().apply {
                put("referenceCode", e.referenceCode); put("entryType", e.entryType)
                put("personName", e.personName); put("fineGoldGrams", e.fineGoldGrams)
                put("cashAmountInr", e.cashAmountInr); put("status", e.status)
            })
        }
        root.put("ledger", ledgerArr)
        return root.toString(2)
    }

    private fun <T> runMutation(
        successMessage: String,
        onSuccess: () -> Unit = {},
        block: suspend () -> Result<T>,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = block()
            _isBusy.value = false
            result.onSuccess {
                _statusBanner.value = successMessage
                onSuccess()
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Operation failed. Please check inputs."
            }
        }
    }

    private data class CoreDataBundle(
        val profile: ShopProfile?,
        val makers: List<Maker>,
        val customers: List<Customer>,
        val inventory: List<InventoryItem>,
    )

    private data class FinancialDataBundle(
        val sales: List<SaleInvoice>,
        val returns: List<ReturnRecord>,
        val ledger: List<LedgerEntry>,
        val error: String?,
    )

    companion object {
        private const val TAG = "SuvarnaVM"
    }
}
