package com.example.expensetracker.ui.util

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs

data class CurrencyOption(
    val code: String,
    val symbol: String,
    val label: String,
    val useIndianGrouping: Boolean = false
)

object CurrencyFormatter {

    val supportedCurrencies = listOf(
        CurrencyOption("INR", "₹", "Indian Rupee (₹)", useIndianGrouping = true),
        CurrencyOption("USD", "$", "US Dollar ($)"),
        CurrencyOption("EUR", "€", "Euro (€)"),
        CurrencyOption("GBP", "£", "British Pound (£)"),
        CurrencyOption("JPY", "¥", "Japanese Yen (¥)"),
        CurrencyOption("AUD", "A$", "Australian Dollar (A$)"),
        CurrencyOption("CAD", "C$", "Canadian Dollar (C$)")
    )

    fun optionFor(code: String): CurrencyOption =
        supportedCurrencies.firstOrNull { it.code.equals(code, ignoreCase = true) }
            ?: supportedCurrencies.first()

    fun symbolFor(code: String): String = optionFor(code).symbol

    /**
     * Formats an amount with currency symbol, hiding .00 for whole values and showing
     * two decimal places when fractional (e.g. ₹1,25,000 or ₹199.50).
     */
    fun format(
        amount: Double,
        currencyCode: String = "INR",
        showSign: Boolean = false
    ): String {
        val option = optionFor(currencyCode)
        val safeAmount = if (amount.isFinite()) amount else 0.0
        val rounded = BigDecimal.valueOf(safeAmount).setScale(2, RoundingMode.HALF_UP)
        val isNegative = rounded.compareTo(BigDecimal.ZERO) < 0
        val absValue = rounded.abs()
        val hasFraction = absValue.remainder(BigDecimal.ONE).compareTo(BigDecimal.ZERO) != 0

        val formattedNumber = if (option.useIndianGrouping) {
            formatIndianGrouping(absValue, hasFraction)
        } else {
            val symbols = DecimalFormatSymbols(Locale.US)
            val pattern = if (hasFraction) "#,##0.00" else "#,##0"
            DecimalFormat(pattern, symbols).format(absValue)
        }

        val prefix = when {
            isNegative -> "-${option.symbol}"
            showSign && rounded.compareTo(BigDecimal.ZERO) > 0 -> "+${option.symbol}"
            else -> option.symbol
        }
        return "$prefix$formattedNumber"
    }

    /**
     * Formats a plain number suitable for pre-filling Edit text fields (e.g. 100.0 -> "100", 12.5 -> "12.50").
     */
    fun formatForInput(amount: Double): String {
        if (!amount.isFinite() || amount == 0.0) return ""
        val rounded = BigDecimal.valueOf(abs(amount)).setScale(2, RoundingMode.HALF_UP)
        return if (rounded.remainder(BigDecimal.ONE).compareTo(BigDecimal.ZERO) == 0) {
            rounded.toBigInteger().toString()
        } else {
            rounded.toPlainString()
        }
    }

    /**
     * Formats compact amounts for chart axes (e.g. 1.2k, 4.5L for INR, 2.3M for USD).
     */
    fun formatCompact(amount: Double, currencyCode: String = "INR"): String {
        val option = optionFor(currencyCode)
        val absVal = abs(amount)
        val sign = if (amount < 0) "-" else ""
        val body = when {
            option.useIndianGrouping && absVal >= 10_000_000 -> trimCompact(absVal / 10_000_000, "Cr")
            option.useIndianGrouping && absVal >= 100_000 -> trimCompact(absVal / 100_000, "L")
            !option.useIndianGrouping && absVal >= 1_000_000 -> trimCompact(absVal / 1_000_000, "M")
            absVal >= 1_000 -> trimCompact(absVal / 1_000, "k")
            else -> absVal.toInt().toString()
        }
        return "$sign${option.symbol}$body"
    }

    private fun trimCompact(value: Double, suffix: String): String {
        val formatted = String.format(Locale.US, "%.1f", value)
        return (if (formatted.endsWith(".0")) formatted.dropLast(2) else formatted) + suffix
    }

    private fun formatIndianGrouping(absValue: BigDecimal, hasFraction: Boolean): String {
        val plain = if (hasFraction) {
            absValue.setScale(2, RoundingMode.HALF_UP).toPlainString()
        } else {
            absValue.toBigInteger().toString()
        }
        val dotIndex = plain.indexOf('.')
        val integerPart = if (dotIndex >= 0) plain.substring(0, dotIndex) else plain
        val decimalPart = if (dotIndex >= 0) plain.substring(dotIndex) else ""

        if (integerPart.length <= 3) {
            return integerPart + decimalPart
        }

        val lastThree = integerPart.takeLast(3)
        val rest = integerPart.dropLast(3)
        val groupedRest = rest.reversed().chunked(2).joinToString(",").reversed()
        return "$groupedRest,$lastThree$decimalPart"
    }
}
