package com.example.domain

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/**
 * Pure exact-decimal gold calculation engine.
 * Internal intermediates ALWAYS preserve high precision (MathContext.DECIMAL64 / 16 digits)
 * and are NEVER pre-rounded. Shop-specific rounding and display precision apply ONLY at presentation.
 */
object GoldCalculatorEngine {

    private val INTERNAL_MC = MathContext(16, RoundingMode.HALF_EVEN)
    private val HUNDRED = BigDecimal("100")

    data class CalculationStep(
        val title: String,
        val formula: String,
        val value: String,
    )

    data class GoldCalculationInput(
        val jewelleryWeightGrams: BigDecimal,
        val jewelleryTouchPercent: BigDecimal,
        val makerAdditionalTouchPercent: BigDecimal,
        val requiredOutputTouchPercent: BigDecimal,
        val goldRatePerGramInr: BigDecimal,
    )

    data class GoldCalculationResult(
        val calculatedTouchPercent: BigDecimal,
        val fineGoldRequirementGrams: BigDecimal,
        val requiredInputGoldWeightGrams: BigDecimal,
        val goldDifferenceGrams: BigDecimal,
        val estimatedGoldValueInr: BigDecimal,
        val steps: List<CalculationStep>,
        val validationError: String? = null,
    )

    data class MoneyToGoldInput(
        val moneyAmountInr: BigDecimal,
        val goldRatePerGramInr: BigDecimal,
        val purityTouchPercent: BigDecimal,
    )

    data class MoneyToGoldResult(
        val equivalentGoldWeightGrams: BigDecimal,
        val fineGoldEquivalentGrams: BigDecimal,
        val transactionValueInr: BigDecimal,
        val steps: List<CalculationStep>,
        val validationError: String? = null,
    )

    /**
     * Mode A: Gold Calculation
     * - Calculated Touch = Jewellery Purity/Touch + Maker Additional Touch (wastage/ghat)
     * - Fine Gold Requirement = Jewellery Weight * (Calculated Touch / 100)
     * - Required Input Gold Weight = Fine Gold Requirement / (Required Output Touch / 100)
     * - Gold Difference = Required Input Gold Weight - Jewellery Weight
     * - Estimated Gold Value = Fine Gold Requirement * Gold Rate per Gram (24K fine rate)
     */
    fun calculateGold(
        input: GoldCalculationInput,
        displayConfig: DisplayPrecisionConfig = DisplayPrecisionConfig(),
    ): GoldCalculationResult {
        if (input.jewelleryWeightGrams < BigDecimal.ZERO) {
            return emptyGoldResult("Jewellery weight cannot be negative.")
        }
        if (input.jewelleryTouchPercent < BigDecimal.ZERO || input.jewelleryTouchPercent > HUNDRED) {
            return emptyGoldResult("Jewellery purity/touch must be between 0% and 100%.")
        }
        if (input.makerAdditionalTouchPercent < BigDecimal.ZERO || input.makerAdditionalTouchPercent > HUNDRED) {
            return emptyGoldResult("Maker additional touch must be between 0% and 100%.")
        }
        if (input.requiredOutputTouchPercent <= BigDecimal.ZERO || input.requiredOutputTouchPercent > HUNDRED) {
            return emptyGoldResult("Required output touch must be greater than 0% and at most 100%.")
        }
        if (input.goldRatePerGramInr < BigDecimal.ZERO) {
            return emptyGoldResult("Gold rate cannot be negative.")
        }

        val calculatedTouch = input.jewelleryTouchPercent.add(input.makerAdditionalTouchPercent)
        val fineGoldRequirement = input.jewelleryWeightGrams
            .multiply(calculatedTouch, INTERNAL_MC)
            .divide(HUNDRED, INTERNAL_MC)

        val outputTouchFraction = input.requiredOutputTouchPercent.divide(HUNDRED, INTERNAL_MC)
        val requiredInputGoldWeight = fineGoldRequirement.divide(outputTouchFraction, INTERNAL_MC)
        val goldDifference = requiredInputGoldWeight.subtract(input.jewelleryWeightGrams)
        val estimatedGoldValue = fineGoldRequirement.multiply(input.goldRatePerGramInr, INTERNAL_MC)

        val steps = listOf(
            CalculationStep(
                title = "1. Calculated Touch",
                formula = "${formatTouch(input.jewelleryTouchPercent)} + ${formatTouch(input.makerAdditionalTouchPercent)} maker touch",
                value = formatTouch(calculatedTouch),
            ),
            CalculationStep(
                title = "2. Fine Gold Requirement (99.9 / Pure)",
                formula = "${formatGrams(input.jewelleryWeightGrams, displayConfig)} × (${calculatedTouch.stripTrailingZeros().toPlainString()} ÷ 100)",
                value = formatGrams(fineGoldRequirement, displayConfig),
            ),
            CalculationStep(
                title = "3. Required Input Gold at ${formatTouch(input.requiredOutputTouchPercent)}",
                formula = "${formatGrams(fineGoldRequirement, displayConfig)} ÷ (${input.requiredOutputTouchPercent.stripTrailingZeros().toPlainString()} ÷ 100)",
                value = formatGrams(requiredInputGoldWeight, displayConfig),
            ),
            CalculationStep(
                title = "4. Weight Difference (Input − Jewellery)",
                formula = "${formatGrams(requiredInputGoldWeight, displayConfig)} − ${formatGrams(input.jewelleryWeightGrams, displayConfig)}",
                value = formatGrams(goldDifference, displayConfig, includeSign = true),
            ),
            CalculationStep(
                title = "5. Estimated Gold Value",
                formula = "${formatGrams(fineGoldRequirement, displayConfig)} × ${formatInr(input.goldRatePerGramInr, displayConfig)}/g",
                value = formatInr(estimatedGoldValue, displayConfig),
            ),
        )

        return GoldCalculationResult(
            calculatedTouchPercent = calculatedTouch,
            fineGoldRequirementGrams = fineGoldRequirement,
            requiredInputGoldWeightGrams = requiredInputGoldWeight,
            goldDifferenceGrams = goldDifference,
            estimatedGoldValueInr = estimatedGoldValue,
            steps = steps,
            validationError = null,
        )
    }

