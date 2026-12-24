package com.example.expensetracker.data.repository

import com.example.expensetracker.data.backup.BackupPayload
import com.example.expensetracker.data.backup.BackupSerializer
import com.example.expensetracker.data.local.Account
import com.example.expensetracker.data.local.AccountGroup
import com.example.expensetracker.data.local.Budget
import com.example.expensetracker.data.local.Category
import com.example.expensetracker.data.local.DefaultCategories
import com.example.expensetracker.data.local.ExpenseDao
import com.example.expensetracker.data.local.ExpenseEntry
import com.example.expensetracker.data.local.RecurringRule
import com.example.expensetracker.ui.util.DateUtils
import kotlinx.coroutines.flow.Flow

data class RecurringProcessResult(
    val postedCount: Int,
    val reminderRules: List<RecurringRule>
)

class ExpenseRepository(private val dao: ExpenseDao) {

    val allAccountGroups: Flow<List<AccountGroup>> = dao.getAllAccountGroups()
    val allAccounts: Flow<List<Account>> = dao.getAllAccounts()
    val allCategories: Flow<List<Category>> = dao.getAllCategories()
    val allEntries: Flow<List<ExpenseEntry>> = dao.getAllEntries()
    val allBudgets: Flow<List<Budget>> = dao.getAllBudgets()
    val allRecurringRules: Flow<List<RecurringRule>> = dao.getAllRecurringRules()

    val totalBalance: Flow<Double> = dao.getTotalBalance()
    val totalIncome: Flow<Double> = dao.getTotalIncome()
    val totalExpenses: Flow<Double> = dao.getTotalExpenses()

    suspend fun seedDefaultsIfNeeded() {
        val totalCats = dao.getCategoryCount()
        if (totalCats == 0) {
            DefaultCategories.expenseList.forEach { dao.insertCategory(it) }
            DefaultCategories.incomeList.forEach { dao.insertCategory(it) }
        } else if (dao.getIncomeOnlyCategoryCount() == 0) {
            // Upgraded v4 users get default income categories once without touching existing ones
            val existingNames = dao.getAllCategoriesOnce().map { it.name.lowercase() }.toSet()
            DefaultCategories.incomeList.forEach { category ->
                if (category.name.lowercase() !in existingNames) {
                    dao.insertCategory(category)
                }
            }
        }
        dao.reconcileAllAccountTotals()
    }

    // Account Groups
    fun getAccountGroupById(groupId: Int): Flow<AccountGroup?> = dao.getAccountGroupById(groupId)
    fun getAccountsForGroup(groupId: Int): Flow<List<Account>> = dao.getAccountsForGroup(groupId)
    fun getGroupTotalBalance(groupId: Int): Flow<Double> = dao.getGroupTotalBalance(groupId)
    fun getGroupTotalIncome(groupId: Int): Flow<Double> = dao.getGroupTotalIncome(groupId)
    fun getGroupTotalExpenses(groupId: Int): Flow<Double> = dao.getGroupTotalExpenses(groupId)

    suspend fun addAccountGroup(name: String, icon: String): Long =
        dao.insertAccountGroup(AccountGroup(name = name.trim(), icon = icon))

    suspend fun updateAccountGroup(id: Int, name: String, icon: String) =
        dao.updateAccountGroup(id, name.trim(), icon)

    suspend fun deleteAccountGroup(id: Int) = dao.deleteAccountGroupAtomic(id)

    // Accounts (Wallets)
    fun getAccountById(accountId: Int): Flow<Account?> = dao.getAccountByIdFlow(accountId)

    suspend fun addAccount(
        name: String,
        groupId: Int,
        icon: String,
        openingBalance: Double = 0.0
    ): Long = dao.createAccountAtomic(
        Account(
            name = name.trim(),
            icon = icon,
            accountGroupId = groupId,
            openingBalance = openingBalance,
            totalAmount = openingBalance
        )
    )

    suspend fun updateAccount(id: Int, name: String, icon: String, openingBalance: Double) =
        dao.updateAccountAtomic(id, name.trim(), icon, openingBalance)

    suspend fun deleteAccount(id: Int) = dao.deleteAccountAtomic(id)

    suspend fun reconcileBalances(): Int = dao.reconcileAllAccountTotals()

    // Entries & Transfers
    fun getEntriesForAccountInRange(accountId: Int, startDate: Long, endDate: Long): Flow<List<ExpenseEntry>> =
        dao.getEntriesForAccountInRange(accountId, startDate, endDate)

    fun getEntriesInRange(startDate: Long, endDate: Long): Flow<List<ExpenseEntry>> =
        dao.getEntriesInRange(startDate, endDate)

    suspend fun addEntry(
        accountId: Int,
        amount: Double,
        description: String,
        categoryId: Int?,
        isIncome: Boolean,
        date: Long
    ): Long = dao.addEntryAtomic(accountId, amount, description, categoryId, isIncome, date)

    suspend fun updateEntry(
        entryId: Int,
        accountId: Int,
        amount: Double,
        description: String,
        categoryId: Int?,
        isIncome: Boolean,
        date: Long
    ) = dao.updateEntryAtomic(entryId, accountId, amount, description, categoryId, isIncome, date)

