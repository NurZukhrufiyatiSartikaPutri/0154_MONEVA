package com.example.moneva.ui.savings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Savings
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.moneva.core.util.CurrencyFormatter
import com.example.moneva.core.util.DateFormatter
import com.example.moneva.data.remote.dto.SavingsGoalDto
import com.example.moneva.ui.components.DatePickerModal
import com.example.moneva.ui.components.EmptyStateView
import com.example.moneva.ui.components.ErrorStateView
import com.example.moneva.ui.components.InlineErrorBanner
import com.example.moneva.ui.components.LoadingView
import com.example.moneva.ui.components.StatusBadge
import com.example.moneva.ui.theme.IncomeGreen
import com.example.moneva.ui.theme.IncomeGreenContainer
import com.example.moneva.ui.theme.InfoBlue
import com.example.moneva.ui.theme.InfoBlueContainer
import com.example.moneva.ui.theme.WarningAmber
import com.example.moneva.ui.theme.WarningAmberContainer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavingsGoalsScreen(
    viewModel: SavingsGoalsViewModel,
    onNavigateBack: () -> Unit,
    onOpenDetail: (String) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var showFormDialog by remember { mutableStateOf(false) }
    var editingGoal by remember { mutableStateOf<SavingsGoalDto?>(null) }
    var deletingGoal by remember { mutableStateOf<SavingsGoalDto?>(null) }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.consumeMessage()
        }
    }

    LaunchedEffect(state.closeFormSignal) {
        if (state.closeFormSignal > 0) {
            showFormDialog = false
            editingGoal = null
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0, 0, 0, 0),
                title = { Text("Target Tabungan") },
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
                    editingGoal = null
                    viewModel.clearFormErrors()
                    showFormDialog = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Buat target tabungan")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
        ) {
            Text(
                text = "Target tabungan hanya mencatat progres menabung dan tidak memengaruhi saldo sumber uang, anggaran, atau laporan.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
            )

            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = viewModel::onSearchChange,
                placeholder = { Text("Cari target tabungan...") },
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
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Semua", "Berjalan", "Tercapai", "Terlambat").forEach { label ->
                    FilterChip(
                        selected = state.filterLabel == label,
                        onClick = { viewModel.selectFilter(label) },
                        label = { Text(label) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            when {
                state.isLoading -> LoadingView("Memuat target tabungan...")
                state.errorMessage != null && state.goals.isEmpty() -> ErrorStateView(
                    message = state.errorMessage.orEmpty(),
                    onRetry = { viewModel.loadGoals(initial = true) }
                )
                state.filteredGoals.isEmpty() -> Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyStateView(
                        title = if (state.searchQuery.isNotBlank()) {
                            "Target tabungan tidak ditemukan"
                        } else if (state.filterLabel == "Semua") {
                            "Belum ada target tabungan"
                        } else {
                            "Tidak ada target berstatus ${state.filterLabel}"
                        },
                        subtitle = if (state.searchQuery.isNotBlank()) {
                            "Tidak ada target yang cocok dengan \"${state.searchQuery}\"."
                        } else {
                            "Ketuk tombol + untuk membuat target tabungan baru."
                        },
                        icon = Icons.Outlined.Savings
                    )
                }
                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 88.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (state.errorMessage != null) {
                            item {
                                InlineErrorBanner(
                                    message = state.errorMessage.orEmpty(),
                                    onRetry = { viewModel.loadGoals(initial = false) }
                                )
                            }
                        }

                        items(state.filteredGoals, key = { it.id }) { goal ->
                            SavingsGoalCard(
                                goal = goal,
                                onClick = { onOpenDetail(goal.id) },
                                onEdit = {
                                    editingGoal = goal
                                    viewModel.clearFormErrors()
                                    showFormDialog = true
                                },
                                onDelete = { deletingGoal = goal }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showFormDialog) {
        SavingsGoalFormDialog(
            initial = editingGoal,
            isSubmitting = state.isSubmitting,
            nameError = state.formNameError,
            targetError = state.formTargetError,
            initialError = state.formInitialError,
            dateError = state.formDateError,
            generalError = state.formGeneralError,
            onDismiss = {
                if (!state.isSubmitting) {
                    showFormDialog = false
                    editingGoal = null
                }
            },
            onSave = { name, targetText, targetDate, initialText ->
                viewModel.saveGoal(editingGoal?.id, name, targetText, targetDate, initialText)
            }
        )
    }

    deletingGoal?.let { goal ->
        AlertDialog(
            onDismissRequest = { deletingGoal = null },
            title = { Text("Hapus Target Tabungan?") },
            text = {
                Text("Target \"${goal.name}\" beserta seluruh riwayat setorannya akan dihapus permanen.")
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteGoal(goal)
                    deletingGoal = null
                }) {
                    Text("Hapus", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingGoal = null }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
internal fun savingsStatusStyle(goal: SavingsGoalDto) = when {
    goal.status == "Tercapai" -> Triple(IncomeGreen, IncomeGreenContainer, "Tercapai")
    goal.isOverdue || goal.statusLabel == "Terlambat" -> Triple(WarningAmber, WarningAmberContainer, "Terlambat")
    else -> Triple(InfoBlue, InfoBlueContainer, "Berjalan")
}

@Composable
private fun SavingsGoalCard(
    goal: SavingsGoalDto,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val (accent, container, statusText) = savingsStatusStyle(goal)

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
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                StatusBadge(label = statusText, containerColor = container, contentColor = accent)
            }
            Spacer(modifier = Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { (goal.progressPercent / 100f).coerceIn(0f, 1f) },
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
                    text = "${CurrencyFormatter.formatRupiah(goal.collectedAmount)} / ${CurrencyFormatter.formatRupiah(goal.targetAmount)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${goal.progressPercent}%",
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
                        text = if (goal.remainingAmount > 0) {
                            "Sisa: ${CurrencyFormatter.formatRupiah(goal.remainingAmount)}"
                        } else {
                            "Target telah tercapai!"
                        },
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                    )
                    if (goal.targetDate != null && goal.daysRemaining != null) {
                        val daysText = when {
                            goal.status == "Tercapai" -> "Target: ${DateFormatter.formatShortDate(goal.targetDate)}"
                            goal.daysRemaining < 0 -> "Lewat ${-goal.daysRemaining} hari (${DateFormatter.formatShortDate(goal.targetDate)})"
                            goal.daysRemaining == 0 -> "Batas target hari ini"
                            else -> "${goal.daysRemaining} hari lagi (${DateFormatter.formatShortDate(goal.targetDate)})"
                        }
                        Text(
                            text = daysText,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (goal.isOverdue) WarningAmber else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row {
                    IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Ubah target",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Hapus target",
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
internal fun SavingsGoalFormDialog(
    initial: SavingsGoalDto?,
    isSubmitting: Boolean,
    nameError: String?,
    targetError: String?,
    initialError: String?,
    dateError: String?,
    generalError: String?,
    onDismiss: () -> Unit,
    onSave: (name: String, targetText: String, targetDate: String?, initialText: String) -> Unit
) {
    var name by remember(initial) { mutableStateOf(initial?.name.orEmpty()) }
    var targetText by remember(initial) {
        mutableStateOf(if (initial != null) CurrencyFormatter.formatInputNumber(initial.targetAmount) else "")
    }
    var targetDate by remember(initial) { mutableStateOf(initial?.targetDate) }
    var initialText by remember(initial) { mutableStateOf("0") }
    var showDatePicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Buat Target Tabungan" else "Ubah Target Tabungan") },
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
                    label = { Text("Nama Target") },
                    placeholder = { Text("Mis. Beli Laptop") },
                    isError = nameError != null,
                    supportingText = nameError?.let { msg -> { Text(msg) } },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = targetText,
                    onValueChange = { targetText = CurrencyFormatter.sanitizeMoneyInput(it) },
                    label = { Text("Nominal Target (Rp)") },
                    placeholder = { Text("Mis. 8000000") },
                    isError = targetError != null,
                    supportingText = targetError?.let { msg -> { Text(msg) } },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                if (initial == null) {
                    OutlinedTextField(
                        value = initialText,
                        onValueChange = { initialText = CurrencyFormatter.sanitizeMoneyInput(it) },
                        label = { Text("Jumlah Awal Terkumpul (Rp, Opsional)") },
                        placeholder = { Text("0") },
                        isError = initialError != null,
                        supportingText = (initialError ?: "Jika > 0, otomatis dicatat sebagai setoran pertama.").let { msg ->
                            { Text(msg) }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = targetDate?.let { "${DateFormatter.formatShortDate(it)} ($it)" }.orEmpty(),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Tanggal Target (Opsional)") },
                        placeholder = { Text("Tanpa batas tanggal") },
                        trailingIcon = {
                            if (targetDate != null) {
                                IconButton(onClick = { targetDate = null }) {
                                    Icon(Icons.Outlined.Close, contentDescription = "Hapus tanggal target")
                                }
                            } else {
                                Icon(Icons.Outlined.CalendarToday, contentDescription = null)
                            }
                        },
                        isError = dateError != null,
                        supportingText = dateError?.let { msg -> { Text(msg) } },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (targetDate == null) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .clickable { showDatePicker = true }
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.8f)
                                .height(56.dp)
                                .clickable { showDatePicker = true }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, targetText, targetDate, initialText) },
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

    if (showDatePicker) {
        DatePickerModal(
            initialIsoDate = targetDate ?: DateFormatter.todayIso(),
            onDateSelected = { targetDate = it },
            onDismiss = { showDatePicker = false }
        )
    }
}
