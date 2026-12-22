package com.example.moneva.core.util

import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

object DateFormatter {
    private val idLocale = Locale.forLanguageTag("id-ID")
    private val displayDateFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", idLocale)
    private val displayMonthFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", idLocale)

    /**
     * Format tanggal 'YYYY-MM-DD' menjadi '22 Des 2026'.
     */
    fun formatShortDate(isoDate: String): String {
        return try {
            LocalDate.parse(isoDate).format(displayDateFormatter)
        } catch (_: Exception) {
            isoDate
        }
    }

    /**
     * Format bulan 'YYYY-MM' menjadi 'Desember 2026'.
     */
    fun formatMonthYear(isoMonth: String): String {
        return try {
            val normalized = if (isoMonth.length >= 7) isoMonth.substring(0, 7) else isoMonth
            val formatted = YearMonth.parse(normalized).format(displayMonthFormatter)
            formatted.replaceFirstChar { it.titlecase(idLocale) }
        } catch (_: Exception) {
            isoMonth
        }
    }
}
