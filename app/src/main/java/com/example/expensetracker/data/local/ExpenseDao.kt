package com.example.expensetracker.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.UUID

internal fun roundMoney(value: Double): Double =
    BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).toDouble()

@Dao
abstract class ExpenseDao {

    // ---- Account Group operations ----
    @Query("SELECT * FROM account_groups ORDER BY id ASC")
    abstract fun getAllAccountGroups(): Flow<List<AccountGroup>>

    @Query("SELECT * FROM account_groups ORDER BY id ASC")
    abstract suspend fun getAllAccountGroupsOnce(): List<AccountGroup>

    @Query("SELECT * FROM account_groups WHERE id = :id")
    abstract fun getAccountGroupById(id: Int): Flow<AccountGroup?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertAccountGroup(group: AccountGroup): Long

    @Query("UPDATE account_groups SET name = :name, icon = :icon WHERE id = :id")
    abstract suspend fun updateAccountGroup(id: Int, name: String, icon: String)

    @Query("DELETE FROM account_groups WHERE id = :id")
    abstract suspend fun deleteAccountGroupById(id: Int)

    @Query("""
        SELECT COALESCE(SUM(a.totalAmount), 0.0)
        FROM accounts a
        WHERE a.accountGroupId = :groupId
    """)
    abstract fun getGroupTotalBalance(groupId: Int): Flow<Double>

    @Query("""
        SELECT COALESCE(SUM(e.amount), 0.0)
        FROM entries e
        INNER JOIN accounts a ON e.accountId = a.id
        WHERE a.accountGroupId = :groupId AND e.isIncome = 1 AND e.transferGroupId IS NULL
    """)
    abstract fun getGroupTotalIncome(groupId: Int): Flow<Double>

    @Query("""
        SELECT COALESCE(SUM(e.amount), 0.0)
        FROM entries e
        INNER JOIN accounts a ON e.accountId = a.id
        WHERE a.accountGroupId = :groupId AND e.isIncome = 0 AND e.transferGroupId IS NULL
    """)
    abstract fun getGroupTotalExpenses(groupId: Int): Flow<Double>

    // ---- Account (Wallet) operations ----
    @Query("SELECT * FROM accounts ORDER BY id DESC")
    abstract fun getAllAccounts(): Flow<List<Account>>

    @Query("SELECT * FROM accounts ORDER BY id ASC")
    abstract suspend fun getAllAccountsOnce(): List<Account>

    @Query("SELECT * FROM accounts WHERE id = :id")
    abstract fun getAccountByIdFlow(id: Int): Flow<Account?>

    @Query("SELECT * FROM accounts WHERE id = :id")
    abstract suspend fun getAccountById(id: Int): Account?

    @Query("SELECT * FROM accounts WHERE accountGroupId = :groupId ORDER BY id DESC")
    abstract fun getAccountsForGroup(groupId: Int): Flow<List<Account>>

    @Query("SELECT id FROM accounts WHERE accountGroupId = :groupId")
    abstract suspend fun getAccountIdsForGroup(groupId: Int): List<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertAccount(account: Account): Long

    @Query("""
        UPDATE accounts
        SET name = :name, icon = :icon, openingBalance = :openingBalance
        WHERE id = :id
    """)
    abstract suspend fun updateAccountMetadata(id: Int, name: String, icon: String, openingBalance: Double)

    @Query("UPDATE accounts SET totalAmount = :total WHERE id = :accId")
    abstract suspend fun setAccountTotal(accId: Int, total: Double)

    @Query("DELETE FROM accounts WHERE id = :id")
    abstract suspend fun deleteAccountById(id: Int)

    @Query("SELECT COALESCE(SUM(totalAmount), 0.0) FROM accounts")
    abstract fun getTotalBalance(): Flow<Double>

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM entries WHERE isIncome = 1 AND transferGroupId IS NULL")
    abstract fun getTotalIncome(): Flow<Double>

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM entries WHERE isIncome = 0 AND transferGroupId IS NULL")
    abstract fun getTotalExpenses(): Flow<Double>

    @Query("""
        SELECT COALESCE(SUM(CASE WHEN isIncome = 1 THEN amount ELSE -amount END), 0.0)
        FROM entries
        WHERE accountId = :accountId
    """)
    abstract suspend fun getNetEntriesDeltaForAccount(accountId: Int): Double

    // ---- Entry operations ----
    @Query("SELECT * FROM entries ORDER BY date DESC, id DESC")
    abstract fun getAllEntries(): Flow<List<ExpenseEntry>>

