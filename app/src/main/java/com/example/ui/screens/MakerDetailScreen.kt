package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Engineering
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.LedgerEntry
import com.example.data.LedgerEntryType
import com.example.data.Maker
import com.example.data.PaymentMethod
import com.example.domain.formatDateShort
import com.example.domain.formatGrams
import com.example.domain.formatInr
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
import com.example.ui.components.PrintBillAnimationDialog
import com.example.ui.components.PrintDocumentSpec
import com.example.ui.components.SectionHeader
import com.example.ui.components.SoftLuxuryTopBar
import com.example.ui.theme.ChampagneGoldText
import com.example.ui.theme.LavenderInk
import com.example.ui.theme.NumericLargeStyle
import com.example.ui.theme.NumericMediumStyle
import com.example.ui.theme.NumericSmallStyle
import com.example.ui.theme.StatusNegative
import com.example.ui.theme.StatusPositive
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarmIvory
import com.example.ui.theme.WarmIvoryBorder
import com.example.viewmodel.SuvarnaUiState
import java.math.BigDecimal

@Composable
fun MakerDetailScreen(
    makerId: String,
    uiState: SuvarnaUiState,
    onBack: () -> Unit,
    onRecordTransaction: (
        maker: Maker,
        entryType: LedgerEntryType,
        goldWeightGrams: String,
        purityTouch: String,
        cashAmountInr: String,
        paymentMethod: String,
        jobReference: String,
        notes: String,
        onSaved: () -> Unit,
    ) -> Unit,
    onUpdateMaker: (
        makerId: String,
        name: String,
        phone: String,
        address: String,
        startingGoldGrams: String,
        startingCashInr: String,
        notes: String,
        onUpdated: () -> Unit,
    ) -> Unit,
    onDeleteMaker: (String, () -> Unit) -> Unit,
    onInspectEntry: (LedgerEntry) -> Unit,
) {
    BackHandler(onBack = onBack)

    val cfg = uiState.displayConfig
    val summary = uiState.makerSummaries.firstOrNull { it.maker.id == makerId }
    val makerEntries = remember(uiState.ledger, makerId) {
        uiState.ledger.filter { it.personId == makerId && it.personRole == "MAKER" }
    }
    var showTxnSheet by remember { mutableStateOf(false) }
    var showEditSheet by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showPrintDialog by remember { mutableStateOf(false) }

    if (summary == null) {
        Box(modifier = Modifier.fillMaxSize().statusBarsPadding().padding(20.dp)) {
            EmptyEditorialState(
                icon = Icons.Outlined.Engineering,
                title = "Maker account not found",
                message = "This karigar record may have been removed.",
                actionLabel = "Go Back",
                onAction = onBack,
            )
        }
        return
    }

    val maker = summary.maker

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            SoftLuxuryTopBar(
                title = maker.name,
                subtitle = listOfNotNull(
                    maker.phone.ifBlank { null },
                    maker.address.ifBlank { null },
                ).joinToString(" · ").ifBlank { "Karigar Ledger" },
                onBack = onBack,
                backTestTag = "maker_detail_back",
                trailingActions = {
                    EditorialIconButton(
                        icon = Icons.Outlined.Edit,
                        contentDescription = "Edit maker profile",
                        size = 40.dp,
                        onClick = { showEditSheet = true },
                        modifier = Modifier.testTag("maker_edit_btn"),
                    )
                    EditorialIconButton(
                        icon = Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete maker",
                        size = 40.dp,
                        tint = StatusNegative,
                        onClick = { showDeleteDialog = true },
                        modifier = Modifier.testTag("maker_delete_btn"),
                    )
                },
            )
        }

        // Warm Ivory Balance Summary Panel
        item {
            EditorialCard(
                containerColor = WarmIvory,
                borderColor = WarmIvoryBorder,
                contentPadding = PaddingValues(20.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text("PENDING GOLD BALANCE", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = formatGrams(summary.pendingGoldGrams, cfg),
                            style = NumericLargeStyle,
                            color = ChampagneGoldText,
                        )
                        Text(
                            text = if (summary.pendingGoldGrams >= BigDecimal.ZERO) "Gold held by maker" else "Excess gold returned",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted,
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("OUTSTANDING MONEY", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = formatInr(summary.pendingMoneyInr.abs(), cfg),
                            style = NumericMediumStyle,
                            color = if (summary.pendingMoneyInr >= BigDecimal.ZERO) TextPrimary else StatusNegative,
                        )
                        Text(
                            text = if (summary.pendingMoneyInr >= BigDecimal.ZERO) "Payable to maker" else "Receivable from maker",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = WarmIvoryBorder)
                Spacer(modifier = Modifier.height(14.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    MiniLedgerStat("Gold Issued", formatGrams(summary.goldIssuedGrams, cfg), ChampagneGoldText)
                    MiniLedgerStat("Gold Received", formatGrams(summary.goldReceivedGrams, cfg), StatusPositive)
                    MiniLedgerStat("Opening Gold", formatGrams(maker.startingGoldGrams.toSafeBigDecimal(), cfg), TextSecondary)
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    MiniLedgerStat("Making Charges", formatInr(summary.makingChargesInr, cfg), LavenderInk)
                    MiniLedgerStat("Cash Paid", formatInr(summary.cashPaidInr, cfg), TextPrimary)
                    MiniLedgerStat("Cash Received", formatInr(summary.cashReceivedInr, cfg), StatusPositive)
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                EditorialButton(
                    text = "Add Entry",
                    icon = Icons.Outlined.Add,
                    style = EditorialButtonStyle.CHAMPAGNE_PRIMARY,
                    onClick = { showTxnSheet = true },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("maker_record_txn_button"),
                )
                EditorialButton(
                    text = "Print PDF Bill",
                    icon = Icons.Outlined.Print,
                    style = EditorialButtonStyle.OUTLINED_SECONDARY,
                    onClick = { showPrintDialog = true },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("maker_print_pdf_button"),
                )
            }
        }

        item {
            SectionHeader(title = "Maker Ledger (${makerEntries.size})")
        }

        if (makerEntries.isEmpty()) {
            item {
                EmptyEditorialState(
                    icon = Icons.Outlined.Engineering,
                    title = "No maker transactions yet",
                    message = "Issue fine gold, receive finished jewellery or unused gold, record making charges, or log cash settlements.",
                    actionLabel = "Record First Entry",
                    onAction = { showTxnSheet = true },
                )
            }
        } else {
            items(makerEntries, key = { it.id.ifBlank { it.referenceCode } }) { entry ->
                val type = LedgerEntryType.fromRaw(entry.entryType)
                val fine = entry.fineGoldGrams.toSafeBigDecimal()
                val cash = entry.cashAmountInr.toSafeBigDecimal()
                val subtitle = listOfNotNull(
                    entry.jobReference.ifBlank { null }?.let { "Job: $it" },
                    entry.notes.ifBlank { null },
                ).joinToString(" · ").ifBlank { entry.referenceCode }

                EditorialTransactionRow(
                    title = type.label,
                    subtitle = subtitle,
                    dateText = formatDateShort(entry.entryDateMillis),
                    primaryAmount = if (fine.compareTo(BigDecimal.ZERO) != 0) formatGrams(fine, cfg) else formatInr(cash, cfg),
                    secondaryAmount = if (fine.compareTo(BigDecimal.ZERO) != 0 && cash.compareTo(BigDecimal.ZERO) != 0) formatInr(cash, cfg) else null,
                    icon = ledgerEntryIcon(type),
                    amountColor = if (fine.compareTo(BigDecimal.ZERO) != 0) ChampagneGoldText else TextPrimary,
                    statusLabel = if (entry.status == "REVERSED") "REVERSED" else null,
                    isGoldAccent = fine.compareTo(BigDecimal.ZERO) != 0,
                    onClick = { onInspectEntry(entry) },
                )
            }
        }
    }

    if (showTxnSheet) {
        MakerTransactionSheet(
            maker = maker,
            onDismiss = { showTxnSheet = false },
            onSave = { type, weight, touch, cash, method, jobRef, notes ->
                onRecordTransaction(maker, type, weight, touch, cash, method, jobRef, notes) {
                    showTxnSheet = false
                }
            },
        )
    }

    if (showEditSheet) {
        EditMakerSheet(
            maker = maker,
            onDismiss = { showEditSheet = false },
            onSave = { name, phone, address, startGold, startCash, notes ->
                onUpdateMaker(maker.id, name, phone, address, startGold, startCash, notes) {
                    showEditSheet = false
                }
            },
        )
    }

    if (showDeleteDialog) {
        EditorialDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = "Delete Maker Account?",
            subtitle = maker.name,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "This removes ${maker.name}'s profile from your makers list. Existing ledger entries remain visible in Financial Accounts.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    EditorialButton(
                        text = "Cancel",
                        style = EditorialButtonStyle.OUTLINED_SECONDARY,
                        onClick = { showDeleteDialog = false },
                        modifier = Modifier.weight(1f),
                    )
                    EditorialButton(
                        text = "Delete",
                        icon = Icons.Outlined.DeleteOutline,
                        style = EditorialButtonStyle.LAVENDER_PRIMARY,
                        onClick = {
                            onDeleteMaker(maker.id) {
                                showDeleteDialog = false
                                onBack()
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("confirm_delete_maker_btn"),
                    )
                }
            }
        }
    }

    if (showPrintDialog) {
        PrintBillAnimationDialog(
            profile = uiState.profile,
            spec = PrintDocumentSpec.MakerStatementDoc(summary, makerEntries, cfg),
            onDismiss = { showPrintDialog = false },
        )
    }
}

