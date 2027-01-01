package com.example.moneva

import com.example.moneva.core.util.CurrencyFormatter
import com.example.moneva.core.util.DateFormatter
import com.example.moneva.core.util.PasswordValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class FormatterUnitTest {

    @Test
    fun formatRupiah_handlesZeroPositiveNegativeAndDecimals() {
        assertEquals("Rp0", CurrencyFormatter.formatRupiah(0.0))
        assertEquals("Rp1.500.000", CurrencyFormatter.formatRupiah(1_500_000.0))
        assertEquals("-Rp50.000", CurrencyFormatter.formatRupiah(-50_000.0))
        assertEquals("Rp12.500,5", CurrencyFormatter.formatRupiah(12_500.5))
    }

    @Test
    fun parseAmount_handlesPlainAndFormattedInputs() {
        assertEquals(1500000.0, CurrencyFormatter.parseAmount("1500000")!!, 0.001)
        assertEquals(1500000.0, CurrencyFormatter.parseAmount("1.500.000")!!, 0.001)
        assertEquals(1500000.5, CurrencyFormatter.parseAmount("Rp 1.500.000,50")!!, 0.001)
        assertEquals(12500.5, CurrencyFormatter.parseAmount("12500,5")!!, 0.001)
        assertEquals(12.5, CurrencyFormatter.parseAmount("12.5")!!, 0.001)
        assertNull(CurrencyFormatter.parseAmount(""))
        assertNull(CurrencyFormatter.parseAmount("abc"))
    }

    @Test
    fun dateFormatter_formatsIndonesianDateAndMonth() {
        assertEquals("22 Des 2026", DateFormatter.formatShortDate("2026-12-22"))
        assertEquals("Desember 2026", DateFormatter.formatMonthYear("2026-12"))
        assertEquals("invalid", DateFormatter.formatShortDate("invalid"))
        assertTrue(DateFormatter.isValidIsoDate("2026-12-24"))
        assertFalse(DateFormatter.isValidIsoDate("2026-02-30"))
        assertEquals("2027-01", DateFormatter.shiftMonth("2026-12", 1))
        assertEquals("2026-11", DateFormatter.shiftMonth("2026-12", -1))
        assertEquals("2026-12-01", DateFormatter.firstOfMonthIso("2026-12"))
        assertEquals("2026-12-31", DateFormatter.lastOfMonthIso("2026-12"))
        assertEquals("25 Des", DateFormatter.formatTrendLabel("2026-12-25", "day"))
    }

    @Test
    fun formatInputNumber_formatsIntegerAndDecimalWithoutTrailingZeros() {
        assertEquals("150000", CurrencyFormatter.formatInputNumber(150_000.0))
        assertEquals("12500.5", CurrencyFormatter.formatInputNumber(12_500.50))
        assertEquals("0", CurrencyFormatter.formatInputNumber(0.0))
    }

    @Test
    fun dateFormatter_handlesMonthStartTrendLabelsAndEpochRoundTrip() {
        assertEquals("Desember 2026", DateFormatter.formatMonthYear("2026-12-01"))
        val monthLabel = DateFormatter.formatTrendLabel("2026-12", "month")
        assertTrue(monthLabel.contains("26"))
        assertEquals("21 Des", DateFormatter.formatTrendLabel("2026-12-21", "week"))

        val millis = DateFormatter.isoDateToEpochMillis("2026-12-28")
        assertEquals("2026-12-28", DateFormatter.epochMillisToIsoDate(millis!!))
        assertNull(DateFormatter.isoDateToEpochMillis("bukan-tanggal"))
    }

    @Test
    fun sanitizeMoneyInput_removesLettersSymbolsAndSpaces() {
        assertEquals("150000", CurrencyFormatter.sanitizeMoneyInput("150abc000"))
        assertEquals("1.500.000,50", CurrencyFormatter.sanitizeMoneyInput("Rp 1.500.000,50!"))
        assertEquals("50000", CurrencyFormatter.sanitizeMoneyInput("-50000"))
        assertEquals("", CurrencyFormatter.sanitizeMoneyInput("abc@#$"))
    }

    @Test
    fun sanitizeIntegerInput_keepsDigitsOnlyWithinMaxLength() {
        assertEquals("80", CurrencyFormatter.sanitizeIntegerInput("80%"))
        assertEquals("100", CurrencyFormatter.sanitizeIntegerInput("10099", maxLength = 3))
        assertEquals("45", CurrencyFormatter.sanitizeIntegerInput("a4.5b"))
        assertEquals("", CurrencyFormatter.sanitizeIntegerInput("abc%"))
    }

    @Test
    fun realtimeDateValidation_blocksPreviousYearAndFutureOnNewYearsDay() {
        val today = LocalDate.of(2027, 1, 1)
        assertEquals("2027-01-01", DateFormatter.startOfCurrentYearIso(today))
        assertTrue(DateFormatter.isWithinRealtimeCurrentYear("2027-01-01", today))
        assertNull(DateFormatter.realtimeDateValidationError("2027-01-01", today))

        assertFalse(DateFormatter.isWithinRealtimeCurrentYear("2026-12-31", today))
        assertTrue(DateFormatter.realtimeDateValidationError("2026-12-31", today)!!.contains("2027"))

        assertFalse(DateFormatter.isWithinRealtimeCurrentYear("2027-01-02", today))
        assertTrue(DateFormatter.realtimeDateValidationError("2027-01-02", today)!!.contains("hari ini"))

        assertFalse(DateFormatter.isWithinRealtimeCurrentYear("2028-01-01", today))
        assertTrue(DateFormatter.realtimeDateValidationError("2028-01-01", today)!!.contains("hari ini"))
    }

    @Test
    fun realtimeDateValidation_allowsCurrentYearUpToToday() {
        val today = LocalDate.of(2027, 1, 15)
        assertNull(DateFormatter.realtimeDateValidationError("2027-01-01", today))
        assertNull(DateFormatter.realtimeDateValidationError("2027-01-15", today))
        assertFalse(DateFormatter.isWithinRealtimeCurrentYear("2027-01-16", today))
        assertFalse(DateFormatter.isWithinRealtimeCurrentYear("2026-12-31", today))
    }

    @Test
    fun realtimeDateValidation_rejectsMalformedIsoDate() {
        val today = LocalDate.of(2027, 1, 15)
        assertEquals(
            "Tanggal tidak valid (YYYY-MM-DD)",
            DateFormatter.realtimeDateValidationError("2027-02-30", today)
        )
    }

    @Test
    fun passwordValidator_requiresSpecialCharacterOrSpaceWithAlphanumeric() {
        assertTrue(PasswordValidator.validate("rahasia123")!!.contains("karakter khusus"))
        assertTrue(PasswordValidator.validate("abcdefgh")!!.contains("karakter khusus"))
        assertTrue(PasswordValidator.validate("@@@@@@@@")!!.contains("mengombinasikan"))
        assertTrue(PasswordValidator.validate("ab@1")!!.contains("minimal 8"))
        assertNull(PasswordValidator.validate("Moneva@2027"))
        assertNull(PasswordValidator.validate("rahasia_123"))
        assertNull(PasswordValidator.validate("sandi baru1"))
    }
}
