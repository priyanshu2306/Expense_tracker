package com.example.expensetracker.data.backup

import com.example.expensetracker.data.local.Account
import com.example.expensetracker.data.local.AccountGroup
import com.example.expensetracker.data.local.Budget
import com.example.expensetracker.data.local.Category
import com.example.expensetracker.data.local.CategoryType
import com.example.expensetracker.data.local.ExpenseEntry
import com.example.expensetracker.data.local.RecurringFrequency
import com.example.expensetracker.data.local.RecurringRule
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class BackupPayload(
    val version: Int = BACKUP_SCHEMA_VERSION,
    val exportedAt: Long = System.currentTimeMillis(),
    val accountGroups: List<AccountGroup>,
    val accounts: List<Account>,
    val categories: List<Category>,
    val entries: List<ExpenseEntry>,
    val budgets: List<Budget>,
    val recurringRules: List<RecurringRule>
) {
    companion object {
        const val BACKUP_SCHEMA_VERSION = 1
    }
}

object BackupSerializer {

    fun toJson(payload: BackupPayload): String {
        val root = JSONObject().apply {
            put("app", "ExpenseTracker")
            put("backupVersion", payload.version)
            put("exportedAt", payload.exportedAt)

            put("accountGroups", JSONArray().apply {
                payload.accountGroups.forEach { g ->
                    put(JSONObject().apply {
                        put("id", g.id)
                        put("name", g.name)
                        put("icon", g.icon)
                    })
                }
            })

            put("categories", JSONArray().apply {
                payload.categories.forEach { c ->
                    put(JSONObject().apply {
                        put("id", c.id)
                        put("name", c.name)
                        put("icon", c.icon)
                        put("colorHex", c.colorHex)
                        put("type", c.type)
                    })
                }
            })

            put("accounts", JSONArray().apply {
                payload.accounts.forEach { a ->
                    put(JSONObject().apply {
                        put("id", a.id)
                        put("name", a.name)
                        put("totalAmount", safeDouble(a.totalAmount))
                        put("icon", a.icon)
                        put("accountGroupId", a.accountGroupId)
                        put("openingBalance", safeDouble(a.openingBalance))
                    })
                }
            })

            put("entries", JSONArray().apply {
                payload.entries.forEach { e ->
                    put(JSONObject().apply {
                        put("id", e.id)
                        put("accountId", e.accountId)
                        put("amount", safeDouble(e.amount))
                        put("description", e.description)
                        put("date", e.date)
                        if (e.categoryId != null) put("categoryId", e.categoryId) else put("categoryId", JSONObject.NULL)
                        put("isIncome", e.isIncome)
                        if (e.transferGroupId != null) put("transferGroupId", e.transferGroupId) else put("transferGroupId", JSONObject.NULL)
                    })
                }
            })

            put("budgets", JSONArray().apply {
                payload.budgets.forEach { b ->
                    put(JSONObject().apply {
                        put("id", b.id)
                        put("budgetKey", b.budgetKey)
                        if (b.categoryId != null) put("categoryId", b.categoryId) else put("categoryId", JSONObject.NULL)
                        put("monthlyLimit", safeDouble(b.monthlyLimit))
                    })
                }
            })

            put("recurringRules", JSONArray().apply {
                payload.recurringRules.forEach { r ->
                    put(JSONObject().apply {
                        put("id", r.id)
                        put("accountId", r.accountId)
                        if (r.categoryId != null) put("categoryId", r.categoryId) else put("categoryId", JSONObject.NULL)
                        put("amount", safeDouble(r.amount))
                        put("description", r.description)
                        put("isIncome", r.isIncome)
                        put("frequency", r.frequency)
                        put("nextDueDate", r.nextDueDate)
                        put("isActive", r.isActive)
                        put("autoPost", r.autoPost)
                        if (r.lastPostedDate != null) put("lastPostedDate", r.lastPostedDate) else put("lastPostedDate", JSONObject.NULL)
                    })
                }
            })
        }
        return root.toString(2)
    }

    private fun safeDouble(value: Double): Double = if (value.isFinite()) value else 0.0

