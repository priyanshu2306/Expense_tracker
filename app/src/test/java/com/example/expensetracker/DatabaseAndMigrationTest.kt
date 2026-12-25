package com.example.expensetracker

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.expensetracker.data.local.AppDatabase
import com.example.expensetracker.data.local.Category
import com.example.expensetracker.data.local.CategoryType
import com.example.expensetracker.data.local.MIGRATION_4_5
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class DatabaseAndMigrationTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun atomicOperationsTransfersReconciliationAndCategorySetNull() = runTest {
        val dao = db.expenseDao()
        val groupId = dao.insertAccountGroup(
            com.example.expensetracker.data.local.AccountGroup(name = "Personal")
        ).toInt()
        val bankId = dao.createAccountAtomic(
            com.example.expensetracker.data.local.Account(
                name = "Bank",
                accountGroupId = groupId,
                openingBalance = 1000.0
            )
        ).toInt()
        val cashId = dao.createAccountAtomic(
            com.example.expensetracker.data.local.Account(
                name = "Cash",
                accountGroupId = groupId,
                openingBalance = 500.0
            )
        ).toInt()
        val foodId = dao.insertCategory(
            Category(name = "Food", icon = "fastfood", colorHex = "#FF6B6B", type = CategoryType.EXPENSE)
        ).toInt()

        val entryId = dao.addEntryAtomic(bankId, 200.50, "Dinner", foodId, isIncome = false, date = 1000L).toInt()
        dao.addEntryAtomic(bankId, 300.0, "Bonus", null, isIncome = true, date = 2000L)
        val transferId = dao.addTransferAtomic(bankId, cashId, 250.0, "ATM", date = 3000L)

        // Bank: 1000 - 200.5 + 300 - 250 = 849.50; Cash: 500 + 250 = 750.0
        assertEquals(849.50, dao.getAccountById(bankId)!!.totalAmount, 0.001)
        assertEquals(750.0, dao.getAccountById(cashId)!!.totalAmount, 0.001)
        // Transfers excluded from income & expense aggregates
        assertEquals(300.0, dao.getTotalIncome().first(), 0.001)
        assertEquals(200.50, dao.getTotalExpenses().first(), 0.001)

        // Update transfer amount to 100.0 -> both legs & balances stay in sync
        val transferLeg = dao.getEntriesByTransferGroup(transferId).first()
        dao.updateEntryAtomic(transferLeg.id, transferLeg.accountId, 100.0, "ATM updated", null, transferLeg.isIncome, 3500L)
        assertEquals(999.50, dao.getAccountById(bankId)!!.totalAmount, 0.001)
        assertEquals(600.0, dao.getAccountById(cashId)!!.totalAmount, 0.001)

        // Delete transfer removes both legs and returns them for undo
        val deletedTransfer = dao.deleteEntryAtomic(transferLeg.id)
        assertEquals(2, deletedTransfer.size)
        assertEquals(1099.50, dao.getAccountById(bankId)!!.totalAmount, 0.001)
        assertEquals(500.0, dao.getAccountById(cashId)!!.totalAmount, 0.001)

        // Undo restores both legs and totals
        dao.restoreEntriesAtomic(deletedTransfer)
        assertEquals(999.50, dao.getAccountById(bankId)!!.totalAmount, 0.001)
        assertEquals(600.0, dao.getAccountById(cashId)!!.totalAmount, 0.001)

        // Deleting a category nulls categoryId without deleting entries
        dao.deleteCategoryById(foodId)
        val dinnerEntry = dao.getEntryById(entryId)
        assertTrue(dinnerEntry != null)
        assertNull(dinnerEntry!!.categoryId)

        // Reconcile repairs drifted cached total
        dao.setAccountTotal(bankId, 12345.0)
        val fixed = dao.reconcileAllAccountTotals()
        assertEquals(1, fixed)
        assertEquals(999.50, dao.getAccountById(bankId)!!.totalAmount, 0.001)
    }

    @Test
    fun migration4To5_preservesValidDataAndCleansOrphanCategoryId() {
        val dbName = "migration_test_v4_to_v5.db"
        context.deleteDatabase(dbName)

        // Create legacy v4 database manually
        val rawDb = context.openOrCreateDatabase(dbName, Context.MODE_PRIVATE, null)
        rawDb.version = 4
        rawDb.execSQL("CREATE TABLE `categories` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `icon` TEXT NOT NULL, `colorHex` TEXT NOT NULL)")
        rawDb.execSQL("CREATE TABLE `account_groups` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `icon` TEXT NOT NULL)")
        rawDb.execSQL("CREATE TABLE `accounts` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `totalAmount` REAL NOT NULL, `icon` TEXT NOT NULL, `accountGroupId` INTEGER NOT NULL)")
        rawDb.execSQL("CREATE INDEX `index_accounts_accountGroupId` ON `accounts` (`accountGroupId`)")
        rawDb.execSQL("CREATE TABLE `entries` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `accountId` INTEGER NOT NULL, `amount` REAL NOT NULL, `description` TEXT NOT NULL, `date` INTEGER NOT NULL, `categoryId` INTEGER, `isIncome` INTEGER NOT NULL)")
        rawDb.execSQL("CREATE INDEX `index_entries_accountId` ON `entries` (`accountId`)")

        rawDb.execSQL("INSERT INTO `account_groups` (`id`, `name`, `icon`) VALUES (1, 'Personal', 'person')")
        rawDb.execSQL("INSERT INTO `categories` (`id`, `name`, `icon`, `colorHex`) VALUES (1, 'Food', 'fastfood', '#FF6B6B')")
        rawDb.execSQL("INSERT INTO `accounts` (`id`, `name`, `totalAmount`, `icon`, `accountGroupId`) VALUES (1, 'Cash', 750.0, 'payments', 1)")
        rawDb.execSQL("INSERT INTO `entries` (`id`, `accountId`, `amount`, `description`, `date`, `categoryId`, `isIncome`) VALUES (1, 1, 250.0, 'Lunch', 1700000000000, 1, 0)")
        rawDb.execSQL("INSERT INTO `entries` (`id`, `accountId`, `amount`, `description`, `date`, `categoryId`, `isIncome`) VALUES (2, 1, 100.0, 'Legacy orphan', 1700000001000, 999, 0)")
        rawDb.close()

        // Open with Room v5 triggering MIGRATION_4_5 and Room's exact schema verification
        val migratedDb = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .addMigrations(MIGRATION_4_5)
            .allowMainThreadQueries()
            .build()

        runTest {
            val dao = migratedDb.expenseDao()
            val groups = dao.getAllAccountGroupsOnce()
            val accounts = dao.getAllAccountsOnce()
            val categories = dao.getAllCategoriesOnce()
            val entries = dao.getAllEntriesOnce()

            assertEquals(1, groups.size)
            assertEquals("Personal", groups[0].name)
            assertEquals(1, accounts.size)
            assertEquals(0.0, accounts[0].openingBalance, 0.001)
            assertEquals(750.0, accounts[0].totalAmount, 0.001)
            assertEquals(1, categories.size)
            assertEquals(CategoryType.BOTH, categories[0].type)
            assertEquals(2, entries.size)
            val lunch = entries.first { it.id == 1 }
            val orphan = entries.first { it.id == 2 }
            assertEquals(1, lunch.categoryId)
            assertNull(orphan.categoryId)
        }

        migratedDb.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun exportHelper_buildsOpenableIntentsAndRoundTripsFile() {
        val createJson = com.example.expensetracker.data.backup.ExportHelper
            .buildCreateDocumentIntent("application/json", "backup.json")
        assertEquals(android.content.Intent.ACTION_CREATE_DOCUMENT, createJson.action)
        assertEquals("application/json", createJson.type)
        assertEquals("backup.json", createJson.getStringExtra(android.content.Intent.EXTRA_TITLE))
        assertTrue(createJson.categories?.contains(android.content.Intent.CATEGORY_OPENABLE) == true)

        val openJson = com.example.expensetracker.data.backup.ExportHelper
            .buildOpenDocumentIntent(arrayOf("application/json", "*/*"))
        assertEquals(android.content.Intent.ACTION_OPEN_DOCUMENT, openJson.action)
        assertEquals("*/*", openJson.type)
        assertTrue(openJson.categories?.contains(android.content.Intent.CATEGORY_OPENABLE) == true)

        val testFile = java.io.File(context.cacheDir, "export_roundtrip.json")
        val uri = android.net.Uri.fromFile(testFile)
        val writeRes = com.example.expensetracker.data.backup.ExportHelper.writeTextToUri(context, uri, "{\"ok\":true}")
        assertTrue(writeRes.isSuccess)
        val readRes = com.example.expensetracker.data.backup.ExportHelper.readTextFromUri(context, uri)
        assertEquals("{\"ok\":true}", readRes.getOrNull())
        testFile.delete()
    }

    @Test
    fun userPreferences_cachesStartupThemeSynchronously() = runTest {
        val repo = com.example.expensetracker.data.preferences.UserPreferencesRepository(context)
        repo.setThemeMode(com.example.expensetracker.data.preferences.ThemeMode.AMOLED)

        val initial = repo.getInitialThemePreferences()
        assertEquals(com.example.expensetracker.data.preferences.ThemeMode.AMOLED, initial.themeMode)
        assertEquals(com.example.expensetracker.data.preferences.ThemeMode.AMOLED, initial.lastDarkTheme)

        repo.setThemeMode(com.example.expensetracker.data.preferences.ThemeMode.LIGHT)
        val afterLight = repo.getInitialThemePreferences()
        assertEquals(com.example.expensetracker.data.preferences.ThemeMode.LIGHT, afterLight.themeMode)
        assertEquals(com.example.expensetracker.data.preferences.ThemeMode.AMOLED, afterLight.lastDarkTheme)
    }
}
