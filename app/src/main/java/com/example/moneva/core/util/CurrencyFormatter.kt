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

    /**
     * Mengubah teks nominal menjadi Double (mendukung input polos maupun format lokal dengan titik/koma).
     * Mengembalikan null jika kosong atau tidak valid.
     */
    fun parseAmount(input: String): Double? {
        val cleaned = input.trim()
            .replace("Rp", "", ignoreCase = true)
            .replace("rp", "", ignoreCase = true)
            .replace(" ", "")
        if (cleaned.isEmpty()) return null

        val normalized = when {
            cleaned.contains(',') && cleaned.contains('.') -> {
                // Contoh: 1.500.000,50 -> 1500000.50
                cleaned.replace(".", "").replace(",", ".")
            }
            cleaned.contains(',') -> {
                // Contoh: 12500,50 -> 12500.50
                cleaned.replace(",", ".")
            }
            cleaned.count { it == '.' } > 1 -> {
                // Contoh: 1.500.000 -> 1500000
                cleaned.replace(".", "")
            }
            cleaned.contains('.') -> {
                // Bedakan pemisah ribuan (1.500) vs desimal (12.50)
                val afterDot = cleaned.substringAfterLast('.')
                if (afterDot.length == 3 && !cleaned.startsWith("0.")) {
                    cleaned.replace(".", "")
                } else {
                    cleaned
                }
            }
            else -> cleaned
        }

        val value = normalized.toDoubleOrNull() ?: return null
        return if (value.isFinite()) value else null
    }

    fun formatInputNumber(amount: Double): String {
        val hasFraction = abs(amount - amount.toLong()) > 0.001
        return if (hasFraction) {
            String.format(Locale.US, "%.2f", amount).trimEnd('0').trimEnd('.')
        } else {
            amount.toLong().toString()
        }
    }

    /**
     * Menyaring input nominal secara real-time: hanya angka, titik, dan koma yang diizinkan.
     */
    fun sanitizeMoneyInput(input: String): String =
        input.filter { it.isDigit() || it == '.' || it == ',' }

    /**
     * Menyaring input bilangan bulat secara real-time (mis. persentase ambang anggaran).
     */
    fun sanitizeIntegerInput(input: String, maxLength: Int = 3): String =
        input.filter { it.isDigit() }.take(maxLength)
}
