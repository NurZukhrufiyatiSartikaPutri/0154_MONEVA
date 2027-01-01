package com.example.moneva.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import com.example.moneva.core.util.CurrencyFormatter
import com.example.moneva.core.util.DateFormatter
import com.example.moneva.data.remote.dto.BudgetAlertDto
import com.example.moneva.data.remote.dto.ErrorDetails
import com.example.moneva.ui.theme.ExpenseRed
import com.example.moneva.ui.theme.ExpenseRedContainer
import com.example.moneva.ui.theme.WarningAmber
import com.example.moneva.ui.theme.WarningAmberContainer

/**
 * Dialog konfirmasi saat backend mengembalikan 409 INSUFFICIENT_BALANCE (REQ-TRX-8 & REQ-TRF-5).
 */
@Composable
fun OverdraftConfirmDialog(
    details: ErrorDetails?,
    message: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Outlined.WarningAmber,
                contentDescription = null,
                tint = WarningAmber,
                modifier = Modifier.size(32.dp)
            )
        },
        title = { Text("Saldo Tidak Mencukupi") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (details != null) {
                        "Nominal melebihi saldo sumber uang yang tersedia. Anda tetap dapat melanjutkan bila pencatatan sebelumnya belum lengkap."
                    } else {
                        message
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
                if (details != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    details.currentBalance?.let {
                        DetailRow("Saldo tersedia", CurrencyFormatter.formatRupiah(it))
                    }
                    details.amount?.let {
                        DetailRow("Total dibutuhkan", CurrencyFormatter.formatRupiah(it))
                    }
                    details.shortfall?.let {
                        DetailRow("Kekurangan", CurrencyFormatter.formatRupiah(it), highlightError = true)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = WarningAmber,
                    contentColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Text("Tetap Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}

@Composable
private fun DetailRow(label: String, value: String, highlightError: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = if (highlightError) ExpenseRed else MaterialTheme.colorScheme.onSurface
        )
    }
}

/**
 * Dialog informasi peringatan anggaran dari respons POST/PUT/DELETE /transactions (REQ-BDG-5..7).
 */
@Composable
fun BudgetAlertDialog(
    alert: BudgetAlertDto,
    onDismiss: () -> Unit
) {
    val isExceeded = alert.status == "EXCEEDED"
    val accent = if (isExceeded) ExpenseRed else WarningAmber
    val container = if (isExceeded) ExpenseRedContainer else WarningAmberContainer
    val title = if (isExceeded) "Anggaran Melewati Batas" else "Anggaran Mendekati Batas"
    val badgeLabel = if (isExceeded) "Melewati Batas" else "Mendekati Batas"

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Outlined.WarningAmber,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(32.dp)
            )
        },
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = alert.categoryName.orEmpty().ifBlank { "Kategori Anggaran" },
                        style = MaterialTheme.typography.titleMedium
                    )
                    StatusBadge(label = badgeLabel, containerColor = container, contentColor = accent)
                }
                LinearProgressIndicator(
                    progress = { (alert.usedPercent / 100f).coerceIn(0f, 1f) },
                    color = accent,
                    trackColor = container,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
                Text(
                    text = "Terpakai ${CurrencyFormatter.formatRupiah(alert.usedAmount)} dari batas ${CurrencyFormatter.formatRupiah(alert.limitAmount)} (${alert.usedPercent}%).",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "Transaksi Anda tetap berhasil disimpan.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("Mengerti")
            }
        }
    )
}

/**
 * Dialog pemilih item generik (Sumber Uang, Kategori, dll.).
 */
