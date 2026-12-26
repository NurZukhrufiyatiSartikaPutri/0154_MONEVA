package com.example.moneva.ui.navigation

object Routes {
    const val SPLASH = "splash"
    const val LOGIN = "login"
    const val REGISTER = "register"

    // 5 menu utama Bottom Navigation sesuai SRS 4.1
    const val BERANDA = "beranda"
    const val TRANSAKSI = "transaksi"
    const val ANGGARAN = "anggaran"
    const val LAPORAN = "laporan"
    const val PROFIL = "profil"

    // Rute fitur pendukung
    const val SOURCES = "sources"
    const val CATEGORIES = "categories"
    const val SAVINGS_GOALS = "savings_goals"
    const val SAVINGS_GOAL_DETAIL = "savings_goals/{id}"
    const val TRANSACTION_FORM = "transaction_form?id={id}"
    const val TRANSFER_FORM = "transfer_form?id={id}"

    fun savingsGoalDetail(id: String): String = "savings_goals/$id"

    fun transactionForm(id: String? = null): String =
        if (id.isNullOrBlank()) "transaction_form" else "transaction_form?id=$id"

    fun transferForm(id: String? = null): String =
        if (id.isNullOrBlank()) "transfer_form" else "transfer_form?id=$id"

    val bottomBarRoutes = setOf(BERANDA, TRANSAKSI, ANGGARAN, LAPORAN, PROFIL)
}
