package com.example.moneva.ui.savings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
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
import com.example.moneva.data.remote.dto.SavingsContributionDto
import com.example.moneva.ui.components.DatePickerModal
import com.example.moneva.ui.components.EmptyStateView
import com.example.moneva.ui.components.ErrorStateView
import com.example.moneva.ui.components.InlineErrorBanner
import com.example.moneva.ui.components.LoadingView
import com.example.moneva.ui.components.StatusBadge
import com.example.moneva.ui.theme.IncomeGreen
import com.example.moneva.ui.theme.IncomeGreenContainer
import com.example.moneva.ui.theme.WarningAmber

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavingsGoalDetailScreen(
    viewModel: SavingsGoalDetailViewModel,
    onNavigateBack: () -> Unit,
    onGoalDeleted: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var showContribDialog by remember { mutableStateOf(false) }
    var editingContrib by remember { mutableStateOf<SavingsContributionDto?>(null) }
    var deletingContrib by remember { mutableStateOf<SavingsContributionDto?>(null) }
    var showEditGoalDialog by remember { mutableStateOf(false) }
    var showDeleteGoalDialog by remember { mutableStateOf(false) }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.consumeMessage()
        }
    }

    LaunchedEffect(state.closeContribFormSignal) {
        if (state.closeContribFormSignal > 0) {
            showContribDialog = false
            editingContrib = null
        }
    }

    LaunchedEffect(state.closeGoalFormSignal) {
        if (state.closeGoalFormSignal > 0) {
            showEditGoalDialog = false
        }
    }

    LaunchedEffect(state.isGoalDeleted) {
        if (state.isGoalDeleted) onGoalDeleted()
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0, 0, 0, 0),
                title = {
                    Text(
                        text = state.detail?.name ?: "Detail Target",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Kembali")
                    }
                },
                actions = {
                    if (state.detail != null) {
                        IconButton(onClick = {
                            viewModel.clearGoalErrors()
                            showEditGoalDialog = true
                        }) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Ubah target")
                        }
                        IconButton(onClick = { showDeleteGoalDialog = true }) {
                            Icon(
                                Icons.Outlined.DeleteOutline,
                                contentDescription = "Hapus target",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            if (state.detail != null) {
                ExtendedFloatingActionButton(
                    onClick = {
                        editingContrib = null
                        viewModel.clearContribErrors()
                        showContribDialog = true
                    },
                    icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                    text = { Text("Tambah Tabungan") },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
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
                state.isLoading -> LoadingView("Memuat detail target...")
                state.errorMessage != null && state.detail == null -> ErrorStateView(
                    message = state.errorMessage.orEmpty(),
                    onRetry = { viewModel.loadDetail(initial = true) }
                )
                else -> {
                    val detail = state.detail ?: return@Box
                    val summary = detail.toSummary()
                    val (accent, container, statusText) = savingsStatusStyle(summary)

                    LazyColumn(
                        contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 96.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (state.errorMessage != null) {
                            item {
                                InlineErrorBanner(
                                    message = state.errorMessage.orEmpty(),
                                    onRetry = { viewModel.loadDetail(initial = false) }
                                )
                            }
                        }

                        item {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Progres Tabungan",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        StatusBadge(label = statusText, containerColor = container, contentColor = accent)
                                    }

                                    Text(
                                        text = CurrencyFormatter.formatRupiah(detail.collectedAmount),
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = accent
                                    )
                                    Text(
                                        text = "dari target ${CurrencyFormatter.formatRupiah(detail.targetAmount)}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    LinearProgressIndicator(
                                        progress = { (detail.progressPercent / 100f).coerceIn(0f, 1f) },
                                        color = accent,
                                        trackColor = container,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(10.dp)
                                            .clip(RoundedCornerShape(5.dp))
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = if (detail.remainingAmount > 0) {
                                                "Sisa: ${CurrencyFormatter.formatRupiah(detail.remainingAmount)}"
                                            } else {
                                                "Target sudah tercapai"
                                            },
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                                        )
                                        Text(
                                            text = "${detail.progressPercent}%",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                            color = accent
                                        )
                                    }

                                    if (detail.targetDate != null && detail.daysRemaining != null) {
                                        val daysInfo = when {
                                            detail.status == "Tercapai" -> "Tanggal target: ${DateFormatter.formatShortDate(detail.targetDate)}"
                                            detail.daysRemaining < 0 -> "Terlambat ${-detail.daysRemaining} hari dari ${DateFormatter.formatShortDate(detail.targetDate)}"
                                            detail.daysRemaining == 0 -> "Batas target hari ini (${DateFormatter.formatShortDate(detail.targetDate)})"
                                            else -> "${detail.daysRemaining} hari lagi menuju ${DateFormatter.formatShortDate(detail.targetDate)}"
                                        }
                                        Text(
                                            text = daysInfo,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (detail.isOverdue) WarningAmber else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            Text(
                                text = "Riwayat Setoran (${detail.contributions.size})",
                                style = MaterialTheme.typography.titleLarge,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }

                        if (detail.contributions.isEmpty()) {
                            item {
                                Card(
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                ) {
                                    EmptyStateView(
                                        title = "Belum ada setoran",
                                        subtitle = "Ketuk \"Tambah Tabungan\" untuk mencatat setoran pertama Anda.",
                                        icon = Icons.Outlined.Savings
                                    )
                                }
                            }
                        } else {
                            items(detail.contributions, key = { it.id }) { contrib ->
                                ContributionRowCard(
                                    contribution = contrib,
                                    onEdit = {
                                        editingContrib = contrib
                                        viewModel.clearContribErrors()
                                        showContribDialog = true
                                    },
                                    onDelete = { deletingContrib = contrib }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showContribDialog) {
        ContributionFormDialog(
            initial = editingContrib,
            isSubmitting = state.isSubmitting,
            amountError = state.contribAmountError,
            dateError = state.contribDateError,
            noteError = state.contribNoteError,
            generalError = state.contribGeneralError,
            onDismiss = {
                if (!state.isSubmitting) {
                    showContribDialog = false
                    editingContrib = null
                }
            },
            onSave = { amountText, dateIso, note ->
                viewModel.saveContribution(editingContrib?.id, amountText, dateIso, note)
            }
        )
    }

    if (showEditGoalDialog && state.detail != null) {
        SavingsGoalFormDialog(
            initial = state.detail!!.toSummary(),
            isSubmitting = state.isSubmitting,
            nameError = state.goalNameError,
            targetError = state.goalTargetError,
            initialError = null,
            dateError = state.goalDateError,
            generalError = state.goalGeneralError,
            onDismiss = { if (!state.isSubmitting) showEditGoalDialog = false },
            onSave = { name, targetText, targetDate, _ ->
                viewModel.updateGoal(name, targetText, targetDate)
            }
        )
    }

    deletingContrib?.let { item ->
        AlertDialog(
            onDismissRequest = { deletingContrib = null },
            title = { Text("Hapus Setoran?") },
            text = {
                Text("Setoran sebesar ${CurrencyFormatter.formatRupiah(item.amount)} pada ${DateFormatter.formatShortDate(item.contributionDate)} akan dihapus dan progres target akan dihitung ulang.")
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteContribution(item)
                    deletingContrib = null
                }) {
                    Text("Hapus", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingContrib = null }) {
                    Text("Batal")
                }
            }
        )
    }

    if (showDeleteGoalDialog && state.detail != null) {
        AlertDialog(
            onDismissRequest = { showDeleteGoalDialog = false },
            title = { Text("Hapus Target Tabungan?") },
            text = {
                Text("Target \"${state.detail!!.name}\" beserta seluruh riwayat setorannya akan dihapus permanen.")
            },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteGoalDialog = false
                    viewModel.deleteGoal()
                }) {
                    Text("Hapus", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteGoalDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
private fun ContributionRowCard(
    contribution: SavingsContributionDto,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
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
                    .background(IncomeGreenContainer, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Savings,
                    contentDescription = null,
                    tint = IncomeGreen,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "+${CurrencyFormatter.formatRupiah(contribution.amount)}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = IncomeGreen
                )
                Text(
                    text = DateFormatter.formatShortDate(contribution.contributionDate),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!contribution.note.isNullOrBlank()) {
                    Text(
                        text = contribution.note,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = "Ubah setoran",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "Hapus setoran",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun ContributionFormDialog(
    initial: SavingsContributionDto?,
    isSubmitting: Boolean,
    amountError: String?,
    dateError: String?,
    noteError: String?,
    generalError: String?,
    onDismiss: () -> Unit,
    onSave: (amountText: String, dateIso: String, note: String) -> Unit
) {
    var amountText by remember(initial) {
        mutableStateOf(if (initial != null) CurrencyFormatter.formatInputNumber(initial.amount) else "")
    }
    var dateIso by remember(initial) {
        mutableStateOf(initial?.contributionDate ?: DateFormatter.todayIso())
    }
    var note by remember(initial) { mutableStateOf(initial?.note.orEmpty()) }
    var showDatePicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Tambah Tabungan" else "Ubah Setoran") },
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
                    value = amountText,
                    onValueChange = { amountText = CurrencyFormatter.sanitizeMoneyInput(it) },
                    label = { Text("Nominal Setoran (Rp)") },
                    placeholder = { Text("Mis. 250000") },
                    isError = amountError != null,
                    supportingText = amountError?.let { msg -> { Text(msg) } },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = "${DateFormatter.formatShortDate(dateIso)} ($dateIso)",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Tanggal Setoran") },
                        trailingIcon = { Icon(Icons.Outlined.CalendarToday, contentDescription = null) },
                        isError = dateError != null,
                        supportingText = dateError?.let { msg -> { Text(msg) } },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clickable { showDatePicker = true }
                    )
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Catatan (Opsional)") },
                    placeholder = { Text("Mis. Sisihkan uang saku") },
                    isError = noteError != null,
                    supportingText = noteError?.let { msg -> { Text(msg) } },
                    maxLines = 2,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(amountText, dateIso, note) },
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
            initialIsoDate = dateIso,
            onDateSelected = { dateIso = it },
            onDismiss = { showDatePicker = false }
        )
    }
}
