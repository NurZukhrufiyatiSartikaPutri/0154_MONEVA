package com.example.moneva.ui.transactions

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.moneva.core.util.CurrencyFormatter
import com.example.moneva.core.util.DateFormatter
import com.example.moneva.data.remote.dto.TransactionDto
import com.example.moneva.data.remote.dto.TransferDto
import com.example.moneva.ui.components.BudgetAlertDialog
import com.example.moneva.ui.components.DatePickerModal
import com.example.moneva.ui.components.EmptyStateView
import com.example.moneva.ui.components.ErrorStateView
import com.example.moneva.ui.components.InlineErrorBanner
import com.example.moneva.ui.components.LoadingView
import com.example.moneva.ui.components.SelectionDialog
import com.example.moneva.ui.components.StatusBadge
import com.example.moneva.ui.theme.ExpenseRed
import com.example.moneva.ui.theme.ExpenseRedContainer
import com.example.moneva.ui.theme.IncomeGreen
import com.example.moneva.ui.theme.IncomeGreenContainer
import com.example.moneva.ui.theme.InfoBlue
import com.example.moneva.ui.theme.InfoBlueContainer
import com.example.moneva.ui.theme.SlateContainer
import com.example.moneva.ui.theme.SlateSecondary
import com.example.moneva.ui.transfers.TransfersViewModel

