package com.example.expensetracker.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.expensetracker.ExpenseTrackerApp
import com.example.expensetracker.data.local.Account
import com.example.expensetracker.data.local.AccountGroup
import com.example.expensetracker.data.local.Budget
import com.example.expensetracker.data.local.Category
import com.example.expensetracker.data.local.ExpenseEntry
import com.example.expensetracker.data.local.RecurringRule
import com.example.expensetracker.data.preferences.ThemeMode
import com.example.expensetracker.data.preferences.UserPreferences
import com.example.expensetracker.ui.util.CurrencyFormatter
import com.example.expensetracker.ui.util.DateFilter
import com.example.expensetracker.ui.util.DateUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

enum class TransactionTypeFilter {
    ALL, EXPENSE, INCOME, TRANSFER
}

data class BudgetStatus(
    val budget: Budget,
    val categoryName: String,
    val colorHex: String?,
    val spent: Double,
    val limit: Double,
    val ratio: Float,
    val remaining: Double,
    val daysRemaining: Int
)

data class MonthlyTrendPoint(
    val yearMonth: String,
    val label: String,
    val income: Double,
    val expense: Double
)

object FinanceCalculations {

    fun filterEntries(
        entries: List<ExpenseEntry>,
        categoriesById: Map<Int, Category>,
        currencyCode: String,
        dateFilter: DateFilter,
        customStart: Long,
        customEnd: Long,
        query: String = "",
        typeFilter: TransactionTypeFilter = TransactionTypeFilter.ALL,
        categoryId: Int? = null,
        accountId: Int? = null,
        accountIdsInGroup: Set<Int>? = null,
        nowMillis: Long = System.currentTimeMillis()
    ): List<ExpenseEntry> {
        val (start, end) = DateUtils.getDateRange(dateFilter, customStart, customEnd, nowMillis)
        val trimmedQuery = query.trim()

        return entries.filter { entry ->
            if (entry.date < start || entry.date > end) return@filter false
            if (accountId != null && entry.accountId != accountId) return@filter false
            if (accountIdsInGroup != null && entry.accountId !in accountIdsInGroup) return@filter false

            when (typeFilter) {
                TransactionTypeFilter.ALL -> Unit
                TransactionTypeFilter.EXPENSE -> if (entry.isIncome || entry.transferGroupId != null) return@filter false
                TransactionTypeFilter.INCOME -> if (!entry.isIncome || entry.transferGroupId != null) return@filter false
                TransactionTypeFilter.TRANSFER -> if (entry.transferGroupId == null) return@filter false
            }

            if (categoryId != null && entry.categoryId != categoryId) return@filter false

            if (trimmedQuery.isNotEmpty()) {
                val categoryName = entry.categoryId?.let { categoriesById[it]?.name }.orEmpty()
                val formattedAmount = CurrencyFormatter.format(entry.amount, currencyCode)
                val plainAmount = CurrencyFormatter.formatForInput(entry.amount)
                val matches = entry.description.contains(trimmedQuery, ignoreCase = true) ||
                    categoryName.contains(trimmedQuery, ignoreCase = true) ||
                    formattedAmount.contains(trimmedQuery, ignoreCase = true) ||
                    plainAmount.contains(trimmedQuery, ignoreCase = true)
                if (!matches) return@filter false
            }
            true
        }
    }

    fun computeBudgetStatuses(
        budgets: List<Budget>,
        entries: List<ExpenseEntry>,
        categoriesById: Map<Int, Category>,
        nowMillis: Long = System.currentTimeMillis()
    ): List<BudgetStatus> {
        if (budgets.isEmpty()) return emptyList()
        val (monthStart, monthEnd) = DateUtils.getDateRange(DateFilter.THIS_MONTH, 0L, Long.MAX_VALUE, nowMillis)
        val monthExpenses = entries.filter {
            !it.isIncome && it.transferGroupId == null && it.date in monthStart..monthEnd
        }
        val overallSpent = monthExpenses.sumOf { it.amount }
        val spentByCategory = monthExpenses.groupBy { it.categoryId }.mapValues { (_, list) -> list.sumOf { it.amount } }
        val daysRemaining = DateUtils.daysRemainingInMonth(nowMillis)

        return budgets.map { budget ->
            val spent = if (budget.categoryId == null) {
                overallSpent
            } else {
                spentByCategory[budget.categoryId] ?: 0.0
            }
            val category = budget.categoryId?.let { categoriesById[it] }
            val safeLimit = budget.monthlyLimit.coerceAtLeast(0.01)
            BudgetStatus(
                budget = budget,
                categoryName = category?.name ?: "Overall Monthly Budget",
                colorHex = category?.colorHex,
                spent = spent,
                limit = budget.monthlyLimit,
                ratio = (spent / safeLimit).toFloat(),
                remaining = budget.monthlyLimit - spent,
                daysRemaining = daysRemaining
            )
        }.sortedBy { it.budget.categoryId != null }
    }

