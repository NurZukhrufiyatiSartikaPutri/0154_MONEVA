package com.example.moneva.ui.budgets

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.PieChartOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.moneva.core.util.CurrencyFormatter
import com.example.moneva.core.util.DateFormatter
import com.example.moneva.data.remote.dto.BudgetDto
import com.example.moneva.data.remote.dto.CategoryDto
import com.example.moneva.ui.components.ClickableDropdownField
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
import com.example.moneva.ui.theme.WarningAmber
import com.example.moneva.ui.theme.WarningAmberContainer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetsScreen(
    viewModel: BudgetsViewModel,
    onShowMessage: (String) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showFormDialog by remember { mutableStateOf(false) }
    var editingBudget by remember { mutableStateOf<BudgetDto?>(null) }
    var deletingBudget by remember { mutableStateOf<BudgetDto?>(null) }

    LaunchedEffect(state.message) {
        state.message?.let {
            onShowMessage(it)
            viewModel.consumeMessage()
        }
    }

    LaunchedEffect(state.closeFormSignal) {
        if (state.closeFormSignal > 0) {
            showFormDialog = false
            editingBudget = null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Text(
                text = "Anggaran Bulanan",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 10.dp)
            )

            // Pemilih bulan
            val isCurrentMonth = state.selectedMonth == DateFormatter.currentMonthIso()
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(onClick = viewModel::previousMonth) {
                            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = "Bulan sebelumnya")
                        }
                        Text(
                            text = DateFormatter.formatMonthYear(state.selectedMonth),
                            style = MaterialTheme.typography.titleMedium
                        )
                        IconButton(onClick = viewModel::nextMonth) {
                            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = "Bulan berikutnya")
                        }
                    }
                    if (!isCurrentMonth) {
                        TextButton(
                            onClick = viewModel::jumpToCurrentMonth,
                            modifier = Modifier.padding(bottom = 4.dp)
                        ) {
                            Text("Kembali ke Bulan Ini")
                        }
                    }
                }
            }

            if (state.isRefreshing) {
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                )
            }

            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = viewModel::onSearchChange,
                placeholder = { Text("Cari kategori anggaran...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.onSearchChange("") }) {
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

            Spacer(modifier = Modifier.height(10.dp))

            when {
                state.isLoading -> LoadingView("Memuat anggaran...")
                state.errorMessage != null && state.budgets.isEmpty() -> ErrorStateView(
                    message = state.errorMessage.orEmpty(),
                    onRetry = { viewModel.loadBudgets(initial = true) }
                )
                state.filteredBudgets.isEmpty() -> PullToRefreshBox(
                    isRefreshing = state.isRefreshing,
                    onRefresh = { viewModel.loadBudgets(initial = false) },
                    modifier = Modifier.fillMaxSize()
                ) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        if (state.errorMessage != null) {
                            item {
                                InlineErrorBanner(
                                    message = state.errorMessage.orEmpty(),
                                    onRetry = { viewModel.loadBudgets(initial = false) },
                                    modifier = Modifier.padding(bottom = 12.dp)
                                )
                            }
                        }
                        item {
                            EmptyStateView(
                                title = if (state.searchQuery.isNotBlank()) "Anggaran tidak ditemukan" else "Belum ada anggaran bulan ini",
                                subtitle = if (state.searchQuery.isNotBlank()) {
                                    "Tidak ada kategori anggaran yang cocok dengan \"${state.searchQuery}\"."
                                } else {
                                    "Ketuk tombol + untuk menetapkan batas pengeluaran per kategori."
                                },
                                icon = Icons.Outlined.PieChartOutline
                            )
                        }
                    }
                }
                else -> {
                    val alertCount = state.filteredBudgets.count { it.status == "NEAR_LIMIT" || it.status == "EXCEEDED" }
                    PullToRefreshBox(
                        isRefreshing = state.isRefreshing,
                        onRefresh = { viewModel.loadBudgets(initial = false) },
                        modifier = Modifier.fillMaxSize()
                    ) {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp, 4.dp, 16.dp, 88.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (state.errorMessage != null) {
                                item {
                                    InlineErrorBanner(
                                        message = state.errorMessage.orEmpty(),
                                        onRetry = { viewModel.loadBudgets(initial = false) }
                                    )
                                }
                            }

                            item {
                                Card(
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${state.filteredBudgets.size} kategori dianggarkan",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        Text(
                                            text = if (alertCount > 0) "$alertCount perlu perhatian" else "Semua aman",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (alertCount > 0) WarningAmber else IncomeGreen
                                        )
                                    }
                                }
                            }

                            items(state.filteredBudgets, key = { it.id }) { budget ->
                                BudgetProgressCard(
                                    budget = budget,
                                    onEdit = {
                                        editingBudget = budget
                                        viewModel.clearFormErrors()
                                        showFormDialog = true
                                    },
                                    onDelete = { deletingBudget = budget }
                                )
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                editingBudget = null
                viewModel.clearFormErrors()
                showFormDialog = true
            },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        ) {
            Icon(Icons.Outlined.Add, contentDescription = "Tambah anggaran")
        }
    }

    if (showFormDialog) {
        val budgetedIds = remember(state.budgets) { state.budgets.map { it.categoryId }.toSet() }
        BudgetFormDialog(
            initial = editingBudget,
            monthLabel = DateFormatter.formatMonthYear(state.selectedMonth),
            categories = state.expenseCategories,
            budgetedCategoryIds = budgetedIds,
            isSubmitting = state.isSubmitting,
            categoryError = state.formCategoryError,
            customCategoryError = state.formCustomCategoryError,
            limitError = state.formLimitError,
            thresholdError = state.formThresholdError,
            generalError = state.formGeneralError,
            onDismiss = {
                if (!state.isSubmitting) {
                    showFormDialog = false
                    editingBudget = null
                }
            },
            onSave = { category, customCategoryName, limitText, thresholdText ->
                viewModel.saveBudget(editingBudget?.id, category, customCategoryName, limitText, thresholdText)
            }
        )
    }

    deletingBudget?.let { budget ->
        AlertDialog(
            onDismissRequest = { deletingBudget = null },
            title = { Text("Hapus Anggaran?") },
            text = {
                Text("Anggaran kategori \"${budget.category?.name.orEmpty()}\" untuk ${DateFormatter.formatMonthYear(state.selectedMonth)} akan dihapus.")
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteBudget(budget)
                    deletingBudget = null
                }) {
                    Text("Hapus", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingBudget = null }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
private fun BudgetProgressCard(
    budget: BudgetDto,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val (accent, container, statusLabel) = when (budget.status) {
        "EXCEEDED" -> Triple(ExpenseRed, ExpenseRedContainer, "Melewati Batas")
        "NEAR_LIMIT" -> Triple(WarningAmber, WarningAmberContainer, "Mendekati Batas")
        else -> Triple(IncomeGreen, IncomeGreenContainer, "Aman")
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = budget.category?.name.orEmpty().ifBlank { "Kategori" },
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                StatusBadge(label = statusLabel, containerColor = container, contentColor = accent)
            }
            Spacer(modifier = Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { (budget.usedPercent / 100f).coerceIn(0f, 1f) },
                color = accent,
                trackColor = container,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(9.dp)
                    .clip(RoundedCornerShape(5.dp))
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Terpakai: ${CurrencyFormatter.formatRupiah(budget.usedAmount)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${budget.usedPercent}%",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = accent
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Batas: ${CurrencyFormatter.formatRupiah(budget.limitAmount)} • Ambang ${budget.alertThreshold}%",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val remainingLabel = if (budget.remainingAmount >= 0) {
                        "Sisa: ${CurrencyFormatter.formatRupiah(budget.remainingAmount)}"
                    } else {
                        "Lebih: ${CurrencyFormatter.formatRupiah(-budget.remainingAmount)}"
                    }
                    Text(
                        text = remainingLabel,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = if (budget.remainingAmount < 0) ExpenseRed else MaterialTheme.colorScheme.onSurface
                    )
                }
                Row {
                    IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Ubah anggaran",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Hapus anggaran",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BudgetFormDialog(
    initial: BudgetDto?,
    monthLabel: String,
    categories: List<CategoryDto>,
    budgetedCategoryIds: Set<String>,
    isSubmitting: Boolean,
    categoryError: String?,
    customCategoryError: String?,
    limitError: String?,
    thresholdError: String?,
    generalError: String?,
    onDismiss: () -> Unit,
    onSave: (category: CategoryDto?, customCategoryName: String, limitText: String, thresholdText: String) -> Unit
) {
    var selectedCategory by remember(initial, categories, budgetedCategoryIds) {
        mutableStateOf(
            if (initial != null) {
                categories.find { it.id == initial.categoryId }
            } else {
                categories.firstOrNull { it.id !in budgetedCategoryIds } ?: categories.firstOrNull()
            }
        )
    }
    var customCategoryName by remember(initial) { mutableStateOf("") }
    val isOtherCategorySelected = initial == null &&
        selectedCategory?.name?.trim().equals("Lainnya", ignoreCase = true)
    var limitText by remember(initial) {
        mutableStateOf(if (initial != null) CurrencyFormatter.formatInputNumber(initial.limitAmount) else "")
    }
    var thresholdText by remember(initial) {
        mutableStateOf((initial?.alertThreshold ?: 80).toString())
    }
    var showCategoryPicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Buat Anggaran ($monthLabel)" else "Ubah Anggaran") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!generalError.isNullOrBlank()) {
                    Text(
                        text = generalError,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                if (initial == null) {
                    ClickableDropdownField(
                        value = selectedCategory?.name.orEmpty(),
                        label = "Kategori Pengeluaran",
                        placeholder = "Pilih kategori",
                        trailingIcon = { Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = null) },
                        isError = categoryError != null,
                        supportingText = categoryError,
                        shape = RoundedCornerShape(10.dp),
                        onClick = { showCategoryPicker = true }
                    )

                    if (isOtherCategorySelected) {
                        OutlinedTextField(
                            value = customCategoryName,
                            onValueChange = { customCategoryName = it },
                            label = { Text("Tulis Kategori Lainnya (Opsional)") },
                            placeholder = { Text("Mis. Skincare, Kost, Kopi") },
                            isError = customCategoryError != null,
                            supportingText = {
                                Text(
                                    customCategoryError
                                        ?: "Kosongkan jika tetap memakai kategori \"Lainnya\"."
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                } else {
                    Text(
                        text = "Kategori: ${initial.category?.name.orEmpty()}",
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                OutlinedTextField(
                    value = limitText,
                    onValueChange = { limitText = CurrencyFormatter.sanitizeMoneyInput(it) },
                    label = { Text("Batas Anggaran (Rp)") },
                    placeholder = { Text("Mis. 1000000") },
                    isError = limitError != null,
                    supportingText = limitError?.let { msg -> { Text(msg) } },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = thresholdText,
                    onValueChange = { thresholdText = CurrencyFormatter.sanitizeIntegerInput(it) },
                    label = { Text("Ambang Peringatan (%)") },
                    placeholder = { Text("80") },
                    isError = thresholdError != null,
                    supportingText = (thresholdError ?: "Peringatan muncul saat pemakaian mencapai persentase ini.").let { msg ->
                        { Text(msg) }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(selectedCategory, customCategoryName, limitText, thresholdText) },
                enabled = !isSubmitting
            ) {
                Text(if (isSubmitting) "Menyimpan..." else "Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSubmitting) {
                Text("Batal")
            }
        }
    )

    if (showCategoryPicker) {
        SelectionDialog(
            title = "Pilih Kategori Pengeluaran",
            items = categories,
            selectedItem = selectedCategory,
            itemLabel = { it.name },
            itemSubtitle = { if (it.id in budgetedCategoryIds) "Sudah dianggarkan bulan ini" else null },
            onSelect = {
                selectedCategory = it
                if (!it.name.trim().equals("Lainnya", ignoreCase = true)) {
                    customCategoryName = ""
                }
            },
            onDismiss = { showCategoryPicker = false }
        )
    }
}
