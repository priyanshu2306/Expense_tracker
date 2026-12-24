package com.example.expensetracker

import com.example.expensetracker.data.backup.BackupPayload
import com.example.expensetracker.data.backup.BackupSerializer
import com.example.expensetracker.data.local.Account
import com.example.expensetracker.data.local.AccountGroup
import com.example.expensetracker.data.local.Budget
import com.example.expensetracker.data.local.Category
import com.example.expensetracker.data.local.CategoryType
import com.example.expensetracker.data.local.ExpenseEntry
import com.example.expensetracker.data.local.RecurringFrequency
import com.example.expensetracker.data.local.RecurringRule
import com.example.expensetracker.ui.util.CurrencyFormatter
import com.example.expensetracker.ui.util.DateFilter
import com.example.expensetracker.ui.util.DateUtils
import com.example.expensetracker.ui.viewmodel.FinanceCalculations
import com.example.expensetracker.ui.viewmodel.TransactionTypeFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

class FinanceUtilsTest {

    @Test
    fun currencyFormatter_handlesIndianGroupingAndDecimals() {
        assertEquals("₹1,25,000", CurrencyFormatter.format(125000.0, "INR"))
        assertEquals("₹1,00,00,000.50", CurrencyFormatter.format(10000000.5, "INR"))
        assertEquals("-₹199.75", CurrencyFormatter.format(-199.75, "INR"))
        assertEquals("+₹500", CurrencyFormatter.format(500.0, "INR", showSign = true))
        assertEquals("₹0", CurrencyFormatter.format(0.0, "INR"))
    }

    @Test
    fun currencyFormatter_handlesStandardCurrenciesAndInputFormatting() {
        assertEquals("$1,234.56", CurrencyFormatter.format(1234.56, "USD"))
        assertEquals("€10,000", CurrencyFormatter.format(10000.0, "EUR"))
        assertEquals("100", CurrencyFormatter.formatForInput(100.0))
        assertEquals("12.50", CurrencyFormatter.formatForInput(12.5))
        assertEquals("₹1.5L", CurrencyFormatter.formatCompact(150000.0, "INR"))
        assertEquals("$2.3M", CurrencyFormatter.formatCompact(2300000.0, "USD"))
    }

    @Test
    fun dateUtils_thisMonthIncludesFutureDaysInSameMonth() {
        val tz = TimeZone.getTimeZone("Asia/Kolkata")
        val now = Calendar.getInstance(tz).apply {
            clear()
            set(2026, Calendar.DECEMBER, 10, 9, 0, 0)
        }.timeInMillis
        val futureSameMonth = Calendar.getInstance(tz).apply {
            clear()
            set(2026, Calendar.DECEMBER, 28, 18, 30, 0)
        }.timeInMillis

        val (start, end) = DateUtils.getDateRange(DateFilter.THIS_MONTH, 0L, Long.MAX_VALUE, now, tz)
        assertTrue(now in start..end)
        assertTrue(futureSameMonth in start..end)
    }

    @Test
    fun dateUtils_customRangeSwapsReversedDates() {
        val tz = TimeZone.getTimeZone("UTC")
        val day1 = Calendar.getInstance(tz).apply { clear(); set(2026, Calendar.MARCH, 5, 12, 0) }.timeInMillis
        val day10 = Calendar.getInstance(tz).apply { clear(); set(2026, Calendar.MARCH, 10, 12, 0) }.timeInMillis

        val (start, end) = DateUtils.getDateRange(DateFilter.CUSTOM, day10, day1, timeZone = tz)
        assertTrue(start < end)
        assertTrue(day1 in start..end)
        assertTrue(day10 in start..end)
    }