    /**
     * Mode B: Money to Gold
     * - Fine Gold Equivalent = Money Amount / Gold Rate per Gram (24K fine rate)
     * - Equivalent Gold Weight at Selected Purity = Fine Gold Equivalent / (Purity Touch / 100)
     * - Transaction Value = Money Amount
     */
    fun calculateMoneyToGold(
        input: MoneyToGoldInput,
        displayConfig: DisplayPrecisionConfig = DisplayPrecisionConfig(),
    ): MoneyToGoldResult {
        if (input.moneyAmountInr < BigDecimal.ZERO) {
            return emptyMoneyResult("Money amount cannot be negative.")
        }
        if (input.goldRatePerGramInr <= BigDecimal.ZERO) {
            return emptyMoneyResult("Gold rate per gram must be greater than zero.")
        }
        if (input.purityTouchPercent <= BigDecimal.ZERO || input.purityTouchPercent > HUNDRED) {
            return emptyMoneyResult("Purity/touch must be greater than 0% and at most 100%.")
        }

        val fineGoldEquivalent = input.moneyAmountInr.divide(input.goldRatePerGramInr, INTERNAL_MC)
        val purityFraction = input.purityTouchPercent.divide(HUNDRED, INTERNAL_MC)
        val equivalentGoldWeight = fineGoldEquivalent.divide(purityFraction, INTERNAL_MC)

        val steps = listOf(
            CalculationStep(
                title = "1. Fine Gold Equivalent (24K)",
                formula = "${formatInr(input.moneyAmountInr, displayConfig)} ÷ ${formatInr(input.goldRatePerGramInr, displayConfig)}/g",
                value = formatGrams(fineGoldEquivalent, displayConfig),
            ),
            CalculationStep(
                title = "2. Equivalent Gold Weight at ${formatTouch(input.purityTouchPercent)}",
                formula = "${formatGrams(fineGoldEquivalent, displayConfig)} ÷ (${input.purityTouchPercent.stripTrailingZeros().toPlainString()} ÷ 100)",
                value = formatGrams(equivalentGoldWeight, displayConfig),
            ),
            CalculationStep(
                title = "3. Transaction Value",
                formula = "Exact monetary settlement value",
                value = formatInr(input.moneyAmountInr, displayConfig),
            ),
        )

        return MoneyToGoldResult(
            equivalentGoldWeightGrams = equivalentGoldWeight,
            fineGoldEquivalentGrams = fineGoldEquivalent,
            transactionValueInr = input.moneyAmountInr,
            steps = steps,
            validationError = null,
        )
    }

    fun calculateFineGold(weightGrams: BigDecimal, purityTouchPercent: BigDecimal): BigDecimal {
        if (weightGrams <= BigDecimal.ZERO || purityTouchPercent <= BigDecimal.ZERO) return BigDecimal.ZERO
        return weightGrams.multiply(purityTouchPercent, INTERNAL_MC).divide(HUNDRED, INTERNAL_MC)
    }

    private fun emptyGoldResult(error: String) = GoldCalculationResult(
        calculatedTouchPercent = BigDecimal.ZERO,
        fineGoldRequirementGrams = BigDecimal.ZERO,
        requiredInputGoldWeightGrams = BigDecimal.ZERO,
        goldDifferenceGrams = BigDecimal.ZERO,
        estimatedGoldValueInr = BigDecimal.ZERO,
        steps = emptyList(),
        validationError = error,
    )

    private fun emptyMoneyResult(error: String) = MoneyToGoldResult(
        equivalentGoldWeightGrams = BigDecimal.ZERO,
        fineGoldEquivalentGrams = BigDecimal.ZERO,
        transactionValueInr = BigDecimal.ZERO,
        steps = emptyList(),
        validationError = error,
    )
}
