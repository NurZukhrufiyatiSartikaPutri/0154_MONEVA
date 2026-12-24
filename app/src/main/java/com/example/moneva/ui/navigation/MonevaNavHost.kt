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
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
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
import com.example.moneva.ui.sources.SourcesScreen
import com.example.moneva.ui.sources.SourcesViewModel
import com.example.moneva.ui.splash.SplashScreen
import com.example.moneva.ui.splash.SplashViewModel
import com.example.moneva.ui.transactions.TransactionFormScreen
import com.example.moneva.ui.transactions.TransactionFormViewModel
import com.example.moneva.ui.transactions.TransactionsTabScreen
import com.example.moneva.ui.transactions.TransactionsViewModel
import com.example.moneva.ui.transfers.TransferFormScreen
import com.example.moneva.ui.transfers.TransferFormViewModel
import com.example.moneva.ui.transfers.TransfersViewModel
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

    val showMessage: (String) -> Unit = { message ->
        coroutineScope.launch { snackbarHostState.showSnackbar(message) }
    }

    val navigateTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(Routes.BERANDA) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                MonevaBottomNavBar(
                    currentRoute = currentRoute,
                    onNavigate = navigateTab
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
                        showMessage("Registrasi berhasil, silakan masuk.")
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
                        container.sessionManager,
                        container.dataRefreshBus
                    )
                )
                DashboardScreen(
                    viewModel = vm,
                    onQuickAddTransaction = { navController.navigate(Routes.transactionForm()) },
                    onQuickTransfer = { navController.navigate(Routes.transferForm()) },
                    onOpenSources = { navController.navigate(Routes.SOURCES) },
                    onOpenBudgets = { navigateTab(Routes.ANGGARAN) },
                    onOpenSavingsGoals = { showMessage("Fitur Target Tabungan akan ditambahkan pada Hari 8.") },
                    onOpenTransactions = { navigateTab(Routes.TRANSAKSI) }
                )
            }

            composable(Routes.TRANSAKSI) {
                val trxVm: TransactionsViewModel = viewModel(
                    factory = TransactionsViewModel.Factory(
                        container.transactionRepository,
                        container.sourceRepository,
                        container.categoryRepository,
                        container.dataRefreshBus
                    )
                )
                val trfVm: TransfersViewModel = viewModel(
                    factory = TransfersViewModel.Factory(
                        container.transferRepository,
                        container.sourceRepository,
                        container.dataRefreshBus
                    )
                )
                TransactionsTabScreen(
                    transactionsViewModel = trxVm,
                    transfersViewModel = trfVm,
                    onAddTransaction = { navController.navigate(Routes.transactionForm()) },
                    onEditTransaction = { id -> navController.navigate(Routes.transactionForm(id)) },
                    onAddTransfer = { navController.navigate(Routes.transferForm()) },
                    onEditTransfer = { id -> navController.navigate(Routes.transferForm(id)) },
                    onShowMessage = showMessage
                )
            }

            composable(Routes.SOURCES) {
                val vm: SourcesViewModel = viewModel(
                    factory = SourcesViewModel.Factory(
                        container.sourceRepository,
                        container.dataRefreshBus
                    )
                )
                SourcesScreen(
                    viewModel = vm,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable(
                route = Routes.TRANSACTION_FORM,
                arguments = listOf(
                    navArgument("id") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                )
            ) { entry ->
                val editingId = entry.arguments?.getString("id")
                val vm: TransactionFormViewModel = viewModel(
                    factory = TransactionFormViewModel.Factory(
                        editingId = editingId,
                        transactionRepository = container.transactionRepository,
                        sourceRepository = container.sourceRepository,
                        categoryRepository = container.categoryRepository
                    )
                )
                TransactionFormScreen(
                    viewModel = vm,
                    onNavigateBack = { navController.popBackStack() },
                    onSaved = {
                        showMessage(
                            if (editingId == null) "Transaksi berhasil dicatat" else "Transaksi berhasil diperbarui"
                        )
                        navController.popBackStack()
                    }
                )
            }

            composable(
                route = Routes.TRANSFER_FORM,
                arguments = listOf(
                    navArgument("id") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                )
            ) { entry ->
                val editingId = entry.arguments?.getString("id")
                val vm: TransferFormViewModel = viewModel(
                    factory = TransferFormViewModel.Factory(
                        editingId = editingId,
                        transferRepository = container.transferRepository,
                        sourceRepository = container.sourceRepository
                    )
                )
                TransferFormScreen(
                    viewModel = vm,
                    onNavigateBack = { navController.popBackStack() },
                    onSaved = {
                        showMessage(
                            if (editingId == null) "Transfer berhasil dicatat" else "Transfer berhasil diperbarui"
                        )
                        navController.popBackStack()
                    }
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
