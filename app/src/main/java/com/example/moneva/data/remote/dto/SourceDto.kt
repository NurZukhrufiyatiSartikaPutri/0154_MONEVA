package com.example.moneva.data.remote.dto

data class SourcesListDataDto(
    val sources: List<MoneySourceDto> = emptyList(),
    val totalBalance: Double = 0.0
)

data class CreateSourceRequest(
    val name: String,
    val type: String,
    val initialBalance: Double = 0.0
)

data class UpdateSourceRequest(
    val name: String? = null,
    val type: String? = null,
    val initialBalance: Double? = null,
    val isActive: Boolean? = null
)

data class DeleteSourceResultDto(
    val action: String = "" // DELETED atau ARCHIVED
)
