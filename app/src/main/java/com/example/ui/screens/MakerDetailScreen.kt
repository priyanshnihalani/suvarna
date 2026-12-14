package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Engineering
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
import androidx.compose.ui.draw.clip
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
import com.example.ui.components.EmptyGlassState
import com.example.ui.components.GlassBottomSheet
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassIconButton
import com.example.ui.components.GlassInputField
import com.example.ui.components.GlassTransactionCard
import com.example.ui.components.SectionHeader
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
    onInspectEntry: (LedgerEntry) -> Unit,
) {
    BackHandler(onBack = onBack)

    val cfg = uiState.displayConfig
    val summary = uiState.makerSummaries.firstOrNull { it.maker.id == makerId }
    val makerEntries = remember(uiState.ledger, makerId) {
        uiState.ledger.filter { it.personId == makerId && it.personRole == "MAKER" }
    }
    var showTxnSheet by remember { mutableStateOf(false) }

    if (summary == null) {
        Box(modifier = Modifier.fillMaxSize().statusBarsPadding().padding(20.dp)) {
            EmptyGlassState(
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
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    GlassIconButton(
                        icon = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        onClick = onBack,
                        modifier = Modifier.testTag("maker_detail_back"),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = maker.name,
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary,
                        )
                        Text(
                            text = listOfNotNull(
                                maker.phone.ifBlank { null },
                                maker.address.ifBlank { null }
                            ).joinToString(" · ").ifBlank { "Karigar Ledger" },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                }
                GlassIconButton(
                    icon = Icons.Outlined.Add,
                    contentDescription = "Record maker transaction",
                    onClick = { showTxnSheet = true },
                    modifier = Modifier.testTag("maker_add_txn_icon"),
                )
            }
        }

        // Balance Hero Panel
        item {
            GlassCard(
                elevated = true,
                accentBorder = GoldAccent.copy(alpha = 0.35f),
                contentPadding = PaddingValues(18.dp),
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
                            color = GoldAccent,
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
                            color = if (summary.pendingMoneyInr >= BigDecimal.ZERO) MintHighlight else StatusNegative,
                        )
                        Text(
                            text = if (summary.pendingMoneyInr >= BigDecimal.ZERO) "Payable to maker" else "Receivable from maker",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = GlassBorder.copy(alpha = 0.14f))
                Spacer(modifier = Modifier.height(12.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    MiniLedgerStat("Gold Issued", formatGrams(summary.goldIssuedGrams, cfg), GoldAccent)
                    MiniLedgerStat("Gold Received", formatGrams(summary.goldReceivedGrams, cfg), StatusPositive)
                    MiniLedgerStat("Opening Gold", formatGrams(maker.startingGoldGrams.toSafeBigDecimal(), cfg), TextSecondary)
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    MiniLedgerStat("Making Charges", formatInr(summary.makingChargesInr, cfg), MintHighlight)
                    MiniLedgerStat("Cash Paid", formatInr(summary.cashPaidInr, cfg), TextPrimary)
                    MiniLedgerStat("Cash Received", formatInr(summary.cashReceivedInr, cfg), StatusPositive)
                }
            }
        }

        item {
            GlassButton(
                text = "Record Maker Transaction",
                icon = Icons.Outlined.Add,
                onClick = { showTxnSheet = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("maker_record_txn_button"),
            )
        }

        item {
            SectionHeader(title = "Maker Ledger (${makerEntries.size})")
        }

        if (makerEntries.isEmpty()) {
            item {
                EmptyGlassState(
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

                GlassTransactionCard(
                    title = type.label,
                    subtitle = subtitle,
                    dateText = formatDateShort(entry.entryDateMillis),
                    primaryAmount = if (fine.compareTo(BigDecimal.ZERO) != 0) formatGrams(fine, cfg) else formatInr(cash, cfg),
                    secondaryAmount = if (fine.compareTo(BigDecimal.ZERO) != 0 && cash.compareTo(BigDecimal.ZERO) != 0) formatInr(cash, cfg) else null,
                    icon = ledgerEntryIcon(type),
                    amountColor = if (fine.compareTo(BigDecimal.ZERO) != 0) GoldAccent else MintHighlight,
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
}

@Composable
private fun MiniLedgerStat(label: String, value: String, color: Color) {
    Column {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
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

    GlassBottomSheet(
        onDismissRequest = onDismiss,
        title = "Maker Transaction",
        subtitle = "Karigar: ${maker.name}",
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Transaction Type", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                makerTypes.forEach { t ->
                    val active = t == selectedType
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) EmeraldAccent.copy(alpha = 0.25f) else GlassSecondary)
                            .border(
                                1.dp,
                                if (active) EmeraldAccent.copy(alpha = 0.65f) else GlassBorder.copy(alpha = 0.16f),
                                RoundedCornerShape(12.dp),
                            )
                            .clickable {
                                selectedType = t
                                if (t == LedgerEntryType.FINISHED_JEWELLERY_RECEIVED) purity = "91.60"
                                else if (t == LedgerEntryType.GOLD_ISSUED_TO_MAKER) purity = "99.90"
                                error = null
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = t.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) MintHighlight else TextSecondary,
                        )
                    }
                }
            }

            if (needsGold) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassInputField(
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
                    GlassInputField(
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
                GlassInputField(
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
                        val active = method == paymentMethod
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) EmeraldAccent.copy(alpha = 0.22f) else GlassSecondary)
                                .border(1.dp, if (active) EmeraldAccent else GlassBorder.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
                                .clickable { paymentMethod = method }
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                        ) {
                            Text(method.label, style = MaterialTheme.typography.labelSmall, color = if (active) MintHighlight else TextSecondary)
                        }
                    }
                }
            }

            GlassInputField(
                value = jobRef,
                onValueChange = { jobRef = it },
                label = "Job / Order Reference",
                placeholder = "e.g. JOB-108 or Bridal Haar",
            )
            GlassInputField(
                value = notes,
                onValueChange = { notes = it; error = null },
                label = if (selectedType == LedgerEntryType.MAKER_ADJUSTMENT) "Adjustment Reason *" else "Notes",
                placeholder = "Details or adjustment reason…",
                singleLine = false,
                errorText = error,
            )

            Spacer(modifier = Modifier.height(6.dp))
            GlassButton(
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
