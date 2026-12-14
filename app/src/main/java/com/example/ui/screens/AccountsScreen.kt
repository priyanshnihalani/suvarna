package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AddShoppingCart
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.EXPENSE_CATEGORIES
import com.example.data.LedgerEntry
import com.example.data.LedgerEntryType
import com.example.data.LedgerStatus
import com.example.data.PaymentMethod
import com.example.domain.BillingCalculator
import com.example.domain.DisplayPrecisionConfig
import com.example.domain.formatDateShort
import com.example.domain.formatGrams
import com.example.domain.formatInr
import com.example.domain.formatTimeShort
import com.example.domain.toSafeBigDecimal
import com.example.ui.components.EditorialBottomSheet
import com.example.ui.components.EditorialButton
import com.example.ui.components.EditorialButtonStyle
import com.example.ui.components.EditorialCard
import com.example.ui.components.EditorialDialog
import com.example.ui.components.EditorialIconButton
import com.example.ui.components.EditorialInputField
import com.example.ui.components.EditorialSelectableChip
import com.example.ui.components.EditorialTransactionRow
import com.example.ui.components.EmptyEditorialState
import com.example.ui.components.MetricStripItem
import com.example.ui.components.PrimaryPillActionRow
import com.example.ui.components.SectionHeader
import com.example.ui.components.SoftLuxuryTextTabs
import com.example.ui.components.SoftLuxuryTopBar
import com.example.ui.components.StatusBadge
import com.example.ui.components.ThreeColumnMetricStrip
import com.example.ui.theme.ChampagneGoldText
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.LavenderInk
import com.example.ui.theme.LavenderSurface
import com.example.ui.theme.NumericLargeStyle
import com.example.ui.theme.NumericSmallStyle
import com.example.ui.theme.PureSurface
import com.example.ui.theme.SoftLilac
import com.example.ui.theme.StatusNegative
import com.example.ui.theme.StatusPositive
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.SuvarnaUiState
import java.math.BigDecimal

/**
 * Financial Management & Centralized Transaction History.
 * Strictly numerical summaries, tables, and lists — ZERO charts or graphs.
 */
