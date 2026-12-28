package com.example.moneva.core.storage

import android.content.Context
import com.example.moneva.data.remote.dto.ReportByCategoryDto
import com.example.moneva.data.remote.dto.ReportSummaryDto
import com.example.moneva.data.remote.dto.ReportTrendDto
import java.io.File
import java.nio.charset.StandardCharsets

data class SavedReportFile(
    val fileName: String,
    val sizeBytes: Long,
    val lastModifiedMillis: Long
)

/**
 * Penyimpanan file lokal internal (CSV) untuk fitur ekspor & pembacaan ulang laporan keuangan.
 */
class LocalReportStorage(private val baseDir: File) {

    constructor(context: Context) : this(context.filesDir)

    private val reportsDir: File
        get() = File(baseDir, "reports").apply {
            if (!exists()) mkdirs()
        }

    fun saveReportCsv(
        summary: ReportSummaryDto,
        byCategory: ReportByCategoryDto?,
        trend: ReportTrendDto?,
        sourceLabel: String
    ): SavedReportFile {
        val fileName = "laporan_moneva_${summary.period.from}_sd_${summary.period.to}_${System.currentTimeMillis()}.csv"
        val file = File(reportsDir, fileName)
        val csv = buildCsvContent(summary, byCategory, trend, sourceLabel)
        file.writeText(csv, StandardCharsets.UTF_8)
        return SavedReportFile(
            fileName = file.name,
            sizeBytes = file.length(),
            lastModifiedMillis = file.lastModified()
        )
    }

    fun listReportFiles(): List<SavedReportFile> {
        val dir = reportsDir
        return dir.listFiles()
            ?.filter { it.isFile && it.name.endsWith(".csv") }
            ?.sortedByDescending { it.lastModified() }
            ?.map {
                SavedReportFile(
                    fileName = it.name,
                    sizeBytes = it.length(),
                    lastModifiedMillis = it.lastModified()
                )
            }
            .orEmpty()
    }

    fun readReportFile(fileName: String): String {
        val safeFile = resolveSafeFile(fileName)
        require(safeFile.exists() && safeFile.isFile) { "File laporan tidak ditemukan." }
        return safeFile.readText(StandardCharsets.UTF_8)
    }

    fun deleteReportFile(fileName: String): Boolean {
        val safeFile = resolveSafeFile(fileName)
        return if (safeFile.exists()) safeFile.delete() else false
    }

    private fun resolveSafeFile(fileName: String): File {
        require(
            fileName.isNotBlank() &&
                !fileName.contains("/") &&
                !fileName.contains("\\") &&
                !fileName.contains("..")
        ) { "Nama file laporan tidak valid." }
        return File(reportsDir, fileName)
    }

    private fun buildCsvContent(
        summary: ReportSummaryDto,
        byCategory: ReportByCategoryDto?,
        trend: ReportTrendDto?,
        sourceLabel: String
    ): String {
        fun esc(value: String): String {
            return if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
                "\"${value.replace("\"", "\"\"")}\""
            } else {
                value
            }
        }

        return buildString {
            appendLine("Ringkasan Arus Kas MONEVA")
            appendLine("Periode,${summary.period.from} s.d. ${summary.period.to}")
            appendLine("Sumber Uang,${esc(sourceLabel)}")
            appendLine("Jumlah Transaksi,${summary.transactionCount}")
            appendLine("Total Pemasukan,${summary.totalIncome}")
            appendLine("Total Pengeluaran,${summary.totalExpense}")
            appendLine("Arus Kas Bersih,${summary.netCashflow}")
            appendLine()

            if (byCategory != null && byCategory.items.isNotEmpty()) {
                appendLine("Distribusi per Kategori (${byCategory.type})")
                appendLine("Kategori,Nominal,Persentase (%)")
                byCategory.items.forEach { item ->
                    appendLine("${esc(item.categoryName)},${item.totalAmount},${item.percentage}")
                }
                appendLine()
            }

            if (trend != null && trend.items.isNotEmpty()) {
                appendLine("Tren Pemasukan & Pengeluaran (${trend.groupBy})")
                appendLine("Periode,Pemasukan,Pengeluaran,Selisih")
                trend.items.forEach { point ->
                    appendLine("${point.period},${point.totalIncome},${point.totalExpense},${point.netCashflow}")
                }
            }
        }
    }
}
