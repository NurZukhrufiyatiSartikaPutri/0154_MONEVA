package com.example.moneva.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.moneva.core.util.CurrencyFormatter
import com.example.moneva.core.util.DateFormatter
import com.example.moneva.data.remote.dto.BudgetDto
import com.example.moneva.data.remote.dto.MoneySourceDto
import com.example.moneva.data.remote.dto.SavingsGoalDto
import com.example.moneva.data.remote.dto.TransactionDto
import com.example.moneva.ui.components.EmptyStateView
import com.example.moneva.ui.components.ErrorStateView
import com.example.moneva.ui.components.InlineErrorBanner
import com.example.moneva.ui.components.LoadingView
import com.example.moneva.ui.components.StatusBadge
import com.example.moneva.ui.theme.ExpenseRed
import com.example.moneva.ui.theme.ExpenseRedContainer
import com.example.moneva.ui.theme.IncomeGreen
import com.example.moneva.ui.theme.IncomeGreenContainer
import com.example.moneva.ui.theme.InfoBlue
import com.example.moneva.ui.theme.InfoBlueContainer
import com.example.moneva.ui.theme.BrandPrimary
import com.example.moneva.ui.theme.BrandPrimaryDark
import com.example.moneva.ui.theme.WarningAmber
import com.example.moneva.ui.theme.WarningAmberContainer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    onQuickAddTransaction: () -> Unit,
    onQuickTransfer: () -> Unit,
    onOpenSources: () -> Unit,
    onOpenBudgets: () -> Unit,
    onOpenSavingsGoals: () -> Unit,
    onOpenSavingsGoalDetail: (String) -> Unit,
    onOpenTransactions: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    when {
        state.isLoading -> LoadingView(message = "Memuat ringkasan keuangan...")
        state.errorMessage != null && state.dashboard == null -> ErrorStateView(
            message = state.errorMessage.orEmpty(),
            onRetry = { viewModel.loadDashboard(initial = true) }
        )
        else -> {
            val dashboard = state.dashboard ?: return
            PullToRefreshBox(
                isRefreshing = state.isRefreshing,
                onRefresh = { viewModel.loadDashboard(initial = false) },
                modifier = Modifier.fillMaxSize()
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        DashboardHeader(
                            userName = state.userName,
                            onRefresh = { viewModel.loadDashboard(initial = false) }
                        )
                    }

                    if (state.errorMessage != null) {
                        item {
                            InlineErrorBanner(
                                message = state.errorMessage.orEmpty(),
                                onRetry = { viewModel.loadDashboard(initial = false) }
                            )
                        }
                    }

                    item {
                        TotalBalanceCard(
                            totalBalance = dashboard.totalBalance,
                            month = dashboard.monthlySummary.month,
                            totalIncome = dashboard.monthlySummary.totalIncome,
                            totalExpense = dashboard.monthlySummary.totalExpense,
                            netCashflow = dashboard.monthlySummary.netCashflow,
                            onQuickAddTransaction = onQuickAddTransaction,
                            onQuickTransfer = onQuickTransfer,
                            onOpenSources = onOpenSources,
                            onOpenSavingsGoals = onOpenSavingsGoals
                        )
                    }

                    item {
                        SectionHeader(
                            title = "Sumber Uang Aktif",
                            actionLabel = "Lihat Semua",
                            onAction = onOpenSources
                        )
                    }

                    if (dashboard.sources.isEmpty()) {
                        item {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                EmptyStateView(
                                    title = "Belum ada sumber uang",
                                    subtitle = "Tambahkan rekening bank, e-wallet, atau uang tunai untuk mulai mencatat."
                                )
                            }
                        }
                    } else {
                        items(dashboard.sources.take(4), key = { it.id }) { source ->
                            MoneySourceItemCard(
                                source = source,
                                onClick = onOpenSources
                            )
                        }
                    }

                    if (dashboard.budgetAlerts.isNotEmpty()) {
                        item {
                            SectionHeader(
                                title = "Peringatan Anggaran",
                                actionLabel = "Kelola",
                                onAction = onOpenBudgets
                            )
                        }
                        items(dashboard.budgetAlerts, key = { it.id }) { budget ->
                            BudgetAlertCard(
                                budget = budget,
                                onClick = onOpenBudgets
                            )
                        }
                    }

                    item {
                        SectionHeader(
                            title = "Target Tabungan Berjalan",
                            actionLabel = "Lihat Semua",
                            onAction = onOpenSavingsGoals
                        )
                    }

                    if (dashboard.activeSavingsGoals.isEmpty()) {
                        item {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                EmptyStateView(
                                    title = "Belum ada target tabungan berjalan",
                                    subtitle = "Buat target tabungan untuk memantau progres impian Anda.",
                                    icon = Icons.Outlined.Savings
                                )
                            }
                        }
                    } else {
                        items(dashboard.activeSavingsGoals.take(3), key = { it.id }) { goal ->
                            SavingsGoalSummaryCard(
                                goal = goal,
                                onClick = { onOpenSavingsGoalDetail(goal.id) }
                            )
                        }
                    }

                    item {
                        SectionHeader(
                            title = "Transaksi Terbaru",
                            actionLabel = "Riwayat",
                            onAction = onOpenTransactions
                        )
                    }

                    if (dashboard.recentTransactions.isEmpty()) {
                        item {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                EmptyStateView(
                                    title = "Belum ada transaksi",
                                    subtitle = "Catat pemasukan atau pengeluaran pertama Anda hari ini."
                                )
                            }
                        }
                    } else {
                        items(dashboard.recentTransactions, key = { it.id }) { trx ->
                            RecentTransactionCard(
                                trx = trx,
                                onClick = onOpenTransactions
                            )
                        }
                    }

                    item { Spacer(modifier = Modifier.height(8.dp)) }
                }
            }
        }
    }
}

