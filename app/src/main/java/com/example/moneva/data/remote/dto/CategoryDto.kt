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

data class CreateCategoryRequest(
    val name: String,
    val type: String
)

data class UpdateCategoryRequest(
    val name: String
)

data class DeleteCategoryResultDto(
    val movedTransactions: Int = 0,
    val movedBudgets: Int = 0
)
