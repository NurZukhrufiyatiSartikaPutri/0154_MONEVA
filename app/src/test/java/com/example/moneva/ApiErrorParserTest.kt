package com.example.moneva

import com.example.moneva.core.network.ApiErrorParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class ApiErrorParserTest {

    @Test
    fun parseErrorBody_parsesInsufficientBalanceDetails() {
        val json = """
            {
              "success": false,
              "message": "Nominal melebihi saldo sumber uang.",
              "code": "INSUFFICIENT_BALANCE",
              "details": {
                "currentBalance": 100000,
                "amount": 150000,
                "shortfall": 50000
              }
            }
        """.trimIndent()

        val result = ApiErrorParser.parseErrorBody(409, json)
        assertEquals(409, result.statusCode)
        assertEquals("INSUFFICIENT_BALANCE", result.code)
        assertNotNull(result.details)
        assertEquals(100000.0, result.details!!.currentBalance!!, 0.001)
        assertEquals(150000.0, result.details!!.amount!!, 0.001)
        assertEquals(50000.0, result.details!!.shortfall!!, 0.001)
    }

    @Test
    fun parseErrorBody_parsesValidationFieldErrors() {
        val json = """
            {
              "success": false,
              "message": "Data yang dikirim tidak valid",
              "code": "VALIDATION_ERROR",
              "errors": [
                { "field": "amount", "message": "Nominal harus lebih dari 0" }
              ]
            }
        """.trimIndent()

        val result = ApiErrorParser.parseErrorBody(400, json)
        assertEquals(400, result.statusCode)
        assertEquals("VALIDATION_ERROR", result.code)
        assertEquals("Nominal harus lebih dari 0", result.fieldErrors["amount"])
    }

    @Test
    fun parseErrorBody_parsesCategoryInUseDetails() {
        val json = """
            {
              "success": false,
              "message": "Kategori masih digunakan",
              "code": "CATEGORY_IN_USE",
              "details": {
                "transactionCount": 3,
                "budgetCount": 1
              }
            }
        """.trimIndent()

        val result = ApiErrorParser.parseErrorBody(409, json)
        assertEquals(409, result.statusCode)
        assertEquals("CATEGORY_IN_USE", result.code)
        assertNotNull(result.details)
        assertEquals(3, result.details!!.transactionCount)
        assertEquals(1, result.details!!.budgetCount)
    }

    @Test
    fun parseErrorBody_parsesUnauthorizedCredentials() {
        val json = """
            {
              "success": false,
              "message": "Email atau kata sandi salah",
              "code": "INVALID_CREDENTIALS"
            }
        """.trimIndent()

        val result = ApiErrorParser.parseErrorBody(401, json)
        assertEquals(401, result.statusCode)
        assertEquals("INVALID_CREDENTIALS", result.code)
        assertEquals("Email atau kata sandi salah", result.message)
    }

    @Test
    fun parseErrorBody_handlesMalformedAndNullBodiesSafely() {
        val malformed = ApiErrorParser.parseErrorBody(500, "{bukan-json")
        assertEquals(500, malformed.statusCode)
        assertEquals("Terjadi gangguan pada server. Silakan coba beberapa saat lagi.", malformed.message)

        val empty = ApiErrorParser.parseErrorBody(404, null)
        assertEquals(404, empty.statusCode)
        assertEquals("Data tidak ditemukan.", empty.message)
    }
}
