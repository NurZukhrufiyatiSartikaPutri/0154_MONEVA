package com.example.moneva.core.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs

object CurrencyFormatter {
    private val indonesianSymbols = DecimalFormatSymbols(Locale.forLanguageTag("id-ID")).apply {
        groupingSeparator = '.'
        decimalSeparator = ','
    }

    private val integerFormatter = DecimalFormat("#,##0", indonesianSymbols)
    private val decimalFormatter = DecimalFormat("#,##0.##", indonesianSymbols)

    /**
     * Format nominal ke Rupiah sesuai SRS 4.1 (contoh: Rp1.500.000, Rp0, -Rp50.000).
     */
    fun formatRupiah(amount: Double): String {
        val isNegative = amount < 0
        val absolute = abs(amount)
        val hasFraction = abs(absolute - absolute.toLong()) > 0.001
        val formattedNumber = if (hasFraction) {
            decimalFormatter.format(absolute)
        } else {
            integerFormatter.format(absolute.toLong())
        }
        return if (isNegative) "-Rp$formattedNumber" else "Rp$formattedNumber"
    }
}
