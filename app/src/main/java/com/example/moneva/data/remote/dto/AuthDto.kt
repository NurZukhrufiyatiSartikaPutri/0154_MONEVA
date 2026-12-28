package com.example.moneva.data.remote.dto

data class RegisterRequest(
    val name: String,
    val email: String,
    val password: String
)

data class RegisterResponseData(
    val user: UserDto
)

data class LoginRequest(
    val email: String,
    val password: String
)

data class ChangePasswordRequest(
    val oldPassword: String,
    val newPassword: String
)

data class RefreshTokenRequest(
    val refreshToken: String
)

data class LoginResponseData(
    val token: String,
    val refreshToken: String = "",
    val tokenType: String = "Bearer",
    val expiresIn: String = "",
    val refreshExpiresIn: String = "",
    val user: UserDto
)

data class UserDto(
    val id: String,
    val name: String,
    val email: String,
    val createdAt: String? = null,
    val updatedAt: String? = null
)