@Composable
fun TransactionsTabScreen(
    transactionsViewModel: TransactionsViewModel,
    transfersViewModel: TransfersViewModel,
    onAddTransaction: () -> Unit,
    onEditTransaction: (String) -> Unit,
    onAddTransfer: () -> Unit,
    onEditTransfer: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val trxState by transactionsViewModel.uiState.collectAsStateWithLifecycle()
    val trfState by transfersViewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(trxState.message) {
        trxState.message?.let {
            onShowMessage(it)
            transactionsViewModel.consumeMessage()
        }
    }

    LaunchedEffect(trfState.message) {
        trfState.message?.let {
            onShowMessage(it)
            transfersViewModel.consumeMessage()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Text(
                text = "Transaksi & Transfer",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp)
            )

            SecondaryTabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.background
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Transaksi") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Transfer") }
                )
            }

            if (selectedTab == 0) {
                TransactionsListContent(
                    state = trxState,
                    onSearchChange = transactionsViewModel::onSearchChange,
                    onApplySearch = transactionsViewModel::applySearch,
                    onSelectType = transactionsViewModel::selectType,
                    onSelectSource = transactionsViewModel::selectSource,
                    onSelectCategory = transactionsViewModel::selectCategory,
                    onSelectDatePreset = transactionsViewModel::selectDatePreset,
                    onApplyCustomDateRange = transactionsViewModel::applyCustomDateRange,
                    onResetFilters = transactionsViewModel::resetFilters,
                    onLoadMore = { transactionsViewModel.loadTransactions(resetPage = false) },
                    onRetry = { transactionsViewModel.loadTransactions(resetPage = true) },
                    onEdit = { item ->
                        transactionsViewModel.cacheForEdit(item)
                        onEditTransaction(item.id)
                    },
                    onDelete = transactionsViewModel::deleteTransaction,
                    onShowMessage = onShowMessage
                )
            } else {
                TransfersListContent(
                    state = trfState,
                    onSearchChange = transfersViewModel::onSearchChange,
                    onSelectSource = transfersViewModel::selectSource,
                    onLoadMore = { transfersViewModel.loadTransfers(resetPage = false) },
                    onRetry = { transfersViewModel.loadTransfers(resetPage = true) },
                    onEdit = { item ->
                        transfersViewModel.cacheForEdit(item)
                        onEditTransfer(item.id)
                    },
                    onDelete = transfersViewModel::deleteTransfer
                )
            }
        }

        FloatingActionButton(
            onClick = { if (selectedTab == 0) onAddTransaction() else onAddTransfer() },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = if (selectedTab == 0) "Tambah transaksi" else "Tambah transfer"
            )
        }
    }

    trxState.budgetAlert?.let { alert ->
        BudgetAlertDialog(
            alert = alert,
            onDismiss = { transactionsViewModel.dismissBudgetAlert() }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TransactionsListContent(
    state: TransactionsUiState,
    onSearchChange: (String) -> Unit,
    onApplySearch: () -> Unit,
    onSelectType: (String?) -> Unit,
    onSelectSource: (com.example.moneva.data.remote.dto.MoneySourceDto?) -> Unit,
    onSelectCategory: (com.example.moneva.data.remote.dto.CategoryDto?) -> Unit,
    onSelectDatePreset: (TransactionDatePreset) -> Unit,
    onApplyCustomDateRange: (String, String) -> Unit,
    onResetFilters: () -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
    onEdit: (TransactionDto) -> Unit,
    onDelete: (TransactionDto) -> Unit,
    onShowMessage: (String) -> Unit
) {
    var showSourceFilter by remember { mutableStateOf(false) }
    var showCategoryFilter by remember { mutableStateOf(false) }
    var showDateFilter by remember { mutableStateOf(false) }
    var deletingItem by remember { mutableStateOf<TransactionDto?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Kotak pencarian catatan
        OutlinedTextField(
            value = state.searchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text("Cari catatan transaksi...") },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            trailingIcon = {
                if (state.searchQuery.isNotEmpty()) {
                    IconButton(onClick = {
                        onSearchChange("")
                        onApplySearch()
                    }) {
                        Icon(Icons.Outlined.Close, contentDescription = "Bersihkan pencarian")
                    }
                }
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onApplySearch() }),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        )

        // Baris filter chip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = state.selectedType == null,
                onClick = { onSelectType(null) },
                label = { Text("Semua") }
            )
            FilterChip(
                selected = state.selectedType == "EXPENSE",
                onClick = { onSelectType("EXPENSE") },
                label = { Text("Pengeluaran") }
            )
            FilterChip(
                selected = state.selectedType == "INCOME",
                onClick = { onSelectType("INCOME") },
                label = { Text("Pemasukan") }
            )
            FilterChip(
                selected = state.selectedSource != null,
                onClick = { showSourceFilter = true },
                label = { Text(state.selectedSource?.name ?: "Sumber") }
            )
            FilterChip(
                selected = state.selectedCategory != null,
                onClick = { showCategoryFilter = true },
                label = { Text(state.selectedCategory?.name ?: "Kategori") }
            )
            val dateChipLabel = if (
                state.datePreset == TransactionDatePreset.CUSTOM &&
                state.fromDate != null &&
                state.toDate != null
            ) {
                "${DateFormatter.formatShortDate(state.fromDate)} - ${DateFormatter.formatShortDate(state.toDate)}"
            } else {
                state.datePreset.label
            }
            FilterChip(
                selected = state.datePreset != TransactionDatePreset.ALL,
                onClick = { showDateFilter = true },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.CalendarToday,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = { Text(dateChipLabel) }
            )
            if (state.hasActiveFilter) {
                TextButton(onClick = onResetFilters) {
                    Text("Reset")
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        when {
            state.isLoading -> LoadingView("Memuat riwayat transaksi...")
            state.errorMessage != null && state.items.isEmpty() -> ErrorStateView(
                message = state.errorMessage,
                onRetry = onRetry
            )
            state.items.isEmpty() -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                EmptyStateView(
                    title = if (state.hasActiveFilter) "Tidak ada transaksi yang cocok" else "Belum ada transaksi",
                    subtitle = if (state.hasActiveFilter) "Coba ubah atau reset filter pencarian." else "Ketuk tombol + untuk mencatat pemasukan atau pengeluaran."
                )
            }
            else -> {
                PullToRefreshBox(
                    isRefreshing = state.isRefreshing,
                    onRefresh = onRetry,
                    modifier = Modifier.fillMaxSize()
                ) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 88.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (state.errorMessage != null) {
                            item {
                                InlineErrorBanner(
                                    message = state.errorMessage,
                                    onRetry = onRetry
                                )
                            }
                        }

                        item {
                            Text(
                                text = "Menampilkan ${state.items.size} dari ${state.totalItems} transaksi",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        items(state.items, key = { it.id }) { trx ->
                            TransactionRowCard(
                                trx = trx,
                                onEdit = {
                                    if (trx.transferId != null) {
                                        onShowMessage("Transaksi biaya admin dikelola melalui tab Transfer.")
                                    } else {
                                        onEdit(trx)
                                    }
                                },
                                onDelete = {
                                    if (trx.transferId != null) {
                                        onShowMessage("Transaksi biaya admin dikelola melalui tab Transfer.")
                                    } else {
                                        deletingItem = trx
                                    }
                                }
                            )
                        }

                        if (state.page < state.totalPages) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (state.isLoadingMore) {
                                        CircularProgressIndicator(modifier = Modifier.size(28.dp))
                                    } else {
                                        OutlinedButton(onClick = onLoadMore, shape = RoundedCornerShape(12.dp)) {
                                            Text("Muat Lebih Banyak")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSourceFilter) {
        SelectionDialog(
            title = "Filter Sumber Uang",
            items = state.availableSources,
            selectedItem = state.selectedSource,
            itemLabel = { it.name },
            itemSubtitle = { if (!it.isActive) "Diarsipkan" else null },
            includeNoneOption = true,
            noneLabel = "Semua Sumber Uang",
            onSelectNone = { onSelectSource(null) },
            onSelect = { onSelectSource(it) },
            onDismiss = { showSourceFilter = false }
        )
    }

    if (showCategoryFilter) {
        val cats = if (state.selectedType == null) {
            state.availableCategories
        } else {
            state.availableCategories.filter { it.type == state.selectedType }
        }
        SelectionDialog(
            title = "Filter Kategori",
            items = cats,
            selectedItem = state.selectedCategory,
            itemLabel = { it.name },
            itemSubtitle = { if (it.type == "INCOME") "Pemasukan" else "Pengeluaran" },
            includeNoneOption = true,
            noneLabel = "Semua Kategori",
            onSelectNone = { onSelectCategory(null) },
            onSelect = { onSelectCategory(it) },
            onDismiss = { showCategoryFilter = false }
        )
    }

    if (showDateFilter) {
        TransactionDateFilterDialog(
            currentPreset = state.datePreset,
            currentFromDate = state.fromDate,
            currentToDate = state.toDate,
            onSelectPreset = { preset ->
                showDateFilter = false
                onSelectDatePreset(preset)
            },
            onApplyCustomRange = { from, to ->
                showDateFilter = false
                onApplyCustomDateRange(from, to)
            },
            onDismiss = { showDateFilter = false }
        )
    }

    deletingItem?.let { item ->
        AlertDialog(
            onDismissRequest = { deletingItem = null },
            title = { Text("Hapus Transaksi?") },
            text = {
                Text(
                    "Transaksi \"${item.category?.name.orEmpty()}\" sebesar ${CurrencyFormatter.formatRupiah(item.amount)} akan dihapus dan saldo sumber uang akan dihitung ulang."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(item)
                    deletingItem = null
                }) {
                    Text("Hapus", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingItem = null }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
private fun TransactionRowCard(
    trx: TransactionDto,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isIncome = trx.type == "INCOME"
    val color = if (isIncome) IncomeGreen else ExpenseRed
    val container = if (isIncome) IncomeGreenContainer else ExpenseRedContainer
    val prefix = if (isIncome) "+" else "-"
    val isTransferFee = trx.transferId != null

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = trx.category?.name.orEmpty().ifBlank { if (isIncome) "Pemasukan" else "Pengeluaran" },
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isTransferFee) {
                            Spacer(modifier = Modifier.width(6.dp))
                            StatusBadge(
                                label = "Biaya Admin",
                                containerColor = SlateContainer,
                                contentColor = SlateSecondary
                            )
                        }
                    }
                    Text(
                        text = "${trx.source?.name.orEmpty()} • ${DateFormatter.formatShortDate(trx.trxDate)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!trx.note.isNullOrBlank()) {
                        Text(
                            text = trx.note,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "$prefix${CurrencyFormatter.formatRupiah(trx.amount)}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = color
                )
            }

            if (!isTransferFee) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Ubah transaksi",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Hapus transaksi",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TransfersListContent(
    state: com.example.moneva.ui.transfers.TransfersUiState,
    onSearchChange: (String) -> Unit,
    onSelectSource: (com.example.moneva.data.remote.dto.MoneySourceDto?) -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
    onEdit: (TransferDto) -> Unit,
    onDelete: (TransferDto) -> Unit
) {
    var showSourceFilter by remember { mutableStateOf(false) }
    var deletingItem by remember { mutableStateOf<TransferDto?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = state.searchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text("Cari sumber atau catatan transfer...") },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            trailingIcon = {
                if (state.searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(Icons.Outlined.Close, contentDescription = "Bersihkan pencarian")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 10.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = state.selectedSource != null,
                onClick = { showSourceFilter = true },
                label = { Text(state.selectedSource?.name ?: "Semua Sumber Uang") }
            )
            if (state.selectedSource != null || state.searchQuery.isNotBlank()) {
                TextButton(onClick = {
                    onSearchChange("")
                    onSelectSource(null)
                }) {
                    Text("Reset")
                }
            }
        }

        when {
            state.isLoading -> LoadingView("Memuat riwayat transfer...")
            state.errorMessage != null && state.items.isEmpty() -> ErrorStateView(
                message = state.errorMessage,
                onRetry = onRetry
            )
            state.filteredItems.isEmpty() -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                EmptyStateView(
                    title = if (state.searchQuery.isNotBlank()) "Transfer tidak ditemukan" else "Belum ada riwayat transfer",
                    subtitle = if (state.searchQuery.isNotBlank()) {
                        "Tidak ada transfer yang cocok dengan \"${state.searchQuery}\"."
                    } else {
                        "Ketuk tombol + untuk mencatat perpindahan dana antar sumber uang."
                    },
                    icon = Icons.Outlined.SwapHoriz
                )
            }
            else -> {
                PullToRefreshBox(
                    isRefreshing = state.isRefreshing,
                    onRefresh = onRetry,
                    modifier = Modifier.fillMaxSize()
                ) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 88.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (state.errorMessage != null) {
                            item {
                                InlineErrorBanner(
                                    message = state.errorMessage,
                                    onRetry = onRetry
                                )
                            }
                        }

                        item {
                            Text(
                                text = "Menampilkan ${state.filteredItems.size} dari ${state.totalItems} transfer",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        items(state.filteredItems, key = { it.id }) { transfer ->
                            TransferRowCard(
                                transfer = transfer,
                                onEdit = { onEdit(transfer) },
                                onDelete = { deletingItem = transfer }
                            )
                        }

                        if (state.page < state.totalPages) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (state.isLoadingMore) {
                                        CircularProgressIndicator(modifier = Modifier.size(28.dp))
                                    } else {
                                        OutlinedButton(onClick = onLoadMore, shape = RoundedCornerShape(12.dp)) {
                                            Text("Muat Lebih Banyak")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSourceFilter) {
        SelectionDialog(
            title = "Filter Sumber Uang",
            items = state.availableSources,
            selectedItem = state.selectedSource,
            itemLabel = { it.name },
            itemSubtitle = { if (!it.isActive) "Diarsipkan" else null },
            includeNoneOption = true,
            noneLabel = "Semua Sumber Uang",
            onSelectNone = { onSelectSource(null) },
            onSelect = { onSelectSource(it) },
            onDismiss = { showSourceFilter = false }
        )
    }

    deletingItem?.let { item ->
        AlertDialog(
            onDismissRequest = { deletingItem = null },
            title = { Text("Hapus Transfer?") },
            text = {
                val feeNote = if (item.adminFee > 0) {
                    " Transaksi biaya admin sebesar ${CurrencyFormatter.formatRupiah(item.adminFee)} juga akan ikut dihapus."
                } else ""
                Text(
                    "Transfer ${CurrencyFormatter.formatRupiah(item.amount)} dari ${item.fromSource?.name.orEmpty()} ke ${item.toSource?.name.orEmpty()} akan dihapus dan saldo kedua sumber akan disesuaikan.$feeNote"
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(item)
                    deletingItem = null
                }) {
                    Text("Hapus", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingItem = null }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
private fun TransferRowCard(
    transfer: TransferDto,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(InfoBlueContainer, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.SwapHoriz,
                        contentDescription = null,
                        tint = InfoBlue,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = transfer.fromSource?.name.orEmpty(),
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                            contentDescription = "ke",
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = transfer.toSource?.name.orEmpty(),
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                    Text(
                        text = DateFormatter.formatShortDate(transfer.transferDate),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (transfer.adminFee > 0) {
                        Text(
                            text = "Biaya admin: ${CurrencyFormatter.formatRupiah(transfer.adminFee)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ExpenseRed
                        )
                    }
                    if (!transfer.note.isNullOrBlank()) {
                        Text(
                            text = transfer.note,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = CurrencyFormatter.formatRupiah(transfer.amount),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = InfoBlue
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = "Ubah transfer",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Hapus transfer",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TransactionDateFilterDialog(
    currentPreset: TransactionDatePreset,
    currentFromDate: String?,
    currentToDate: String?,
    onSelectPreset: (TransactionDatePreset) -> Unit,
    onApplyCustomRange: (from: String, to: String) -> Unit,
    onDismiss: () -> Unit
) {
    val currentMonth = DateFormatter.currentMonthIso()
    var customFrom by remember {
        mutableStateOf(currentFromDate ?: DateFormatter.firstOfMonthIso(currentMonth))
    }
    var customTo by remember {
        mutableStateOf(currentToDate ?: DateFormatter.todayIso())
    }
    var showFromPicker by remember { mutableStateOf(false) }
    var showToPicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Filter Periode Transaksi") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        TransactionDatePreset.ALL,
                        TransactionDatePreset.LAST_7_DAYS,
                        TransactionDatePreset.THIS_MONTH
                    ).forEach { preset ->
                        FilterChip(
                            selected = currentPreset == preset,
                            onClick = { onSelectPreset(preset) },
                            label = { Text(preset.label) }
                        )
                    }
                }

                Text(
                    text = "Atau pilih rentang tanggal kustom:",
                    style = MaterialTheme.typography.labelLarge
                )

                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = DateFormatter.formatShortDate(customFrom),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Dari Tanggal") },
                        trailingIcon = { Icon(Icons.Outlined.CalendarToday, contentDescription = null) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clickable { showFromPicker = true }
                    )
                }

                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = DateFormatter.formatShortDate(customTo),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Sampai Tanggal") },
                        trailingIcon = { Icon(Icons.Outlined.CalendarToday, contentDescription = null) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clickable { showToPicker = true }
                    )
                }

                if (customFrom > customTo) {
                    Text(
                        text = "Tanggal awal tidak boleh setelah tanggal akhir.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onApplyCustomRange(customFrom, customTo) },
                enabled = customFrom <= customTo
            ) {
                Text("Terapkan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Tutup")
            }
        }
    )

    if (showFromPicker) {
        DatePickerModal(
            initialIsoDate = customFrom,
            onDateSelected = { customFrom = it },
            onDismiss = { showFromPicker = false }
        )
    }

    if (showToPicker) {
        DatePickerModal(
            initialIsoDate = customTo,
            onDateSelected = { customTo = it },
            onDismiss = { showToPicker = false }
        )
    }
}