@Composable
private fun EditMakerSheet(
    maker: Maker,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String) -> Unit,
) {
    var name by remember { mutableStateOf(maker.name) }
    var phone by remember { mutableStateOf(maker.phone) }
    var address by remember { mutableStateOf(maker.address) }
    var startingGold by remember { mutableStateOf(maker.startingGoldGrams) }
    var startingCash by remember { mutableStateOf(maker.startingCashInr) }
    var notes by remember { mutableStateOf(maker.notes) }
    var error by remember { mutableStateOf<String?>(null) }

    EditorialBottomSheet(
        onDismissRequest = onDismiss,
        title = "Edit Maker Profile",
        subtitle = maker.name,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            EditorialInputField(
                value = name,
                onValueChange = { name = it; error = null },
                label = "Karigar / Maker Name *",
                errorText = error,
            )
            EditorialInputField(
                value = phone,
                onValueChange = { phone = it },
                label = "Phone",
            )
            EditorialInputField(
                value = address,
                onValueChange = { address = it },
                label = "Workshop Address",
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                EditorialInputField(
                    value = startingGold,
                    onValueChange = { startingGold = sanitizeDecimalInput(it, allowNegative = true) },
                    label = "Starting Gold",
                    unitSuffix = "g",
                    isNumeric = true,
                    modifier = Modifier.weight(1f),
                )
                EditorialInputField(
                    value = startingCash,
                    onValueChange = { startingCash = sanitizeDecimalInput(it, allowNegative = true) },
                    label = "Starting Cash",
                    prefix = "₹",
                    isNumeric = true,
                    modifier = Modifier.weight(1f),
                )
            }
            EditorialInputField(
                value = notes,
                onValueChange = { notes = it },
                label = "Notes",
                singleLine = false,
            )
            EditorialButton(
                text = "Save Maker Changes",
                onClick = {
                    if (name.isBlank()) {
                        error = "Maker name is required."
                    } else {
                        onSave(name, phone, address, startingGold, startingCash, notes)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_edit_maker_btn"),
            )
        }
    }
}

@Composable
private fun MiniLedgerStat(label: String, value: String, color: Color) {
    Column {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Spacer(modifier = Modifier.height(2.dp))
        Text(text = value, style = NumericSmallStyle, color = color)
    }
}

@Composable
private fun MakerTransactionSheet(
    maker: Maker,
    onDismiss: () -> Unit,
    onSave: (LedgerEntryType, String, String, String, String, String, String) -> Unit,
) {
    val makerTypes = listOf(
        LedgerEntryType.GOLD_ISSUED_TO_MAKER,
        LedgerEntryType.FINISHED_JEWELLERY_RECEIVED,
        LedgerEntryType.UNUSED_GOLD_RECEIVED,
        LedgerEntryType.MAKER_CASH_PAID,
        LedgerEntryType.MAKER_CASH_RECEIVED,
        LedgerEntryType.MAKER_MAKING_CHARGES,
        LedgerEntryType.MAKER_ADJUSTMENT,
    )
    var selectedType by remember { mutableStateOf(LedgerEntryType.GOLD_ISSUED_TO_MAKER) }
    var weight by remember { mutableStateOf("") }
    var purity by remember { mutableStateOf("99.90") }
    var cash by remember { mutableStateOf("") }
    var paymentMethod by remember { mutableStateOf(PaymentMethod.CASH) }
    var jobRef by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    val needsGold = selectedType in setOf(
        LedgerEntryType.GOLD_ISSUED_TO_MAKER,
        LedgerEntryType.FINISHED_JEWELLERY_RECEIVED,
        LedgerEntryType.UNUSED_GOLD_RECEIVED,
        LedgerEntryType.MAKER_ADJUSTMENT,
    )
    val needsCash = selectedType in setOf(
        LedgerEntryType.MAKER_CASH_PAID,
        LedgerEntryType.MAKER_CASH_RECEIVED,
        LedgerEntryType.MAKER_MAKING_CHARGES,
        LedgerEntryType.MAKER_ADJUSTMENT,
    )

    EditorialBottomSheet(
        onDismissRequest = onDismiss,
        title = "Maker Transaction",
        subtitle = "Karigar: ${maker.name}",
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("Transaction Type", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                makerTypes.forEach { t ->
                    EditorialSelectableChip(
                        label = t.label,
                        selected = t == selectedType,
                        goldTone = t == LedgerEntryType.GOLD_ISSUED_TO_MAKER ||
                            t == LedgerEntryType.FINISHED_JEWELLERY_RECEIVED ||
                            t == LedgerEntryType.UNUSED_GOLD_RECEIVED,
                        onClick = {
                            selectedType = t
                            if (t == LedgerEntryType.FINISHED_JEWELLERY_RECEIVED) purity = "91.60"
                            else if (t == LedgerEntryType.GOLD_ISSUED_TO_MAKER) purity = "99.90"
                            error = null
                        },
                    )
                }
            }

            if (needsGold) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    EditorialInputField(
                        value = weight,
                        onValueChange = {
                            weight = sanitizeDecimalInput(it, allowNegative = selectedType == LedgerEntryType.MAKER_ADJUSTMENT)
                            error = null
                        },
                        label = "Gold Weight",
                        placeholder = "0.000",
                        unitSuffix = "g",
                        isNumeric = true,
                        modifier = Modifier.weight(1f),
                    )
                    EditorialInputField(
                        value = purity,
                        onValueChange = { purity = sanitizeDecimalInput(it) },
                        label = "Purity / Touch",
                        unitSuffix = "%",
                        isNumeric = true,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            if (needsCash) {
                EditorialInputField(
                    value = cash,
                    onValueChange = {
                        cash = sanitizeDecimalInput(it, allowNegative = selectedType == LedgerEntryType.MAKER_ADJUSTMENT)
                        error = null
                    },
                    label = "Cash Amount",
                    placeholder = "0.00",
                    prefix = "₹",
                    isNumeric = true,
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PaymentMethod.entries.forEach { method ->
                        EditorialSelectableChip(
                            label = method.label,
                            selected = method == paymentMethod,
                            onClick = { paymentMethod = method },
                        )
                    }
                }
            }

            EditorialInputField(
                value = jobRef,
                onValueChange = { jobRef = it },
                label = "Job / Order Reference",
                placeholder = "e.g. JOB-108 or Bridal Haar",
            )
            EditorialInputField(
                value = notes,
                onValueChange = { notes = it; error = null },
                label = if (selectedType == LedgerEntryType.MAKER_ADJUSTMENT) "Adjustment Reason *" else "Notes",
                placeholder = "Details or adjustment reason…",
                singleLine = false,
                errorText = error,
            )

            Spacer(modifier = Modifier.height(6.dp))
            EditorialButton(
                text = "Post Maker Entry",
                onClick = {
                    val wDec = weight.toSafeBigDecimal()
                    val cDec = cash.toSafeBigDecimal()
                    if (selectedType == LedgerEntryType.MAKER_ADJUSTMENT && notes.isBlank()) {
                        error = "Reason is required for adjustments."
                    } else if (wDec.compareTo(BigDecimal.ZERO) == 0 && cDec.compareTo(BigDecimal.ZERO) == 0) {
                        error = "Enter a non-zero gold weight or cash amount."
                    } else {
                        val methodStr = if (needsCash) paymentMethod.name else "GOLD"
                        onSave(selectedType, weight, purity, cash, methodStr, jobRef, notes)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_maker_txn_button"),
            )
        }
    }
}
