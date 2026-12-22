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

    val bottomBarRoutes = setOf(BERANDA, TRANSAKSI, ANGGARAN, LAPORAN, PROFIL)
}
