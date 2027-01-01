package com.example.moneva.core.util

/**
 * Validasi kekuatan kata sandi untuk registrasi dan ubah kata sandi.
 * Wajib 8..72 karakter dan mengombinasikan huruf/angka dengan minimal satu
 * karakter khusus (mis. @, _) atau spasi.
 */
object PasswordValidator {
    fun validate(password: String, fieldLabel: String = "Kata sandi"): String? {
        return when {
            password.length < 8 -> "$fieldLabel minimal 8 karakter"
            password.length > 72 -> "$fieldLabel maksimal 72 karakter"
            !password.any { !it.isLetterOrDigit() } ->
                "$fieldLabel tidak boleh hanya huruf/angka; wajib ada karakter khusus (mis. @, _) atau spasi"
            !password.any { it.isLetterOrDigit() } ->
                "$fieldLabel harus mengombinasikan huruf/angka dengan karakter khusus atau spasi"
            else -> null
        }
    }
}
