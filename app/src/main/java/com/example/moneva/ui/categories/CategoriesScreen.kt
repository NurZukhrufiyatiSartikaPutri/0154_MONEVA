package com.example.moneva.ui.categories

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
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
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.moneva.data.remote.dto.CategoryDto
import com.example.moneva.ui.components.EmptyStateView
import com.example.moneva.ui.components.ErrorStateView
import com.example.moneva.ui.components.InlineErrorBanner
import com.example.moneva.ui.components.LoadingView
import com.example.moneva.ui.components.SelectionDialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoriesScreen(
    viewModel: CategoriesViewModel,
    onNavigateBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0 = EXPENSE, 1 = INCOME

    var showFormDialog by remember { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<CategoryDto?>(null) }
    var deletingCategory by remember { mutableStateOf<CategoryDto?>(null) }
    var showMoveTargetPicker by remember { mutableStateOf(false) }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.consumeMessage()
        }
    }

    LaunchedEffect(state.closeFormSignal) {
        if (state.closeFormSignal > 0) {
            showFormDialog = false
            editingCategory = null
        }
    }

    val activeType = if (selectedTab == 0) "EXPENSE" else "INCOME"
    val activeList = if (selectedTab == 0) state.filteredExpenseCategories else state.filteredIncomeCategories

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0, 0, 0, 0),
                title = { Text("Manajemen Kategori") },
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
                    editingCategory = null
                    viewModel.clearFormErrors()
                    showFormDialog = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Tambah kategori")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
        ) {
            SecondaryTabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.background
            ) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Pengeluaran") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Pemasukan") })
            }

            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = viewModel::onSearchChange,
                placeholder = { Text("Cari kategori...") },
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
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = state.sourceFilter == CategorySourceFilter.ALL,
                    onClick = { viewModel.selectSourceFilter(CategorySourceFilter.ALL) },
                    label = { Text("Semua") }
                )
                FilterChip(
                    selected = state.sourceFilter == CategorySourceFilter.CUSTOM,
                    onClick = { viewModel.selectSourceFilter(CategorySourceFilter.CUSTOM) },
                    label = { Text("Buatan Sendiri") }
                )
                FilterChip(
                    selected = state.sourceFilter == CategorySourceFilter.DEFAULT,
                    onClick = { viewModel.selectSourceFilter(CategorySourceFilter.DEFAULT) },
                    label = { Text("Bawaan") }
                )
            }

            when {
                state.isLoading -> LoadingView("Memuat daftar kategori...")
                state.errorMessage != null && activeList.isEmpty() -> ErrorStateView(
                    message = state.errorMessage.orEmpty(),
                    onRetry = { viewModel.loadCategories(initial = true) }
                )
                activeList.isEmpty() -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    val emptyTitle = when {
                        state.searchQuery.isNotBlank() -> "Kategori tidak ditemukan"
                        state.sourceFilter == CategorySourceFilter.CUSTOM -> "Belum ada kategori buatan sendiri"
                        else -> "Belum ada kategori"
                    }
                    val emptySubtitle = when {
                        state.searchQuery.isNotBlank() -> "Tidak ada kategori yang cocok dengan \"${state.searchQuery}\"."
                        state.sourceFilter == CategorySourceFilter.CUSTOM -> "Ketuk tombol + atau tulis kategori baru lewat opsi Lainnya saat mencatat transaksi."
                        else -> "Ketuk tombol + untuk menambahkan kategori baru."
                    }
                    EmptyStateView(
                        title = emptyTitle,
                        subtitle = emptySubtitle
                    )
                }
                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 88.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (state.errorMessage != null) {
                            item {
                                InlineErrorBanner(
                                    message = state.errorMessage.orEmpty(),
                                    onRetry = { viewModel.loadCategories(initial = false) }
                                )
                            }
                        }

                        items(activeList, key = { it.id }) { category ->
                            CategoryRowCard(
                                category = category,
                                onEdit = {
                                    editingCategory = category
                                    viewModel.clearFormErrors()
                                    showFormDialog = true
                                },
                                onDelete = { deletingCategory = category }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showFormDialog) {
        CategoryFormDialog(
            initial = editingCategory,
            defaultType = activeType,
            isSubmitting = state.isSubmitting,
            nameError = state.formNameError,
            generalError = state.formGeneralError,
            onDismiss = {
                if (!state.isSubmitting) {
                    showFormDialog = false
                    editingCategory = null
                }
            },
            onSave = { name, type -> viewModel.saveCategory(editingCategory?.id, name, type) }
        )
    }

    deletingCategory?.let { category ->
        AlertDialog(
            onDismissRequest = { deletingCategory = null },
            title = { Text("Hapus Kategori?") },
            text = {
                Text(
                    "Kategori \"${category.name}\" akan dihapus. Jika masih dipakai transaksi atau anggaran, " +
                        "Anda dapat memindahkannya ke kategori lain."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteCategory(category)
                    deletingCategory = null
                }) {
                    Text("Hapus", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingCategory = null }) {
                    Text("Batal")
                }
            }
        )
    }

    state.inUsePrompt?.let { prompt ->
        val candidates = (if (prompt.category.type == "EXPENSE") state.expenseCategories else state.incomeCategories)
            .filter { it.id != prompt.category.id }

        AlertDialog(
            onDismissRequest = { viewModel.dismissInUsePrompt() },
            title = { Text("Kategori Masih Digunakan") },
            text = {
                Text(
                    "\"${prompt.category.name}\" masih dipakai oleh ${prompt.transactionCount} transaksi " +
                        "dan ${prompt.budgetCount} anggaran. Pilih kategori tujuan bertipe sama untuk memindahkan datanya sebelum menghapus."
                )
            },
            confirmButton = {
                Button(
                    onClick = { showMoveTargetPicker = true },
                    enabled = candidates.isNotEmpty()
                ) {
                    Text("Pilih Kategori Tujuan")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissInUsePrompt() }) {
                    Text("Batal")
                }
            }
        )

        if (showMoveTargetPicker) {
            SelectionDialog(
                title = "Pindahkan Data ke...",
                items = candidates,
                selectedItem = null,
                itemLabel = { it.name },
                onSelect = { target ->
                    showMoveTargetPicker = false
                    viewModel.deleteCategory(prompt.category, moveToCategoryId = target.id)
                },
                onDismiss = { showMoveTargetPicker = false }
            )
        }
    }
}

