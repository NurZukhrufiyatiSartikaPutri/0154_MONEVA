package com.example.moneva.data.remote

import com.example.moneva.data.remote.dto.ApiResponse
import com.example.moneva.data.remote.dto.BudgetDto
import com.example.moneva.data.remote.dto.BudgetsListDataDto
import com.example.moneva.data.remote.dto.CategoriesListDataDto
import com.example.moneva.data.remote.dto.CategoryDto
import com.example.moneva.data.remote.dto.ChangePasswordRequest
import com.example.moneva.data.remote.dto.ContributionMutationDataDto
import com.example.moneva.data.remote.dto.CreateBudgetRequest
import com.example.moneva.data.remote.dto.CreateCategoryRequest
import com.example.moneva.data.remote.dto.CreateContributionRequest
import com.example.moneva.data.remote.dto.CreateSavingsGoalRequest
import com.example.moneva.data.remote.dto.CreateSourceRequest
import com.example.moneva.data.remote.dto.CreateTransactionRequest
import com.example.moneva.data.remote.dto.CreateTransferRequest
import com.example.moneva.data.remote.dto.DashboardDto
import com.example.moneva.data.remote.dto.DeleteCategoryResultDto
import com.example.moneva.data.remote.dto.DeleteSourceResultDto
import com.example.moneva.data.remote.dto.LoginRequest
import com.example.moneva.data.remote.dto.LoginResponseData
import com.example.moneva.data.remote.dto.MoneySourceDto
import com.example.moneva.data.remote.dto.PaginatedApiResponse
import com.example.moneva.data.remote.dto.RefreshTokenRequest
import com.example.moneva.data.remote.dto.RegisterRequest
import com.example.moneva.data.remote.dto.RegisterResponseData
import com.example.moneva.data.remote.dto.ReportByCategoryDto
import com.example.moneva.data.remote.dto.ReportSummaryDto
import com.example.moneva.data.remote.dto.ReportTrendDto
import com.example.moneva.data.remote.dto.SavingsGoalDetailDto
import com.example.moneva.data.remote.dto.SavingsGoalDto
import com.example.moneva.data.remote.dto.SavingsGoalsListDataDto
import com.example.moneva.data.remote.dto.SourcesListDataDto
import com.example.moneva.data.remote.dto.TransactionDto
import com.example.moneva.data.remote.dto.TransactionMutationResponse
import com.example.moneva.data.remote.dto.TransferDto
import com.example.moneva.data.remote.dto.UpdateBudgetRequest
import com.example.moneva.data.remote.dto.UpdateCategoryRequest
import com.example.moneva.data.remote.dto.UpdateContributionRequest
import com.example.moneva.data.remote.dto.UpdateSavingsGoalRequest
import com.example.moneva.data.remote.dto.UpdateSourceRequest
import com.example.moneva.data.remote.dto.UpdateTransactionRequest
import com.example.moneva.data.remote.dto.UpdateTransferRequest
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface MonevaApiService {

    // ===== Auth =====
    @POST("auth/register")
    suspend fun register(@Body request: RegisterRequest): ApiResponse<RegisterResponseData>

    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): ApiResponse<LoginResponseData>

    @POST("auth/refresh")
    suspend fun refreshToken(@Body request: RefreshTokenRequest): ApiResponse<LoginResponseData>

    @POST("auth/logout")
    suspend fun logout(): ApiResponse<Unit?>

    @PUT("auth/password")
    suspend fun changePassword(@Body request: ChangePasswordRequest): ApiResponse<Unit?>

    // ===== Dashboard =====
    @GET("dashboard")
    suspend fun getDashboard(): ApiResponse<DashboardDto>

    // ===== Sources =====
    @GET("sources")
    suspend fun getSources(
        @Query("includeInactive") includeInactive: Boolean? = null
    ): ApiResponse<SourcesListDataDto>

    @POST("sources")
    suspend fun createSource(@Body request: CreateSourceRequest): ApiResponse<MoneySourceDto>

    @PUT("sources/{id}")
    suspend fun updateSource(
        @Path("id") id: String,
        @Body request: UpdateSourceRequest
    ): ApiResponse<MoneySourceDto>

    @DELETE("sources/{id}")
    suspend fun deleteSource(@Path("id") id: String): ApiResponse<DeleteSourceResultDto>

    // ===== Categories =====
    @GET("categories")
    suspend fun getCategories(
        @Query("type") type: String? = null
    ): ApiResponse<CategoriesListDataDto>

    @POST("categories")
    suspend fun createCategory(@Body request: CreateCategoryRequest): ApiResponse<CategoryDto>

    @PUT("categories/{id}")
    suspend fun updateCategory(
        @Path("id") id: String,
        @Body request: UpdateCategoryRequest
    ): ApiResponse<CategoryDto>

    @DELETE("categories/{id}")
    suspend fun deleteCategory(
        @Path("id") id: String,
        @Query("moveToCategoryId") moveToCategoryId: String? = null
    ): ApiResponse<DeleteCategoryResultDto>

    // ===== Transactions =====
    @GET("transactions")
    suspend fun getTransactions(
        @Query("from") from: String? = null,
        @Query("to") to: String? = null,
        @Query("sourceId") sourceId: String? = null,
        @Query("categoryId") categoryId: String? = null,
        @Query("type") type: String? = null,
        @Query("search") search: String? = null,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 20
    ): PaginatedApiResponse<TransactionDto>

    @POST("transactions")
    suspend fun createTransaction(
        @Body request: CreateTransactionRequest
    ): TransactionMutationResponse

    @PUT("transactions/{id}")
    suspend fun updateTransaction(
        @Path("id") id: String,
        @Body request: UpdateTransactionRequest
    ): TransactionMutationResponse

    @DELETE("transactions/{id}")
    suspend fun deleteTransaction(@Path("id") id: String): TransactionMutationResponse

    // ===== Transfers =====
    @GET("transfers")
    suspend fun getTransfers(
        @Query("from") from: String? = null,
        @Query("to") to: String? = null,
        @Query("sourceId") sourceId: String? = null,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 20
    ): PaginatedApiResponse<TransferDto>

    @POST("transfers")
    suspend fun createTransfer(@Body request: CreateTransferRequest): ApiResponse<TransferDto>

    @PUT("transfers/{id}")
    suspend fun updateTransfer(
        @Path("id") id: String,
        @Body request: UpdateTransferRequest
    ): ApiResponse<TransferDto>

    @DELETE("transfers/{id}")
    suspend fun deleteTransfer(@Path("id") id: String): ApiResponse<Unit?>

    // ===== Budgets =====
    @GET("budgets")
    suspend fun getBudgets(
        @Query("month") month: String? = null
    ): ApiResponse<BudgetsListDataDto>

    @POST("budgets")
    suspend fun createBudget(@Body request: CreateBudgetRequest): ApiResponse<BudgetDto>

    @PUT("budgets/{id}")
    suspend fun updateBudget(
        @Path("id") id: String,
        @Body request: UpdateBudgetRequest
    ): ApiResponse<BudgetDto>

    @DELETE("budgets/{id}")
    suspend fun deleteBudget(@Path("id") id: String): ApiResponse<Unit?>

    // ===== Reports =====
    @GET("reports/summary")
    suspend fun getReportSummary(
        @Query("from") from: String? = null,
        @Query("to") to: String? = null,
        @Query("sourceId") sourceId: String? = null
    ): ApiResponse<ReportSummaryDto>

    @GET("reports/by-category")
    suspend fun getReportByCategory(
        @Query("from") from: String? = null,
        @Query("to") to: String? = null,
        @Query("sourceId") sourceId: String? = null,
        @Query("type") type: String = "EXPENSE"
    ): ApiResponse<ReportByCategoryDto>

    @GET("reports/trend")
    suspend fun getReportTrend(
        @Query("from") from: String? = null,
        @Query("to") to: String? = null,
        @Query("sourceId") sourceId: String? = null,
        @Query("groupBy") groupBy: String = "day"
    ): ApiResponse<ReportTrendDto>

    // ===== Savings Goals & Contributions =====
    @GET("savings-goals")
    suspend fun getSavingsGoals(): ApiResponse<SavingsGoalsListDataDto>

    @POST("savings-goals")
    suspend fun createSavingsGoal(@Body request: CreateSavingsGoalRequest): ApiResponse<SavingsGoalDto>

    @GET("savings-goals/{id}")
    suspend fun getSavingsGoalDetail(@Path("id") id: String): ApiResponse<SavingsGoalDetailDto>

    @PUT("savings-goals/{id}")
    suspend fun updateSavingsGoal(
        @Path("id") id: String,
        @Body request: UpdateSavingsGoalRequest
    ): ApiResponse<SavingsGoalDto>

    @DELETE("savings-goals/{id}")
    suspend fun deleteSavingsGoal(@Path("id") id: String): ApiResponse<Unit?>

    @POST("savings-goals/{id}/contributions")
    suspend fun addSavingsContribution(
        @Path("id") goalId: String,
        @Body request: CreateContributionRequest
    ): ApiResponse<ContributionMutationDataDto>

    @PUT("savings-goals/{id}/contributions/{cid}")
    suspend fun updateSavingsContribution(
        @Path("id") goalId: String,
        @Path("cid") contributionId: String,
        @Body request: UpdateContributionRequest
    ): ApiResponse<ContributionMutationDataDto>

    @DELETE("savings-goals/{id}/contributions/{cid}")
    suspend fun deleteSavingsContribution(
        @Path("id") goalId: String,
        @Path("cid") contributionId: String
    ): ApiResponse<ContributionMutationDataDto>
}
