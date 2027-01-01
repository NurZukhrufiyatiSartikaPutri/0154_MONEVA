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

data class ParsedCsvCategory(
    val name: String,
    val amount: Double,
    val percentage: Double
)

data class ParsedCsvTrend(
    val period: String,
    val income: Double,
    val expense: Double,
    val netCashflow: Double
)

data class ParsedCsvReport(
    val periodRaw: String,
    val sourceLabel: String,
    val transactionCount: Int,
    val totalIncome: Double,
    val totalExpense: Double,
    val netCashflow: Double,
    val categoryType: String?,
    val categories: List<ParsedCsvCategory>,
    val trendGroupBy: String?,
    val trends: List<ParsedCsvTrend>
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

    companion object {
        private val FILE_PERIOD_REGEX = Regex("""laporan_moneva_(\d{4}-\d{2}-\d{2})_sd_(\d{4}-\d{2}-\d{2})_""")
        private val CATEGORY_HEADER_REGEX = Regex("""Distribusi per Kategori \(([^)]+)\)""")
        private val TREND_HEADER_REGEX = Regex("""Tren Pemasukan & Pengeluaran \(([^)]+)\)""")

        /**
         * Mengekstrak pasangan tanggal (from, to) dari nama file laporan untuk judul yang ramah dibaca.
         */
        fun extractPeriodFromFileName(fileName: String): Pair<String, String>? {
            val match = FILE_PERIOD_REGEX.find(fileName) ?: return null
            return match.groupValues[1] to match.groupValues[2]
        }

        fun formatFriendlyPeriodFromFileName(fileName: String): String? {
            val (from, to) = extractPeriodFromFileName(fileName) ?: return null
            return "$from s.d. $to"
        }

        /**
         * Parser baris CSV RFC 4180 (mendukung teks berkoma di dalam tanda kutip dan escape "").
         */
        fun parseCsvLine(line: String): List<String> {
            val fields = mutableListOf<String>()
            val current = StringBuilder()
            var inQuotes = false
            var i = 0
            while (i < line.length) {
                val ch = line[i]
                when {
                    ch == '"' && inQuotes && i + 1 < line.length && line[i + 1] == '"' -> {
                        current.append('"')
                        i++
                    }
                    ch == '"' -> inQuotes = !inQuotes
                    ch == ',' && !inQuotes -> {
                        fields.add(current.toString())
                        current.setLength(0)
                    }
                    else -> current.append(ch)
                }
                i++
            }
            fields.add(current.toString())
            return fields
        }

        /**
         * Mengubah isi file CSV hasil buildCsvContent() menjadi struktur terformat untuk pratinjau rapi.
         * Mengembalikan null jika format tidak dikenali agar UI dapat beralih ke tampilan teks mentah.
         */
        fun parseCsvReport(content: String): ParsedCsvReport? {
            val lines = content.replace("\r\n", "\n").split("\n").map { it.trim() }
            if (lines.none { it.startsWith("Ringkasan Arus Kas MONEVA") }) return null

            var periodRaw = ""
            var sourceLabel = ""
            var transactionCount = 0
            var totalIncome = 0.0
            var totalExpense = 0.0
            var netCashflow = 0.0
            var categoryType: String? = null
            val categories = mutableListOf<ParsedCsvCategory>()
            var trendGroupBy: String? = null
            val trends = mutableListOf<ParsedCsvTrend>()

            var section = "SUMMARY"
            for (line in lines) {
                if (line.isBlank()) continue
                if (line.startsWith("Ringkasan Arus Kas MONEVA")) {
                    section = "SUMMARY"
                    continue
                }
                CATEGORY_HEADER_REGEX.find(line)?.let { match ->
                    categoryType = match.groupValues[1]
                    section = "CATEGORY"
                    continue
                }
                TREND_HEADER_REGEX.find(line)?.let { match ->
                    trendGroupBy = match.groupValues[1]
                    section = "TREND"
                    continue
                }

                val cols = parseCsvLine(line)
                when (section) {
                    "SUMMARY" -> if (cols.size >= 2) {
                        when (cols[0]) {
                            "Periode" -> periodRaw = cols[1]
                            "Sumber Uang" -> sourceLabel = cols[1]
                            "Jumlah Transaksi" -> transactionCount = cols[1].toIntOrNull() ?: 0
                            "Total Pemasukan" -> totalIncome = cols[1].toDoubleOrNull() ?: 0.0
                            "Total Pengeluaran" -> totalExpense = cols[1].toDoubleOrNull() ?: 0.0
                            "Arus Kas Bersih" -> netCashflow = cols[1].toDoubleOrNull() ?: 0.0
                        }
                    }
                    "CATEGORY" -> {
                        if (cols.size >= 3 && cols[0] != "Kategori") {
                            val amt = cols[1].toDoubleOrNull() ?: continue
                            val pct = cols[2].toDoubleOrNull() ?: 0.0
                            categories.add(ParsedCsvCategory(cols[0], amt, pct))
                        }
                    }
                    "TREND" -> {
                        if (cols.size >= 4 && cols[0] != "Periode") {
                            val inc = cols[1].toDoubleOrNull() ?: continue
                            val exp = cols[2].toDoubleOrNull() ?: 0.0
                            val net = cols[3].toDoubleOrNull() ?: (inc - exp)
                            trends.add(ParsedCsvTrend(cols[0], inc, exp, net))
                        }
                    }
                }
            }

            if (periodRaw.isBlank()) return null
            return ParsedCsvReport(
                periodRaw = periodRaw,
                sourceLabel = sourceLabel.ifBlank { "Semua Sumber Uang" },
                transactionCount = transactionCount,
                totalIncome = totalIncome,
                totalExpense = totalExpense,
                netCashflow = netCashflow,
                categoryType = categoryType,
                categories = categories,
                trendGroupBy = trendGroupBy,
                trends = trends
            )
        }
    }
}