    suspend fun deleteEntry(entryId: Int): List<ExpenseEntry> = dao.deleteEntryAtomic(entryId)

    suspend fun restoreEntries(entries: List<ExpenseEntry>) = dao.restoreEntriesAtomic(entries)

    suspend fun addTransfer(
        fromAccountId: Int,
        toAccountId: Int,
        amount: Double,
        description: String,
        date: Long
    ): String = dao.addTransferAtomic(fromAccountId, toAccountId, amount, description, date)

    // Categories
    suspend fun addCategory(name: String, icon: String, colorHex: String, type: String) =
        dao.insertCategory(Category(name = name.trim(), icon = icon, colorHex = colorHex, type = type))

    suspend fun updateCategory(id: Int, name: String, icon: String, colorHex: String, type: String) =
        dao.updateCategory(id, name.trim(), icon, colorHex, type)

    suspend fun deleteCategory(id: Int) = dao.deleteCategoryById(id)

    // Budgets
    suspend fun upsertBudget(categoryId: Int?, monthlyLimit: Double) {
        val key = Budget.keyForCategory(categoryId)
        dao.deleteBudgetByKey(key)
        dao.upsertBudget(
            Budget(
                budgetKey = key,
                categoryId = categoryId,
                monthlyLimit = monthlyLimit
            )
        )
    }

    suspend fun deleteBudget(budgetId: Int) = dao.deleteBudgetById(budgetId)

    // Recurring Rules
    suspend fun addRecurringRule(rule: RecurringRule): Long = dao.insertRecurringRule(rule)
    suspend fun updateRecurringRule(rule: RecurringRule) = dao.updateRecurringRule(rule)
    suspend fun setRecurringRuleActive(id: Int, isActive: Boolean) = dao.setRecurringRuleActive(id, isActive)
    suspend fun deleteRecurringRule(id: Int) = dao.deleteRecurringRuleById(id)

    suspend fun postRecurringRuleNow(rule: RecurringRule, nowMillis: Long = System.currentTimeMillis()) {
        dao.addEntryAtomic(
            accountId = rule.accountId,
            amount = rule.amount,
            description = rule.description,
            categoryId = rule.categoryId,
            isIncome = rule.isIncome,
            date = nowMillis
        )
        val nextDue = DateUtils.computeNextDueDate(
            currentDueMillis = maxOf(rule.nextDueDate, nowMillis),
            frequency = rule.frequency
        )
        dao.updateRecurringRule(
            rule.copy(
                nextDueDate = nextDue,
                lastPostedDate = nowMillis
            )
        )
    }

    suspend fun processDueRecurringRules(nowMillis: Long = System.currentTimeMillis()): RecurringProcessResult {
        val dueRules = dao.getDueRecurringRules(nowMillis)
        var postedCount = 0
        val reminders = mutableListOf<RecurringRule>()
        val maxIterationsPerRule = 24

        for (rule in dueRules) {
            if (!rule.autoPost) {
                reminders.add(rule)
                continue
            }
            var currentDue = rule.nextDueDate
            var lastPosted = rule.lastPostedDate
            var iterations = 0
            while (currentDue <= nowMillis && iterations < maxIterationsPerRule) {
                dao.addEntryAtomic(
                    accountId = rule.accountId,
                    amount = rule.amount,
                    description = rule.description,
                    categoryId = rule.categoryId,
                    isIncome = rule.isIncome,
                    date = currentDue
                )
                lastPosted = currentDue
                currentDue = DateUtils.computeNextDueDate(currentDue, rule.frequency)
                postedCount++
                iterations++
            }
            if (currentDue <= nowMillis) {
                currentDue = DateUtils.computeNextDueDate(nowMillis, rule.frequency)
            }
            dao.updateRecurringRule(
                rule.copy(
                    nextDueDate = currentDue,
                    lastPostedDate = lastPosted
                )
            )
        }
        return RecurringProcessResult(postedCount = postedCount, reminderRules = reminders)
    }

    // Backup / Export
    suspend fun exportBackupJson(): String {
        val payload = BackupPayload(
            accountGroups = dao.getAllAccountGroupsOnce(),
            accounts = dao.getAllAccountsOnce(),
            categories = dao.getAllCategoriesOnce(),
            entries = dao.getAllEntriesOnce(),
            budgets = dao.getAllBudgetsOnce(),
            recurringRules = dao.getAllRecurringRulesOnce()
        )
        return BackupSerializer.toJson(payload)
    }

    suspend fun importBackupJson(json: String): Result<BackupPayload> {
        val parsed = BackupSerializer.fromJson(json)
        return parsed.onSuccess { payload ->
            dao.replaceAllDataAtomic(
                groups = payload.accountGroups,
                accounts = payload.accounts,
                categories = payload.categories,
                entries = payload.entries,
                budgets = payload.budgets,
                recurringRules = payload.recurringRules
            )
        }
    }

    suspend fun exportEntriesCsv(): String {
        val groups = dao.getAllAccountGroupsOnce().associateBy { it.id }
        val accounts = dao.getAllAccountsOnce().associateBy { it.id }
        val categories = dao.getAllCategoriesOnce().associateBy { it.id }
        val entries = dao.getAllEntriesOnce()
        return BackupSerializer.toCsv(entries, accounts, groups, categories)
    }
}
