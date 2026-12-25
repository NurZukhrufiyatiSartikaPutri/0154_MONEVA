package com.example.moneva.data.remote.dto

data class ReportPeriodDto(
    val from: String = "",
    val to: String = ""
)

data class ReportSummaryDto(
    val period: ReportPeriodDto = ReportPeriodDto(),
    val sourceId: String? = null,
    val totalIncome: Double = 0.0,
    val totalExpense: Double = 0.0,
    val netCashflow: Double = 0.0,
    val transactionCount: Int = 0,
    val isEmpty: Boolean = true
)

data class CategoryReportItemDto(
    val categoryId: String,
    val categoryName: String,
    val type: String,
    val totalAmount: Double = 0.0,
    val percentage: Double = 0.0,
    val transactionCount: Int = 0
)

data class ReportByCategoryDto(
    val period: ReportPeriodDto = ReportPeriodDto(),
    val sourceId: String? = null,
    val type: String = "EXPENSE",
    val totalAmount: Double = 0.0,
    val items: List<CategoryReportItemDto> = emptyList(),
    val isEmpty: Boolean = true
)

data class TrendPointDto(
    val period: String = "",
    val totalIncome: Double = 0.0,
    val totalExpense: Double = 0.0,
    val netCashflow: Double = 0.0,
    val transactionCount: Int = 0
)

data class ReportTrendDto(
    val period: ReportPeriodDto = ReportPeriodDto(),
    val groupBy: String = "day",
    val sourceId: String? = null,
    val items: List<TrendPointDto> = emptyList(),
    val isEmpty: Boolean = true
)
