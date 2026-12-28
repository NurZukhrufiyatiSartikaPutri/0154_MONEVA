package com.example.moneva.ui.navigation

import androidx.compose.foundation.layout.consumeWindowInsets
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
import com.example.moneva.ui.budgets.BudgetsScreen
import com.example.moneva.ui.budgets.BudgetsViewModel
import com.example.moneva.ui.categories.CategoriesScreen
import com.example.moneva.ui.categories.CategoriesViewModel
import com.example.moneva.ui.components.MonevaBottomNavBar
import com.example.moneva.ui.dashboard.DashboardScreen
import com.example.moneva.ui.dashboard.DashboardViewModel
import com.example.moneva.ui.profile.ProfileScreen
import com.example.moneva.ui.profile.ProfileViewModel
import com.example.moneva.ui.reports.ReportsScreen
import com.example.moneva.ui.reports.ReportsViewModel
import com.example.moneva.ui.savings.SavingsGoalDetailScreen
import com.example.moneva.ui.savings.SavingsGoalDetailViewModel
import com.example.moneva.ui.savings.SavingsGoalsScreen
import com.example.moneva.ui.savings.SavingsGoalsViewModel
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
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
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
                    onOpenSavingsGoals = { navController.navigate(Routes.SAVINGS_GOALS) },
                    onOpenSavingsGoalDetail = { id -> navController.navigate(Routes.savingsGoalDetail(id)) },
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

            composable(Routes.CATEGORIES) {
                val vm: CategoriesViewModel = viewModel(
                    factory = CategoriesViewModel.Factory(
                        container.categoryRepository,
                        container.dataRefreshBus
                    )
                )
                CategoriesScreen(
                    viewModel = vm,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable(Routes.SAVINGS_GOALS) {
                val vm: SavingsGoalsViewModel = viewModel(
                    factory = SavingsGoalsViewModel.Factory(
                        container.savingsRepository,
                        container.dataRefreshBus
                    )
                )
                SavingsGoalsScreen(
                    viewModel = vm,
                    onNavigateBack = { navController.popBackStack() },
                    onOpenDetail = { id -> navController.navigate(Routes.savingsGoalDetail(id)) }
                )
            }

            composable(
                route = Routes.SAVINGS_GOAL_DETAIL,
                arguments = listOf(navArgument("id") { type = NavType.StringType })
            ) { entry ->
                val goalId = entry.arguments?.getString("id").orEmpty()
                val vm: SavingsGoalDetailViewModel = viewModel(
                    factory = SavingsGoalDetailViewModel.Factory(
                        goalId = goalId,
                        savingsRepository = container.savingsRepository,
                        dataRefreshBus = container.dataRefreshBus
                    )
                )
                SavingsGoalDetailScreen(
                    viewModel = vm,
                    onNavigateBack = { navController.popBackStack() },
                    onGoalDeleted = {
                        showMessage("Target tabungan berhasil dihapus")
                        navController.popBackStack()
                    }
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
                val vm: BudgetsViewModel = viewModel(
                    factory = BudgetsViewModel.Factory(
                        container.budgetRepository,
                        container.categoryRepository,
                        container.dataRefreshBus
                    )
                )
                BudgetsScreen(viewModel = vm, onShowMessage = showMessage)
            }

            composable(Routes.LAPORAN) {
                val vm: ReportsViewModel = viewModel(
                    factory = ReportsViewModel.Factory(
                        container.reportRepository,
                        container.sourceRepository,
                        container.dataRefreshBus,
                        container.localReportStorage
                    )
                )
                ReportsScreen(viewModel = vm, onShowMessage = showMessage)
            }

            composable(Routes.PROFIL) {
                val vm: ProfileViewModel = viewModel(
                    factory = ProfileViewModel.Factory(
                        container.authRepository,
                        container.sessionManager
                    )
                )
                ProfileScreen(
                    viewModel = vm,
                    onOpenSources = { navController.navigate(Routes.SOURCES) },
                    onOpenCategories = { navController.navigate(Routes.CATEGORIES) },
                    onOpenSavingsGoals = { navController.navigate(Routes.SAVINGS_GOALS) },
                    onLoggedOut = {
                        navController.navigate(Routes.LOGIN) {
                            popUpTo(0) { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                    onShowMessage = showMessage
                )
            }
        }
    }
}
