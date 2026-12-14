package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AddShoppingCart
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SwapHoriz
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
import com.example.ui.components.EmptyGlassState
import com.example.ui.components.GlassBottomSheet
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassDialog
import com.example.ui.components.GlassInputField
import com.example.ui.components.GlassTransactionCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassSecondary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MintHighlight
import com.example.ui.theme.NumericLargeStyle
import com.example.ui.theme.NumericMediumStyle
import com.example.ui.theme.NumericSmallStyle
import com.example.ui.theme.StatusNegative
import com.example.ui.theme.StatusPositive
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.SuvarnaUiState
import java.math.BigDecimal

/**
 * Financial Management & Centralized Transaction History.
 * Strictly numerical summaries, tables, lists, and compact glass panels — ZERO charts or graphs.
 */
@Composable
fun AccountsScreen(
    uiState: SuvarnaUiState,
    openExpenseSheetTrigger: Boolean = false,
    onConsumeExpenseTrigger: () -> Unit = {},
    onOpenNewSale: () -> Unit,
    onOpenReturns: () -> Unit,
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

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column {
                Text(
                    text = "Financial Accounts",
                    style = MaterialTheme.typography.displayMedium,
                    color = TextPrimary,
                )
                Text(
                    text = "Income, expenses, outstandings & immutable audit trail",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
        }

        // Quick Financial Actions
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                GlassButton(
                    text = "Expense",
                    icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                    primary = false,
                    onClick = { recordExpenseMode = true; showExpenseSheet = true },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("accounts_add_expense_btn"),
                )
                GlassButton(
                    text = "Sale",
                    icon = Icons.Outlined.AddShoppingCart,
                    primary = true,
                    onClick = onOpenNewSale,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("accounts_new_sale_btn"),
                )
                GlassButton(
                    text = "Return",
                    icon = Icons.Outlined.SwapHoriz,
                    primary = false,
                    onClick = onOpenReturns,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("accounts_return_btn"),
                )
            }
        }

        // Period Selector
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    periods.forEach { p ->
                        val active = p == selectedPeriod
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) EmeraldAccent.copy(alpha = 0.25f) else GlassSecondary)
                                .border(
                                    1.dp,
                                    if (active) EmeraldAccent else GlassBorder.copy(alpha = 0.16f),
                                    RoundedCornerShape(12.dp),
                                )
                                .clickable { selectedPeriod = p }
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                        ) {
                            Text(p, style = MaterialTheme.typography.labelMedium, color = if (active) MintHighlight else TextSecondary)
                        }
                    }
                }
                if (selectedPeriod == "Custom") {
                    GlassInputField(
                        value = customDaysBack,
                        onValueChange = { customDaysBack = it.filter { ch -> ch.isDigit() } },
                        label = "Custom Lookback Range",
                        unitSuffix = "days",
                        isNumeric = true,
                    )
                }
            }
        }

        // Net Cash Flow & Income / Expenses Numerical Table (ZERO charts!)
        item {
            GlassCard(
                elevated = true,
                accentBorder = EmeraldAccent.copy(alpha = 0.35f),
                contentPadding = PaddingValues(18.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text("${selectedPeriod.uppercase()} NET CASH FLOW", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = formatInr(finSummary.netCashFlowInr, cfg, includeSign = true),
                            style = NumericLargeStyle,
                            color = if (finSummary.netCashFlowInr >= BigDecimal.ZERO) StatusPositive else StatusNegative,
                        )
                    }
                    Text(
                        text = "+ Income",
                        style = MaterialTheme.typography.labelMedium,
                        color = MintHighlight,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(EmeraldAccent.copy(alpha = 0.18f))
                            .clickable { recordExpenseMode = false; showExpenseSheet = true }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = GlassBorder.copy(alpha = 0.14f))
                Spacer(modifier = Modifier.height(10.dp))

                Text("INCOME BREAKDOWN", style = MaterialTheme.typography.labelSmall, color = MintHighlight)
                Spacer(modifier = Modifier.height(6.dp))
                AccountLine("Jewellery Sales Received", formatInr(finSummary.salesIncomeInr, cfg))
                AccountLine("Advance Payments", formatInr(finSummary.advancePaymentsInr, cfg))
                AccountLine("Customer Settlements", formatInr(finSummary.customerSettlementsInr, cfg))
                AccountLine("Other Income", formatInr(finSummary.otherIncomeInr, cfg))
                AccountLine("Total Income", formatInr(finSummary.totalIncomeInr, cfg), StatusPositive, bold = true)

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = GlassBorder.copy(alpha = 0.14f))
                Spacer(modifier = Modifier.height(10.dp))

                Text("EXPENSES BREAKDOWN", style = MaterialTheme.typography.labelSmall, color = GoldAccent)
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

        // Outstanding Accounts Panel
        item {
            GlassCard(contentPadding = PaddingValues(16.dp)) {
                Text("OUTSTANDING ACCOUNTS", style = MaterialTheme.typography.labelSmall, color = GoldAccent)
                Spacer(modifier = Modifier.height(8.dp))
                AccountLine("Receivable from Customers", formatInr(finSummary.customerReceivableInr, cfg), MintHighlight)
                AccountLine("Payable to Makers (Karigars)", formatInr(finSummary.makerPayableInr, cfg), GoldAccent)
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
                GlassInputField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = "Filter by Person, Reference, or Note",
                    placeholder = "Search ledger…",
                    leadingIcon = Icons.Outlined.Search,
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    txnFilters.forEach { f ->
                        val active = f == selectedTxnFilter
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) EmeraldAccent.copy(alpha = 0.25f) else GlassSecondary)
                                .border(1.dp, if (active) EmeraldAccent else GlassBorder.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
                                .clickable { selectedTxnFilter = f }
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                        ) {
                            Text(f, style = MaterialTheme.typography.labelSmall, color = if (active) MintHighlight else TextSecondary)
                        }
                    }
                }
            }
        }

        if (filteredHistory.isEmpty()) {
            item {
                EmptyGlassState(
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
                    else -> GoldAccent
                }

                GlassTransactionCard(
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

    GlassBottomSheet(
        onDismissRequest = onDismiss,
        title = if (isExpense) "Record Shop Expense" else "Record Other Income",
        subtitle = "Posted immediately to your audit-safe ledger",
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (isExpense) {
                Text("Expense Category", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    EXPENSE_CATEGORIES.forEach { cat ->
                        val active = cat == selectedCategory
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) EmeraldAccent.copy(alpha = 0.25f) else GlassSecondary)
                                .border(1.dp, if (active) EmeraldAccent else GlassBorder.copy(alpha = 0.16f), RoundedCornerShape(10.dp))
                                .clickable { selectedCategory = cat }
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                        ) {
                            Text(cat, style = MaterialTheme.typography.labelSmall, color = if (active) MintHighlight else TextSecondary)
                        }
                    }
                }
            }

            GlassInputField(
                value = title,
                onValueChange = { title = it },
                label = if (isExpense) "Payee / Description" else "Income Source",
                placeholder = if (isExpense) "e.g. Monthly Electricity Bill" else "e.g. Polishing Service Fee",
            )
            GlassInputField(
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
                    val active = pm == method
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) EmeraldAccent.copy(alpha = 0.22f) else GlassSecondary)
                            .border(1.dp, if (active) EmeraldAccent else GlassBorder.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
                            .clickable { method = pm }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                    ) {
                        Text(pm.label, style = MaterialTheme.typography.labelSmall, color = if (active) MintHighlight else TextSecondary)
                    }
                }
            }

            GlassInputField(
                value = notes,
                onValueChange = { notes = it },
                label = "Notes / Bill Ref",
                placeholder = "Optional remarks",
            )

            GlassButton(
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
) {
    val type = LedgerEntryType.fromRaw(entry.entryType)
    var reversalReason by remember { mutableStateOf("") }
    var showReversalConfirm by remember { mutableStateOf(false) }

    GlassDialog(
        onDismissRequest = onDismiss,
        title = type.label,
        subtitle = "${entry.referenceCode} · ${formatTimeShort(entry.entryDateMillis)}",
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Audit Status", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                StatusBadge(label = entry.status)
            }
            AccountLine("Person / Account", "${entry.personName} (${entry.personRole})")
            if (entry.jobReference.isNotBlank()) AccountLine("Job / Invoice Ref", entry.jobReference, GoldAccent)
            if (entry.goldWeightGrams.toSafeBigDecimal().compareTo(BigDecimal.ZERO) != 0) {
                AccountLine("Gold Weight", formatGrams(entry.goldWeightGrams.toSafeBigDecimal(), cfg), GoldAccent)
                AccountLine("Purity / Touch", "${entry.purityTouch}%")
                AccountLine("Fine Gold", formatGrams(entry.fineGoldGrams.toSafeBigDecimal(), cfg), GoldAccent)
            }
            if (entry.cashAmountInr.toSafeBigDecimal().compareTo(BigDecimal.ZERO) != 0) {
                AccountLine("Cash Value", formatInr(entry.cashAmountInr.toSafeBigDecimal(), cfg), MintHighlight)
            }
            AccountLine("Payment Method", entry.paymentMethod)
            if (entry.expenseCategory.isNotBlank()) AccountLine("Category", entry.expenseCategory)
            if (entry.notes.isNotBlank()) {
                Text("Notes: ${entry.notes}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
            if (entry.reversedEntryId.isNotBlank()) {
                Text("Offsetting Entry ID: ${entry.reversedEntryId}", style = MaterialTheme.typography.bodySmall, color = TextMuted)
            }

            if (entry.status == LedgerStatus.POSTED.name && type != LedgerEntryType.REVERSAL) {
                Spacer(modifier = Modifier.height(6.dp))
                if (showReversalConfirm) {
                    GlassInputField(
                        value = reversalReason,
                        onValueChange = { reversalReason = it },
                        label = "Reversal Reason",
                        placeholder = "Wrong weight entered, duplicate post…",
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    GlassButton(
                        text = "Post Reversal Entry",
                        icon = Icons.AutoMirrored.Outlined.Undo,
                        primary = false,
                        onClick = { onReverseEntry(entry, reversalReason) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    GlassButton(
                        text = "Reverse This Entry (Audit-Safe)",
                        icon = Icons.AutoMirrored.Outlined.Undo,
                        primary = false,
                        onClick = { showReversalConfirm = true },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            GlassButton(
                text = "Close",
                primary = true,
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
