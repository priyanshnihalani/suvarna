package com.example.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ExchangeOrnamentItem
import com.example.data.MetalType
import com.example.data.purityPresetsFor
import com.example.domain.BillingCalculator
import com.example.domain.GoldCalculatorEngine
import com.example.domain.formatGrams
import com.example.domain.formatInr
import com.example.domain.formatTouch
import com.example.domain.toSafeBigDecimal
import com.example.ui.components.EditorialCard
import com.example.ui.components.EditorialIconButton
import com.example.ui.components.EditorialInputField
import com.example.ui.components.EditorialSegmentedTabs
import com.example.ui.components.EditorialSelectableChip
import com.example.ui.components.MultiOrnamentExchangeEditor
import com.example.ui.components.ProgressiveDisclosureSection
import com.example.ui.components.SoftLuxuryTextTabs
import com.example.ui.components.SoftLuxuryTopBar
import com.example.ui.theme.ChampagneGoldText
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.LavenderInk
import com.example.ui.theme.NumericHeroStyle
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
import com.example.viewmodel.SuvarnaUiState
import java.math.BigDecimal

@Composable
fun GoldCalculatorScreen(
    uiState: SuvarnaUiState,
    onOpenSettings: () -> Unit,
) {
    val cfg = uiState.displayConfig
    var selectedMetalIndex by rememberSaveable { mutableIntStateOf(0) } // 0 = Gold, 1 = Silver
    val selectedMetal = if (selectedMetalIndex == 0) MetalType.GOLD else MetalType.SILVER
    val defaultMetalRate = if (selectedMetal == MetalType.SILVER) {
        uiState.profile.defaultSilverRate
    } else {
        uiState.profile.defaultGoldRate
    }
    var selectedMode by rememberSaveable { mutableIntStateOf(0) } // 0 = Mode A, 1 = Mode B, 2 = Old Exchange
    var showAdvancedInputs by rememberSaveable { mutableStateOf(false) }
    var showBreakdown by rememberSaveable { mutableStateOf(false) }

    // Mode A inputs
    var jewelleryWeight by rememberSaveable { mutableStateOf("25.500") }
    var jewelleryTouch by rememberSaveable { mutableStateOf("91.60") }
    var makerExtraTouch by rememberSaveable { mutableStateOf("1.40") }
    var requiredOutputTouch by rememberSaveable { mutableStateOf("99.90") }
    var goldRateA by rememberSaveable(defaultMetalRate) {
        mutableStateOf(defaultMetalRate)
    }

    // Mode B inputs
    var moneyAmount by rememberSaveable { mutableStateOf("100000") }
    var goldRateB by rememberSaveable(defaultMetalRate) {
        mutableStateOf(defaultMetalRate)
    }
    var purityTouchB by rememberSaveable { mutableStateOf("91.60") }

    // Mode C inputs: Multi-ornament Old Gold / Silver Exchange (different touch % per ornament)
    val exchangeItems = remember { mutableStateListOf<ExchangeOrnamentItem>() }
    var targetNewGoldTouch by rememberSaveable { mutableStateOf("91.60") }
    var targetNewSilverTouch by rememberSaveable { mutableStateOf("92.50") }
    var exchGoldRate by rememberSaveable(uiState.profile.defaultGoldRate) {
        mutableStateOf(uiState.profile.defaultGoldRate)
    }
    var exchSilverRate by rememberSaveable(uiState.profile.defaultSilverRate) {
        mutableStateOf(uiState.profile.defaultSilverRate)
    }

    val modeAResult = remember(jewelleryWeight, jewelleryTouch, makerExtraTouch, requiredOutputTouch, goldRateA, cfg) {
        GoldCalculatorEngine.calculateGold(
            input = GoldCalculatorEngine.GoldCalculationInput(
                jewelleryWeightGrams = jewelleryWeight.toSafeBigDecimal(),
                jewelleryTouchPercent = jewelleryTouch.toSafeBigDecimal(),
                makerAdditionalTouchPercent = makerExtraTouch.toSafeBigDecimal(),
                requiredOutputTouchPercent = requiredOutputTouch.toSafeBigDecimal(),
                goldRatePerGramInr = goldRateA.toSafeBigDecimal(),
            ),
            displayConfig = cfg,
        )
    }

    val modeBResult = remember(moneyAmount, goldRateB, purityTouchB, cfg) {
        GoldCalculatorEngine.calculateMoneyToGold(
            input = GoldCalculatorEngine.MoneyToGoldInput(
                moneyAmountInr = moneyAmount.toSafeBigDecimal(),
                goldRatePerGramInr = goldRateB.toSafeBigDecimal(),
                purityTouchPercent = purityTouchB.toSafeBigDecimal(),
            ),
            displayConfig = cfg,
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 14.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            SoftLuxuryTopBar(
                title = "${selectedMetal.label} Calculator",
                subtitle = "${cfg.weightDecimals}g precision · ${cfg.roundingMode.label}",
                trailingActions = {
                    EditorialIconButton(
                        icon = Icons.Outlined.RestartAlt,
                        contentDescription = "Reset inputs",
                        onClick = {
                            when (selectedMode) {
                                0 -> {
                                    jewelleryWeight = ""
                                    jewelleryTouch = selectedMetal.defaultTouch
                                    makerExtraTouch = "0"
                                    requiredOutputTouch = "99.90"
                                    goldRateA = defaultMetalRate
                                }
                                1 -> {
                                    moneyAmount = ""
                                    goldRateB = defaultMetalRate
                                    purityTouchB = selectedMetal.defaultTouch
                                }
                                else -> {
                                    exchangeItems.clear()
                                    targetNewGoldTouch = "91.60"
                                    targetNewSilverTouch = "92.50"
                                    exchGoldRate = uiState.profile.defaultGoldRate
                                    exchSilverRate = uiState.profile.defaultSilverRate
                                }
                            }
                        },
                        modifier = Modifier.testTag("calc_reset_button"),
                    )
                    EditorialIconButton(
                        icon = Icons.Outlined.Tune,
                        contentDescription = "Precision & rounding settings",
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("calc_precision_button"),
                    )
                },
            )
        }

        // Mode Switcher — Horizontal Scrollable Text Tabs with Champagne Gold indicator
        item {
            SoftLuxuryTextTabs(
                tabs = listOf(
                    "Weight & Touch" to "calc_mode_a_tab",
                    "Money to Metal" to "calc_mode_b_tab",
                    "Old Exchange" to "calc_mode_c_tab",
                ),
                selectedIndex = selectedMode,
                onSelect = { selectedMode = it },
                useGoldIndicator = true,
            )
        }

        // Gold / Silver Metal Switcher (for Modes A & B)
        if (selectedMode != 2) {
            item {
                EditorialSegmentedTabs(
                    tabs = listOf(
                        "Gold" to "calc_metal_gold",
                        "Silver" to "calc_metal_silver",
                    ),
                    selectedIndex = selectedMetalIndex,
                    onSelect = { idx ->
                        selectedMetalIndex = idx
                        val nextMetal = if (idx == 0) MetalType.GOLD else MetalType.SILVER
                        val nextRate = if (nextMetal == MetalType.SILVER) uiState.profile.defaultSilverRate else uiState.profile.defaultGoldRate
                        jewelleryTouch = nextMetal.defaultTouch
                        purityTouchB = nextMetal.defaultTouch
                        goldRateA = nextRate
                        goldRateB = nextRate
                    },
                )
            }
        }

        if (selectedMode == 0) {
            // Mode A Primary Result — Warm Ivory Gold Highlight Card
            item {
                EditorialCard(
                    containerColor = WarmIvory,
                    borderColor = WarmIvoryBorder,
                    contentPadding = PaddingValues(20.dp),
                ) {
                    if (modeAResult.validationError != null) {
                        Text(
                            text = modeAResult.validationError,
                            style = MaterialTheme.typography.bodyMedium,
                            color = StatusNegative,
                        )
                    } else {
                        Text(
                            text = "${selectedMetal.fineLabel.uppercase()} REQUIREMENT",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = formatGrams(modeAResult.fineGoldRequirementGrams, cfg),
                            style = NumericHeroStyle,
                            color = ChampagneGoldText,
                            modifier = Modifier.testTag("calc_a_fine_gold_result"),
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        HorizontalDivider(color = WarmIvoryBorder)
                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            ResultMiniStat(
                                label = "Required Input Weight",
                                value = formatGrams(modeAResult.requiredInputGoldWeightGrams, cfg),
                                color = TextPrimary,
                            )
                            ResultMiniStat(
                                label = "Calculated Touch",
                                value = formatTouch(modeAResult.calculatedTouchPercent),
                                color = LavenderInk,
                                alignEnd = true,
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            ResultMiniStat(
                                label = "Gold Difference",
                                value = formatGrams(modeAResult.goldDifferenceGrams, cfg, includeSign = true),
                                color = if (modeAResult.goldDifferenceGrams >= BigDecimal.ZERO) StatusPositive else StatusNegative,
                            )
                            ResultMiniStat(
                                label = "Estimated Gold Value",
                                value = formatInr(modeAResult.estimatedGoldValueInr, cfg),
                                color = ChampagneGoldText,
                                alignEnd = true,
                            )
                        }
                    }
                }
            }

            // Mode A Inputs (Essential upfront + Progressive Disclosure for advanced touch & rate)
            item {
                EditorialCard(
                    containerColor = PureSurface,
                    contentPadding = PaddingValues(18.dp),
                ) {
                    EditorialInputField(
                        value = jewelleryWeight,
                        onValueChange = { jewelleryWeight = sanitizeDecimalInput(it) },
                        label = "Jewellery Weight",
                        placeholder = "0.000",
                        unitSuffix = "g",
                        isNumeric = true,
                        modifier = Modifier.testTag("calc_a_weight_input"),
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Purity Presets",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        purityPresetsFor(selectedMetal).forEach { (label, touchVal) ->
                            EditorialSelectableChip(
                                label = label,
                                selected = jewelleryTouch == touchVal,
                                goldTone = selectedMetal == MetalType.GOLD,
                                onClick = { jewelleryTouch = touchVal },
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    EditorialInputField(
                        value = jewelleryTouch,
                        onValueChange = { jewelleryTouch = sanitizeDecimalInput(it) },
                        label = "Jewellery Touch",
                        unitSuffix = "%",
                        isNumeric = true,
                        modifier = Modifier.testTag("calc_a_touch_input"),
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                    ProgressiveDisclosureSection(
                        expanded = showAdvancedInputs,
                        onToggle = { showAdvancedInputs = !showAdvancedInputs },
                        collapsedLabel = "Maker extra touch, input touch & rate (${makerExtraTouch}% · ₹${goldRateA})",
                        expandedLabel = "Hide advanced touch & rate inputs",
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            EditorialInputField(
                                value = makerExtraTouch,
                                onValueChange = { makerExtraTouch = sanitizeDecimalInput(it) },
                                label = "Maker Extra Touch",
                                unitSuffix = "%",
                                isNumeric = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("calc_a_maker_touch_input"),
                            )
                            EditorialInputField(
                                value = requiredOutputTouch,
                                onValueChange = { requiredOutputTouch = sanitizeDecimalInput(it) },
                                label = "Input Gold Touch",
                                unitSuffix = "%",
                                isNumeric = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("calc_a_output_touch_input"),
                            )
                        }
                        EditorialInputField(
                            value = goldRateA,
                            onValueChange = { goldRateA = sanitizeDecimalInput(it) },
                            label = if (selectedMetal == MetalType.SILVER) "999 Silver Rate" else "24K Gold Rate",
                            prefix = "₹",
                            unitSuffix = "/g",
                            isNumeric = true,
                            modifier = Modifier.testTag("calc_a_rate_input"),
                        )
                    }
                }
            }

            if (modeAResult.steps.isNotEmpty()) {
                item {
                    CalculationBreakdownDisclosure(
                        steps = modeAResult.steps,
                        expanded = showBreakdown,
                        onToggle = { showBreakdown = !showBreakdown },
                    )
                }
            }
        } else if (selectedMode == 1) {
            // Mode B Primary Result — Warm Ivory Gold Highlight Card
            item {
                EditorialCard(
                    containerColor = WarmIvory,
                    borderColor = WarmIvoryBorder,
                    contentPadding = PaddingValues(20.dp),
                ) {
                    if (modeBResult.validationError != null) {
                        Text(
                            text = modeBResult.validationError,
                            style = MaterialTheme.typography.bodyMedium,
                            color = StatusNegative,
                        )
                    } else {
                        Text(
                            text = "EQUIVALENT ${selectedMetal.label.uppercase()} WEIGHT (${purityTouchB}%)",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = formatGrams(modeBResult.equivalentGoldWeightGrams, cfg),
                            style = NumericHeroStyle,
                            color = ChampagneGoldText,
                            modifier = Modifier.testTag("calc_b_weight_result"),
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        HorizontalDivider(color = WarmIvoryBorder)
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            ResultMiniStat(
                                label = "${selectedMetal.fineLabel} (999)",
                                value = formatGrams(modeBResult.fineGoldEquivalentGrams, cfg),
                                color = LavenderInk,
                            )
                            ResultMiniStat(
                                label = "Transaction Value",
                                value = formatInr(modeBResult.transactionValueInr, cfg),
                                color = TextPrimary,
                                alignEnd = true,
                            )
                        }
                    }
                }
            }

            // Mode B Inputs
            item {
                EditorialCard(
                    containerColor = PureSurface,
                    contentPadding = PaddingValues(18.dp),
                ) {
                    EditorialInputField(
                        value = moneyAmount,
                        onValueChange = { moneyAmount = sanitizeDecimalInput(it) },
                        label = "Money Amount",
                        placeholder = "100000",
                        prefix = "₹",
                        isNumeric = true,
                        modifier = Modifier.testTag("calc_b_money_input"),
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        EditorialInputField(
                            value = goldRateB,
                            onValueChange = { goldRateB = sanitizeDecimalInput(it) },
                            label = "${selectedMetal.label} Rate / Gram",
                            prefix = "₹",
                            unitSuffix = "/g",
                            isNumeric = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("calc_b_rate_input"),
                        )
                        EditorialInputField(
                            value = purityTouchB,
                            onValueChange = { purityTouchB = sanitizeDecimalInput(it) },
                            label = "Purity / Touch",
                            unitSuffix = "%",
                            isNumeric = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("calc_b_touch_input"),
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        purityPresetsFor(selectedMetal).forEach { (label, touchVal) ->
                            EditorialSelectableChip(
                                label = label,
                                selected = purityTouchB == touchVal,
                                goldTone = selectedMetal == MetalType.GOLD,
                                onClick = { purityTouchB = touchVal },
                            )
                        }
                    }
                }
            }

            if (modeBResult.steps.isNotEmpty()) {
                item {
                    CalculationBreakdownDisclosure(
                        steps = modeBResult.steps,
                        expanded = showBreakdown,
                        onToggle = { showBreakdown = !showBreakdown },
                    )
                }
            }
        } else {
            // Mode C: Multi-Ornament Old Gold & Silver Exchange (Different Touch % per Ornament)
            val exSummary = BillingCalculator.summarizeExchangeOrnaments(exchangeItems)
            val eqNewGoldWeight = BillingCalculator.equivalentNewMetalWeight(
                fineMetalGrams = exSummary.totalOldFineGoldGrams,
                targetTouchPercent = targetNewGoldTouch.toSafeBigDecimal(),
            )
            val eqNewSilverWeight = BillingCalculator.equivalentNewMetalWeight(
                fineMetalGrams = exSummary.totalOldFineSilverGrams,
                targetTouchPercent = targetNewSilverTouch.toSafeBigDecimal(),
            )

            item {
                EditorialCard(
                    containerColor = WarmIvory,
                    borderColor = WarmIvoryBorder,
                    contentPadding = PaddingValues(20.dp),
                ) {
                    Text(
                        text = "TOTAL OLD METAL EXCHANGE VALUE (${exSummary.itemCount} ORNAMENT${if (exSummary.itemCount == 1) "" else "S"})",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = formatInr(exSummary.totalExchangeValueInr, cfg),
                        style = NumericHeroStyle,
                        color = ChampagneGoldText,
                        modifier = Modifier.testTag("calc_exch_total_inr"),
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = WarmIvoryBorder)
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        ResultMiniStat(
                            label = "Old Fine Gold (999)",
                            value = formatGrams(exSummary.totalOldFineGoldGrams, cfg),
                            color = ChampagneGoldText,
                        )
                        ResultMiniStat(
                            label = "New Gold @ ${targetNewGoldTouch}%",
                            value = formatGrams(eqNewGoldWeight, cfg),
                            color = LavenderInk,
                            alignEnd = true,
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        ResultMiniStat(
                            label = "Old Fine Silver (999)",
                            value = formatGrams(exSummary.totalOldFineSilverGrams, cfg),
                            color = TextPrimary,
                        )
                        ResultMiniStat(
                            label = "New Silver @ ${targetNewSilverTouch}%",
                            value = formatGrams(eqNewSilverWeight, cfg),
                            color = LavenderInk,
                            alignEnd = true,
                        )
                    }
                }
            }

            item {
                EditorialCard(containerColor = PureSurface, contentPadding = PaddingValues(16.dp)) {
                    Text("Exchange Rates & New Ornament Target Purity", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        EditorialInputField(
                            value = exchGoldRate,
                            onValueChange = { exchGoldRate = sanitizeDecimalInput(it) },
                            label = "24K Gold Rate",
                            prefix = "₹",
                            unitSuffix = "/g",
                            isNumeric = true,
                            modifier = Modifier.weight(1f),
                        )
                        EditorialInputField(
                            value = exchSilverRate,
                            onValueChange = { exchSilverRate = sanitizeDecimalInput(it) },
                            label = "999 Silver Rate",
                            prefix = "₹",
                            unitSuffix = "/g",
                            isNumeric = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        EditorialInputField(
                            value = targetNewGoldTouch,
                            onValueChange = { targetNewGoldTouch = sanitizeDecimalInput(it) },
                            label = "New Gold Touch",
                            unitSuffix = "%",
                            isNumeric = true,
                            modifier = Modifier.weight(1f),
                        )
                        EditorialInputField(
                            value = targetNewSilverTouch,
                            onValueChange = { targetNewSilverTouch = sanitizeDecimalInput(it) },
                            label = "New Silver Touch",
                            unitSuffix = "%",
                            isNumeric = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            item {
                MultiOrnamentExchangeEditor(
                    exchangeItems = exchangeItems,
                    onAddExchangeItem = { exchangeItems.add(it) },
                    onRemoveExchangeItem = { idx -> exchangeItems.removeAt(idx) },
                    goldRatePerGram = exchGoldRate,
                    silverRatePerGram = exchSilverRate,
                    cfg = cfg,
                    testTagPrefix = "calc_exch",
                )
            }
        }
    }
}

@Composable
private fun ResultMiniStat(
    label: String,
    value: String,
    color: Color,
    alignEnd: Boolean = false,
) {
    Column(horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Spacer(modifier = Modifier.height(3.dp))
        Text(text = value, style = NumericMediumStyle, color = color)
    }
}

@Composable
private fun CalculationBreakdownDisclosure(
    steps: List<GoldCalculatorEngine.CalculationStep>,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    ProgressiveDisclosureSection(
        expanded = expanded,
        onToggle = onToggle,
        collapsedLabel = "View step-by-step calculation breakdown",
        expandedLabel = "Hide calculation breakdown",
    ) {
        EditorialCard(
            containerColor = PureSurface,
            contentPadding = PaddingValues(18.dp),
        ) {
            steps.forEachIndexed { idx, step ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = step.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = step.formula,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted,
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = step.value,
                        style = NumericSmallStyle.copy(fontWeight = FontWeight.SemiBold),
                        color = ChampagneGoldText,
                    )
                }
                if (idx < steps.lastIndex) {
                    HorizontalDivider(color = HairlineBorder)
                }
            }
        }
    }
}

fun sanitizeDecimalInput(raw: String, allowNegative: Boolean = false): String {
    val sb = StringBuilder()
    var hasDot = false
    raw.forEachIndexed { idx, ch ->
        when {
            ch.isDigit() -> sb.append(ch)
            ch == '.' && !hasDot -> {
                hasDot = true
                sb.append(ch)
            }
            ch == '-' && allowNegative && idx == 0 -> sb.append(ch)
        }
    }
    return sb.toString()
}
