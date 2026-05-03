package com.example.expensetracker

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.util.Calendar

// Date filter options
enum class DateFilter {
    ALL, THIS_WEEK, THIS_MONTH, CUSTOM
}

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getDatabase(application)
    private val dao = db.expenseDao()

    // Account Groups
    val allAccountGroups: Flow<List<AccountGroup>> = dao.getAllAccountGroups()

    // Accounts
    val allAccounts: Flow<List<Account>> = dao.getAllAccounts()

    // Categories
    val allCategories: Flow<List<Category>> = dao.getAllCategories()

    // Cumulative totals across all wallets
    val totalBalance: Flow<Double> = dao.getTotalBalance()
    val totalIncome: Flow<Double> = dao.getTotalIncome()
    val totalExpenses: Flow<Double> = dao.getTotalExpenses()

    // Search query state
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    // Date filter state
    private val _dateFilter = MutableStateFlow(DateFilter.ALL)
    val dateFilter: StateFlow<DateFilter> = _dateFilter.asStateFlow()

    // Custom date range
    private val _customStartDate = MutableStateFlow(0L)
    private val _customEndDate = MutableStateFlow(Long.MAX_VALUE)

    init {
        // Seed default categories on first launch
        viewModelScope.launch {
            val count = dao.getCategoryCount()
            if (count == 0) {
                DefaultCategories.list.forEach { category ->
                    dao.insertCategory(category)
                }
            }
        }
    }

    // ---- Account Group operations ----
    fun getAccountsForGroup(groupId: Int): Flow<List<Account>> = dao.getAccountsForGroup(groupId)

    fun getGroupTotalBalance(groupId: Int): Flow<Double> = dao.getGroupTotalBalance(groupId)
    fun getGroupTotalIncome(groupId: Int): Flow<Double> = dao.getGroupTotalIncome(groupId)
    fun getGroupTotalExpenses(groupId: Int): Flow<Double> = dao.getGroupTotalExpenses(groupId)

    fun addAccountGroup(name: String, icon: String = "folder") {
        viewModelScope.launch {
            dao.insertAccountGroup(AccountGroup(name = name, icon = icon))
        }
    }

    fun deleteAccountGroup(id: Int) {
        viewModelScope.launch {
            dao.deleteAccountGroupById(id)
        }
    }

    // Get entries with filtering
    fun getFilteredEntries(accountId: Int): Flow<List<ExpenseEntry>> {
        return combine(
            _dateFilter,
            _customStartDate,
            _customEndDate,
            _searchQuery
        ) { filter, customStart, customEnd, query ->
            FilterParams(filter, customStart, customEnd, query)
        }.flatMapLatest { params ->
            val (startDate, endDate) = getDateRange(params.filter, params.customStart, params.customEnd)
            dao.getEntriesForAccountInRange(accountId, startDate, endDate)
                .map { entries ->
                    if (params.query.isBlank()) {
                        entries
                    } else {
                        entries.filter { entry ->
                            entry.description.contains(params.query, ignoreCase = true)
                        }
                    }
                }
        }
    }

    // Legacy method for backward compatibility
    fun getEntries(accountId: Int): Flow<List<ExpenseEntry>> = dao.getEntriesForAccount(accountId)

    private data class FilterParams(
        val filter: DateFilter,
        val customStart: Long,
        val customEnd: Long,
        val query: String
    )

    private fun getDateRange(filter: DateFilter, customStart: Long, customEnd: Long): Pair<Long, Long> {
        val calendar = Calendar.getInstance()
        return when (filter) {
            DateFilter.ALL -> Pair(0L, Long.MAX_VALUE)
            DateFilter.THIS_WEEK -> {
                calendar.set(Calendar.DAY_OF_WEEK, calendar.firstDayOfWeek)
                calendar.set(Calendar.HOUR_OF_DAY, 0)
                calendar.set(Calendar.MINUTE, 0)
                calendar.set(Calendar.SECOND, 0)
                calendar.set(Calendar.MILLISECOND, 0)
                Pair(calendar.timeInMillis, System.currentTimeMillis())
            }
            DateFilter.THIS_MONTH -> {
                calendar.set(Calendar.DAY_OF_MONTH, 1)
                calendar.set(Calendar.HOUR_OF_DAY, 0)
                calendar.set(Calendar.MINUTE, 0)
                calendar.set(Calendar.SECOND, 0)
                calendar.set(Calendar.MILLISECOND, 0)
                Pair(calendar.timeInMillis, System.currentTimeMillis())
            }
            DateFilter.CUSTOM -> Pair(customStart, customEnd)
        }
    }

    // Update filter states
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

    // Account operations
    fun addAccount(name: String, groupId: Int, icon: String = "account_balance_wallet") {
        viewModelScope.launch {
            dao.insertAccount(Account(name = name, icon = icon, accountGroupId = groupId))
        }
    }

    fun deleteAccount(id: Int) {
        viewModelScope.launch {
            dao.deleteAccountById(id)
        }
    }

    // Entry operations
    fun addEntry(
        accountId: Int,
        amount: Double,
        desc: String,
        categoryId: Int? = null,
        isIncome: Boolean = false,
        date: Long = System.currentTimeMillis()
    ) {
        viewModelScope.launch {
            val absoluteAmount = kotlin.math.abs(amount)
            dao.insertEntry(
                ExpenseEntry(
                    accountId = accountId,
                    amount = absoluteAmount,
                    description = desc,
                    date = date,
                    categoryId = categoryId,
                    isIncome = isIncome
                )
            )
            // Update account total: add for income, subtract for expense
            val amountChange = if (isIncome) absoluteAmount else -absoluteAmount
            dao.updateAccountTotal(accountId, amountChange)
        }
    }

    // Update an existing entry
    fun updateEntry(
        entry: ExpenseEntry,
        newAmount: Double,
        newDescription: String,
        newCategoryId: Int?,
        newIsIncome: Boolean,
        newDate: Long
    ) {
        viewModelScope.launch {
            val absoluteNewAmount = kotlin.math.abs(newAmount)
            
            // Calculate the difference to update wallet total
            val oldEffect = if (entry.isIncome) entry.amount else -entry.amount
            val newEffect = if (newIsIncome) absoluteNewAmount else -absoluteNewAmount
            val difference = newEffect - oldEffect
            
            // Update the entry
            dao.updateEntry(
                entryId = entry.id,
                amount = absoluteNewAmount,
                description = newDescription,
                categoryId = newCategoryId,
                isIncome = newIsIncome,
                date = newDate
            )
            
            // Update the account total with the difference
            dao.updateAccountTotal(entry.accountId, difference)
        }
    }

    fun deleteEntry(entry: ExpenseEntry) {
        viewModelScope.launch {
            dao.deleteEntryById(entry.id)
            // Reverse the effect on total
            val amountChange = if (entry.isIncome) -entry.amount else entry.amount
            dao.updateAccountTotal(entry.accountId, amountChange)
        }
    }

    // Category operations
    fun addCategory(name: String, icon: String, colorHex: String) {
        viewModelScope.launch {
            dao.insertCategory(Category(name = name, icon = icon, colorHex = colorHex))
        }
    }

    fun deleteCategory(id: Int) {
        viewModelScope.launch {
            dao.deleteCategoryById(id)
        }
    }

    suspend fun getCategoryById(id: Int): Category? {
        return dao.getCategoryById(id)
    }
}