package com.example.moneva.ui.transactions

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.moneva.core.util.CurrencyFormatter
import com.example.moneva.core.util.DateFormatter
import com.example.moneva.ui.components.BudgetAlertDialog
import com.example.moneva.ui.components.ClickableDropdownField
import com.example.moneva.ui.components.DatePickerModal
import com.example.moneva.ui.components.ErrorStateView
import com.example.moneva.ui.components.LoadingView
import com.example.moneva.ui.components.MonevaPrimaryButton
import com.example.moneva.ui.components.OverdraftConfirmDialog
import com.example.moneva.ui.components.SelectionDialog

private enum class TransactionFormPicker {
    NONE,
    SOURCE,
    CATEGORY,
    DATE
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionFormScreen(
    viewModel: TransactionFormViewModel,
    onNavigateBack: () -> Unit,
    onSaved: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var activePicker by remember { mutableStateOf(TransactionFormPicker.NONE) }

    LaunchedEffect(state.isSaved) {
        if (state.isSaved) onSaved()
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0, 0, 0, 0),
                title = { Text(if (state.isEdit) "Ubah Transaksi" else "Catat Transaksi") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Kembali")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
        ) {
            when {
                state.isLoadingOptions -> LoadingView("Menyiapkan formulir...")
                state.loadError != null -> ErrorStateView(
                    message = state.loadError.orEmpty(),
                    onRetry = { viewModel.loadOptions() }
                )
                else -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (!state.generalError.isNullOrBlank()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        MaterialTheme.colorScheme.errorContainer,
                                        RoundedCornerShape(10.dp)
                                    )
                                    .padding(12.dp)
                            ) {
                                Text(
                                    text = state.generalError.orEmpty(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }

                        Text(text = "Tipe Transaksi", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            FilterChip(
                                selected = state.type == "EXPENSE",
                                onClick = { viewModel.onTypeChange("EXPENSE") },
                                label = { Text("Pengeluaran") }
                            )
                            FilterChip(
                                selected = state.type == "INCOME",
                                onClick = { viewModel.onTypeChange("INCOME") },
                                label = { Text("Pemasukan") }
                            )
                        }

                        OutlinedTextField(
                            value = state.amountText,
                            onValueChange = viewModel::onAmountChange,
                            label = { Text("Nominal (Rp)") },
                            placeholder = { Text("Mis. 50000") },
                            isError = state.amountError != null,
                            supportingText = state.amountError?.let { msg -> { Text(msg) } },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        ClickableDropdownField(
                            value = state.selectedSource?.let {
                                "${it.name} (${CurrencyFormatter.formatRupiah(it.currentBalance)})"
                            }.orEmpty(),
                            label = "Sumber Uang",
                            placeholder = "Pilih sumber uang",
                            trailingIcon = { Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = null) },
                            isError = state.sourceError != null,
                            supportingText = state.sourceError,
                            onClick = { activePicker = TransactionFormPicker.SOURCE }
                        )

                        ClickableDropdownField(
                            value = state.selectedCategory?.name.orEmpty(),
                            label = "Kategori",
                            placeholder = "Pilih kategori",
                            trailingIcon = { Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = null) },
                            isError = state.categoryError != null,
                            supportingText = state.categoryError,
                            onClick = { activePicker = TransactionFormPicker.CATEGORY }
                        )

                        if (state.isOtherCategorySelected) {
                            OutlinedTextField(
                                value = state.customCategoryName,
                                onValueChange = viewModel::onCustomCategoryNameChange,
                                label = { Text("Tulis Kategori Lainnya (Opsional)") },
                                placeholder = {
                                    Text(
                                        if (state.type == "INCOME") {
                                            "Mis. Uang Saku, Freelance"
                                        } else {
                                            "Mis. Skincare, Kost, Kopi"
                                        }
                                    )
                                },
                                isError = state.customCategoryError != null,
                                supportingText = {
                                    Text(
                                        state.customCategoryError
                                            ?: "Kosongkan jika tetap memakai kategori \"Lainnya\"."
                                    )
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        ClickableDropdownField(
                            value = "${DateFormatter.formatShortDate(state.trxDate)} (${state.trxDate})",
                            label = "Tanggal Transaksi",
                            trailingIcon = { Icon(Icons.Outlined.CalendarToday, contentDescription = null) },
                            isError = state.dateError != null,
                            supportingText = state.dateError,
                            onClick = { activePicker = TransactionFormPicker.DATE }
                        )

                        OutlinedTextField(
                            value = state.note,
                            onValueChange = viewModel::onNoteChange,
                            label = { Text("Catatan (Opsional)") },
                            placeholder = { Text("Mis. Makan siang di kampus") },
                            isError = state.noteError != null,
                            supportingText = state.noteError?.let { msg -> { Text(msg) } },
                            maxLines = 3,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(8.dp))
                        MonevaPrimaryButton(
                            text = if (state.isEdit) "Simpan Perubahan" else "Simpan Transaksi",
                            isLoading = state.isSubmitting,
                            onClick = { viewModel.submit() }
                        )
                    }
                }
            }
        }
    }

    when (activePicker) {
        TransactionFormPicker.SOURCE -> {
            SelectionDialog(
                title = "Pilih Sumber Uang",
                items = state.sources,
                selectedItem = state.selectedSource,
                itemLabel = { it.name },
                itemSubtitle = { "Saldo: ${CurrencyFormatter.formatRupiah(it.currentBalance)}" },
                onSelect = { viewModel.onSourceSelect(it) },
                onDismiss = { activePicker = TransactionFormPicker.NONE }
            )
        }
        TransactionFormPicker.CATEGORY -> {
            SelectionDialog(
                title = if (state.type == "INCOME") "Pilih Kategori Pemasukan" else "Pilih Kategori Pengeluaran",
                items = state.filteredCategories,
                selectedItem = state.selectedCategory,
                itemLabel = { it.name },
                onSelect = { viewModel.onCategorySelect(it) },
                onDismiss = { activePicker = TransactionFormPicker.NONE }
            )
        }
        TransactionFormPicker.DATE -> {
            DatePickerModal(
                initialIsoDate = state.trxDate,
                minIsoDate = DateFormatter.startOfCurrentYearIso(),
                maxIsoDate = DateFormatter.todayIso(),
                onDateSelected = { viewModel.onDateChange(it) },
                onDismiss = { activePicker = TransactionFormPicker.NONE }
            )
        }
        TransactionFormPicker.NONE -> Unit
    }

    state.overdraftPrompt?.let { prompt ->
        OverdraftConfirmDialog(
            details = prompt.details,
            message = prompt.message,
            onDismiss = { viewModel.dismissOverdraftPrompt() },
            onConfirm = { viewModel.confirmOverdraftAndSubmit() }
        )
    }

    state.budgetAlert?.let { alert ->
        BudgetAlertDialog(
            alert = alert,
            onDismiss = { viewModel.finishAfterBudgetAlert() }
        )
    }
}
