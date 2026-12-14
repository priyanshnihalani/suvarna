package com.example.domain

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class ShopRoundingMode(val label: String, val javaMode: RoundingMode) {
    HALF_UP("Standard (Half Up)", RoundingMode.HALF_UP),
    UP("Always Round Up", RoundingMode.UP),
    DOWN("Truncate (Down)", RoundingMode.DOWN),
    HALF_EVEN("Bankers (Half Even)", RoundingMode.HALF_EVEN);

    companion object {
        fun fromRaw(raw: String?): ShopRoundingMode =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: HALF_UP
    }
}

data class DisplayPrecisionConfig(
    val weightDecimals: Int = 3,
    val currencyDecimals: Int = 2,
    val roundingMode: ShopRoundingMode = ShopRoundingMode.HALF_UP,
)

fun String?.toSafeBigDecimal(default: BigDecimal = BigDecimal.ZERO): BigDecimal {
    if (this.isNullOrBlank()) return default
    val cleaned = trim().replace(",", "").replace("₹", "").replace(" ", "")
    return cleaned.toBigDecimalOrNull() ?: default
}

fun BigDecimal.toCanonicalString(maxScale: Int = 6): String {
    val stripped = this.setScale(maxScale, RoundingMode.HALF_UP).stripTrailingZeros()
    val plain = if (stripped.compareTo(BigDecimal.ZERO) == 0) "0" else stripped.toPlainString()
    return plain
}

/**
 * Formats an exact BigDecimal amount into Indian Rupee notation (e.g. ₹1,24,500.00)
 * using the shop's configured decimal precision and rounding mode.
 */
fun formatInr(
    value: BigDecimal,
    config: DisplayPrecisionConfig = DisplayPrecisionConfig(),
    includeSign: Boolean = false,
): String {
    val scaled = value.setScale(config.currencyDecimals.coerceIn(0, 2), config.roundingMode.javaMode)
    val isNegative = scaled < BigDecimal.ZERO
    val absStr = scaled.abs().toPlainString()
    val parts = absStr.split('.')
    val intPart = formatIndianGrouping(parts[0])
    val decPart = if (parts.size > 1 && config.currencyDecimals > 0) ".${parts[1]}" else ""
    val prefix = when {
        isNegative -> "-₹"
        includeSign && scaled > BigDecimal.ZERO -> "+₹"
        else -> "₹"
    }
    return "$prefix$intPart$decPart"
}

private fun formatIndianGrouping(digits: String): String {
    if (digits.length <= 3) return digits
    val lastThree = digits.takeLast(3)
    val remaining = digits.dropLast(3)
    val grouped = StringBuilder()
    var i = remaining.length
    while (i > 0) {
        val start = (i - 2).coerceAtLeast(0)
        if (grouped.isNotEmpty()) grouped.insert(0, ',')
        grouped.insert(0, remaining.substring(start, i))
        i = start
    }
    return "$grouped,$lastThree"
}

fun formatGrams(
    value: BigDecimal,
    config: DisplayPrecisionConfig = DisplayPrecisionConfig(),
    includeSign: Boolean = false,
): String {
    val scaled = value.setScale(config.weightDecimals.coerceIn(2, 4), config.roundingMode.javaMode)
    val prefix = if (includeSign && scaled > BigDecimal.ZERO) "+" else ""
    return "$prefix${scaled.toPlainString()} g"
}

fun formatTouch(value: BigDecimal, decimals: Int = 2): String {
    val scaled = value.setScale(decimals, RoundingMode.HALF_UP)
    return "${scaled.toPlainString()}%"
}

fun formatDateShort(millis: Long): String {
    if (millis <= 0L) return "Today"
    return SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(millis))
}

fun formatDateHeader(millis: Long = System.currentTimeMillis()): String {
    return SimpleDateFormat("EEEE, dd MMMM yyyy", Locale.getDefault()).format(Date(millis))
}

fun formatTimeShort(millis: Long): String {
    if (millis <= 0L) return ""
    return SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date(millis))
}

fun generateReferenceCode(prefix: String): String {
    val stamp = SimpleDateFormat("yyMMddHHmmss", Locale.US).format(Date())
    return "$prefix-$stamp"
}