    @Test
    fun dateUtils_utcDatePickerRoundTripPreservesLocalCalendarDay() {
        for (zoneId in listOf("Asia/Kolkata", "America/Los_Angeles", "UTC")) {
            val tz = TimeZone.getTimeZone(zoneId)
            val original = Calendar.getInstance(tz).apply {
                clear()
                set(2026, Calendar.NOVEMBER, 15, 22, 45, 0)
            }.timeInMillis

            val utcPickerMillis = DateUtils.localMillisToUtcDatePickerMillis(original, tz)
            val restored = DateUtils.applyUtcDatePickerMillisToLocal(utcPickerMillis, original, tz)
            val origCal = Calendar.getInstance(tz).apply { timeInMillis = original }
            val restCal = Calendar.getInstance(tz).apply { timeInMillis = restored }

            assertEquals(zoneId, origCal.get(Calendar.YEAR), restCal.get(Calendar.YEAR))
            assertEquals(zoneId, origCal.get(Calendar.MONTH), restCal.get(Calendar.MONTH))
            assertEquals(zoneId, origCal.get(Calendar.DAY_OF_MONTH), restCal.get(Calendar.DAY_OF_MONTH))
            assertEquals(zoneId, 22, restCal.get(Calendar.HOUR_OF_DAY))
            assertEquals(zoneId, 45, restCal.get(Calendar.MINUTE))
        }
    }

    @Test
    fun dateUtils_computeNextDueDateAdvancesProperly() {
        val tz = TimeZone.getTimeZone("UTC")
        val jan31 = Calendar.getInstance(tz).apply { clear(); set(2026, Calendar.JANUARY, 31, 9, 0) }.timeInMillis
        val nextMonth = Calendar.getInstance(tz).apply {
            timeInMillis = DateUtils.computeNextDueDate(jan31, RecurringFrequency.MONTHLY, tz)
        }
        assertEquals(Calendar.FEBRUARY, nextMonth.get(Calendar.MONTH))
        assertEquals(28, nextMonth.get(Calendar.DAY_OF_MONTH))

        val nextWeek = DateUtils.computeNextDueDate(jan31, RecurringFrequency.WEEKLY, tz)
        assertEquals(7L * 24 * 60 * 60 * 1000, nextWeek - jan31)
    }

    @Test
    fun dateUtils_formatDateHeaderRecognizesTodayAndYesterday() {
        val tz = TimeZone.getTimeZone("UTC")
        val today = Calendar.getInstance(tz).apply { clear(); set(2026, Calendar.DECEMBER, 24, 15, 0) }.timeInMillis
        val yesterday = Calendar.getInstance(tz).apply { clear(); set(2026, Calendar.DECEMBER, 23, 2, 0) }.timeInMillis
        val older = Calendar.getInstance(tz).apply { clear(); set(2026, Calendar.DECEMBER, 10, 12, 0) }.timeInMillis

        assertEquals("Today", DateUtils.formatDateHeader(today, today, tz, Locale.US))
        assertEquals("Yesterday", DateUtils.formatDateHeader(yesterday, today, tz, Locale.US))
        assertEquals("10 Dec 2026", DateUtils.formatDateHeader(older, today, tz, Locale.US))
    }

    @Test
    fun financeCalculations_filtersByQueryTypeAndExcludesTransfersFromBudgets() {
        val now = Calendar.getInstance().apply { set(2026, Calendar.DECEMBER, 15, 10, 0) }.timeInMillis
        val categories = mapOf(
            1 to Category(1, "Food", "fastfood", "#FF6B6B", CategoryType.EXPENSE),
            2 to Category(2, "Salary", "payments", "#10B981", CategoryType.INCOME)
        )
        val entries = listOf(
            ExpenseEntry(1, accountId = 1, amount = 250.50, description = "Lunch", date = now, categoryId = 1, isIncome = false),
            ExpenseEntry(2, accountId = 1, amount = 50000.0, description = "Monthly Pay", date = now, categoryId = 2, isIncome = true),
            ExpenseEntry(3, accountId = 1, amount = 1000.0, description = "Transfer to Cash", date = now, categoryId = null, isIncome = false, transferGroupId = "tx-1"),
            ExpenseEntry(4, accountId = 2, amount = 1000.0, description = "Transfer from Bank", date = now, categoryId = null, isIncome = true, transferGroupId = "tx-1")
        )

        val foodMatch = FinanceCalculations.filterEntries(
            entries, categories, "INR", DateFilter.ALL, 0L, Long.MAX_VALUE, query = "food", nowMillis = now
        )
        assertEquals(listOf(1), foodMatch.map { it.id })

        val amountMatch = FinanceCalculations.filterEntries(
            entries, categories, "INR", DateFilter.ALL, 0L, Long.MAX_VALUE, query = "250.50", nowMillis = now
        )
        assertEquals(listOf(1), amountMatch.map { it.id })

        val expensesOnly = FinanceCalculations.filterEntries(
            entries, categories, "INR", DateFilter.ALL, 0L, Long.MAX_VALUE, typeFilter = TransactionTypeFilter.EXPENSE, nowMillis = now
        )
        assertEquals(listOf(1), expensesOnly.map { it.id })

        val transfersOnly = FinanceCalculations.filterEntries(
            entries, categories, "INR", DateFilter.ALL, 0L, Long.MAX_VALUE, typeFilter = TransactionTypeFilter.TRANSFER, nowMillis = now
        )
        assertEquals(listOf(3, 4), transfersOnly.map { it.id })

        val budgets = listOf(
            Budget(id = 1, budgetKey = Budget.OVERALL_KEY, categoryId = null, monthlyLimit = 1000.0),
            Budget(id = 2, budgetKey = Budget.keyForCategory(1), categoryId = 1, monthlyLimit = 200.0)
        )
        val statuses = FinanceCalculations.computeBudgetStatuses(budgets, entries, categories, now)
        assertEquals(250.50, statuses[0].spent, 0.001)
        assertEquals(250.50, statuses[1].spent, 0.001)
        assertTrue(statuses[1].ratio > 1f)

        val trends = FinanceCalculations.computeMonthlyTrends(entries, monthCount = 6, nowMillis = now)
        assertEquals(6, trends.size)
        val currentMonth = trends.last()
        assertEquals(50000.0, currentMonth.income, 0.001)
        assertEquals(250.50, currentMonth.expense, 0.001)
    }

