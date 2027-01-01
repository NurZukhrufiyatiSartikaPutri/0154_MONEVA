package com.example.moneva.core.util

import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

object DateFormatter {
    private val idLocale = Locale.forLanguageTag("id-ID")
    private val displayDateFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", idLocale)
    private val displayShortDayFormatter = DateTimeFormatter.ofPattern("d MMM", idLocale)
    private val displayMonthFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", idLocale)
    private val displayShortMonthFormatter = DateTimeFormatter.ofPattern("MMM yy", idLocale)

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

    /**
     * Label ringkas sumbu-X untuk grafik tren.
     */
    fun formatTrendLabel(period: String, groupBy: String): String {
        return try {
            if (groupBy == "month") {
                YearMonth.parse(period.take(7)).format(displayShortMonthFormatter)
            } else {
                LocalDate.parse(period).format(displayShortDayFormatter)
            }
        } catch (_: Exception) {
            period
        }
    }

    fun todayIso(): String = LocalDate.now().toString()

    fun currentMonthIso(): String = YearMonth.now().toString()

    fun shiftMonth(monthIso: String, deltaMonths: Long): String {
        return YearMonth.parse(monthIso.take(7)).plusMonths(deltaMonths).toString()
    }

    fun firstOfMonthIso(monthIso: String): String {
        return YearMonth.parse(monthIso.take(7)).atDay(1).toString()
    }

    fun lastOfMonthIso(monthIso: String): String {
        return YearMonth.parse(monthIso.take(7)).atEndOfMonth().toString()
    }

    fun daysAgoIso(days: Long): String = LocalDate.now().minusDays(days).toString()

    fun isValidIsoDate(value: String): Boolean {
        return try {
            LocalDate.parse(value)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun startOfCurrentYearIso(today: LocalDate = LocalDate.now()): String {
        return LocalDate.of(today.year, 1, 1).toString()
    }

    /**
     * Validasi tanggal real-time: hanya boleh dalam tahun berjalan s.d. hari ini.
     */
    fun isWithinRealtimeCurrentYear(isoDate: String, today: LocalDate = LocalDate.now()): Boolean {
        return realtimeDateValidationError(isoDate, today) == null
    }

    fun realtimeDateValidationError(isoDate: String, today: LocalDate = LocalDate.now()): String? {
        val parsed = try {
            LocalDate.parse(isoDate)
        } catch (_: Exception) {
            return "Tanggal tidak valid (YYYY-MM-DD)"
        }
        val startOfYear = LocalDate.of(today.year, 1, 1)
        if (parsed.isBefore(startOfYear)) {
            return "Tanggal tidak boleh dari tahun sebelumnya (minimal 1 Jan ${today.year})"
        }
        if (parsed.isAfter(today)) {
            return "Tanggal tidak boleh melebihi hari ini (${formatShortDate(today.toString())})"
        }
        return null
    }

    fun epochMillisToIsoDate(millis: Long): String {
        return Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate().toString()
    }

    fun isoDateToEpochMillis(isoDate: String): Long? {
        return try {
            LocalDate.parse(isoDate).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        } catch (_: Exception) {
            null
        }
    }
}
