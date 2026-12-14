package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ExchangeOrnamentItem
import com.example.data.MetalType
import com.example.domain.BillingCalculator
import com.example.domain.DisplayPrecisionConfig
import com.example.domain.formatGrams
import com.example.domain.formatInr
import com.example.domain.toCanonicalString
import com.example.domain.toSafeBigDecimal
import com.example.ui.screens.sanitizeDecimalInput
import com.example.ui.theme.ChampagneGoldText
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.LavenderInk
import com.example.ui.theme.NumericMediumStyle
import com.example.ui.theme.NumericSmallStyle
import com.example.ui.theme.PureSurface
import com.example.ui.theme.StatusNegative
import com.example.ui.theme.StatusPositive
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarmIvory
import com.example.ui.theme.WarmIvoryBorder
import java.math.BigDecimal

private val EXCHANGE_ORNAMENT_CATEGORIES = listOf(
    "Bangles",
    "Chain",
    "Ring",
    "Necklace",
    "Earrings",
    "Mangalsutra",
    "Payal / Anklet",
    "Silver Utensil",
    "Coin / Bar",
    "Other",
)

private val OLD_GOLD_TOUCH_PRESETS = listOf(
    "91.6%" to "91.60",
    "88%" to "88.00",
    "85%" to "85.00",
    "82%" to "82.00",
    "75%" to "75.00",
    "70%" to "70.00",
)

private val OLD_SILVER_TOUCH_PRESETS = listOf(
    "92.5%" to "92.50",
    "80%" to "80.00",
    "70%" to "70.00",
    "65%" to "65.00",
    "60%" to "60.00",
)

/**
 * Reusable Light Luxury Editorial editor for multi-ornament Old Gold & Silver Exchange,
 * where each old ornament carries its own individual touch %, weight, fine metal weight,
 * and credit value — supporting settlement against cash OR new gold/silver weight.
 */