    @Test
    fun backupSerializer_roundTripsJsonAndEscapesCsv() {
        val payload = BackupPayload(
            accountGroups = listOf(AccountGroup(1, "Personal", "person")),
            accounts = listOf(Account(1, "Bank", 1200.5, "account_balance", 1, openingBalance = 1000.0)),
            categories = listOf(Category(1, "Food", "fastfood", "#FF6B6B", CategoryType.EXPENSE)),
            entries = listOf(
                ExpenseEntry(1, 1, 200.5, "Cafe, \"Latte\"", 1700000000000L, 1, false, null),
                ExpenseEntry(2, 1, 100.0, "Move", 1700000001000L, null, false, "tx-9")
            ),
            budgets = listOf(Budget(1, Budget.OVERALL_KEY, null, 5000.0)),
            recurringRules = listOf(RecurringRule(1, 1, 1, 100.0, "Sub", false, RecurringFrequency.MONTHLY, 1700000000000L))
        )

        val json = BackupSerializer.toJson(payload)
        val parsed = BackupSerializer.fromJson(json)
        assertTrue(parsed.isSuccess)
        val restored = parsed.getOrThrow()
        assertEquals(1, restored.accountGroups.size)
        assertEquals(1000.0, restored.accounts.first().openingBalance, 0.001)
        assertEquals(2, restored.entries.size)
        assertEquals("tx-9", restored.entries[1].transferGroupId)
        assertEquals(1, restored.budgets.size)
        assertEquals(1, restored.recurringRules.size)

        val invalid = BackupSerializer.fromJson("""{"backupVersion":1,"accountGroups":[],"categories":[],"accounts":[{"id":1,"name":"Orphan","accountGroupId":99}],"entries":[]}""")
        assertFalse(invalid.isSuccess)

        val csv = BackupSerializer.toCsv(
            entries = payload.entries,
            accounts = payload.accounts.associateBy { it.id },
            groups = payload.accountGroups.associateBy { it.id },
            categories = payload.categories.associateBy { it.id }
        )
        assertTrue(csv.contains("\"Cafe, \"\"Latte\"\"\""))
        assertTrue(csv.contains("Transfer Out"))
    }