@Composable
fun <T> SelectionDialog(
    title: String,
    items: List<T>,
    selectedItem: T?,
    itemLabel: (T) -> String,
    itemSubtitle: ((T) -> String?)? = null,
    includeNoneOption: Boolean = false,
    noneLabel: String = "Semua",
    onSelectNone: (() -> Unit)? = null,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            if (items.isEmpty() && !includeNoneOption) {
                Text(
                    text = "Belum ada pilihan yang tersedia.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                    if (includeNoneOption && onSelectNone != null) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSelectNone()
                                        onDismiss()
                                    }
                                    .padding(vertical = 12.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = noneLabel,
                                    style = MaterialTheme.typography.bodyLarge,
                                    modifier = Modifier.weight(1f)
                                )
                                if (selectedItem == null) {
                                    Icon(
                                        imageVector = Icons.Outlined.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            HorizontalDivider()
                        }
                    }
                    items(items) { item ->
                        val isSelected = item == selectedItem
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelect(item)
                                    onDismiss()
                                }
                                .padding(vertical = 12.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = itemLabel(item),
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                )
                                val sub = itemSubtitle?.invoke(item)
                                if (!sub.isNullOrBlank()) {
                                    Text(
                                        text = sub,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (isSelected) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        HorizontalDivider()
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Tutup")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickerModal(
    initialIsoDate: String,
    minIsoDate: String? = null,
    maxIsoDate: String? = null,
    onDateSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val minDate = minIsoDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    val maxDate = maxIsoDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    val minMillis = minDate?.let { DateFormatter.isoDateToEpochMillis(it.toString()) }
    val maxMillis = maxDate?.let { DateFormatter.isoDateToEpochMillis(it.toString()) }

    val currentYear = LocalDate.now().year
    val startYear = minDate?.year ?: 2020
    val endYear = maxDate?.year ?: (currentYear + 10)
    val safeYearRange = startYear..maxOf(startYear, endYear)

    val parsedInitial = runCatching { LocalDate.parse(initialIsoDate) }.getOrNull()
        ?: LocalDate.now()
    val clampedInitial = when {
        minDate != null && parsedInitial.isBefore(minDate) -> minDate
        maxDate != null && parsedInitial.isAfter(maxDate) -> maxDate
        else -> parsedInitial
    }.let { candidate ->
        when {
            candidate.year < safeYearRange.first -> LocalDate.of(safeYearRange.first, 1, 1)
            candidate.year > safeYearRange.last -> LocalDate.of(safeYearRange.last, 12, 31)
            else -> candidate
        }
    }

    val state = rememberDatePickerState(
        initialSelectedDateMillis = DateFormatter.isoDateToEpochMillis(clampedInitial.toString()),
        yearRange = safeYearRange,
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                val afterMin = minMillis == null || utcTimeMillis >= minMillis
                val beforeMax = maxMillis == null || utcTimeMillis <= maxMillis
                return afterMin && beforeMax
            }

            override fun isSelectableYear(year: Int): Boolean {
                return year in safeYearRange
            }
        }
    )

    val selectedMillis = state.selectedDateMillis
    val isSelectedAllowed = selectedMillis != null &&
        (minMillis == null || selectedMillis >= minMillis) &&
        (maxMillis == null || selectedMillis <= maxMillis)

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                enabled = isSelectedAllowed,
                onClick = {
                    if (selectedMillis != null && isSelectedAllowed) {
                        onDateSelected(DateFormatter.epochMillisToIsoDate(selectedMillis))
                    }
                    onDismiss()
                }
            ) {
                Text("Pilih")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    ) {
        DatePicker(state = state)
    }
}

/**
 * Kolom dropdown / pemilih tanggal yang 100% responsif pada klik pertama.
 * Memakai enabled = false pada OutlinedTextField agar tidak berebut fokus/sentuhan dengan field input lain.
 */
@Composable
fun ClickableDropdownField(
    value: String,
    label: String,
    placeholder: String? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    isError: Boolean = false,
    supportingText: String? = null,
    shape: RoundedCornerShape = RoundedCornerShape(12.dp),
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val borderColor = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline
    val labelColor = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable {
                keyboardController?.hide()
                focusManager.clearFocus()
                onClick()
            }
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            readOnly = true,
            enabled = false,
            singleLine = true,
            label = { Text(label) },
            placeholder = placeholder?.let { p -> { Text(p) } },
            trailingIcon = trailingIcon,
            isError = isError,
            supportingText = supportingText?.let { msg -> { Text(msg) } },
            shape = shape,
            colors = OutlinedTextFieldDefaults.colors(
                disabledTextColor = MaterialTheme.colorScheme.onSurface,
                disabledBorderColor = borderColor,
                disabledLeadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                disabledLabelColor = labelColor,
                disabledPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                disabledSupportingTextColor = labelColor
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}
