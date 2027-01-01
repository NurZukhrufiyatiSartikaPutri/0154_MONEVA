package com.example.moneva.ui.reports

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SaveAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.moneva.core.storage.LocalReportStorage
import com.example.moneva.core.storage.ParsedCsvReport
import com.example.moneva.core.storage.SavedReportFile
import com.example.moneva.core.util.CurrencyFormatter
import com.example.moneva.core.util.DateFormatter
import com.example.moneva.ui.components.DatePickerModal
import com.example.moneva.ui.components.EmptyStateView
import com.example.moneva.ui.components.ErrorStateView
import com.example.moneva.ui.components.InlineErrorBanner
import com.example.moneva.ui.components.LoadingView
import com.example.moneva.ui.components.SelectionDialog
import com.example.moneva.ui.theme.BrandPrimary
import com.example.moneva.ui.theme.BrandPrimaryDark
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
    val blueBorder = Color(0xFFDBEAFE)
    val softBlue = Color(0xFFEFF6FF)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .heightIn(max = 560.dp),
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            shadowElevation = 10.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header gradasi biru–putih
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(listOf(BrandPrimary, BrandPrimaryDark)))
                        .padding(horizontal = 20.dp, vertical = 18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(Color.White.copy(alpha = 0.2f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.FolderOpen,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Riwayat Laporan Tersimpan",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                            Text(
                                text = if (files.isEmpty()) "Penyimpanan CSV Lokal" else "${files.size} file laporan CSV di perangkat",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Tutup",
                                tint = Color.White
                            )
                        }
                    }
                }

                // Isi daftar kartu file laporan
                if (files.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .background(softBlue, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Description,
                                contentDescription = null,
                                tint = BrandPrimary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Belum Ada File Laporan",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = Color(0xFF0F172A)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tekan \"Simpan CSV\" di halaman Laporan untuk menyimpan arsip laporan ke perangkat.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF64748B),
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(files, key = { it.fileName }) { file ->
                            val sizeKb = ((file.sizeBytes + 1023) / 1024).coerceAtLeast(1)
                            val friendlyPeriod = remember(file.fileName) {
                                LocalReportStorage.extractPeriodFromFileName(file.fileName)?.let { (from, to) ->
                                    "${DateFormatter.formatShortDate(from)} – ${DateFormatter.formatShortDate(to)}"
                                } ?: file.fileName
                            }

                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpen(file) },
                                shape = RoundedCornerShape(16.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, blueBorder)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .background(softBlue, RoundedCornerShape(12.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Description,
                                            contentDescription = null,
                                            tint = BrandPrimary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = friendlyPeriod,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                            color = Color(0xFF0F172A),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "$sizeKb KB • CSV Lokal",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                            color = BrandPrimary
                                        )
                                        Text(
                                            text = file.fileName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFF94A3B8),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Button(
                                        onClick = { onOpen(file) },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = BrandPrimary,
                                            contentColor = Color.White
                                        ),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier.height(34.dp)
                                    ) {
                                        Text("Buka", style = MaterialTheme.typography.labelMedium)
                                    }
                                    IconButton(
                                        onClick = { onDelete(file) },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = "Hapus file laporan",
                                            tint = ExpenseRed,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Footer putih bersih
                HorizontalDivider(color = Color(0xFFE2E8F0))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrandPrimary,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                    ) {
                        Text("Tutup", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportFilePreviewDialog(
    fileName: String,
    content: String,
    onDismiss: () -> Unit
) {
    val parsedReport = remember(content) { LocalReportStorage.parseCsvReport(content) }
    var showRawCsv by remember(content) { mutableStateOf(parsedReport == null) }

    val displayPeriod = remember(parsedReport, fileName) {
        val raw = parsedReport?.periodRaw
        if (raw != null && raw.contains(" s.d. ")) {
            val parts = raw.split(" s.d. ")
            if (parts.size == 2) {
                "${DateFormatter.formatShortDate(parts[0].trim())} – ${DateFormatter.formatShortDate(parts[1].trim())}"
            } else {
                raw
            }
        } else {
            LocalReportStorage.extractPeriodFromFileName(fileName)?.let { (from, to) ->
                "${DateFormatter.formatShortDate(from)} – ${DateFormatter.formatShortDate(to)}"
            } ?: "Arsip Laporan"
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 650.dp),
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFFF8FBFF),
            shadowElevation = 12.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header gradasi biru aesthetic
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(listOf(BrandPrimary, BrandPrimaryDark)))
                        .padding(horizontal = 20.dp, vertical = 16.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .background(Color.White.copy(alpha = 0.2f), RoundedCornerShape(11.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Assessment,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Laporan Keuangan MONEVA",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                                Text(
                                    text = displayPeriod,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.9f)
                                )
                            }
                            IconButton(onClick = onDismiss) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Tutup pratinjau",
                                    tint = Color.White
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        // Chip nama file 1 baris rapi
                        Surface(
                            color = Color.White.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Description,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.9f),
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = fileName,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                    color = Color.White.copy(alpha = 0.95f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Toggle pil Biru-Putih: Ringkasan Rapi | CSV Mentah
                if (parsedReport != null) {
                    Surface(
                        color = Color.White,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                                .background(Color(0xFFEFF6FF), RoundedCornerShape(12.dp))
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            PreviewTabPill(
                                text = "Ringkasan Rapi",
                                selected = !showRawCsv,
                                onClick = { showRawCsv = false },
                                modifier = Modifier.weight(1f)
                            )
                            PreviewTabPill(
                                text = "CSV Mentah",
                                selected = showRawCsv,
                                onClick = { showRawCsv = true },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    HorizontalDivider(color = Color(0xFFE2E8F0))
                }

                // Konten scrollable
                if (!showRawCsv && parsedReport != null) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ParsedReportPrettyContent(report = parsedReport)
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .padding(16.dp)
                            .background(Color.White, RoundedCornerShape(14.dp))
                            .verticalScroll(rememberScrollState())
                            .horizontalScroll(rememberScrollState())
                            .padding(14.dp)
                    ) {
                        Text(
                            text = content.trimEnd(),
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = FontFamily.Monospace,
                                lineHeight = 20.sp
                            ),
                            color = Color(0xFF1E293B),
                            softWrap = false
                        )
                    }
                }

                // Footer tombol Tutup biru penuh
                HorizontalDivider(color = Color(0xFFE2E8F0))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrandPrimary,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                    ) {
                        Text("Tutup", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewTabPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(9.dp),
        color = if (selected) BrandPrimary else Color.Transparent
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) Color.White else BrandPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 8.dp)
        )
    }
}