@Composable
fun AccountsScreen(
    uiState: SuvarnaUiState,
    openExpenseSheetTrigger: Boolean = false,
    onConsumeExpenseTrigger: () -> Unit = {},
    onOpenNewSale: () -> Unit,
    onOpenReturns: () -> Unit,
    onOpenOrders: () -> Unit,
    onOpenPurchases: () -> Unit,
    onRecordExpenseOrIncome: (Boolean, String, String, String, PaymentMethod, String, () -> Unit) -> Unit,
    onInspectEntry: (LedgerEntry) -> Unit,
) {
    val cfg = uiState.displayConfig
    val periods = listOf("Daily", "Weekly", "Monthly", "Yearly", "Custom")
    var selectedPeriod by rememberSaveable { mutableStateOf("Monthly") }
    var customDaysBack by rememberSaveable { mutableStateOf("30") }

    val txnFilters = listOf("All", "Gold", "Money", "Customers", "Makers", "Sales", "Returns", "Expenses")
    var selectedTxnFilter by rememberSaveable { mutableStateOf("All") }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    var showExpenseSheet by remember { mutableStateOf(false) }
    var recordExpenseMode by remember { mutableStateOf(true) }

    LaunchedEffect(openExpenseSheetTrigger) {
        if (openExpenseSheetTrigger) {
            recordExpenseMode = true
            showExpenseSheet = true
            onConsumeExpenseTrigger()
        }
    }

    val (startMillis, endMillis) = remember(selectedPeriod, customDaysBack) {
        val now = System.currentTimeMillis()
        if (selectedPeriod == "Custom") {
            val days = customDaysBack.toIntOrNull()?.coerceIn(1, 3650) ?: 30
            (now - days * 86_400_000L) to (now + 86_400_000L)
        } else {
            BillingCalculator.rangeForPeriod(selectedPeriod, now)
        }
    }

    val finSummary = remember(startMillis, endMillis, uiState.makers, uiState.customers, uiState.sales, uiState.returns, uiState.ledger) {
        BillingCalculator.computeFinancialSummary(
            startMillis = startMillis,
            endMillis = endMillis,
            makers = uiState.makers,
            customers = uiState.customers,
            sales = uiState.sales,
            returns = uiState.returns,
            ledger = uiState.ledger,
        )
    }

    val filteredHistory = remember(finSummary.filteredEntries, selectedTxnFilter, searchQuery) {
        val q = searchQuery.trim().lowercase()
        finSummary.filteredEntries.filter { entry ->
            val type = LedgerEntryType.fromRaw(entry.entryType)
            val matchesFilter = when (selectedTxnFilter) {
                "Gold" -> entry.fineGoldGrams.toSafeBigDecimal().compareTo(BigDecimal.ZERO) != 0
                "Money" -> entry.cashAmountInr.toSafeBigDecimal().compareTo(BigDecimal.ZERO) != 0
                "Customers" -> entry.personRole == "CUSTOMER"
                "Makers" -> entry.personRole == "MAKER"
                "Sales" -> type == LedgerEntryType.CUSTOMER_SALE
                "Returns" -> type == LedgerEntryType.CUSTOMER_RETURN
                "Expenses" -> type == LedgerEntryType.EXPENSE
                else -> true
            }
            val matchesSearch = q.isEmpty() ||
                entry.personName.lowercase().contains(q) ||
                entry.referenceCode.lowercase().contains(q) ||
                entry.notes.lowercase().contains(q) ||
                entry.expenseCategory.lowercase().contains(q)
            matchesFilter && matchesSearch
        }
    }

    val selectedPeriodIdx = periods.indexOf(selectedPeriod).coerceAtLeast(0)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(PureSurface)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 14.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            SoftLuxuryTopBar(
                title = "Financial Ledger",
                subtitle = "$selectedPeriod cash flow & audit trail",
                trailingActions = {
                    EditorialIconButton(
                        icon = Icons.Outlined.SwapHoriz,
                        contentDescription = "Returns & Exchange",
                        onClick = onOpenReturns,
                        modifier = Modifier.testTag("accounts_return_btn"),
                    )
                    EditorialIconButton(
                        icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                        contentDescription = "Record Expense",
                        onClick = { recordExpenseMode = true; showExpenseSheet = true },
                        modifier = Modifier.testTag("accounts_add_expense_btn"),
                    )
                },
            )
        }

        // Horizontal Scrollable Text Tabs for Period Selection
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SoftLuxuryTextTabs(
                    tabs = periods.map { it to "accounts_period_$it" },
                    selectedIndex = selectedPeriodIdx,
                    onSelect = { selectedPeriod = periods[it] },
                    useGoldIndicator = true,
                )
                if (selectedPeriod == "Custom") {
                    EditorialInputField(
                        value = customDaysBack,
                        onValueChange = { customDaysBack = it.filter { ch -> ch.isDigit() } },
                        label = "Custom Lookback Range",
                        unitSuffix = "days",
                        isNumeric = true,
                    )
                }
            }
        }

        // 3-Column Financial Summary Strip
        item {
            ThreeColumnMetricStrip(
                metrics = listOf(
                    MetricStripItem(
                        label = "Net Cash",
                        value = formatInr(finSummary.netCashFlowInr, cfg, includeSign = true),
                        valueColor = if (finSummary.netCashFlowInr >= BigDecimal.ZERO) ChampagneGoldText else StatusNegative,
                    ),
                    MetricStripItem(
                        label = "Income",
                        value = formatInr(finSummary.totalIncomeInr, cfg),
                        valueColor = StatusPositive,
                    ),
                    MetricStripItem(
                        label = "Expenses",
                        value = formatInr(finSummary.totalExpensesInr, cfg),
                        valueColor = StatusNegative,
                    ),
                ),
            )
        }

        // Primary Outlined Pill CTA + Quick Order/Purchase Desk Buttons
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PrimaryPillActionRow(
                    actionText = "New Sale Invoice",
                    actionIcon = Icons.Outlined.AddShoppingCart,
                    onActionClick = onOpenNewSale,
                    actionTestTag = "accounts_new_sale_btn",
                    onFilterClick = { recordExpenseMode = true; showExpenseSheet = true },
                    filterIcon = Icons.Outlined.Tune,
                    filterContentDescription = "Record shop expense",
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    EditorialButton(
                        text = "Purchases (${uiState.sales.size})",
                        icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                        style = EditorialButtonStyle.OUTLINED_SECONDARY,
                        onClick = onOpenPurchases,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("accounts_purchases_btn"),
                    )
                    EditorialButton(
                        text = "Orders (${uiState.orders.size})",
                        icon = Icons.Outlined.Assignment,
                        style = EditorialButtonStyle.OUTLINED_SECONDARY,
                        onClick = onOpenOrders,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("accounts_orders_btn"),
                    )
                }
            }
        }

        // Net Cash Flow & Income / Expenses Numerical Statement
        item {
            EditorialCard(
                containerColor = PureSurface,
                borderColor = HairlineBorder,
                contentPadding = PaddingValues(18.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text("${selectedPeriod.uppercase()} NET CASH FLOW", style = MaterialTheme.typography.labelSmall, color = LavenderInk)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = formatInr(finSummary.netCashFlowInr, cfg, includeSign = true),
                            style = NumericLargeStyle,
                            color = if (finSummary.netCashFlowInr >= BigDecimal.ZERO) StatusPositive else StatusNegative,
                        )
                    }
                    Text(
                        text = "+ Other Income",
                        style = MaterialTheme.typography.labelMedium,
                        color = LavenderInk,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(PureSurface)
                            .border(1.dp, SoftLilac, RoundedCornerShape(8.dp))
                            .clickable { recordExpenseMode = false; showExpenseSheet = true }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = SoftLilac.copy(alpha = 0.7f))
                Spacer(modifier = Modifier.height(12.dp))

                Text("INCOME BREAKDOWN", style = MaterialTheme.typography.labelSmall, color = LavenderInk)
                Spacer(modifier = Modifier.height(6.dp))
                AccountLine("Jewellery Sales Received", formatInr(finSummary.salesIncomeInr, cfg))
                AccountLine("Advance Payments", formatInr(finSummary.advancePaymentsInr, cfg))
                AccountLine("Customer Settlements", formatInr(finSummary.customerSettlementsInr, cfg))
                AccountLine("Other Income", formatInr(finSummary.otherIncomeInr, cfg))
                AccountLine("Total Income", formatInr(finSummary.totalIncomeInr, cfg), StatusPositive, bold = true)

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = SoftLilac.copy(alpha = 0.7f))
                Spacer(modifier = Modifier.height(12.dp))

                Text("EXPENSES BREAKDOWN", style = MaterialTheme.typography.labelSmall, color = ChampagneGoldText)
                Spacer(modifier = Modifier.height(6.dp))
                if (finSummary.expensesByCategory.isEmpty()) {
                    Text("No expenses recorded in this period.", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                } else {
                    finSummary.expensesByCategory.forEach { (cat, total) ->
                        AccountLine(cat, formatInr(total, cfg), StatusNegative)
                    }
                }
                AccountLine("Total Expenses", formatInr(finSummary.totalExpensesInr, cfg), StatusNegative, bold = true)
            }
        }

        // Outstanding Accounts Card
        item {
            EditorialCard(containerColor = PureSurface, contentPadding = PaddingValues(18.dp)) {
                Text("OUTSTANDING ACCOUNTS", style = MaterialTheme.typography.labelSmall, color = ChampagneGoldText)
                Spacer(modifier = Modifier.height(10.dp))
                AccountLine("Receivable from Customers", formatInr(finSummary.customerReceivableInr, cfg), TextPrimary)
                AccountLine("Payable to Makers (Karigars)", formatInr(finSummary.makerPayableInr, cfg), ChampagneGoldText)
                AccountLine("Receivable from Makers / Others", formatInr(finSummary.makerReceivableInr, cfg), TextPrimary)
                AccountLine("Customer Advances Held", formatInr(finSummary.customerAdvancesInr, cfg), StatusPositive)
            }
        }

        // Centralized Transaction History
        item {
            SectionHeader(title = "Transaction History (${filteredHistory.size})")
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                EditorialInputField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = "",
                    placeholder = "Filter by person, reference, or note…",
                    leadingIcon = Icons.Outlined.Search,
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    txnFilters.forEach { f ->
                        EditorialSelectableChip(
                            label = f,
                            selected = f == selectedTxnFilter,
                            onClick = { selectedTxnFilter = f },
                        )
                    }
                }
            }
        }

        if (filteredHistory.isEmpty()) {
            item {
                EmptyEditorialState(
                    icon = Icons.Outlined.AccountBalance,
                    title = "No matching ledger entries",
                    message = "All gold movements, sales, returns, payments, and expenses appear here with full audit traceability.",
                )
            }
        } else {
            items(filteredHistory, key = { it.id.ifBlank { it.referenceCode } }) { entry ->
                val type = LedgerEntryType.fromRaw(entry.entryType)
                val fine = entry.fineGoldGrams.toSafeBigDecimal()
                val cash = entry.cashAmountInr.toSafeBigDecimal()
                val primary = if (cash.compareTo(BigDecimal.ZERO) != 0) formatInr(cash, cfg) else formatGrams(fine, cfg)
                val secondary = if (cash.compareTo(BigDecimal.ZERO) != 0 && fine.compareTo(BigDecimal.ZERO) != 0) formatGrams(fine, cfg) else null
                val amountColor = when (type) {
                    LedgerEntryType.EXPENSE, LedgerEntryType.MAKER_CASH_PAID -> StatusNegative
                    LedgerEntryType.CUSTOMER_SALE, LedgerEntryType.CUSTOMER_PAYMENT,
                    LedgerEntryType.CUSTOMER_ADVANCE, LedgerEntryType.OTHER_INCOME -> StatusPositive
                    else -> ChampagneGoldText
                }

                EditorialTransactionRow(
                    title = type.label,
                    subtitle = "${entry.personName} · ${entry.referenceCode}",
                    dateText = formatDateShort(entry.entryDateMillis),
                    primaryAmount = primary,
                    secondaryAmount = secondary,
                    icon = ledgerEntryIcon(type),
                    amountColor = amountColor,
                    statusLabel = if (entry.status == LedgerStatus.REVERSED.name) "REVERSED" else null,
                    isGoldAccent = fine.compareTo(BigDecimal.ZERO) != 0,
                    onClick = { onInspectEntry(entry) },
                )
            }
        }
    }

    if (showExpenseSheet) {
        RecordExpenseOrIncomeSheet(
            isExpense = recordExpenseMode,
            onDismiss = { showExpenseSheet = false },
            onSave = { title, category, amount, method, notes ->
                onRecordExpenseOrIncome(recordExpenseMode, title, category, amount, method, notes) {
                    showExpenseSheet = false
                }
            },
        )
    }
}