    @Query("SELECT * FROM entries ORDER BY date DESC, id DESC")
    abstract suspend fun getAllEntriesOnce(): List<ExpenseEntry>

    @Query("SELECT * FROM entries WHERE date >= :startDate AND date <= :endDate ORDER BY date DESC, id DESC")
    abstract fun getEntriesInRange(startDate: Long, endDate: Long): Flow<List<ExpenseEntry>>

    @Query("SELECT * FROM entries WHERE accountId = :accId ORDER BY date DESC, id DESC")
    abstract fun getEntriesForAccount(accId: Int): Flow<List<ExpenseEntry>>

    @Query("""
        SELECT * FROM entries
        WHERE accountId = :accId
        AND date >= :startDate
        AND date <= :endDate
        ORDER BY date DESC, id DESC
    """)
    abstract fun getEntriesForAccountInRange(
        accId: Int,
        startDate: Long,
        endDate: Long
    ): Flow<List<ExpenseEntry>>

    @Query("SELECT * FROM entries WHERE id = :id")
    abstract suspend fun getEntryById(id: Int): ExpenseEntry?

    @Query("SELECT * FROM entries WHERE transferGroupId = :transferGroupId")
    abstract suspend fun getEntriesByTransferGroup(transferGroupId: String): List<ExpenseEntry>

    @Query("""
        UPDATE entries
        SET transferGroupId = NULL
        WHERE transferGroupId IN (
            SELECT transferGroupId FROM entries WHERE accountId = :accountId AND transferGroupId IS NOT NULL
        ) AND accountId != :accountId
    """)
    abstract suspend fun detachPartnerTransfersForAccount(accountId: Int)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertEntry(entry: ExpenseEntry): Long

    @Query("""
        UPDATE entries
        SET accountId = :accountId, amount = :amount, description = :description,
            categoryId = :categoryId, isIncome = :isIncome, date = :date
        WHERE id = :entryId
    """)
    abstract suspend fun updateEntryRow(
        entryId: Int,
        accountId: Int,
        amount: Double,
        description: String,
        categoryId: Int?,
        isIncome: Boolean,
        date: Long
    ): Int

    @Query("DELETE FROM entries WHERE id = :id")
    abstract suspend fun deleteEntryById(id: Int): Int

    @Query("DELETE FROM entries WHERE transferGroupId = :transferGroupId")
    abstract suspend fun deleteEntriesByTransferGroup(transferGroupId: String): Int

    // ---- Category operations ----
    @Query("SELECT * FROM categories ORDER BY name ASC")
    abstract fun getAllCategories(): Flow<List<Category>>

    @Query("SELECT * FROM categories ORDER BY name ASC")
    abstract suspend fun getAllCategoriesOnce(): List<Category>

    @Query("SELECT * FROM categories WHERE id = :id")
    abstract suspend fun getCategoryById(id: Int): Category?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertCategory(category: Category): Long

    @Query("UPDATE categories SET name = :name, icon = :icon, colorHex = :colorHex, type = :type WHERE id = :id")
    abstract suspend fun updateCategory(id: Int, name: String, icon: String, colorHex: String, type: String)

    @Query("DELETE FROM categories WHERE id = :id")
    abstract suspend fun deleteCategoryById(id: Int)

    @Query("SELECT COUNT(*) FROM categories")
    abstract suspend fun getCategoryCount(): Int

    @Query("SELECT COUNT(*) FROM categories WHERE type = 'INCOME'")
    abstract suspend fun getIncomeOnlyCategoryCount(): Int

    // ---- Budget operations ----
    @Query("SELECT * FROM budgets ORDER BY categoryId IS NOT NULL, id ASC")
    abstract fun getAllBudgets(): Flow<List<Budget>>

    @Query("SELECT * FROM budgets ORDER BY id ASC")
    abstract suspend fun getAllBudgetsOnce(): List<Budget>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsertBudget(budget: Budget): Long

    @Query("DELETE FROM budgets WHERE id = :id")
    abstract suspend fun deleteBudgetById(id: Int)

    @Query("DELETE FROM budgets WHERE budgetKey = :budgetKey")
    abstract suspend fun deleteBudgetByKey(budgetKey: String)

    // ---- Recurring Rule operations ----
    @Query("SELECT * FROM recurring_rules ORDER BY nextDueDate ASC, id ASC")
    abstract fun getAllRecurringRules(): Flow<List<RecurringRule>>

