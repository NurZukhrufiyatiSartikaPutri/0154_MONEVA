package com.example.moneva

import com.example.moneva.core.util.CurrencyFormatter
import com.example.moneva.core.util.DateFormatter
import org.junit.Assert.assertEquals
import org.junit.Test

class FormatterUnitTest {

    @Test
    fun formatRupiah_handlesZeroPositiveNegativeAndDecimals() {
        assertEquals("Rp0", CurrencyFormatter.formatRupiah(0.0))
        assertEquals("Rp1.500.000", CurrencyFormatter.formatRupiah(1_500_000.0))
        assertEquals("-Rp50.000", CurrencyFormatter.formatRupiah(-50_000.0))
        assertEquals("Rp12.500,5", CurrencyFormatter.formatRupiah(12_500.5))
    }

    @Test
    fun dateFormatter_formatsIndonesianDateAndMonth() {
        assertEquals("22 Des 2026", DateFormatter.formatShortDate("2026-12-22"))
        assertEquals("Desember 2026", DateFormatter.formatMonthYear("2026-12"))
        assertEquals("invalid", DateFormatter.formatShortDate("invalid"))
    }
}