@Composable
private fun AccountLine(
    label: String,
    value: String,
    valueColor: Color = TextPrimary,
    bold: Boolean = false,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall,
            color = if (bold) TextPrimary else TextSecondary,
        )
        Text(
            text = value,
            style = NumericSmallStyle.copy(fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium),
            color = valueColor,
        )
    }
}

@Composable
private fun RecordExpenseOrIncomeSheet(
    isExpense: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, String, PaymentMethod, String) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(if (isExpense) EXPENSE_CATEGORIES.first() else "Other Income") }
    var amount by remember { mutableStateOf("") }
    var method by remember { mutableStateOf(PaymentMethod.CASH) }
    var notes by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    EditorialBottomSheet(
        onDismissRequest = onDismiss,
        title = if (isExpense) "Record Shop Expense" else "Record Other Income",
        subtitle = "Posted immediately to your audit-safe ledger",
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (isExpense) {
                Text("Expense Category", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    EXPENSE_CATEGORIES.forEach { cat ->
                        EditorialSelectableChip(
                            label = cat,
                            selected = cat == selectedCategory,
                            onClick = { selectedCategory = cat },
                        )
                    }
                }
            }

            EditorialInputField(
                value = title,
                onValueChange = { title = it },
                label = if (isExpense) "Payee / Description" else "Income Source",
                placeholder = if (isExpense) "e.g. Monthly Electricity Bill" else "e.g. Polishing Service Fee",
            )
            EditorialInputField(
                value = amount,
                onValueChange = { amount = sanitizeDecimalInput(it); error = null },
                label = "Amount *",
                placeholder = "0.00",
                prefix = "₹",
                isNumeric = true,
                errorText = error,
            )

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PaymentMethod.entries.forEach { pm ->
                    EditorialSelectableChip(
                        label = pm.label,
                        selected = pm == method,
                        onClick = { method = pm },
                    )
                }
            }

            EditorialInputField(
                value = notes,
                onValueChange = { notes = it },
                label = "Notes / Bill Ref",
                placeholder = "Optional remarks",
            )

            EditorialButton(
                text = if (isExpense) "Save Expense" else "Save Income",
                onClick = {
                    if (amount.toSafeBigDecimal() <= BigDecimal.ZERO) {
                        error = "Enter an amount greater than zero."
                    } else {
                        onSave(title, selectedCategory, amount, method, notes)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_expense_btn"),
            )
        }
    }
}