    fun computeMonthlyTrends(
        entries: List<ExpenseEntry>,
        monthCount: Int = 6,
        nowMillis: Long = System.currentTimeMillis()
    ): List<MonthlyTrendPoint> {
        val validEntries = entries.filter { it.transferGroupId == null }
        val groupedByMonth = validEntries.groupBy { DateUtils.monthKey(it.date) }

        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.MONTH, -(monthCount - 1))
        }

        return (0 until monthCount).map {
            val key = DateUtils.monthKey(cal.timeInMillis)
            val monthEntries = groupedByMonth[key].orEmpty()
            val point = MonthlyTrendPoint(
                yearMonth = key,
                label = DateUtils.monthLabelShort(key),
                income = monthEntries.filter { e -> e.isIncome }.sumOf { e -> e.amount },
                expense = monthEntries.filter { e -> !e.isIncome }.sumOf { e -> e.amount }
            )
            cal.add(Calendar.MONTH, 1)
            point
        }
    }
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as ExpenseTrackerApp
    val repository = app.repository
    private val preferencesRepository = app.preferencesRepository

    val userPreferences: StateFlow<UserPreferences> = preferencesRepository.preferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = preferencesRepository.getInitialThemePreferences()
        )

    val allAccountGroups: StateFlow<List<AccountGroup>> = repository.allAccountGroups
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val allAccounts: StateFlow<List<Account>> = repository.allAccounts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val allCategories: StateFlow<List<Category>> = repository.allCategories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val allEntries: StateFlow<List<ExpenseEntry>> = repository.allEntries
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val allBudgets: StateFlow<List<Budget>> = repository.allBudgets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val allRecurringRules: StateFlow<List<RecurringRule>> = repository.allRecurringRules
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val totalBalance: StateFlow<Double> = repository.totalBalance
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0.0)

    val totalIncome: StateFlow<Double> = repository.totalIncome
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0.0)

    val totalExpenses: StateFlow<Double> = repository.totalExpenses
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0.0)

    val currentMonthBudgetStatuses: StateFlow<List<BudgetStatus>> = combine(
        allBudgets,
        allEntries,
        allCategories
    ) { budgets, entries, categories ->
        FinanceCalculations.computeBudgetStatuses(
            budgets = budgets,
            entries = entries,
            categoriesById = categories.associateBy { it.id }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // One-shot feedback messages (snackbar)
    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    // App lock session state (survives rotation)
    private val _isAppUnlocked = MutableStateFlow(false)
    val isAppUnlocked: StateFlow<Boolean> = _isAppUnlocked.asStateFlow()

    // Due non-autopost recurring reminders shown on launch
    private val _dueReminderRules = MutableStateFlow<List<RecurringRule>>(emptyList())
    val dueReminderRules: StateFlow<List<RecurringRule>> = _dueReminderRules.asStateFlow()

    // Undo buffer for last deleted entry/transfer
    private var lastDeletedEntries: List<ExpenseEntry> = emptyList()

    // Wallet Details screen filter state
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _dateFilter = MutableStateFlow(DateFilter.ALL)
    val dateFilter: StateFlow<DateFilter> = _dateFilter.asStateFlow()

    private val _customStartDate = MutableStateFlow(0L)
    val customStartDate: StateFlow<Long> = _customStartDate.asStateFlow()

    private val _customEndDate = MutableStateFlow(Long.MAX_VALUE)
    val customEndDate: StateFlow<Long> = _customEndDate.asStateFlow()

    init {
        viewModelScope.launch {
            repository.seedDefaultsIfNeeded()
            val result = repository.processDueRecurringRules()
            if (result.postedCount > 0) {
                _messages.tryEmit("Added ${result.postedCount} scheduled transaction${if (result.postedCount > 1) "s" else ""}")
            }
            if (result.reminderRules.isNotEmpty()) {
                _dueReminderRules.value = result.reminderRules
            }
        }
    }

    fun setAppUnlocked(unlocked: Boolean) {
        _isAppUnlocked.value = unlocked
    }

    fun dismissReminderRule(ruleId: Int) {
        _dueReminderRules.value = _dueReminderRules.value.filterNot { it.id == ruleId }
    }

    // ---- Preferences ----
    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
    }

    fun cycleThemeMode(currentlyDark: Boolean) {
        val target = com.example.expensetracker.data.preferences.nextCycleThemeMode(
            current = userPreferences.value.themeMode,
            isCurrentlyDark = currentlyDark
        )
        setThemeMode(target)
    }

    fun setCurrencyCode(code: String) {
        viewModelScope.launch { preferencesRepository.setCurrencyCode(code) }
    }

    fun setDefaultAccountId(accountId: Int?) {
        viewModelScope.launch { preferencesRepository.setDefaultAccountId(accountId) }
    }

    fun setBiometricLockEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setBiometricLockEnabled(enabled)
            if (enabled) _isAppUnlocked.value = true
        }
    }

    // ---- Group & Wallet Flows ----
    fun getAccountGroupById(groupId: Int): Flow<AccountGroup?> = repository.getAccountGroupById(groupId)
    fun getAccountsForGroup(groupId: Int): Flow<List<Account>> = repository.getAccountsForGroup(groupId)
    fun getGroupTotalBalance(groupId: Int): Flow<Double> = repository.getGroupTotalBalance(groupId)
    fun getGroupTotalIncome(groupId: Int): Flow<Double> = repository.getGroupTotalIncome(groupId)
    fun getGroupTotalExpenses(groupId: Int): Flow<Double> = repository.getGroupTotalExpenses(groupId)
    fun getAccountById(accountId: Int): Flow<Account?> = repository.getAccountById(accountId)

    fun getFilteredEntries(accountId: Int): Flow<List<ExpenseEntry>> = combine(
        allEntries,
        allCategories,
        userPreferences,
        _dateFilter,
        combine(_customStartDate, _customEndDate, _searchQuery) { s, e, q -> Triple(s, e, q) }
    ) { entries, categories, prefs, filter, (start, end, query) ->
        FinanceCalculations.filterEntries(
            entries = entries,
            categoriesById = categories.associateBy { it.id },
            currencyCode = prefs.currencyCode,
            dateFilter = filter,
            customStart = start,
            customEnd = end,
            query = query,
            accountId = accountId
        )
    }

    fun setDateFilter(filter: DateFilter) {
        _dateFilter.value = filter
    }

    fun setCustomDateRange(startDate: Long, endDate: Long) {
        _customStartDate.value = startDate
        _customEndDate.value = endDate
        _dateFilter.value = DateFilter.CUSTOM
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun clearFilters() {
        _dateFilter.value = DateFilter.ALL
        _searchQuery.value = ""
        _customStartDate.value = 0L
        _customEndDate.value = Long.MAX_VALUE
    }

    // ---- Account Group CRUD ----
    fun addAccountGroup(name: String, icon: String = "folder") {
        viewModelScope.launch { repository.addAccountGroup(name, icon) }
    }

    fun updateAccountGroup(id: Int, name: String, icon: String) {
        viewModelScope.launch { repository.updateAccountGroup(id, name, icon) }
    }

    fun deleteAccountGroup(id: Int) {
        viewModelScope.launch { repository.deleteAccountGroup(id) }
    }

    // ---- Account (Wallet) CRUD ----
    fun addAccount(
        name: String,
        groupId: Int,
        icon: String = "account_balance_wallet",
        openingBalance: Double = 0.0
    ) {
        viewModelScope.launch {
            val id = repository.addAccount(name, groupId, icon, openingBalance).toInt()
            if (userPreferences.value.defaultAccountId == null) {
                preferencesRepository.setDefaultAccountId(id)
            }
        }
    }

    fun updateAccount(id: Int, name: String, icon: String, openingBalance: Double) {
        viewModelScope.launch { repository.updateAccount(id, name, icon, openingBalance) }
    }

    fun deleteAccount(id: Int) {
        viewModelScope.launch {
            repository.deleteAccount(id)
            if (userPreferences.value.defaultAccountId == id) {
                preferencesRepository.setDefaultAccountId(null)
            }
        }
    }

    fun reconcileBalances() {
        viewModelScope.launch {
            val fixed = repository.reconcileBalances()
            _messages.tryEmit(
                if (fixed == 0) "All wallet balances are already accurate."
                else "Reconciled $fixed wallet balance${if (fixed > 1) "s" else ""}."
            )
        }
    }

    // ---- Entries & Transfers ----
    fun addEntry(
        accountId: Int,
        amount: Double,
        desc: String,
        categoryId: Int? = null,
        isIncome: Boolean = false,
        date: Long = System.currentTimeMillis()
    ) {
        viewModelScope.launch {
            repository.addEntry(accountId, amount, desc, categoryId, isIncome, date)
            preferencesRepository.setDefaultAccountId(accountId)
        }
    }

    fun updateEntry(
        entry: ExpenseEntry,
        newAccountId: Int,
        newAmount: Double,
        newDescription: String,
        newCategoryId: Int?,
        newIsIncome: Boolean,
        newDate: Long
    ) {
        viewModelScope.launch {
            repository.updateEntry(
                entryId = entry.id,
                accountId = newAccountId,
                amount = newAmount,
                description = newDescription,
                categoryId = newCategoryId,
                isIncome = newIsIncome,
                date = newDate
            )
            preferencesRepository.setDefaultAccountId(newAccountId)
        }
    }

    fun addTransfer(
        fromAccountId: Int,
        toAccountId: Int,
        amount: Double,
        description: String,
        date: Long = System.currentTimeMillis()
    ) {
        viewModelScope.launch {
            runCatching {
                repository.addTransfer(fromAccountId, toAccountId, amount, description, date)
                preferencesRepository.setDefaultAccountId(fromAccountId)
            }.onFailure {
                _messages.tryEmit(it.message ?: "Could not create transfer")
            }
        }
    }

    fun deleteEntry(entry: ExpenseEntry, onDeleted: (String) -> Unit = {}) {
        viewModelScope.launch {
            val deleted = repository.deleteEntry(entry.id)
            if (deleted.isNotEmpty()) {
                lastDeletedEntries = deleted
                val label = if (entry.transferGroupId != null) "Transfer deleted" else "Transaction deleted"
                onDeleted(label)
            }
        }
    }

    fun undoLastDelete() {
        val toRestore = lastDeletedEntries
        if (toRestore.isEmpty()) return
        lastDeletedEntries = emptyList()
        viewModelScope.launch {
            repository.restoreEntries(toRestore)
        }
    }

    // ---- Categories ----
    fun addCategory(name: String, icon: String, colorHex: String, type: String) {
        viewModelScope.launch { repository.addCategory(name, icon, colorHex, type) }
    }

    fun updateCategory(id: Int, name: String, icon: String, colorHex: String, type: String) {
        viewModelScope.launch { repository.updateCategory(id, name, icon, colorHex, type) }
    }

    fun deleteCategory(id: Int) {
        viewModelScope.launch { repository.deleteCategory(id) }
    }

    // ---- Budgets ----
    fun saveBudget(categoryId: Int?, monthlyLimit: Double) {
        viewModelScope.launch { repository.upsertBudget(categoryId, monthlyLimit) }
    }

    fun deleteBudget(budgetId: Int) {
        viewModelScope.launch { repository.deleteBudget(budgetId) }
    }

    // ---- Recurring Rules ----
    fun saveRecurringRule(rule: RecurringRule) {
        viewModelScope.launch {
            if (rule.id == 0) repository.addRecurringRule(rule)
            else repository.updateRecurringRule(rule)
        }
    }

    fun setRecurringRuleActive(id: Int, isActive: Boolean) {
        viewModelScope.launch { repository.setRecurringRuleActive(id, isActive) }
    }

    fun deleteRecurringRule(id: Int) {
        viewModelScope.launch { repository.deleteRecurringRule(id) }
    }

    fun postRecurringRuleNow(rule: RecurringRule) {
        viewModelScope.launch {
            repository.postRecurringRuleNow(rule)
            dismissReminderRule(rule.id)
            _messages.tryEmit("Posted '${rule.description.ifEmpty { "Scheduled transaction" }}'")
        }
    }

    fun processDueRecurringNow() {
        viewModelScope.launch {
            val result = repository.processDueRecurringRules()
            _dueReminderRules.value = result.reminderRules
            _messages.tryEmit(
                when {
                    result.postedCount > 0 -> "Posted ${result.postedCount} due transaction${if (result.postedCount > 1) "s" else ""}"
                    result.reminderRules.isNotEmpty() -> "${result.reminderRules.size} reminder${if (result.reminderRules.size > 1) "s" else ""} ready for review"
                    else -> "No recurring transactions are due right now"
                }
            )
        }
    }

    // ---- Export / Import ----
    suspend fun buildBackupJson(): String = repository.exportBackupJson()

    suspend fun buildTransactionsCsv(): String = repository.exportEntriesCsv()

    fun importBackupJson(json: String) {
        viewModelScope.launch {
            repository.importBackupJson(json)
                .onSuccess { payload ->
                    _messages.tryEmit("Restored ${payload.entries.size} transactions across ${payload.accounts.size} wallets")
                }
                .onFailure { error ->
                    _messages.tryEmit("Restore failed: ${error.message ?: "Invalid backup file"}")
                }
        }
    }
}
