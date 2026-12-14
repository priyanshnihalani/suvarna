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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.PURITY_PRESETS
import com.example.domain.GoldCalculatorEngine
import com.example.domain.formatGrams
import com.example.domain.formatInr
import com.example.domain.formatTouch
import com.example.domain.toSafeBigDecimal
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassIconButton
import com.example.ui.components.GlassInputField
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
fun GoldCalculatorScreen(
    uiState: SuvarnaUiState,
    onOpenSettings: () -> Unit,
) {
    val cfg = uiState.displayConfig
    var selectedMode by rememberSaveable { mutableIntStateOf(0) } // 0 = Mode A, 1 = Mode B

    // Mode A inputs
    var jewelleryWeight by rememberSaveable { mutableStateOf("25.500") }
    var jewelleryTouch by rememberSaveable { mutableStateOf("91.60") }
    var makerExtraTouch by rememberSaveable { mutableStateOf("1.40") }
    var requiredOutputTouch by rememberSaveable { mutableStateOf("99.90") }
    var goldRateA by rememberSaveable(uiState.profile.defaultGoldRate) {
        mutableStateOf(uiState.profile.defaultGoldRate)
    }

    // Mode B inputs
    var moneyAmount by rememberSaveable { mutableStateOf("100000") }
    var goldRateB by rememberSaveable(uiState.profile.defaultGoldRate) {
        mutableStateOf(uiState.profile.defaultGoldRate)
    }
    var purityTouchB by rememberSaveable { mutableStateOf("91.60") }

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
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Gold Calculator",
                        style = MaterialTheme.typography.displayMedium,
                        color = TextPrimary,
                    )
                    Text(
                        text = "Exact decimal arithmetic · ${cfg.weightDecimals}g / ${cfg.currencyDecimals}₹ · ${cfg.roundingMode.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassIconButton(
                        icon = Icons.Outlined.RestartAlt,
                        contentDescription = "Reset inputs",
                        onClick = {
                            if (selectedMode == 0) {
                                jewelleryWeight = ""
                                jewelleryTouch = "91.60"
                                makerExtraTouch = "0"
                                requiredOutputTouch = "99.90"
                                goldRateA = uiState.profile.defaultGoldRate
                            } else {
                                moneyAmount = ""
                                goldRateB = uiState.profile.defaultGoldRate
                                purityTouchB = "91.60"
                            }
                        },
                        modifier = Modifier.testTag("calc_reset_button"),
                    )
                    GlassIconButton(
                        icon = Icons.Outlined.Tune,
                        contentDescription = "Precision & rounding settings",
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("calc_precision_button"),
                    )
                }
            }
        }

        // Mode Switcher
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(GlassSecondary)
                    .border(1.dp, GlassBorder, RoundedCornerShape(16.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                ModeTab(
                    label = "Gold Calculation",
                    selected = selectedMode == 0,
                    onClick = { selectedMode = 0 },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("calc_mode_a_tab"),
                )
                ModeTab(
                    label = "Money to Gold",
                    selected = selectedMode == 1,
                    onClick = { selectedMode = 1 },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("calc_mode_b_tab"),
                )
            }
        }

        if (selectedMode == 0) {
            // Mode A Primary Result Glass Display
            item {
                GlassCard(
                    elevated = true,
                    accentBorder = GoldAccent.copy(alpha = 0.35f),
                    contentPadding = PaddingValues(18.dp),
                ) {
                    if (modeAResult.validationError != null) {
                        Text(
                            text = modeAResult.validationError,
                            style = MaterialTheme.typography.bodyMedium,
                            color = StatusNegative,
                        )
                    } else {
                        Text(
                            text = "FINE GOLD REQUIREMENT",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = formatGrams(modeAResult.fineGoldRequirementGrams, cfg),
                            style = NumericLargeStyle,
                            color = GoldAccent,
                            modifier = Modifier.testTag("calc_a_fine_gold_result"),
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider(color = GlassBorder.copy(alpha = 0.14f))
                        Spacer(modifier = Modifier.height(12.dp))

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
                                color = MintHighlight,
                                alignEnd = true,
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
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
                                color = GoldAccent,
                                alignEnd = true,
                            )
                        }
                    }
                }
            }

            // Mode A Inputs
            item {
                GlassCard(contentPadding = PaddingValues(16.dp)) {
                    GlassInputField(
                        value = jewelleryWeight,
                        onValueChange = { jewelleryWeight = sanitizeDecimalInput(it) },
                        label = "Jewellery Weight",
                        placeholder = "0.000",
                        unitSuffix = "g",
                        isNumeric = true,
                        modifier = Modifier.testTag("calc_a_weight_input"),
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Quick Purity Presets",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PURITY_PRESETS.forEach { (label, touchVal) ->
                            PresetChip(
                                label = label,
                                active = jewelleryTouch == touchVal,
                                onClick = { jewelleryTouch = touchVal },
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        GlassInputField(
                            value = jewelleryTouch,
                            onValueChange = { jewelleryTouch = sanitizeDecimalInput(it) },
                            label = "Jewellery Touch",
                            unitSuffix = "%",
                            isNumeric = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("calc_a_touch_input"),
                        )
                        GlassInputField(
                            value = makerExtraTouch,
                            onValueChange = { makerExtraTouch = sanitizeDecimalInput(it) },
                            label = "Maker Extra Touch",
                            unitSuffix = "%",
                            isNumeric = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("calc_a_maker_touch_input"),
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        GlassInputField(
                            value = requiredOutputTouch,
                            onValueChange = { requiredOutputTouch = sanitizeDecimalInput(it) },
                            label = "Input Gold Touch",
                            unitSuffix = "%",
                            isNumeric = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("calc_a_output_touch_input"),
                        )
                        GlassInputField(
                            value = goldRateA,
                            onValueChange = { goldRateA = sanitizeDecimalInput(it) },
                            label = "24K Gold Rate",
                            prefix = "₹",
                            unitSuffix = "/g",
                            isNumeric = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("calc_a_rate_input"),
                        )
                    }
                }
            }

            // Step-by-step Explanation
            if (modeAResult.steps.isNotEmpty()) {
                item {
                    CalculationBreakdownCard(steps = modeAResult.steps)
                }
            }
        } else {
            // Mode B Primary Result Display
            item {
                GlassCard(
                    elevated = true,
                    accentBorder = GoldAccent.copy(alpha = 0.35f),
                    contentPadding = PaddingValues(18.dp),
                ) {
                    if (modeBResult.validationError != null) {
                        Text(
                            text = modeBResult.validationError,
                            style = MaterialTheme.typography.bodyMedium,
                            color = StatusNegative,
                        )
                    } else {
                        Text(
                            text = "EQUIVALENT GOLD WEIGHT (${purityTouchB}%)",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = formatGrams(modeBResult.equivalentGoldWeightGrams, cfg),
                            style = NumericLargeStyle,
                            color = GoldAccent,
                            modifier = Modifier.testTag("calc_b_weight_result"),
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider(color = GlassBorder.copy(alpha = 0.14f))
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            ResultMiniStat(
                                label = "Fine Gold (24K)",
                                value = formatGrams(modeBResult.fineGoldEquivalentGrams, cfg),
                                color = MintHighlight,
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
                GlassCard(contentPadding = PaddingValues(16.dp)) {
                    GlassInputField(
                        value = moneyAmount,
                        onValueChange = { moneyAmount = sanitizeDecimalInput(it) },
                        label = "Money Amount",
                        placeholder = "100000",
                        prefix = "₹",
                        isNumeric = true,
                        modifier = Modifier.testTag("calc_b_money_input"),
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        GlassInputField(
                            value = goldRateB,
                            onValueChange = { goldRateB = sanitizeDecimalInput(it) },
                            label = "Gold Rate / Gram",
                            prefix = "₹",
                            unitSuffix = "/g",
                            isNumeric = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("calc_b_rate_input"),
                        )
                        GlassInputField(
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
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PURITY_PRESETS.forEach { (label, touchVal) ->
                            PresetChip(
                                label = label,
                                active = purityTouchB == touchVal,
                                onClick = { purityTouchB = touchVal },
                            )
                        }
                    }
                }
            }

            if (modeBResult.steps.isNotEmpty()) {
                item {
                    CalculationBreakdownCard(steps = modeBResult.steps)
                }
            }
        }
    }
}

@Composable
private fun ModeTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) EmeraldAccent.copy(alpha = 0.28f) else Color.Transparent)
            .border(
                1.dp,
                if (selected) EmeraldAccent.copy(alpha = 0.65f) else Color.Transparent,
                RoundedCornerShape(12.dp),
            )
            .clickable(onClick = onClick)
            .padding(vertical = 11.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) MintHighlight else TextSecondary,
        )
    }
}

@Composable
private fun PresetChip(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) GoldAccent.copy(alpha = 0.22f) else GlassSecondary)
            .border(
                1.dp,
                if (active) GoldAccent.copy(alpha = 0.60f) else GlassBorder.copy(alpha = 0.16f),
                RoundedCornerShape(10.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (active) GoldAccent else TextSecondary,
        )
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
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        Spacer(modifier = Modifier.height(3.dp))
        Text(text = value, style = NumericMediumStyle, color = color)
    }
}

@Composable
private fun CalculationBreakdownCard(steps: List<GoldCalculatorEngine.CalculationStep>) {
    GlassCard(contentPadding = PaddingValues(16.dp)) {
        SectionHeader(title = "Calculation Explanation")
        Spacer(modifier = Modifier.height(10.dp))
        steps.forEachIndexed { idx, step ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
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
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = step.value,
                    style = NumericSmallStyle.copy(fontWeight = FontWeight.SemiBold),
                    color = MintHighlight,
                )
            }
            if (idx < steps.lastIndex) {
                HorizontalDivider(color = GlassBorder.copy(alpha = 0.10f))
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
