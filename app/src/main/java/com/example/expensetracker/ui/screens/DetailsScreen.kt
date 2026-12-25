package com.example.expensetracker.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.expensetracker.R
import com.example.expensetracker.data.local.ExpenseEntry
import com.example.expensetracker.ui.components.AddEditTransactionSheet
import com.example.expensetracker.ui.components.ConfirmDeleteDialog
import com.example.expensetracker.ui.components.DateFilterChips
import com.example.expensetracker.ui.components.EmptyStateView
import com.example.expensetracker.ui.components.InteractiveDonutChart
import com.example.expensetracker.ui.components.SummaryCard
import com.example.expensetracker.ui.components.TransactionRow
import com.example.expensetracker.ui.components.WalletDialog
import com.example.expensetracker.ui.theme.ExpenseTheme
import com.example.expensetracker.ui.util.DateFilter
import com.example.expensetracker.ui.viewmodel.MainViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailsScreen(
    accountId: Int,
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    val colors = ExpenseTheme.colors
    val prefs by viewModel.userPreferences.collectAsStateWithLifecycle()
    val allAccountGroups by viewModel.allAccountGroups.collectAsStateWithLifecycle()
    val allAccounts by viewModel.allAccounts.collectAsStateWithLifecycle()
    val categories by viewModel.allCategories.collectAsStateWithLifecycle()

    val accountFlow = remember(accountId) { viewModel.getAccountById(accountId) }
    val entriesFlow = remember(accountId) { viewModel.getFilteredEntries(accountId) }

    val account by accountFlow.collectAsStateWithLifecycle(initialValue = null)
    val currentGroupId = account?.accountGroupId
        ?: allAccounts.firstOrNull { it.id == accountId }?.accountGroupId
    val entries by entriesFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val dateFilter by viewModel.dateFilter.collectAsStateWithLifecycle()
    val customStart by viewModel.customStartDate.collectAsStateWithLifecycle()
    val customEnd by viewModel.customEndDate.collectAsStateWithLifecycle()

    var isSearchVisible by remember { mutableStateOf(false) }
    var selectedChartCategoryId by remember { mutableStateOf<Int?>(null) }
    var showAddSheet by remember { mutableStateOf(false) }
    var entryToEdit by remember { mutableStateOf<ExpenseEntry?>(null) }
    var showEditWalletDialog by remember { mutableStateOf(false) }
    var showDeleteWalletDialog by remember { mutableStateOf(false) }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val editSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val categoriesById = remember(categories) { categories.associateBy { it.id } }
    val displayedEntries = remember(entries, selectedChartCategoryId) {
        if (selectedChartCategoryId == null) entries
        else entries.filter { it.categoryId == selectedChartCategoryId }
    }

    val periodIncome = remember(entries) {
        entries.filter { it.isIncome && it.transferGroupId == null }.sumOf { it.amount }
    }
    val periodExpense = remember(entries) {
        entries.filter { !it.isIncome && it.transferGroupId == null }.sumOf { it.amount }
    }
    val displayBalance = if (dateFilter == DateFilter.ALL && searchQuery.isBlank() && account != null) {
        account!!.totalAmount
    } else {
        periodIncome - periodExpense
    }

    DisposableEffect(Unit) {
        onDispose { viewModel.clearFilters() }
    }

    Scaffold(
        containerColor = colors.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    if (isSearchVisible) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { viewModel.setSearchQuery(it) },
                            placeholder = { Text("Search note, category, amount...") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color.Transparent,
                                unfocusedBorderColor = Color.Transparent,
                                focusedTextColor = colors.textPrimary,
                                unfocusedTextColor = colors.textPrimary
                            ),
                            textStyle = MaterialTheme.typography.bodyLarge
                        )
                    } else {
                        Text(
                            account?.name ?: "Wallet",
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_back), tint = colors.textPrimary)
                    }
                },
                actions = {
                    IconButton(onClick = {
                        isSearchVisible = !isSearchVisible
                        if (!isSearchVisible) viewModel.setSearchQuery("")
                    }) {
                        Icon(
                            if (isSearchVisible) Icons.Default.Close else Icons.Default.Search,
                            contentDescription = stringResource(R.string.action_search),
                            tint = colors.textSecondary
                        )
                    }
                    if (!isSearchVisible && account != null) {
                        IconButton(onClick = { showEditWalletDialog = true }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit Wallet", tint = colors.textSecondary)
                        }
                        IconButton(onClick = { showDeleteWalletDialog = true }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete Wallet", tint = colors.expense)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.background)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddSheet = true },
                containerColor = colors.accent,
                contentColor = Color.White,
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.action_add))
            }
        }
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = padding.calculateTopPadding(),
                bottom = padding.calculateBottomPadding() + 96.dp
            ),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item(key = "date_chips") {
                DateFilterChips(
                    selectedFilter = dateFilter,
                    customStart = customStart,
                    customEnd = customEnd,
                    onFilterSelected = {
                        selectedChartCategoryId = null
                        viewModel.setDateFilter(it)
                    },
                    onCustomRangeSelected = { start, end ->
                        selectedChartCategoryId = null
                        viewModel.setCustomDateRange(start, end)
                    },
                    colors = colors
                )
            }

            item(key = "summary") {
                SummaryCard(
                    balance = displayBalance,
                    income = periodIncome,
                    expense = periodExpense,
                    currencyCode = prefs.currencyCode,
                    balanceLabel = if (dateFilter == DateFilter.ALL && searchQuery.isBlank()) "Wallet Balance" else "Period Net",
                    colors = colors
                )
            }

            if (entries.isNotEmpty()) {
                item(key = "donut") {
                    InteractiveDonutChart(
                        entries = entries,
                        categories = categories,
                        currencyCode = prefs.currencyCode,
                        colors = colors,
                        selectedCategoryId = selectedChartCategoryId,
                        onCategorySelected = { selectedChartCategoryId = it }
                    )
                }
            }

            item(key = "tx_header") {
                Text(
                    text = if (selectedChartCategoryId != null) {
                        val catName = selectedChartCategoryId?.let { categoriesById[it]?.name } ?: "Selected Category"
                        "Transactions • $catName"
                    } else {
                        "Transactions (${displayedEntries.size})"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                    modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                )
            }

            if (displayedEntries.isEmpty()) {
                item(key = "empty") {
                    EmptyStateView(
                        icon = Icons.Default.Receipt,
                        title = "No transactions found",
                        subtitle = "Tap + to add an expense, income, or transfer.",
                        colors = colors
                    )
                }
            } else {
                items(displayedEntries, key = { it.id }) { entry ->
                    TransactionRow(
                        entry = entry,
                        category = entry.categoryId?.let { categoriesById[it] },
                        currencyCode = prefs.currencyCode,
                        colors = colors,
                        onEdit = { entryToEdit = entry },
                        onDelete = {
                            viewModel.deleteEntry(entry) { message ->
                                scope.launch {
                                    val result = snackbarHostState.showSnackbar(
                                        message = message,
                                        actionLabel = "Undo",
                                        duration = SnackbarDuration.Short
                                    )
                                    if (result == SnackbarResult.ActionPerformed) {
                                        viewModel.undoLastDelete()
                                    }
                                }
                            }
                        }
                    )
                }
            }
        }
    }

    if (showAddSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAddSheet = false },
            sheetState = sheetState,
            containerColor = colors.card,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            AddEditTransactionSheet(
                accounts = allAccounts,
                categories = categories,
                currencyCode = prefs.currencyCode,
                colors = colors,
                accountGroups = allAccountGroups,
                entryScopedGroupId = currentGroupId,
                initialAccountId = accountId,
                onAddEntry = { accId, amount, desc, catId, isIncome, date ->
                    viewModel.addEntry(accId, amount, desc, catId, isIncome, date)
                    scope.launch {
                        sheetState.hide()
                        showAddSheet = false
                    }
                },
                onAddTransfer = { fromId, toId, amount, desc, date ->
                    viewModel.addTransfer(fromId, toId, amount, desc, date)
                    scope.launch {
                        sheetState.hide()
                        showAddSheet = false
                    }
                },
                onUpdateEntry = { _, _, _, _, _, _, _ -> },
                onDismiss = {
                    scope.launch {
                        sheetState.hide()
                        showAddSheet = false
                    }
                }
            )
        }
    }

    val currentEdit = entryToEdit
    if (currentEdit != null) {
        ModalBottomSheet(
            onDismissRequest = { entryToEdit = null },
            sheetState = editSheetState,
            containerColor = colors.card,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            AddEditTransactionSheet(
                accounts = allAccounts,
                categories = categories,
                currencyCode = prefs.currencyCode,
                colors = colors,
                accountGroups = allAccountGroups,
                entryScopedGroupId = currentGroupId
                    ?: allAccounts.firstOrNull { it.id == currentEdit.accountId }?.accountGroupId,
                existingEntry = currentEdit,
                onAddEntry = { _, _, _, _, _, _ -> },
                onAddTransfer = { _, _, _, _, _ -> },
                onUpdateEntry = { entry, accId, amount, desc, catId, isIncome, date ->
                    viewModel.updateEntry(entry, accId, amount, desc, catId, isIncome, date)
                    scope.launch {
                        editSheetState.hide()
                        entryToEdit = null
                    }
                },
                onDismiss = {
                    scope.launch {
                        editSheetState.hide()
                        entryToEdit = null
                    }
                }
            )
        }
    }

    val currentAccount = account
    if (showEditWalletDialog && currentAccount != null) {
        WalletDialog(
            existing = currentAccount,
            currencyCode = prefs.currencyCode,
            colors = colors,
            onConfirm = { name, icon, openingBalance ->
                viewModel.updateAccount(currentAccount.id, name, icon, openingBalance)
                showEditWalletDialog = false
            },
            onDismiss = { showEditWalletDialog = false }
        )
    }

    if (showDeleteWalletDialog) {
        ConfirmDeleteDialog(
            title = "Delete Wallet?",
            message = "This will permanently delete this wallet and all its transactions.",
            colors = colors,
            onConfirm = {
                viewModel.deleteAccount(accountId)
                showDeleteWalletDialog = false
                onBack()
            },
            onDismiss = { showDeleteWalletDialog = false }
        )
    }
}