@Composable
private fun CategoryRowCard(
    category: CategoryDto,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        onClick = onEdit,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.Label,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = category.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = if (category.isDefault) "Kategori bawaan sistem" else "Kategori buatan sendiri",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onEdit) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = "Ubah kategori",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "Hapus kategori",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun CategoryFormDialog(
    initial: CategoryDto?,
    defaultType: String,
    isSubmitting: Boolean,
    nameError: String?,
    generalError: String?,
    onDismiss: () -> Unit,
    onSave: (name: String, type: String) -> Unit
) {
    var name by remember(initial) { mutableStateOf(initial?.name.orEmpty()) }
    var type by remember(initial, defaultType) { mutableStateOf(initial?.type ?: defaultType) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Tambah Kategori" else "Ubah Kategori") },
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
                    label = { Text("Nama Kategori") },
                    placeholder = { Text("Mis. Kopi, Freelance") },
                    isError = nameError != null,
                    supportingText = nameError?.let { msg -> { Text(msg) } },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                if (initial == null) {
                    Text(text = "Tipe", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = type == "EXPENSE",
                            onClick = { type = "EXPENSE" },
                            label = { Text("Pengeluaran") }
                        )
                        FilterChip(
                            selected = type == "INCOME",
                            onClick = { type = "INCOME" },
                            label = { Text("Pemasukan") }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, type) },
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
