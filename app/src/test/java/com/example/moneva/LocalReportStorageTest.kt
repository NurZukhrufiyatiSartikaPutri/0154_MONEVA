package com.example.moneva

import com.example.moneva.core.storage.LocalReportStorage
import com.example.moneva.data.remote.dto.CategoryReportItemDto
import com.example.moneva.data.remote.dto.ReportByCategoryDto
import com.example.moneva.data.remote.dto.ReportPeriodDto
import com.example.moneva.data.remote.dto.ReportSummaryDto
import com.example.moneva.data.remote.dto.ReportTrendDto
import com.example.moneva.data.remote.dto.TrendPointDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class LocalReportStorageTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun saveListReadAndDeleteReportCsv_worksEndToEnd() {
        val storage = LocalReportStorage(tempFolder.newFolder("files"))
        val period = ReportPeriodDto(from = "2026-12-01", to = "2026-12-31")
        val summary = ReportSummaryDto(
            period = period,
            totalIncome = 5000000.0,
            totalExpense = 1250000.0,
            netCashflow = 3750000.0,
            transactionCount = 4,
            isEmpty = false
        )
        val byCategory = ReportByCategoryDto(
            period = period,
            type = "EXPENSE",
            totalAmount = 1250000.0,
            items = listOf(
                CategoryReportItemDto("c1", "Makanan & Minuman", "EXPENSE", 1250000.0, 100.0, 2)
            ),
            isEmpty = false
        )
        val trend = ReportTrendDto(
            period = period,
            groupBy = "day",
            items = listOf(
                TrendPointDto("2026-12-28", 5000000.0, 1250000.0, 3750000.0, 4)
            ),
            isEmpty = false
        )

        val saved = storage.saveReportCsv(summary, byCategory, trend, "Semua Sumber Uang")
        assertTrue(saved.fileName.endsWith(".csv"))
        assertTrue(saved.sizeBytes > 0)

        val listed = storage.listReportFiles()
        assertEquals(1, listed.size)
        assertEquals(saved.fileName, listed[0].fileName)

        val content = storage.readReportFile(saved.fileName)
        assertTrue(content.contains("Ringkasan Arus Kas MONEVA"))
        assertTrue(content.contains("Makanan & Minuman"))
        assertTrue(content.contains("2026-12-28"))

        assertTrue(storage.deleteReportFile(saved.fileName))
        assertTrue(storage.listReportFiles().isEmpty())
    }

    @Test(expected = IllegalArgumentException::class)
    fun readReportFile_rejectsPathTraversal() {
        val storage = LocalReportStorage(tempFolder.newFolder("files_sec"))
        storage.readReportFile("../secret.csv")
    }

    @Test
    fun parseCsvReport_parsesSummaryCategoriesAndTrendAccurately() {
        val storage = LocalReportStorage(tempFolder.newFolder("files_parse"))
        val period = ReportPeriodDto(from = "2026-12-01", to = "2026-12-31")
        val summary = ReportSummaryDto(
            period = period,
            totalIncome = 350000.0,
            totalExpense = 322500.0,
            netCashflow = 27500.0,
            transactionCount = 4,
            isEmpty = false
        )
        val byCategory = ReportByCategoryDto(
            period = period,
            type = "EXPENSE",
            totalAmount = 322500.0,
            items = listOf(
                CategoryReportItemDto("c1", "Makan, Minum & Kopi", "EXPENSE", 250000.0, 77.52, 2),
                CategoryReportItemDto("c2", "Biaya Admin", "EXPENSE", 2500.0, 0.78, 1)
            ),
            isEmpty = false
        )
        val trend = ReportTrendDto(
            period = period,
            groupBy = "day",
            items = listOf(
                TrendPointDto("2026-12-30", 0.0, 320000.0, -320000.0, 3),
                TrendPointDto("2026-12-31", 350000.0, 2500.0, 347500.0, 1)
            ),
            isEmpty = false
        )

        val saved = storage.saveReportCsv(summary, byCategory, trend, "Semua Sumber Uang")
        val parsed = LocalReportStorage.parseCsvReport(storage.readReportFile(saved.fileName))!!

        assertEquals("2026-12-01 s.d. 2026-12-31", parsed.periodRaw)
        assertEquals("Semua Sumber Uang", parsed.sourceLabel)
        assertEquals(4, parsed.transactionCount)
        assertEquals(350000.0, parsed.totalIncome, 0.001)
        assertEquals(322500.0, parsed.totalExpense, 0.001)
        assertEquals(27500.0, parsed.netCashflow, 0.001)
        assertEquals("EXPENSE", parsed.categoryType)
        assertEquals(2, parsed.categories.size)
        assertEquals("Makan, Minum & Kopi", parsed.categories[0].name)
        assertEquals(77.52, parsed.categories[0].percentage, 0.001)
        assertEquals("day", parsed.trendGroupBy)
        assertEquals(2, parsed.trends.size)
        assertEquals("2026-12-31", parsed.trends[1].period)
        assertEquals("2026-12-01 s.d. 2026-12-31", LocalReportStorage.formatFriendlyPeriodFromFileName(saved.fileName))
    }
}