@Composable
fun MultiOrnamentExchangeEditor(
    exchangeItems: List<ExchangeOrnamentItem>,
    onAddExchangeItem: (ExchangeOrnamentItem) -> Unit,
    onRemoveExchangeItem: (Int) -> Unit,
    goldRatePerGram: String,
    silverRatePerGram: String,
    cfg: DisplayPrecisionConfig,
    newFineGoldGrams: BigDecimal = BigDecimal.ZERO,
    newFineSilverGrams: BigDecimal = BigDecimal.ZERO,
    testTagPrefix: String = "exch",
) {
    var draftMetal by remember { mutableStateOf(MetalType.GOLD) }
    var draftCategory by remember { mutableStateOf("Bangles") }
    var draftName by remember { mutableStateOf("") }
    var draftWeight by remember { mutableStateOf("") }
    var draftTouch by remember { mutableStateOf("88.00") }
    var draftRate by remember { mutableStateOf(goldRatePerGram) }
    var draftError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(goldRatePerGram, silverRatePerGram, draftMetal) {
        val targetRate = if (draftMetal == MetalType.SILVER) silverRatePerGram else goldRatePerGram
        if (targetRate.toSafeBigDecimal() > BigDecimal.ZERO) {
            draftRate = targetRate
        }
    }

    val draftCalc = BillingCalculator.calculateExchangeOrnament(
        weightGrams = draftWeight.toSafeBigDecimal(),
        purityTouchPercent = draftTouch.toSafeBigDecimal(),
        ratePerGramInr = draftRate.toSafeBigDecimal(),
    )
    val summary = remember(exchangeItems) {
        BillingCalculator.summarizeExchangeOrnaments(exchangeItems)
    }

    EditorialCard(
        containerColor = WarmIvory,
        borderColor = WarmIvoryBorder,
        contentPadding = PaddingValues(14.dp),
    ) {
        Text(
            text = "Add Old Ornaments (Individual Touch % Each)",
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimary,
        )
        Text(
            text = "Enter each old Gold or Silver ornament with its own tested touch %",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
        )
        Spacer(Modifier.height(10.dp))

        EditorialSegmentedTabs(
            tabs = listOf("Old Gold" to "${testTagPrefix}_metal_gold", "Old Silver" to "${testTagPrefix}_metal_silver"),
            selectedIndex = if (draftMetal == MetalType.GOLD) 0 else 1,
            onSelect = { idx ->
                draftMetal = if (idx == 0) MetalType.GOLD else MetalType.SILVER
                draftTouch = if (draftMetal == MetalType.SILVER) "70.00" else "88.00"
                draftRate = if (draftMetal == MetalType.SILVER) silverRatePerGram else goldRatePerGram
                if (draftMetal == MetalType.SILVER && draftCategory in listOf("Bangles", "Mangalsutra")) {
                    draftCategory = "Payal / Anklet"
                } else if (draftMetal == MetalType.GOLD && draftCategory in listOf("Payal / Anklet", "Silver Utensil")) {
                    draftCategory = "Bangles"
                }
            },
        )

        Spacer(Modifier.height(10.dp))
        Text("Ornament Type", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            EXCHANGE_ORNAMENT_CATEGORIES.forEach { cat ->
                EditorialSelectableChip(
                    label = cat,
                    selected = draftCategory == cat,
                    onClick = { draftCategory = cat },
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        EditorialInputField(
            value = draftName,
            onValueChange = { draftName = it },
            label = "Ornament Label (Optional)",
            placeholder = if (draftMetal == MetalType.SILVER) "e.g., Old Silver Payal" else "e.g., Old 22K Bangle",
            modifier = Modifier.testTag("${testTagPrefix}_name_input"),
        )

        Spacer(Modifier.height(10.dp))
        Text(
            text = "Quick Touch % for This Ornament",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
        )
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            val presets = if (draftMetal == MetalType.SILVER) OLD_SILVER_TOUCH_PRESETS else OLD_GOLD_TOUCH_PRESETS
            presets.forEach { (lbl, pct) ->
                EditorialSelectableChip(
                    label = lbl,
                    selected = draftTouch == pct,
                    goldTone = draftMetal == MetalType.GOLD,
                    onClick = { draftTouch = pct },
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            EditorialInputField(
                value = draftWeight,
                onValueChange = { draftWeight = sanitizeDecimalInput(it); draftError = null },
                label = "Weight *",
                unitSuffix = "g",
                isNumeric = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("${testTagPrefix}_weight_input"),
            )
            EditorialInputField(
                value = draftTouch,
                onValueChange = { draftTouch = sanitizeDecimalInput(it); draftError = null },
                label = "Touch *",
                unitSuffix = "%",
                isNumeric = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("${testTagPrefix}_touch_input"),
            )
            EditorialInputField(
                value = draftRate,
                onValueChange = { draftRate = sanitizeDecimalInput(it) },
                label = "Rate ₹",
                isNumeric = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("${testTagPrefix}_rate_input"),
            )
        }

        if (draftWeight.toSafeBigDecimal() > BigDecimal.ZERO && draftTouch.toSafeBigDecimal() > BigDecimal.ZERO) {
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(PureSurface)
                    .border(1.dp, WarmIvoryBorder, RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${draftMetal.fineLabel}: ${formatGrams(draftCalc.fineWeightGrams, cfg)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = LavenderInk,
                )
                Text(
                    text = formatInr(draftCalc.exchangeValueInr, cfg),
                    style = NumericSmallStyle.copy(fontWeight = FontWeight.SemiBold),
                    color = ChampagneGoldText,
                )
            }
        }

        if (draftError != null) {
            Spacer(Modifier.height(6.dp))
            Text(draftError!!, style = MaterialTheme.typography.bodySmall, color = StatusNegative)
        }

        Spacer(Modifier.height(10.dp))
        EditorialButton(
            text = "Add Old ${draftMetal.label} Ornament",
            icon = Icons.Outlined.Add,
            style = EditorialButtonStyle.OUTLINED_SECONDARY,
            onClick = {
                val wt = draftWeight.toSafeBigDecimal()
                val touch = draftTouch.toSafeBigDecimal()
                val rate = draftRate.toSafeBigDecimal()
                when {
                    wt <= BigDecimal.ZERO -> draftError = "Enter ornament weight greater than 0g."
                    touch <= BigDecimal.ZERO || touch > BigDecimal("100") -> draftError = "Enter touch % between 0.1 and 100."
                    else -> {
                        val calc = BillingCalculator.calculateExchangeOrnament(wt, touch, rate)
                        onAddExchangeItem(
                            ExchangeOrnamentItem(
                                metalType = draftMetal.name,
                                ornamentName = draftName.trim().ifBlank { "Old $draftCategory" },
                                category = draftCategory,
                                weightGrams = wt.toCanonicalString(4),
                                purityTouch = touch.toCanonicalString(2),
                                fineWeightGrams = calc.fineWeightGrams.toCanonicalString(4),
                                ratePerGram = rate.toCanonicalString(2),
                                exchangeValueInr = calc.exchangeValueInr.toCanonicalString(2),
                            )
                        )
                        draftName = ""
                        draftWeight = ""
                        draftError = null
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("${testTagPrefix}_add_item_btn"),
        )

        if (exchangeItems.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = WarmIvoryBorder)
            Spacer(Modifier.height(10.dp))

            Text(
                text = "Exchange Ornaments Added (${exchangeItems.size})",
                style = MaterialTheme.typography.labelMedium,
                color = LavenderInk,
            )
            Spacer(Modifier.height(8.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                exchangeItems.forEachIndexed { idx, item ->
                    val metal = MetalType.fromRaw(item.metalType)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(PureSurface)
                            .border(1.dp, HairlineBorder, RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${idx + 1}. [${metal.label}] ${item.ornamentName.ifBlank { item.category }}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${formatGrams(item.weightGrams.toSafeBigDecimal(), cfg)} @ ${item.purityTouch}% → ${formatGrams(item.fineWeightGrams.toSafeBigDecimal(), cfg)} fine",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = formatInr(item.exchangeValueInr.toSafeBigDecimal(), cfg),
                            style = NumericSmallStyle.copy(fontWeight = FontWeight.SemiBold),
                            color = ChampagneGoldText,
                        )
                        Spacer(Modifier.width(4.dp))
                        EditorialIconButton(
                            icon = Icons.Outlined.DeleteOutline,
                            contentDescription = "Remove exchange ornament",
                            onClick = { onRemoveExchangeItem(idx) },
                            tint = StatusNegative,
                            size = 36.dp,
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(PureSurface)
                    .border(1.dp, WarmIvoryBorder, RoundedCornerShape(8.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (summary.goldItemCount > 0) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            "Old Gold Fine (${summary.goldItemCount} pc, ${formatGrams(summary.totalOldGoldWeightGrams, cfg)} gross)",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                        Text(
                            formatGrams(summary.totalOldFineGoldGrams, cfg),
                            style = NumericSmallStyle.copy(fontWeight = FontWeight.SemiBold),
                            color = ChampagneGoldText,
                        )
                    }
                    if (newFineGoldGrams > BigDecimal.ZERO) {
                        val netFineGold = newFineGoldGrams.subtract(summary.totalOldFineGoldGrams)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                "Net Gold Diff (New ${formatGrams(newFineGoldGrams, cfg)} − Old)",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                            )
                            Text(
                                formatGrams(netFineGold, cfg, includeSign = true),
                                style = NumericSmallStyle,
                                color = if (netFineGold <= BigDecimal.ZERO) StatusPositive else LavenderInk,
                            )
                        }
                    }
                }

                if (summary.silverItemCount > 0) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            "Old Silver Fine (${summary.silverItemCount} pc, ${formatGrams(summary.totalOldSilverWeightGrams, cfg)} gross)",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                        Text(
                            formatGrams(summary.totalOldFineSilverGrams, cfg),
                            style = NumericSmallStyle.copy(fontWeight = FontWeight.SemiBold),
                            color = LavenderInk,
                        )
                    }
                    if (newFineSilverGrams > BigDecimal.ZERO) {
                        val netFineSilver = newFineSilverGrams.subtract(summary.totalOldFineSilverGrams)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                "Net Silver Diff (New ${formatGrams(newFineSilverGrams, cfg)} − Old)",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                            )
                            Text(
                                formatGrams(netFineSilver, cfg, includeSign = true),
                                style = NumericSmallStyle,
                                color = if (netFineSilver <= BigDecimal.ZERO) StatusPositive else LavenderInk,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))
                HorizontalDivider(color = HairlineBorder)
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Total Exchange Credit",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary,
                    )
                    Text(
                        "- ${formatInr(summary.totalExchangeValueInr, cfg)}",
                        style = NumericMediumStyle,
                        color = ChampagneGoldText,
                    )
                }
            }
        }
    }
}

/**
 * Compact read-only card strip displaying multi-ornament per-touch exchange items
 * (with automatic fallback for legacy single-item exchange records).
 */
@Composable
fun ExchangeOrnamentsBreakdownStrip(
    exchangeItems: List<ExchangeOrnamentItem>,
    legacyMetalType: String,
    legacyDescription: String,
    legacyWeightGrams: String,
    legacyPurityTouch: String,
    totalExchangeValueInr: BigDecimal,
    cfg: DisplayPrecisionConfig,
) {
    if (totalExchangeValueInr <= BigDecimal.ZERO && exchangeItems.isEmpty()) return

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(WarmIvory)
            .border(1.dp, WarmIvoryBorder, RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (exchangeItems.isNotEmpty()) {
            val summary = remember(exchangeItems) {
                BillingCalculator.summarizeExchangeOrnaments(exchangeItems)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Old Metal Exchange (${exchangeItems.size} ornament${if (exchangeItems.size > 1) "s" else ""})",
                    style = MaterialTheme.typography.labelSmall,
                    color = ChampagneGoldText,
                )
                Text(
                    text = "- ${formatInr(totalExchangeValueInr, cfg)}",
                    style = NumericSmallStyle.copy(fontWeight = FontWeight.SemiBold),
                    color = ChampagneGoldText,
                )
            }
            exchangeItems.forEach { ex ->
                val metal = MetalType.fromRaw(ex.metalType)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "[${metal.label}] ${ex.ornamentName.ifBlank { ex.category }} · ${formatGrams(ex.weightGrams.toSafeBigDecimal(), cfg)} @ ${ex.purityTouch}%",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "${formatGrams(ex.fineWeightGrams.toSafeBigDecimal(), cfg)} fine",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                    )
                }
            }
            val fineSummaryParts = buildList {
                if (summary.totalOldFineGoldGrams > BigDecimal.ZERO) {
                    add("Fine Gold: ${formatGrams(summary.totalOldFineGoldGrams, cfg)}")
                }
                if (summary.totalOldFineSilverGrams > BigDecimal.ZERO) {
                    add("Fine Silver: ${formatGrams(summary.totalOldFineSilverGrams, cfg)}")
                }
            }
            if (fineSummaryParts.isNotEmpty()) {
                Text(
                    text = fineSummaryParts.joinToString(" · "),
                    style = MaterialTheme.typography.labelSmall,
                    color = LavenderInk,
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Old ${MetalType.fromRaw(legacyMetalType).label} Exchange",
                        style = MaterialTheme.typography.labelSmall,
                        color = ChampagneGoldText,
                    )
                    Text(
                        text = "${legacyDescription.ifBlank { "Exchange Ornament" }} · ${formatGrams(legacyWeightGrams.toSafeBigDecimal(), cfg)} @ ${legacyPurityTouch}%",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary,
                    )
                }
                Text(
                    text = "- ${formatInr(totalExchangeValueInr, cfg)}",
                    style = NumericSmallStyle.copy(fontWeight = FontWeight.SemiBold),
                    color = ChampagneGoldText,
                )
            }
        }
    }
}
