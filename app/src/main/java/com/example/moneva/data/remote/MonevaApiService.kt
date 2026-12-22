package com.example.moneva.data.remote

import com.example.moneva.data.remote.dto.ApiResponse
import com.example.moneva.data.remote.dto.DashboardDto
import com.example.moneva.data.remote.dto.LoginRequest
import com.example.moneva.data.remote.dto.LoginResponseData
import com.example.moneva.data.remote.dto.RegisterRequest
import com.example.moneva.data.remote.dto.RegisterResponseData
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

interface MonevaApiService {

    @POST("auth/register")
    suspend fun register(@Body request: RegisterRequest): ApiResponse<RegisterResponseData>

    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): ApiResponse<LoginResponseData>

    @GET("dashboard")
    suspend fun getDashboard(): ApiResponse<DashboardDto>
}
