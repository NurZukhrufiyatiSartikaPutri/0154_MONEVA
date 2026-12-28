package com.example.moneva.ui.transfers

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import com.example.moneva.ui.components.DatePickerModal
import com.example.moneva.ui.components.ErrorStateView
import com.example.moneva.ui.components.LoadingView
import com.example.moneva.ui.components.MonevaPrimaryButton
import com.example.moneva.ui.components.OverdraftConfirmDialog
import com.example.moneva.ui.components.SelectionDialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransferFormScreen(
    viewModel: TransferFormViewModel,
    onNavigateBack: () -> Unit,
    onSaved: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showFromPicker by remember { mutableStateOf(false) }
    var showToPicker by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }

    LaunchedEffect(state.isSaved) {
        if (state.isSaved) onSaved()
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0, 0, 0, 0),
                title = { Text(if (state.isEdit) "Ubah Transfer" else "Catat Transfer") },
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

                        Text(
                            text = "Transfer hanya berupa pencatatan perpindahan dana antar sumber uang dan tidak dihitung sebagai pemasukan atau pengeluaran.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Box(modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = state.fromSource?.let {
                                    "${it.name} (${CurrencyFormatter.formatRupiah(it.currentBalance)})"
                                }.orEmpty(),
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Sumber Asal") },
                                placeholder = { Text("Pilih sumber asal") },
                                trailingIcon = { Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = null) },
                                isError = state.fromSourceError != null,
                                supportingText = state.fromSourceError?.let { msg -> { Text(msg) } },
                                shape = RoundedCornerShape(12.dp),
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
                                value = state.toSource?.let {
                                    "${it.name} (${CurrencyFormatter.formatRupiah(it.currentBalance)})"
                                }.orEmpty(),
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Sumber Tujuan") },
                                placeholder = { Text("Pilih sumber tujuan") },
                                trailingIcon = { Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = null) },
                                isError = state.toSourceError != null,
                                supportingText = state.toSourceError?.let { msg -> { Text(msg) } },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .clickable { showToPicker = true }
                            )
                        }

                        OutlinedTextField(
                            value = state.amountText,
                            onValueChange = viewModel::onAmountChange,
                            label = { Text("Nominal Transfer (Rp)") },
                            placeholder = { Text("Mis. 200000") },
                            isError = state.amountError != null,
                            supportingText = state.amountError?.let { msg -> { Text(msg) } },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = state.adminFeeText,
                            onValueChange = viewModel::onAdminFeeChange,
                            label = { Text("Biaya Admin (Rp, Opsional)") },
                            placeholder = { Text("0") },
                            isError = state.adminFeeError != null,
                            supportingText = (state.adminFeeError ?: "Jika > 0, dicatat sebagai pengeluaran terpisah di sumber asal.").let { msg ->
                                { Text(msg) }
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Box(modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = "${DateFormatter.formatShortDate(state.transferDate)} (${state.transferDate})",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Tanggal Transfer") },
                                trailingIcon = { Icon(Icons.Outlined.CalendarToday, contentDescription = null) },
                                isError = state.dateError != null,
                                supportingText = state.dateError?.let { msg -> { Text(msg) } },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .clickable { showDatePicker = true }
                            )
                        }

                        OutlinedTextField(
                            value = state.note,
                            onValueChange = viewModel::onNoteChange,
                            label = { Text("Catatan (Opsional)") },
                            placeholder = { Text("Mis. Top up e-wallet") },
                            isError = state.noteError != null,
                            supportingText = state.noteError?.let { msg -> { Text(msg) } },
                            maxLines = 3,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(8.dp))
                        MonevaPrimaryButton(
                            text = if (state.isEdit) "Simpan Perubahan" else "Simpan Transfer",
                            isLoading = state.isSubmitting,
                            onClick = { viewModel.submit() }
                        )
                    }
                }
            }
        }
    }

    if (showFromPicker) {
        SelectionDialog(
            title = "Pilih Sumber Asal",
            items = state.sources,
            selectedItem = state.fromSource,
            itemLabel = { it.name },
            itemSubtitle = { "Saldo: ${CurrencyFormatter.formatRupiah(it.currentBalance)}" },
            onSelect = { viewModel.onFromSourceSelect(it) },
            onDismiss = { showFromPicker = false }
        )
    }

    if (showToPicker) {
        SelectionDialog(
            title = "Pilih Sumber Tujuan",
            items = state.sources,
            selectedItem = state.toSource,
            itemLabel = { it.name },
            itemSubtitle = { "Saldo: ${CurrencyFormatter.formatRupiah(it.currentBalance)}" },
            onSelect = { viewModel.onToSourceSelect(it) },
            onDismiss = { showToPicker = false }
        )
    }

    if (showDatePicker) {
        DatePickerModal(
            initialIsoDate = state.transferDate,
            onDateSelected = { viewModel.onDateChange(it) },
            onDismiss = { showDatePicker = false }
        )
    }

    state.overdraftPrompt?.let { prompt ->
        OverdraftConfirmDialog(
            details = prompt.details,
            message = prompt.message,
            onDismiss = { viewModel.dismissOverdraftPrompt() },
            onConfirm = { viewModel.confirmOverdraftAndSubmit() }
        )
    }
}
