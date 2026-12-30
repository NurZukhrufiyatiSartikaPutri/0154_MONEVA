package com.example.moneva.ui.sources

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.moneva.core.util.CurrencyFormatter
import com.example.moneva.data.remote.dto.MoneySourceDto
import com.example.moneva.ui.components.EmptyStateView
import com.example.moneva.ui.components.ErrorStateView
import com.example.moneva.ui.components.InlineErrorBanner
import com.example.moneva.ui.components.LoadingView
import com.example.moneva.ui.components.StatusBadge
import com.example.moneva.ui.theme.ExpenseRed
import com.example.moneva.ui.theme.SlateContainer
import com.example.moneva.ui.theme.SlateSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SourcesScreen(
    viewModel: SourcesViewModel,
    onNavigateBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var showFormDialog by remember { mutableStateOf(false) }
    var editingSource by remember { mutableStateOf<MoneySourceDto?>(null) }
    var deletingSource by remember { mutableStateOf<MoneySourceDto?>(null) }

    LaunchedEffect(state.message) {
        state.message?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeMessage()
        }
    }

    LaunchedEffect(state.closeFormSignal) {
        if (state.closeFormSignal > 0) {
            showFormDialog = false
            editingSource = null
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0, 0, 0, 0),
                title = { Text("Sumber Uang") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Kembali")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingSource = null
                    viewModel.clearFormErrors()
                    showFormDialog = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Tambah sumber uang")
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
        ) {
            when {
                state.isLoading -> LoadingView("Memuat daftar sumber uang...")
                state.errorMessage != null && state.sources.isEmpty() -> ErrorStateView(
                    message = state.errorMessage.orEmpty(),
                    onRetry = { viewModel.loadSources(initial = true) }
                )
                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 88.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (state.errorMessage != null) {
                            item {
                                InlineErrorBanner(
                                    message = state.errorMessage.orEmpty(),
                                    onRetry = { viewModel.loadSources(initial = false) }
                                )
                            }
                        }

                        item {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(
                                        text = "Total Saldo Aktif",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = CurrencyFormatter.formatRupiah(state.totalBalance),
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Tampilkan sumber diarsipkan",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Switch(
                                    checked = state.includeInactive,
                                    onCheckedChange = { viewModel.toggleIncludeInactive() }
                                )
                            }
                        }

                        item {
                            OutlinedTextField(
                                value = state.searchQuery,
                                onValueChange = viewModel::onSearchChange,
                                placeholder = { Text("Cari sumber uang...") },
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
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        if (state.filteredSources.isEmpty()) {
                            item {
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                ) {
                                    EmptyStateView(
                                        title = if (state.searchQuery.isNotBlank()) "Sumber uang tidak ditemukan" else "Belum ada sumber uang",
                                        subtitle = if (state.searchQuery.isNotBlank()) {
                                            "Tidak ada sumber uang yang cocok dengan \"${state.searchQuery}\"."
                                        } else {
                                            "Ketuk tombol + untuk menambahkan rekening bank, e-wallet, atau uang tunai."
                                        }
                                    )
                                }
                            }
                        } else {
                            items(state.filteredSources, key = { it.id }) { source ->
                                SourceManagementCard(
                                    source = source,
                                    onEdit = {
                                        editingSource = source
                                        viewModel.clearFormErrors()
                                        showFormDialog = true
                                    },
                                    onReactivate = { viewModel.reactivateSource(source) },
                                    onDelete = { deletingSource = source }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFormDialog) {
        SourceFormDialog(
            initial = editingSource,
            isSubmitting = state.isSubmitting,
            nameError = state.formNameError,
            balanceError = state.formBalanceError,
            generalError = state.formGeneralError,
            onDismiss = {
                if (!state.isSubmitting) {
                    showFormDialog = false
                    editingSource = null
                }
            },
            onSave = { name, type, balanceText ->
                viewModel.saveSource(editingSource?.id, name, type, balanceText)
            }
        )
    }

    deletingSource?.let { source ->
        AlertDialog(
            onDismissRequest = { deletingSource = null },
            title = { Text("Hapus Sumber Uang?") },
            text = {
                Text(
                    "Jika \"${source.name}\" belum memiliki transaksi atau transfer, data akan dihapus permanen. " +
                        "Jika sudah pernah dipakai, sumber uang akan diarsipkan agar riwayat tetap aman."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteSource(source)
                        deletingSource = null
                    }
                ) {
                    Text("Lanjutkan", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingSource = null }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
private fun SourceManagementCard(
    source: MoneySourceDto,
    onEdit: () -> Unit,
    onReactivate: () -> Unit,
    onDelete: () -> Unit
) {
    val (typeLabel, icon) = when (source.type) {
        "BANK" -> "Rekening Bank" to Icons.Outlined.AccountBalance
        "EWALLET" -> "E-Wallet" to Icons.Outlined.AccountBalanceWallet
        else -> "Uang Tunai" to Icons.Outlined.Payments
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .background(
                            if (source.isActive) MaterialTheme.colorScheme.primaryContainer else SlateContainer,
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (source.isActive) MaterialTheme.colorScheme.primary else SlateSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = source.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (!source.isActive) {
                            Spacer(modifier = Modifier.width(8.dp))
                            StatusBadge(
                                label = "Diarsipkan",
                                containerColor = SlateContainer,
                                contentColor = SlateSecondary
                            )
                        }
                    }
                    Text(
                        text = "$typeLabel • Saldo awal ${CurrencyFormatter.formatRupiah(source.initialBalance)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = CurrencyFormatter.formatRupiah(source.currentBalance),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = if (source.currentBalance < 0) ExpenseRed else MaterialTheme.colorScheme.onSurface
                )
                Row {
                    if (!source.isActive) {
                        IconButton(onClick = onReactivate) {
                            Icon(
                                imageVector = Icons.Outlined.Restore,
                                contentDescription = "Aktifkan kembali",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    IconButton(onClick = onEdit) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Ubah sumber uang",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (source.isActive) {
                        IconButton(onClick = onDelete) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Hapus atau arsipkan",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SourceFormDialog(
    initial: MoneySourceDto?,
    isSubmitting: Boolean,
    nameError: String?,
    balanceError: String?,
    generalError: String?,
    onDismiss: () -> Unit,
    onSave: (name: String, type: String, balanceText: String) -> Unit
) {
    var name by remember(initial) { mutableStateOf(initial?.name.orEmpty()) }
    var type by remember(initial) { mutableStateOf(initial?.type ?: "BANK") }
    var balanceText by remember(initial) {
        mutableStateOf(
            if (initial != null) CurrencyFormatter.formatInputNumber(initial.initialBalance) else "0"
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Tambah Sumber Uang" else "Ubah Sumber Uang") },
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

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Sumber Uang") },
                    placeholder = { Text("Mis. BCA, GoPay, Dompet") },
                    isError = nameError != null,
                    supportingText = nameError?.let { msg -> { Text(msg) } },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Text(text = "Jenis", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("BANK" to "Bank", "EWALLET" to "E-Wallet", "CASH" to "Tunai").forEach { (code, label) ->
                        FilterChip(
                            selected = type == code,
                            onClick = { type = code },
                            label = { Text(label) }
                        )
                    }
                }

                OutlinedTextField(
                    value = balanceText,
                    onValueChange = { balanceText = CurrencyFormatter.sanitizeMoneyInput(it) },
                    label = { Text("Saldo Awal (Rp)") },
                    isError = balanceError != null,
                    supportingText = balanceError?.let { msg -> { Text(msg) } },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, type, balanceText) },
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
}
