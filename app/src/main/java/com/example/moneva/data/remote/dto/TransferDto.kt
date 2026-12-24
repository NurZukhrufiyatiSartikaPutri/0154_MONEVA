package com.example.moneva.data.remote.dto

data class TransferDto(
    val id: String,
    val fromSourceId: String,
    val toSourceId: String,
    val amount: Double = 0.0,
    val adminFee: Double = 0.0,
    val totalDebit: Double = 0.0,
    val transferDate: String = "",
    val note: String? = null,
    val fromSource: SourceBriefDto? = null,
    val toSource: SourceBriefDto? = null,
    val feeTransactionId: String? = null
)

data class CreateTransferRequest(
    val fromSourceId: String,
    val toSourceId: String,
    val amount: Double,
    val adminFee: Double = 0.0,
    val transferDate: String,
    val note: String? = null,
    val confirmOverdraft: Boolean? = null
)

data class UpdateTransferRequest(
    val fromSourceId: String? = null,
    val toSourceId: String? = null,
    val amount: Double? = null,
    val adminFee: Double? = null,
    val transferDate: String? = null,
    val note: String? = null,
    val confirmOverdraft: Boolean? = null
)