@Composable
private fun DashboardHeader(
    userName: String,
    onRefresh: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (userName.isNotBlank()) "Halo, $userName" else "Halo",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Ringkasan kondisi keuangan Anda",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        IconButton(onClick = onRefresh) {
            Icon(
                imageVector = Icons.Outlined.Refresh,
                contentDescription = "Muat ulang dashboard",
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun TotalBalanceCard(
    totalBalance: Double,
    month: String,
    totalIncome: Double,
    totalExpense: Double,
    netCashflow: Double,
    onQuickAddTransaction: () -> Unit,
    onQuickTransfer: () -> Unit,
    onOpenSources: () -> Unit,
    onOpenSavingsGoals: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Brush.linearGradient(listOf(BrandPrimary, BrandPrimaryDark)))
                .padding(20.dp)
        ) {
            Column {
                Text(
                    text = "Total Saldo Aktif",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.85f)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = CurrencyFormatter.formatRupiah(totalBalance),
                    style = MaterialTheme.typography.displaySmall,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = if (month.isNotBlank()) "Ringkasan ${DateFormatter.formatMonthYear(month)}" else "Ringkasan Bulan Ini",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.8f)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SummaryMiniItem(
                        label = "Pemasukan",
                        amount = totalIncome,
                        icon = Icons.Outlined.ArrowDownward,
                        modifier = Modifier.weight(1f)
                    )
                    SummaryMiniItem(
                        label = "Pengeluaran",
                        amount = totalExpense,
                        icon = Icons.Outlined.ArrowUpward,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Arus kas bersih: ${CurrencyFormatter.formatRupiah(netCashflow)}",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = Color.White.copy(alpha = 0.92f)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QuickActionButton(
                label = "Transaksi",
                icon = Icons.Outlined.Add,
                onClick = onQuickAddTransaction,
                modifier = Modifier.weight(1f)
            )
            QuickActionButton(
                label = "Transfer",
                icon = Icons.Outlined.SwapHoriz,
                onClick = onQuickTransfer,
                modifier = Modifier.weight(1f)
            )
            QuickActionButton(
                label = "Sumber",
                icon = Icons.Outlined.AccountBalanceWallet,
                onClick = onOpenSources,
                modifier = Modifier.weight(1f)
            )
            QuickActionButton(
                label = "Tabungan",
                icon = Icons.Outlined.Savings,
                onClick = onOpenSavingsGoals,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun SummaryMiniItem(
    label: String,
    amount: Double,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .background(Color.White.copy(alpha = 0.14f), RoundedCornerShape(12.dp))
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.8f)
            )
            Text(
                text = CurrencyFormatter.formatRupiah(amount),
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickActionButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        TextButton(onClick = onAction) {
            Text(text = actionLabel, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun MoneySourceItemCard(
    source: MoneySourceDto,
    onClick: () -> Unit
) {
    val (label, icon) = when (source.type) {
        "BANK" -> "Rekening Bank" to Icons.Outlined.AccountBalance
        "EWALLET" -> "E-Wallet" to Icons.Outlined.AccountBalanceWallet
        else -> "Uang Tunai" to Icons.Outlined.Payments
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = source.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = CurrencyFormatter.formatRupiah(source.currentBalance),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = if (source.currentBalance < 0) ExpenseRed else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun BudgetAlertCard(
    budget: BudgetDto,
    onClick: () -> Unit
) {
    val isExceeded = budget.status == "EXCEEDED"
    val accentColor = if (isExceeded) ExpenseRed else WarningAmber
    val containerColor = if (isExceeded) ExpenseRedContainer else WarningAmberContainer
    val statusText = if (isExceeded) "Melewati Batas" else "Mendekati Batas"

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Outlined.WarningAmber,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = budget.category?.name.orEmpty().ifBlank { "Kategori" },
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                StatusBadge(
                    label = statusText,
                    containerColor = containerColor,
                    contentColor = accentColor
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { (budget.usedPercent / 100f).coerceIn(0f, 1f) },
                color = accentColor,
                trackColor = containerColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "${CurrencyFormatter.formatRupiah(budget.usedAmount)} dari ${CurrencyFormatter.formatRupiah(budget.limitAmount)} (${budget.usedPercent}%)",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SavingsGoalSummaryCard(
    goal: SavingsGoalDto,
    onClick: () -> Unit
) {
    val isOverdue = goal.isOverdue || goal.statusLabel == "Terlambat"
    val badgeBg = if (isOverdue) WarningAmberContainer else InfoBlueContainer
    val badgeFg = if (isOverdue) WarningAmber else InfoBlue

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = goal.name,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                StatusBadge(
                    label = goal.statusLabel,
                    containerColor = badgeBg,
                    contentColor = badgeFg
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { (goal.progressPercent / 100f).coerceIn(0f, 1f) },
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${CurrencyFormatter.formatRupiah(goal.collectedAmount)} / ${CurrencyFormatter.formatRupiah(goal.targetAmount)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${goal.progressPercent}%",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary
                )
            }
            if (goal.daysRemaining != null) {
                val daysText = when {
                    goal.daysRemaining < 0 -> "Lewat ${-goal.daysRemaining} hari dari target"
                    goal.daysRemaining == 0 -> "Batas target hari ini"
                    else -> "${goal.daysRemaining} hari lagi"
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = daysText,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isOverdue) WarningAmber else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun RecentTransactionCard(
    trx: TransactionDto,
    onClick: () -> Unit
) {
    val isIncome = trx.type == "INCOME"
    val color = if (isIncome) IncomeGreen else ExpenseRed
    val container = if (isIncome) IncomeGreenContainer else ExpenseRedContainer
    val prefix = if (isIncome) "+" else "-"

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(container, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isIncome) Icons.Outlined.ArrowDownward else Icons.Outlined.ArrowUpward,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = trx.category?.name.orEmpty().ifBlank { if (isIncome) "Pemasukan" else "Pengeluaran" },
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val meta = buildString {
                    append(trx.source?.name.orEmpty())
                    if (trx.trxDate.isNotBlank()) {
                        if (isNotEmpty()) append(" • ")
                        append(DateFormatter.formatShortDate(trx.trxDate))
                    }
                }
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "$prefix${CurrencyFormatter.formatRupiah(trx.amount)}",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = color
            )
        }
    }
}