    @Query("SELECT * FROM recurring_rules ORDER BY id ASC")
    abstract suspend fun getAllRecurringRulesOnce(): List<RecurringRule>

    @Query("SELECT * FROM recurring_rules WHERE isActive = 1 AND nextDueDate <= :nowMillis ORDER BY nextDueDate ASC")
    abstract suspend fun getDueRecurringRules(nowMillis: Long): List<RecurringRule>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertRecurringRule(rule: RecurringRule): Long

    @Update
    abstract suspend fun updateRecurringRule(rule: RecurringRule)

    @Query("UPDATE recurring_rules SET isActive = :isActive WHERE id = :id")
    abstract suspend fun setRecurringRuleActive(id: Int, isActive: Boolean)

    @Query("DELETE FROM recurring_rules WHERE id = :id")
    abstract suspend fun deleteRecurringRuleById(id: Int)

    // ---- Atomic Transaction helpers ----
    @Query("DELETE FROM recurring_rules")
    abstract suspend fun clearRecurringRules()

    @Query("DELETE FROM budgets")
    abstract suspend fun clearBudgets()

    @Query("DELETE FROM entries")
    abstract suspend fun clearEntries()

    @Query("DELETE FROM accounts")
    abstract suspend fun clearAccounts()

    @Query("DELETE FROM account_groups")
    abstract suspend fun clearAccountGroups()

    @Query("DELETE FROM categories")
    abstract suspend fun clearCategories()

    @Transaction
    open suspend fun recalculateAccountTotal(accountId: Int) {
        val account = getAccountById(accountId) ?: return
        val netDelta = getNetEntriesDeltaForAccount(accountId)
        setAccountTotal(accountId, roundMoney(account.openingBalance + netDelta))
    }

    @Transaction
    open suspend fun reconcileAllAccountTotals(): Int {
        val accounts = getAllAccountsOnce()
        var fixedCount = 0
        for (account in accounts) {
            val expected = roundMoney(account.openingBalance + getNetEntriesDeltaForAccount(account.id))
            if (kotlin.math.abs(account.totalAmount - expected) > 0.001) {
                setAccountTotal(account.id, expected)
                fixedCount++
            }
        }
        return fixedCount
    }

    @Transaction
    open suspend fun createAccountAtomic(account: Account): Long {
        val normalizedOpening = roundMoney(account.openingBalance)
        return insertAccount(
            account.copy(
                openingBalance = normalizedOpening,
                totalAmount = normalizedOpening
            )
        )
    }

    @Transaction
    open suspend fun updateAccountAtomic(id: Int, name: String, icon: String, openingBalance: Double) {
        updateAccountMetadata(id, name, icon, roundMoney(openingBalance))
        recalculateAccountTotal(id)
    }

    @Transaction
    open suspend fun deleteAccountAtomic(accountId: Int) {
        detachPartnerTransfersForAccount(accountId)
        deleteAccountById(accountId)
    }

    @Transaction
    open suspend fun deleteAccountGroupAtomic(groupId: Int) {
        val accountIds = getAccountIdsForGroup(groupId)
        for (accountId in accountIds) {
            detachPartnerTransfersForAccount(accountId)
        }
        deleteAccountGroupById(groupId)
    }

    @Transaction
    open suspend fun addEntryAtomic(
        accountId: Int,
        amount: Double,
        description: String,
        categoryId: Int?,
        isIncome: Boolean,
        date: Long,
        transferGroupId: String? = null
    ): Long {
        val normalizedAmount = roundMoney(kotlin.math.abs(amount))
        val id = insertEntry(
            ExpenseEntry(
                accountId = accountId,
                amount = normalizedAmount,
                description = description.trim(),
                date = date,
                categoryId = categoryId,
                isIncome = isIncome,
                transferGroupId = transferGroupId
            )
        )
        recalculateAccountTotal(accountId)
        return id
    }

