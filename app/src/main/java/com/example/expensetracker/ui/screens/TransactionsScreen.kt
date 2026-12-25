package com.example.expensetracker.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import com.example.expensetracker.ui.components.DateFilterChips
import com.example.expensetracker.ui.components.EmptyStateView
import com.example.expensetracker.ui.components.TransactionRow
import com.example.expensetracker.ui.theme.ExpenseTheme
import com.example.expensetracker.ui.util.DateFilter
import com.example.expensetracker.ui.util.DateUtils
import com.example.expensetracker.ui.viewmodel.FinanceCalculations
import com.example.expensetracker.ui.viewmodel.MainViewModel
import com.example.expensetracker.ui.viewmodel.TransactionTypeFilter
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionsScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val colors = ExpenseTheme.colors
    val prefs by viewModel.userPreferences.collectAsStateWithLifecycle()
    val allEntries by viewModel.allEntries.collectAsStateWithLifecycle()
    val allAccountGroups by viewModel.allAccountGroups.collectAsStateWithLifecycle()
    val allAccounts by viewModel.allAccounts.collectAsStateWithLifecycle()
    val allCategories by viewModel.allCategories.collectAsStateWithLifecycle()

    var query by remember { mutableStateOf("") }
    var isSearchVisible by remember { mutableStateOf(false) }
    var dateFilter by remember { mutableStateOf(DateFilter.THIS_MONTH) }
    var customStart by remember { mutableLongStateOf(0L) }
    var customEnd by remember { mutableLongStateOf(Long.MAX_VALUE) }
    var typeFilter by remember { mutableStateOf(TransactionTypeFilter.ALL) }
    var selectedAccountId by remember { mutableStateOf<Int?>(null) }
    var selectedCategoryId by remember { mutableStateOf<Int?>(null) }
    var entryToEdit by remember { mutableStateOf<ExpenseEntry?>(null) }

    val editSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val accountsById = remember(allAccounts) { allAccounts.associateBy { it.id } }
    val categoriesById = remember(allCategories) { allCategories.associateBy { it.id } }

    val filtered = remember(
        allEntries, categoriesById, prefs.currencyCode, dateFilter,
        customStart, customEnd, query, typeFilter, selectedAccountId, selectedCategoryId
    ) {
        FinanceCalculations.filterEntries(
            entries = allEntries,
            categoriesById = categoriesById,
            currencyCode = prefs.currencyCode,
            dateFilter = dateFilter,
            customStart = customStart,
            customEnd = customEnd,
            query = query,
            typeFilter = typeFilter,
            categoryId = selectedCategoryId,
            accountId = selectedAccountId
        )
    }

    val groupedByDay = remember(filtered) {
        filtered.groupBy { DateUtils.formatDateHeader(it.date) }
    }

    Scaffold(
        modifier = modifier,
        containerColor = colors.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    if (isSearchVisible) {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            placeholder = { Text("Search note, category, amount...") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color.Transparent,
                                unfocusedBorderColor = Color.Transparent,
                                focusedTextColor = colors.textPrimary,
                                unfocusedTextColor = colors.textPrimary
                            )
                        )
                    } else {
                        Text(
                            stringResource(R.string.title_all_transactions),
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                    }
                },
                actions = {
                    IconButton(onClick = {
                        isSearchVisible = !isSearchVisible
                        if (!isSearchVisible) query = ""
                    }) {
                        Icon(
                            if (isSearchVisible) Icons.Default.Close else Icons.Default.Search,
                            contentDescription = stringResource(R.string.action_search),
                            tint = colors.textSecondary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.background)
            )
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
            item(key = "date_filters") {
                DateFilterChips(
                    selectedFilter = dateFilter,
                    customStart = customStart,
                    customEnd = customEnd,
                    onFilterSelected = { dateFilter = it },
                    onCustomRangeSelected = { s, e ->
                        customStart = s
                        customEnd = e
                        dateFilter = DateFilter.CUSTOM
                    },
                    colors = colors
                )
            }

            item(key = "type_filters") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(TransactionTypeFilter.entries) { filter ->
                        FilterChip(
                            selected = typeFilter == filter,
                            onClick = { typeFilter = filter },
                            label = {
                                Text(
                                    when (filter) {
                                        TransactionTypeFilter.ALL -> "All Types"
                                        TransactionTypeFilter.EXPENSE -> "Expenses"
                                        TransactionTypeFilter.INCOME -> "Income"
                                        TransactionTypeFilter.TRANSFER -> "Transfers"
                                    }
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.accent,
                                selectedLabelColor = Color.White,
                                containerColor = colors.card,
                                labelColor = colors.textSecondary
                            ),
                            shape = RoundedCornerShape(18.dp)
                        )
                    }
                }
            }

            if (allAccounts.size > 1) {
                item(key = "wallet_filters") {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        item {
                            FilterChip(
                                selected = selectedAccountId == null,
                                onClick = { selectedAccountId = null },
                                label = { Text("All Wallets") },
                                shape = RoundedCornerShape(18.dp)
                            )
                        }
                        items(allAccounts, key = { "wf_${it.id}" }) { acc ->
                            FilterChip(
                                selected = selectedAccountId == acc.id,
                                onClick = { selectedAccountId = if (selectedAccountId == acc.id) null else acc.id },
                                label = { Text(acc.name) },
                                shape = RoundedCornerShape(18.dp)
                            )
                        }
                    }
                }
            }

            if (allCategories.isNotEmpty()) {
                item(key = "cat_filters") {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        item {
                            FilterChip(
                                selected = selectedCategoryId == null,
                                onClick = { selectedCategoryId = null },
                                label = { Text("All Categories") },
                                shape = RoundedCornerShape(18.dp)
                            )
                        }
                        items(allCategories, key = { "cf_${it.id}" }) { cat ->
                            FilterChip(
                                selected = selectedCategoryId == cat.id,
                                onClick = { selectedCategoryId = if (selectedCategoryId == cat.id) null else cat.id },
                                label = { Text(cat.name) },
                                shape = RoundedCornerShape(18.dp)
                            )
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                item(key = "empty") {
                    EmptyStateView(
                        icon = Icons.Default.Receipt,
                        title = "No matching transactions",
                        subtitle = "Adjust your filters or tap + to record a transaction.",
                        colors = colors
                    )
                }
            } else {
                groupedByDay.forEach { (header, dayEntries) ->
                    item(key = "hdr_$header") {
                        Text(
                            text = header,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = colors.textSecondary,
                            modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)
                        )
                    }
                    items(dayEntries, key = { it.id }) { entry ->
                        TransactionRow(
                            entry = entry,
                            category = entry.categoryId?.let { categoriesById[it] },
                            walletName = accountsById[entry.accountId]?.name,
                            currencyCode = prefs.currencyCode,
                            colors = colors,
                            onEdit = { entryToEdit = entry },
                            onDelete = {
                                viewModel.deleteEntry(entry) { msg ->
                                    scope.launch {
                                        val res = snackbarHostState.showSnackbar(
                                            message = msg,
                                            actionLabel = "Undo",
                                            duration = SnackbarDuration.Short
                                        )
                                        if (res == SnackbarResult.ActionPerformed) {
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
                categories = allCategories,
                currencyCode = prefs.currencyCode,
                colors = colors,
                accountGroups = allAccountGroups,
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
}
