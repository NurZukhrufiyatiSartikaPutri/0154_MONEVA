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
}
