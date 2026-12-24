package com.example.moneva.data.remote.dto

data class CategoriesListDataDto(
    val categories: List<CategoryDto> = emptyList()
)

data class CategoryDto(
    val id: String,
    val name: String,
    val type: String, // INCOME, EXPENSE
    val isDefault: Boolean = false,
    val createdAt: String? = null
)