    fun fromJson(json: String): Result<BackupPayload> = runCatching {
        val root = JSONObject(json)
        val version = root.optInt("backupVersion", 0)
        require(version >= 1) { "Invalid backup file format or missing backupVersion." }

        val groupsArray = root.getJSONArray("accountGroups")
        val categoriesArray = root.getJSONArray("categories")
        val accountsArray = root.getJSONArray("accounts")
        val entriesArray = root.getJSONArray("entries")
        val budgetsArray = root.optJSONArray("budgets") ?: JSONArray()
        val recurringArray = root.optJSONArray("recurringRules") ?: JSONArray()

        val groups = (0 until groupsArray.length()).map { i ->
            val o = groupsArray.getJSONObject(i)
            AccountGroup(
                id = o.getInt("id"),
                name = o.getString("name").trim().ifEmpty { "Account" },
                icon = o.optString("icon", "folder").ifEmpty { "folder" }
            )
        }
        val groupIds = groups.map { it.id }.toSet()

        val categories = (0 until categoriesArray.length()).map { i ->
            val o = categoriesArray.getJSONObject(i)
            val rawType = o.optString("type", CategoryType.BOTH)
            val validType = if (rawType in setOf(CategoryType.EXPENSE, CategoryType.INCOME, CategoryType.BOTH)) rawType else CategoryType.BOTH
            Category(
                id = o.getInt("id"),
                name = o.getString("name").trim().ifEmpty { "Category" },
                icon = o.optString("icon", "more_horiz").ifEmpty { "more_horiz" },
                colorHex = o.optString("colorHex", "#8B5CF6").ifEmpty { "#8B5CF6" },
                type = validType
            )
        }
        val categoryIds = categories.map { it.id }.toSet()

        val accounts = (0 until accountsArray.length()).map { i ->
            val o = accountsArray.getJSONObject(i)
            val groupId = o.getInt("accountGroupId")
            require(groupId in groupIds) { "Backup integrity error: wallet '${o.optString("name")}' references missing account group $groupId." }
            Account(
                id = o.getInt("id"),
                name = o.getString("name").trim().ifEmpty { "Wallet" },
                totalAmount = o.optDouble("totalAmount", 0.0),
                icon = o.optString("icon", "account_balance_wallet").ifEmpty { "account_balance_wallet" },
                accountGroupId = groupId,
                openingBalance = o.optDouble("openingBalance", 0.0)
            )
        }
        val accountIds = accounts.map { it.id }.toSet()

        val entries = (0 until entriesArray.length()).map { i ->
            val o = entriesArray.getJSONObject(i)
            val accountId = o.getInt("accountId")
            require(accountId in accountIds) { "Backup integrity error: entry ${o.optInt("id")} references missing wallet $accountId." }
            val categoryId = if (o.isNull("categoryId")) null else o.getInt("categoryId").takeIf { it in categoryIds }
            val transferGroupId = if (o.isNull("transferGroupId")) null else o.optString("transferGroupId", "").takeIf { it.isNotBlank() }
            val amount = o.getDouble("amount")
            require(amount >= 0.0 && amount.isFinite()) { "Backup integrity error: invalid amount for entry ${o.optInt("id")}." }
            ExpenseEntry(
                id = o.getInt("id"),
                accountId = accountId,
                amount = amount,
                description = o.optString("description", ""),
                date = o.getLong("date"),
                categoryId = categoryId,
                isIncome = o.optBoolean("isIncome", false),
                transferGroupId = transferGroupId
            )
        }

        val budgets = (0 until budgetsArray.length()).mapNotNull { i ->
            val o = budgetsArray.getJSONObject(i)
            val categoryId = if (o.isNull("categoryId")) null else o.getInt("categoryId")
            if (categoryId != null && categoryId !in categoryIds) return@mapNotNull null
            val limit = o.getDouble("monthlyLimit")
            if (limit <= 0.0 || !limit.isFinite()) return@mapNotNull null
            Budget(
                id = o.optInt("id", 0),
                budgetKey = o.optString("budgetKey", Budget.keyForCategory(categoryId)),
                categoryId = categoryId,
                monthlyLimit = limit
            )
        }

        val recurringRules = (0 until recurringArray.length()).mapNotNull { i ->
            val o = recurringArray.getJSONObject(i)
            val accountId = o.getInt("accountId")
            if (accountId !in accountIds) return@mapNotNull null
            val categoryId = if (o.isNull("categoryId")) null else o.getInt("categoryId").takeIf { it in categoryIds }
            val freq = o.optString("frequency", RecurringFrequency.MONTHLY)
            val validFreq = if (freq in RecurringFrequency.all) freq else RecurringFrequency.MONTHLY
            RecurringRule(
                id = o.optInt("id", 0),
                accountId = accountId,
                categoryId = categoryId,
                amount = o.getDouble("amount").coerceAtLeast(0.0),
                description = o.optString("description", ""),
                isIncome = o.optBoolean("isIncome", false),
                frequency = validFreq,
                nextDueDate = o.getLong("nextDueDate"),
                isActive = o.optBoolean("isActive", true),
                autoPost = o.optBoolean("autoPost", true),
                lastPostedDate = if (o.isNull("lastPostedDate")) null else o.getLong("lastPostedDate")
            )
        }

        BackupPayload(
            version = version,
            exportedAt = root.optLong("exportedAt", System.currentTimeMillis()),
            accountGroups = groups,
            accounts = accounts,
            categories = categories,
            entries = entries,
            budgets = budgets,
            recurringRules = recurringRules
        )
    }

    fun toCsv(
        entries: List<ExpenseEntry>,
        accounts: Map<Int, Account>,
        groups: Map<Int, AccountGroup>,
        categories: Map<Int, Category>
    ): String {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        val sb = StringBuilder()
        sb.appendLine("Date,Account Group,Wallet,Type,Category,Amount,Description,Transfer Group ID")
        entries.sortedByDescending { it.date }.forEach { entry ->
            val account = accounts[entry.accountId]
            val group = account?.let { groups[it.accountGroupId] }
            val category = entry.categoryId?.let { categories[it] }
            val type = when {
                entry.transferGroupId != null && entry.isIncome -> "Transfer In"
                entry.transferGroupId != null -> "Transfer Out"
                entry.isIncome -> "Income"
                else -> "Expense"
            }
            sb.appendLine(
                listOf(
                    dateFormat.format(Date(entry.date)),
                    group?.name.orEmpty(),
                    account?.name.orEmpty(),
                    type,
                    category?.name ?: if (entry.transferGroupId != null) "Transfer" else "Uncategorized",
                    String.format(Locale.US, "%.2f", entry.amount),
                    entry.description,
                    entry.transferGroupId.orEmpty()
                ).joinToString(",") { csvEscape(it) }
            )
        }
        return sb.toString()
    }

    private fun csvEscape(value: String): String {
        val needsQuote = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
        return if (needsQuote) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }
}