@Composable
private fun ParsedReportPrettyContent(report: ParsedCsvReport) {
    val blueBorder = Color(0xFFDBEAFE)
    val softBlue = Color(0xFFEFF6FF)
    val stripedBlue = Color(0xFFF4F8FF)
    val categoryTypeLabel = when (report.categoryType) {
        "INCOME" -> "Pemasukan"
        "EXPENSE" -> "Pengeluaran"
        else -> report.categoryType.orEmpty()
    }
    val groupByLabel = when (report.trendGroupBy) {
        "day" -> "Harian"
        "week" -> "Mingguan"
        "month" -> "Bulanan"
        else -> report.trendGroupBy.orEmpty()
    }

    // Baris chip metadata sumber & jumlah transaksi
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            color = softBlue,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, blueBorder),
            modifier = Modifier.weight(1f)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.AccountBalanceWallet,
                    contentDescription = null,
                    tint = BrandPrimary,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = report.sourceLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = Color(0xFF102A5C),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Surface(
            color = softBlue,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, blueBorder)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ReceiptLong,
                    contentDescription = null,
                    tint = BrandPrimary,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "${report.transactionCount} Transaksi",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = Color(0xFF102A5C)
                )
            }
        }
    }

    // Kartu Ringkasan Arus Kas (Biru lembut & Putih)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, blueBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(softBlue, RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Column {
                    Text(
                        text = "Arus Kas Bersih",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = BrandPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = CurrencyFormatter.formatRupiah(report.netCashflow),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (report.netCashflow >= 0) BrandPrimaryDark else ExpenseRed
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MiniReportMetric(
                    label = "Pemasukan",
                    value = CurrencyFormatter.formatRupiah(report.totalIncome),
                    valueColor = IncomeGreen,
                    bgColor = Color(0xFFF0FDF4),
                    modifier = Modifier.weight(1f)
                )
                MiniReportMetric(
                    label = "Pengeluaran",
                    value = CurrencyFormatter.formatRupiah(report.totalExpense),
                    valueColor = ExpenseRed,
                    bgColor = Color(0xFFFEF2F2),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    // Kartu Distribusi per Kategori
    if (report.categories.isNotEmpty()) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = Color.White,
            border = BorderStroke(1.dp, blueBorder)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Distribusi per Kategori",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFF0F172A)
                    )
                    if (categoryTypeLabel.isNotBlank()) {
                        Surface(color = softBlue, shape = RoundedCornerShape(8.dp)) {
                            Text(
                                text = categoryTypeLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = BrandPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                report.categories.forEachIndexed { index, item ->
                    val progress = (item.percentage / 100.0).toFloat().coerceIn(0f, 1f)
                    val pctText = String.format(java.util.Locale.forLanguageTag("id-ID"), "%.1f%%", item.percentage)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item.name,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = Color(0xFF1E293B),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = CurrencyFormatter.formatRupiah(item.amount),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF0F172A)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(color = softBlue, shape = RoundedCornerShape(6.dp)) {
                                Text(
                                    text = pctText,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = BrandPrimary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = if (index == 0) BrandPrimary else Color(0xFF38BDF8),
                            trackColor = softBlue,
                            strokeCap = StrokeCap.Round
                        )
                    }
                }
            }
        }
    }

    // Kartu Tren Pemasukan & Pengeluaran (tabel bergaris rapi biru–putih)
    if (report.trends.isNotEmpty()) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = Color.White,
            border = BorderStroke(1.dp, blueBorder)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Tren Arus Kas",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFF0F172A)
                    )
                    if (groupByLabel.isNotBlank()) {
                        Surface(color = softBlue, shape = RoundedCornerShape(8.dp)) {
                            Text(
                                text = groupByLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = BrandPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                // Header tabel biru muda
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(softBlue)
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Periode",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFF102A5C),
                        modifier = Modifier.weight(0.9f)
                    )
                    Text(
                        text = "Masuk",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFF102A5C),
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(1.05f)
                    )
                    Text(
                        text = "Keluar",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFF102A5C),
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(1.05f)
                    )
                    Text(
                        text = "Selisih",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFF102A5C),
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(1.1f)
                    )
                }

                report.trends.forEachIndexed { idx, point ->
                    val label = DateFormatter.formatTrendLabel(
                        point.period,
                        report.trendGroupBy ?: "day"
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (idx % 2 == 0) Color.White else stripedBlue)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = Color(0xFF1E293B),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(0.9f)
                        )
                        Text(
                            text = CurrencyFormatter.formatRupiah(point.income),
                            style = MaterialTheme.typography.labelSmall,
                            color = IncomeGreen,
                            textAlign = TextAlign.End,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1.05f)
                        )
                        Text(
                            text = CurrencyFormatter.formatRupiah(point.expense),
                            style = MaterialTheme.typography.labelSmall,
                            color = ExpenseRed,
                            textAlign = TextAlign.End,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1.05f)
                        )
                        Text(
                            text = CurrencyFormatter.formatRupiah(point.netCashflow),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (point.netCashflow >= 0) BrandPrimaryDark else ExpenseRed,
                            textAlign = TextAlign.End,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1.1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniReportMetric(
    label: String,
    value: String,
    valueColor: Color,
    bgColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(bgColor, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 9.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFF64748B)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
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