    @Transaction
    open suspend fun updateEntryAtomic(
        entryId: Int,
        newAccountId: Int,
        newAmount: Double,
        newDescription: String,
        newCategoryId: Int?,
        newIsIncome: Boolean,
        newDate: Long
    ) {
        val existing = getEntryById(entryId) ?: return
        val normalizedAmount = roundMoney(kotlin.math.abs(newAmount))

        if (existing.transferGroupId != null) {
            val legs = getEntriesByTransferGroup(existing.transferGroupId)
            val affectedAccounts = mutableSetOf<Int>()
            for (leg in legs) {
                affectedAccounts.add(leg.accountId)
                updateEntryRow(
                    entryId = leg.id,
                    accountId = leg.accountId,
                    amount = normalizedAmount,
                    description = newDescription.trim().ifEmpty { leg.description },
                    categoryId = null,
                    isIncome = leg.isIncome,
                    date = newDate
                )
            }
            affectedAccounts.forEach { recalculateAccountTotal(it) }
        } else {
            val oldAccountId = existing.accountId
            updateEntryRow(
                entryId = existing.id,
                accountId = newAccountId,
                amount = normalizedAmount,
                description = newDescription.trim(),
                categoryId = newCategoryId,
                isIncome = newIsIncome,
                date = newDate
            )
            recalculateAccountTotal(oldAccountId)
            if (newAccountId != oldAccountId) {
                recalculateAccountTotal(newAccountId)
            }
        }
    }

    /**
     * Deletes an entry (or both legs of a transfer) atomically and returns the deleted entries
     * so callers can offer Undo safely.
     */
    @Transaction
    open suspend fun deleteEntryAtomic(entryId: Int): List<ExpenseEntry> {
        val existing = getEntryById(entryId) ?: return emptyList()
        return if (existing.transferGroupId != null) {
            val legs = getEntriesByTransferGroup(existing.transferGroupId)
            val deletedCount = deleteEntriesByTransferGroup(existing.transferGroupId)
            if (deletedCount > 0) {
                legs.map { it.accountId }.distinct().forEach { recalculateAccountTotal(it) }
                legs
            } else {
                emptyList()
            }
        } else {
            val deletedCount = deleteEntryById(entryId)
            if (deletedCount > 0) {
                recalculateAccountTotal(existing.accountId)
                listOf(existing)
            } else {
                emptyList()
            }
        }
    }

    @Transaction
    open suspend fun restoreEntriesAtomic(entries: List<ExpenseEntry>) {
        if (entries.isEmpty()) return
        for (entry in entries) {
            insertEntry(entry)
        }
        entries.map { it.accountId }.distinct().forEach { recalculateAccountTotal(it) }
    }

    @Transaction
    open suspend fun addTransferAtomic(
        fromAccountId: Int,
        toAccountId: Int,
        amount: Double,
        description: String,
        date: Long
    ): String {
        require(fromAccountId != toAccountId) { "Source and destination wallets must differ" }
        val fromAccount = getAccountById(fromAccountId)
            ?: throw IllegalArgumentException("Source wallet not found")
        val toAccount = getAccountById(toAccountId)
            ?: throw IllegalArgumentException("Destination wallet not found")

        val normalizedAmount = roundMoney(kotlin.math.abs(amount))
        val transferId = UUID.randomUUID().toString()
        val trimmedNote = description.trim()
        val debitDesc = trimmedNote.ifEmpty { "Transfer to ${toAccount.name}" }
        val creditDesc = trimmedNote.ifEmpty { "Transfer from ${fromAccount.name}" }

        insertEntry(
            ExpenseEntry(
                accountId = fromAccountId,
                amount = normalizedAmount,
                description = debitDesc,
                date = date,
                categoryId = null,
                isIncome = false,
                transferGroupId = transferId
            )
        )
        insertEntry(
            ExpenseEntry(
                accountId = toAccountId,
                amount = normalizedAmount,
                description = creditDesc,
                date = date,
                categoryId = null,
                isIncome = true,
                transferGroupId = transferId
            )
        )
        recalculateAccountTotal(fromAccountId)
        recalculateAccountTotal(toAccountId)
        return transferId
    }

    @Transaction
    open suspend fun replaceAllDataAtomic(
        groups: List<AccountGroup>,
        accounts: List<Account>,
        categories: List<Category>,
        entries: List<ExpenseEntry>,
        budgets: List<Budget>,
        recurringRules: List<RecurringRule>
    ) {
        clearRecurringRules()
        clearBudgets()
        clearEntries()
        clearAccounts()
        clearAccountGroups()
        clearCategories()

        groups.forEach { insertAccountGroup(it) }
        categories.forEach { insertCategory(it) }
        accounts.forEach { insertAccount(it) }
        entries.forEach { insertEntry(it) }
        budgets.forEach { upsertBudget(it) }
        recurringRules.forEach { insertRecurringRule(it) }
        reconcileAllAccountTotals()
    }
}