    @Test
    fun backupSerializer_sanitizesNonFiniteNumbersAndThemeIncludesAmoled() {
        val payload = BackupPayload(
            accountGroups = listOf(AccountGroup(1, "Test", "folder")),
            accounts = listOf(Account(1, "W", Double.NaN, "payments", 1, openingBalance = Double.POSITIVE_INFINITY)),
            categories = emptyList(),
            entries = listOf(ExpenseEntry(1, 1, Double.NEGATIVE_INFINITY, "Bad", 1700000000000L, null, false)),
            budgets = listOf(Budget(1, Budget.OVERALL_KEY, null, Double.NaN)),
            recurringRules = listOf(RecurringRule(1, 1, null, Double.POSITIVE_INFINITY, "R", false, RecurringFrequency.MONTHLY, 1700000000000L))
        )

        val json = BackupSerializer.toJson(payload)
        val parsed = BackupSerializer.fromJson(json).getOrThrow()
        assertEquals(0.0, parsed.accounts.first().openingBalance, 0.001)
        assertEquals(0.0, parsed.accounts.first().totalAmount, 0.001)
        assertEquals(0.0, parsed.entries.first().amount, 0.001)

        val modes = com.example.expensetracker.data.preferences.ThemeMode.entries.map { it.name }
        assertTrue("AMOLED" in modes)
        assertEquals(4, modes.size)
    }

    @Test
    fun nextCycleThemeMode_cyclesLightDarkAmoledSkippingSystem() {
        val light = com.example.expensetracker.data.preferences.ThemeMode.LIGHT
        val dark = com.example.expensetracker.data.preferences.ThemeMode.DARK
        val amoled = com.example.expensetracker.data.preferences.ThemeMode.AMOLED
        val system = com.example.expensetracker.data.preferences.ThemeMode.SYSTEM

        assertEquals(dark, com.example.expensetracker.data.preferences.nextCycleThemeMode(light, false))
        assertEquals(amoled, com.example.expensetracker.data.preferences.nextCycleThemeMode(dark, true))
        assertEquals(light, com.example.expensetracker.data.preferences.nextCycleThemeMode(amoled, true))
        assertEquals(dark, com.example.expensetracker.data.preferences.nextCycleThemeMode(system, false))
        assertEquals(amoled, com.example.expensetracker.data.preferences.nextCycleThemeMode(system, true))
    }

    @Test
    fun walletSelectionHelper_scopesEntryAccountsAndFormatsGroupLabels() {
        val personal = AccountGroup(1, "Personal", "person")
        val business = AccountGroup(2, "Business", "work")
        val groupsById = listOf(personal, business).associateBy { it.id }

        val accounts = listOf(
            Account(1, "Cash", 500.0, "payments", 1),
            Account(2, "Bank", 1000.0, "account_balance", 1),
            Account(3, "Cash", 800.0, "payments", 2),
            Account(4, "Card", 200.0, "credit_card", 2)
        )

        val scopedPersonal = com.example.expensetracker.ui.components.WalletSelectionHelper.scopedEntryAccounts(accounts, 1)
        assertEquals(listOf(1, 2), scopedPersonal.map { it.id })

        val unscoped = com.example.expensetracker.ui.components.WalletSelectionHelper.scopedEntryAccounts(accounts, null)
        assertEquals(listOf(1, 2, 3, 4), unscoped.map { it.id })

        val missingGroupFallback = com.example.expensetracker.ui.components.WalletSelectionHelper.scopedEntryAccounts(accounts, 999)
        assertEquals(listOf(1, 2, 3, 4), missingGroupFallback.map { it.id })

        assertEquals(
            "Cash",
            com.example.expensetracker.ui.components.WalletSelectionHelper.formatWalletChipLabel(
                account = accounts[0],
                accountsInList = scopedPersonal,
                groupsById = groupsById,
                alwaysShowGroupWhenMultiple = false
            )
        )
        assertEquals(
            "Cash (Personal)",
            com.example.expensetracker.ui.components.WalletSelectionHelper.formatWalletChipLabel(
                account = accounts[0],
                accountsInList = accounts,
                groupsById = groupsById,
                alwaysShowGroupWhenMultiple = false
            )
        )
        assertEquals(
            "Card (Business)",
            com.example.expensetracker.ui.components.WalletSelectionHelper.formatWalletChipLabel(
                account = accounts[3],
                accountsInList = accounts,
                groupsById = groupsById,
                alwaysShowGroupWhenMultiple = true
            )
        )
        assertEquals(
            "Card",
            com.example.expensetracker.ui.components.WalletSelectionHelper.formatWalletChipLabel(
                account = accounts[3],
                accountsInList = accounts,
                groupsById = groupsById,
                alwaysShowGroupWhenMultiple = false
            )
        )
    }
}