@Composable
fun LedgerDetailDialog(
    entry: LedgerEntry,
    cfg: DisplayPrecisionConfig,
    onDismiss: () -> Unit,
    onReverseEntry: (LedgerEntry, String) -> Unit,
    onUpdateEntry: (
        entry: LedgerEntry,
        personName: String,
        jobReference: String,
        goldWeightGrams: BigDecimal,
        purityTouch: BigDecimal,
        cashAmountInr: BigDecimal,
        paymentMethod: String,
        expenseCategory: String,
        notes: String,
        onDone: () -> Unit,
    ) -> Unit = { _, _, _, _, _, _, _, _, _, done -> done() },
    onDeleteEntry: (String, () -> Unit) -> Unit = { _, done -> done() },
) {
    val type = LedgerEntryType.fromRaw(entry.entryType)
    var reversalReason by remember { mutableStateOf("") }
    var showReversalConfirm by remember { mutableStateOf(false) }
    var isEditing by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    var editPersonName by remember(entry.id) { mutableStateOf(entry.personName) }
    var editJobRef by remember(entry.id) { mutableStateOf(entry.jobReference) }
    var editGoldWeight by remember(entry.id) { mutableStateOf(entry.goldWeightGrams) }
    var editPurity by remember(entry.id) { mutableStateOf(entry.purityTouch) }
    var editCashAmount by remember(entry.id) { mutableStateOf(entry.cashAmountInr) }
    var editPaymentMethod by remember(entry.id) { mutableStateOf(PaymentMethod.fromRaw(entry.paymentMethod)) }
    var editExpenseCategory by remember(entry.id) { mutableStateOf(entry.expenseCategory) }
    var editNotes by remember(entry.id) { mutableStateOf(entry.notes) }

    val canEdit = entry.status == LedgerStatus.POSTED.name && type != LedgerEntryType.REVERSAL

    EditorialDialog(
        onDismissRequest = onDismiss,
        title = if (isEditing) "Edit ${type.label}" else type.label,
        subtitle = "${entry.referenceCode} · ${formatTimeShort(entry.entryDateMillis)}",
    ) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (isEditing) {
                EditorialInputField(
                    value = editPersonName,
                    onValueChange = { editPersonName = it },
                    label = "Person / Account Name",
                )
                EditorialInputField(
                    value = editJobRef,
                    onValueChange = { editJobRef = it },
                    label = "Job / Invoice Reference",
                )
                if (entry.goldWeightGrams.toSafeBigDecimal().compareTo(BigDecimal.ZERO) != 0 ||
                    type == LedgerEntryType.GOLD_ISSUED_TO_MAKER ||
                    type == LedgerEntryType.FINISHED_JEWELLERY_RECEIVED ||
                    type == LedgerEntryType.UNUSED_GOLD_RECEIVED
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        EditorialInputField(
                            value = editGoldWeight,
                            onValueChange = { editGoldWeight = sanitizeDecimalInput(it) },
                            label = "Gold Weight",
                            unitSuffix = "g",
                            isNumeric = true,
                            modifier = Modifier.weight(1f),
                        )
                        EditorialInputField(
                            value = editPurity,
                            onValueChange = { editPurity = sanitizeDecimalInput(it) },
                            label = "Purity",
                            unitSuffix = "%",
                            isNumeric = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                EditorialInputField(
                    value = editCashAmount,
                    onValueChange = { editCashAmount = sanitizeDecimalInput(it) },
                    label = "Cash Amount",
                    prefix = "₹",
                    isNumeric = true,
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PaymentMethod.entries.forEach { pm ->
                        EditorialSelectableChip(
                            label = pm.label,
                            selected = pm == editPaymentMethod,
                            onClick = { editPaymentMethod = pm },
                        )
                    }
                }
                if (type == LedgerEntryType.EXPENSE) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        EXPENSE_CATEGORIES.forEach { cat ->
                            EditorialSelectableChip(
                                label = cat,
                                selected = cat == editExpenseCategory,
                                onClick = { editExpenseCategory = cat },
                            )
                        }
                    }
                }
                EditorialInputField(
                    value = editNotes,
                    onValueChange = { editNotes = it },
                    label = "Notes",
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EditorialButton(
                        text = "Cancel",
                        style = EditorialButtonStyle.OUTLINED_SECONDARY,
                        onClick = { isEditing = false },
                        modifier = Modifier.weight(1f),
                    )
                    EditorialButton(
                        text = "Save Changes",
                        style = EditorialButtonStyle.LAVENDER_PRIMARY,
                        onClick = {
                            onUpdateEntry(
                                entry,
                                editPersonName.ifBlank { entry.personName },
                                editJobRef,
                                editGoldWeight.toSafeBigDecimal(),
                                editPurity.toSafeBigDecimal(),
                                editCashAmount.toSafeBigDecimal(),
                                editPaymentMethod.name,
                                editExpenseCategory,
                                editNotes,
                            ) {
                                isEditing = false
                                onDismiss()
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ledger_save_edit_btn"),
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Audit Status", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    StatusBadge(label = entry.status)
                }
                AccountLine("Person / Account", "${entry.personName} (${entry.personRole})")
                if (entry.jobReference.isNotBlank()) AccountLine("Job / Invoice Ref", entry.jobReference, ChampagneGoldText)
                if (entry.goldWeightGrams.toSafeBigDecimal().compareTo(BigDecimal.ZERO) != 0) {
                    AccountLine("Gold Weight", formatGrams(entry.goldWeightGrams.toSafeBigDecimal(), cfg), ChampagneGoldText)
                    AccountLine("Purity / Touch", "${entry.purityTouch}%")
                    AccountLine("Fine Gold", formatGrams(entry.fineGoldGrams.toSafeBigDecimal(), cfg), ChampagneGoldText)
                }
                if (entry.cashAmountInr.toSafeBigDecimal().compareTo(BigDecimal.ZERO) != 0) {
                    AccountLine("Cash Value", formatInr(entry.cashAmountInr.toSafeBigDecimal(), cfg), TextPrimary)
                }
                AccountLine("Payment Method", entry.paymentMethod)
                if (entry.expenseCategory.isNotBlank()) AccountLine("Category", entry.expenseCategory)
                if (entry.notes.isNotBlank()) {
                    Text("Notes: ${entry.notes}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
                if (entry.reversedEntryId.isNotBlank()) {
                    Text("Offsetting Entry ID: ${entry.reversedEntryId}", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                }

                if (canEdit) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        EditorialButton(
                            text = "Edit",
                            icon = Icons.Outlined.Edit,
                            style = EditorialButtonStyle.OUTLINED_SECONDARY,
                            onClick = { isEditing = true; showReversalConfirm = false; showDeleteConfirm = false },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ledger_edit_btn"),
                        )
                        EditorialButton(
                            text = "Delete",
                            icon = Icons.Outlined.DeleteOutline,
                            style = EditorialButtonStyle.OUTLINED_SECONDARY,
                            onClick = { showDeleteConfirm = !showDeleteConfirm; showReversalConfirm = false },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ledger_delete_btn"),
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.height(6.dp))
                    EditorialButton(
                        text = "Delete Record",
                        icon = Icons.Outlined.DeleteOutline,
                        style = EditorialButtonStyle.OUTLINED_SECONDARY,
                        onClick = { showDeleteConfirm = !showDeleteConfirm },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ledger_delete_btn"),
                    )
                }

                if (showDeleteConfirm) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Permanently remove ${entry.referenceCode} from your books? Balances will recalculate immediately.",
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusNegative,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        EditorialButton(
                            text = "Cancel",
                            style = EditorialButtonStyle.OUTLINED_SECONDARY,
                            onClick = { showDeleteConfirm = false },
                            modifier = Modifier.weight(1f),
                        )
                        EditorialButton(
                            text = "Confirm Delete",
                            style = EditorialButtonStyle.LAVENDER_PRIMARY,
                            onClick = { onDeleteEntry(entry.id) { onDismiss() } },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ledger_confirm_delete_btn"),
                        )
                    }
                }

                if (canEdit) {
                    Spacer(modifier = Modifier.height(4.dp))
                    if (showReversalConfirm) {
                        EditorialInputField(
                            value = reversalReason,
                            onValueChange = { reversalReason = it },
                            label = "Reversal Reason",
                            placeholder = "Wrong weight entered, duplicate post…",
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        EditorialButton(
                            text = "Post Reversal Entry",
                            icon = Icons.AutoMirrored.Outlined.Undo,
                            style = EditorialButtonStyle.OUTLINED_SECONDARY,
                            onClick = { onReverseEntry(entry, reversalReason) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        EditorialButton(
                            text = "Reverse Entry (Audit-Safe)",
                            icon = Icons.AutoMirrored.Outlined.Undo,
                            style = EditorialButtonStyle.OUTLINED_SECONDARY,
                            onClick = { showReversalConfirm = true; showDeleteConfirm = false },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                EditorialButton(
                    text = "Close",
                    style = EditorialButtonStyle.LAVENDER_PRIMARY,
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
