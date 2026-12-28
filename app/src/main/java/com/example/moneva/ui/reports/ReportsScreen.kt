package com.example.moneva.ui.reports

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SaveAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.moneva.core.storage.SavedReportFile
import com.example.moneva.core.util.CurrencyFormatter
import com.example.moneva.core.util.DateFormatter
import com.example.moneva.ui.components.DatePickerModal
import com.example.moneva.ui.components.EmptyStateView
import com.example.moneva.ui.components.ErrorStateView
import com.example.moneva.ui.components.InlineErrorBanner
import com.example.moneva.ui.components.LoadingView
import com.example.moneva.ui.components.SelectionDialog
import com.example.moneva.ui.theme.ExpenseRed
import com.example.moneva.ui.theme.IncomeGreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(
    viewModel: ReportsViewModel,
    onShowMessage: (String) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showSourcePicker by remember { mutableStateOf(false) }
    var showFromPicker by remember { mutableStateOf(false) }
    var showToPicker by remember { mutableStateOf(false) }
    var showSavedFilesDialog by remember { mutableStateOf(false) }

    LaunchedEffect(state.fileMessage) {
        state.fileMessage?.let { msg ->
            onShowMessage(msg)
            viewModel.consumeFileMessage()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Laporan Keuangan",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f)
            )
            Row {
                IconButton(
                    onClick = { viewModel.exportCurrentReportCsv() },
                    enabled = state.summary != null
                ) {
                    Icon(
                        imageVector = Icons.Outlined.SaveAlt,
                        contentDescription = "Simpan laporan ke file lokal",
                        tint = if (state.summary != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = {
                    viewModel.loadSavedFiles()
                    showSavedFilesDialog = true
                }) {
                    Icon(
                        imageVector = Icons.Outlined.FolderOpen,
                        contentDescription = "File laporan tersimpan",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = { viewModel.loadReports() }) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = "Muat ulang laporan",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Preset periode & filter sumber uang
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ReportPeriodPreset.entries.forEach { preset ->
                FilterChip(
                    selected = state.preset == preset,
                    onClick = { viewModel.selectPreset(preset) },
                    label = { Text(preset.label) }
                )
            }
            FilterChip(
                selected = state.selectedSource != null,
                onClick = { showSourcePicker = true },
                label = { Text(state.selectedSource?.name ?: "Semua Sumber") }
            )
        }

        // Input rentang tanggal kustom
        if (state.preset == ReportPeriodPreset.CUSTOM) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(modifier = Modifier.weight(1f)) {
                        OutlinedTextField(
                            value = DateFormatter.formatShortDate(state.fromDate),
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Dari") },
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
                    Box(modifier = Modifier.weight(1f)) {
                        OutlinedTextField(
                            value = DateFormatter.formatShortDate(state.toDate),
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Sampai") },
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
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("day" to "Harian", "week" to "Mingguan", "month" to "Bulanan").forEach { (code, label) ->
                        FilterChip(
                            selected = state.groupBy == code,
                            onClick = { viewModel.selectGroupBy(code) },
                            label = { Text(label) }
                        )
                    }
                }
            }
        }

        if (state.isRefreshing) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }

        if (state.errorMessage != null && state.summary != null) {
            InlineErrorBanner(
                message = state.errorMessage.orEmpty(),
                onRetry = { viewModel.loadReports() },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }

        when {
            state.isLoading -> LoadingView("Menghitung laporan keuangan...")
            state.errorMessage != null && state.summary == null -> ErrorStateView(
                message = state.errorMessage.orEmpty(),
                onRetry = { viewModel.loadReports() }
            )
            state.summary?.isEmpty == true -> PullToRefreshBox(
                isRefreshing = state.isRefreshing,
                onRefresh = { viewModel.loadReports() },
                modifier = Modifier.fillMaxSize()
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    item {
                        EmptyStateView(
                            title = "Belum ada data pada periode ini",
                            subtitle = "Periode ${DateFormatter.formatShortDate(state.fromDate)} - ${DateFormatter.formatShortDate(state.toDate)} belum memiliki catatan transaksi.",
                            icon = Icons.Outlined.Assessment
                        )
                    }
                }
            }
            else -> {
                val summary = state.summary ?: return
                PullToRefreshBox(
                    isRefreshing = state.isRefreshing,
                    onRefresh = { viewModel.loadReports() },
                    modifier = Modifier.fillMaxSize()
                ) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Ringkasan Arus Kas",
                                    style = MaterialTheme.typography.titleLarge
                                )
                                Text(
                                    text = "${DateFormatter.formatShortDate(summary.period.from)} - ${DateFormatter.formatShortDate(summary.period.to)} • ${summary.transactionCount} transaksi",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    SummaryStatBox(
                                        label = "Pemasukan",
                                        value = CurrencyFormatter.formatRupiah(summary.totalIncome),
                                        valueColor = IncomeGreen,
                                        modifier = Modifier.weight(1f)
                                    )
                                    SummaryStatBox(
                                        label = "Pengeluaran",
                                        value = CurrencyFormatter.formatRupiah(summary.totalExpense),
                                        valueColor = ExpenseRed,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                SummaryStatBox(
                                    label = "Selisih (Arus Kas Bersih)",
                                    value = CurrencyFormatter.formatRupiah(summary.netCashflow),
                                    valueColor = if (summary.netCashflow >= 0) IncomeGreen else ExpenseRed,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text(
                                    text = "Catatan: Transfer antar-sumber uang dan setoran target tabungan tidak dihitung dalam laporan arus kas.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { viewModel.exportCurrentReportCsv() },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.SaveAlt,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Simpan CSV", maxLines = 1)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            viewModel.loadSavedFiles()
                                            showSavedFilesDialog = true
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.FolderOpen,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("File (${state.savedFiles.size})", maxLines = 1)
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = "Distribusi per Kategori",
                                    style = MaterialTheme.typography.titleLarge
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(
                                        selected = state.categoryChartType == "EXPENSE",
                                        onClick = { viewModel.selectCategoryChartType("EXPENSE") },
                                        label = { Text("Pengeluaran") }
                                    )
                                    FilterChip(
                                        selected = state.categoryChartType == "INCOME",
                                        onClick = { viewModel.selectCategoryChartType("INCOME") },
                                        label = { Text("Pemasukan") }
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                val catData = state.byCategory
                                CategoryPieChart(
                                    items = catData?.items.orEmpty(),
                                    totalAmount = catData?.totalAmount ?: 0.0,
                                    typeLabel = if (state.categoryChartType == "EXPENSE") "pengeluaran" else "pemasukan"
                                )
                            }
                        }
                    }

                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = "Tren Pemasukan & Pengeluaran",
                                    style = MaterialTheme.typography.titleLarge
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                TrendBarChart(
                                    items = state.trend?.items.orEmpty(),
                                    groupBy = state.groupBy
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    }

    if (showSourcePicker) {
        SelectionDialog(
            title = "Filter Sumber Uang",
            items = state.availableSources,
            selectedItem = state.selectedSource,
            itemLabel = { it.name },
            itemSubtitle = { if (!it.isActive) "Diarsipkan" else null },
            includeNoneOption = true,
            noneLabel = "Semua Sumber Uang",
            onSelectNone = { viewModel.selectSource(null) },
            onSelect = { viewModel.selectSource(it) },
            onDismiss = { showSourcePicker = false }
        )
    }

    if (showFromPicker) {
        DatePickerModal(
            initialIsoDate = state.fromDate,
            onDateSelected = { viewModel.onCustomRangeChange(it, state.toDate) },
            onDismiss = { showFromPicker = false }
        )
    }

    if (showToPicker) {
        DatePickerModal(
            initialIsoDate = state.toDate,
            onDateSelected = { viewModel.onCustomRangeChange(state.fromDate, it) },
            onDismiss = { showToPicker = false }
        )
    }

    if (showSavedFilesDialog) {
        SavedReportsDialog(
            files = state.savedFiles,
            onOpen = { file ->
                showSavedFilesDialog = false
                viewModel.openSavedFile(file.fileName)
            },
            onDelete = { file -> viewModel.deleteSavedFile(file.fileName) },
            onDismiss = { showSavedFilesDialog = false }
        )
    }

    val previewName = state.previewFileName
    val previewContent = state.previewContent
    if (previewName != null && previewContent != null) {
        ReportFilePreviewDialog(
            fileName = previewName,
            content = previewContent,
            onDismiss = { viewModel.closePreview() }
        )
    }
}

@Composable
private fun SavedReportsDialog(
    files: List<SavedReportFile>,
    onOpen: (SavedReportFile) -> Unit,
    onDelete: (SavedReportFile) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("File Laporan Lokal (${files.size})") },
        text = {
            if (files.isEmpty()) {
                Text(
                    text = "Belum ada file laporan tersimpan. Tekan \"Simpan CSV\" untuk menyimpan laporan ke perangkat.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(files, key = { it.fileName }) { file ->
                        val sizeKb = ((file.sizeBytes + 1023) / 1024).coerceAtLeast(1)
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = file.fileName,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${sizeKb} KB • CSV Lokal",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(onClick = { onOpen(file) }) {
                                    Text("Baca")
                                }
                                IconButton(onClick = { onDelete(file) }) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "Hapus file laporan",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                            HorizontalDivider()
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("Tutup")
            }
        }
    )
}

@Composable
private fun ReportFilePreviewDialog(
    fileName: String,
    content: String,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = fileName,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                    .verticalScroll(rememberScrollState())
                    .padding(10.dp)
            ) {
                Text(
                    text = content,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("Tutup")
            }
        }
    )
}

@Composable
private fun SummaryStatBox(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            .padding(12.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = valueColor
        )
    }
}
