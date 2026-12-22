package com.example.moneva.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.moneva.core.di.AppContainer
import com.example.moneva.core.network.SessionEvent
import com.example.moneva.ui.auth.LoginScreen
import com.example.moneva.ui.auth.LoginViewModel
import com.example.moneva.ui.auth.RegisterScreen
import com.example.moneva.ui.auth.RegisterViewModel
import com.example.moneva.ui.components.MonevaBottomNavBar
import com.example.moneva.ui.dashboard.BasicProfileScreen
import com.example.moneva.ui.dashboard.DashboardScreen
import com.example.moneva.ui.dashboard.DashboardViewModel
import com.example.moneva.ui.dashboard.PlaceholderTabScreen
import com.example.moneva.ui.splash.SplashScreen
import com.example.moneva.ui.splash.SplashViewModel
import kotlinx.coroutines.launch

@Composable
fun MonevaNavHost(container: AppContainer) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showBottomBar = currentRoute in Routes.bottomBarRoutes

    // Listener global 401 -> auto-logout & kembali ke halaman Login (REQ-AUTH-6)
    LaunchedEffect(container.sessionEventBus) {
        container.sessionEventBus.events.collect { event ->
            if (event is SessionEvent.Unauthorized) {
                snackbarHostState.showSnackbar(event.message)
                navController.navigate(Routes.LOGIN) {
                    popUpTo(0) { inclusive = true }
                    launchSingleTop = true
                }
            }
        }
    }

    val showComingSoon: (String) -> Unit = { feature ->
        coroutineScope.launch {
            snackbarHostState.showSnackbar("Fitur $feature akan hadir pada tahap berikutnya.")
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                MonevaBottomNavBar(
                    currentRoute = currentRoute,
                    onNavigate = { route ->
                        navController.navigate(route) {
                            popUpTo(Routes.BERANDA) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.SPLASH,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Routes.SPLASH) {
                val vm: SplashViewModel = viewModel(
                    factory = SplashViewModel.Factory(container.authRepository)
                )
                SplashScreen(
                    viewModel = vm,
                    onNavigateToLogin = {
                        navController.navigate(Routes.LOGIN) {
                            popUpTo(Routes.SPLASH) { inclusive = true }
                        }
                    },
                    onNavigateToDashboard = {
                        navController.navigate(Routes.BERANDA) {
                            popUpTo(Routes.SPLASH) { inclusive = true }
                        }
                    }
                )
            }

            composable(Routes.LOGIN) {
                val vm: LoginViewModel = viewModel(
                    factory = LoginViewModel.Factory(container.authRepository)
                )
                LoginScreen(
                    viewModel = vm,
                    onLoginSuccess = {
                        navController.navigate(Routes.BERANDA) {
                            popUpTo(Routes.LOGIN) { inclusive = true }
                        }
                    },
                    onNavigateToRegister = {
                        navController.navigate(Routes.REGISTER)
                    }
                )
            }

            composable(Routes.REGISTER) {
                val vm: RegisterViewModel = viewModel(
                    factory = RegisterViewModel.Factory(container.authRepository)
                )
                RegisterScreen(
                    viewModel = vm,
                    onRegisterSuccess = {
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar("Registrasi berhasil, silakan masuk.")
                        }
                        navController.popBackStack()
                    },
                    onNavigateToLogin = {
                        navController.popBackStack()
                    }
                )
            }

            composable(Routes.BERANDA) {
                val vm: DashboardViewModel = viewModel(
                    factory = DashboardViewModel.Factory(
                        container.dashboardRepository,
                        container.sessionManager
                    )
                )
                DashboardScreen(
                    viewModel = vm,
                    onQuickAddTransaction = { showComingSoon("Tambah Transaksi") },
                    onQuickTransfer = { showComingSoon("Transfer") },
                    onOpenSources = { showComingSoon("Sumber Uang") },
                    onOpenBudgets = { navController.navigate(Routes.ANGGARAN) },
                    onOpenSavingsGoals = { showComingSoon("Target Tabungan") },
                    onOpenTransactions = { navController.navigate(Routes.TRANSAKSI) }
                )
            }

            composable(Routes.TRANSAKSI) {
                PlaceholderTabScreen(
                    title = "Transaksi & Transfer",
                    description = "Layar riwayat transaksi, pencarian, filter, dan transfer antar-sumber uang akan ditambahkan pada Hari 6."
                )
            }

            composable(Routes.ANGGARAN) {
                PlaceholderTabScreen(
                    title = "Anggaran",
                    description = "Layar manajemen anggaran dan indikator peringatan akan ditambahkan pada Hari 7."
                )
            }

            composable(Routes.LAPORAN) {
                PlaceholderTabScreen(
                    title = "Laporan Keuangan",
                    description = "Layar ringkasan laporan dan grafik arus kas akan ditambahkan pada Hari 7."
                )
            }

            composable(Routes.PROFIL) {
                BasicProfileScreen(
                    sessionManager = container.sessionManager,
                    onLogoutConfirmed = {
                        coroutineScope.launch {
                            container.authRepository.logout()
                            navController.navigate(Routes.LOGIN) {
                                popUpTo(0) { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                    }
                )
            }
        }
    }
}
