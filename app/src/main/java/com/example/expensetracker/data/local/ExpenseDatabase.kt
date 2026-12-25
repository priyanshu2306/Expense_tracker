package com.example.expensetracker.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `account_groups` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `name` TEXT NOT NULL,
                `icon` TEXT NOT NULL DEFAULT 'folder'
            )
        """)
        db.execSQL("INSERT OR IGNORE INTO `account_groups` (`id`, `name`, `icon`) VALUES (1, 'My Account', 'folder')")
        db.execSQL("ALTER TABLE `accounts` ADD COLUMN `accountGroupId` INTEGER NOT NULL DEFAULT 1")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_accounts_accountGroupId` ON `accounts` (`accountGroupId`)")
    }
}

val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // 1. Add type column to categories (existing categories remain available as BOTH)
        db.execSQL("ALTER TABLE `categories` ADD COLUMN `type` TEXT NOT NULL DEFAULT 'BOTH'")

        // 2. Stage entries safely before rebuilding accounts & entries with full FK constraints
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `entries_bak` (
                `id` INTEGER NOT NULL,
                `accountId` INTEGER NOT NULL,
                `amount` REAL NOT NULL,
                `description` TEXT NOT NULL,
                `date` INTEGER NOT NULL,
                `categoryId` INTEGER,
                `isIncome` INTEGER NOT NULL,
                PRIMARY KEY(`id`)
            )
        """)
        db.execSQL("""
            INSERT INTO `entries_bak` (`id`, `accountId`, `amount`, `description`, `date`, `categoryId`, `isIncome`)
            SELECT
                e.`id`,
                e.`accountId`,
                e.`amount`,
                e.`description`,
                e.`date`,
                CASE
                    WHEN e.`categoryId` IS NOT NULL AND EXISTS (
                        SELECT 1 FROM `categories` c WHERE c.`id` = e.`categoryId`
                    ) THEN e.`categoryId`
                    ELSE NULL
                END,
                e.`isIncome`
            FROM `entries` e
            WHERE EXISTS (SELECT 1 FROM `accounts` a WHERE a.`id` = e.`accountId`)
        """)
        db.execSQL("DROP TABLE `entries`")

        // 3. Ensure any accounts pointing to a missing group have a valid fallback group
        db.execSQL("""
            INSERT INTO `account_groups` (`id`, `name`, `icon`)
            SELECT 1, 'My Account', 'folder'
            WHERE EXISTS (
                SELECT 1 FROM `accounts` a
                WHERE NOT EXISTS (SELECT 1 FROM `account_groups` g WHERE g.`id` = a.`accountGroupId`)
            ) AND NOT EXISTS (SELECT 1 FROM `account_groups` WHERE `id` = 1)
        """)

        // 4. Rebuild accounts with openingBalance + explicit FK to account_groups
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `accounts_new` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `name` TEXT NOT NULL,
                `totalAmount` REAL NOT NULL,
                `icon` TEXT NOT NULL,
                `accountGroupId` INTEGER NOT NULL,
                `openingBalance` REAL NOT NULL DEFAULT 0.0,
                FOREIGN KEY(`accountGroupId`) REFERENCES `account_groups`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
            )
        """)
        db.execSQL("""
            INSERT INTO `accounts_new` (`id`, `name`, `totalAmount`, `icon`, `accountGroupId`, `openingBalance`)
            SELECT
                a.`id`,
                a.`name`,
                a.`totalAmount`,
                a.`icon`,
                CASE
                    WHEN EXISTS (SELECT 1 FROM `account_groups` g WHERE g.`id` = a.`accountGroupId`)
                    THEN a.`accountGroupId`
                    ELSE 1
                END,
                0.0
            FROM `accounts` a
        """)
        db.execSQL("DROP TABLE `accounts`")
        db.execSQL("ALTER TABLE `accounts_new` RENAME TO `accounts`")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_accounts_accountGroupId` ON `accounts` (`accountGroupId`)")

        // 5. Rebuild entries with transferGroupId + FKs to accounts (CASCADE) and categories (SET NULL)
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `entries` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `accountId` INTEGER NOT NULL,
                `amount` REAL NOT NULL,
                `description` TEXT NOT NULL,
                `date` INTEGER NOT NULL,
                `categoryId` INTEGER,
                `isIncome` INTEGER NOT NULL,
                `transferGroupId` TEXT,
                FOREIGN KEY(`accountId`) REFERENCES `accounts`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                FOREIGN KEY(`categoryId`) REFERENCES `categories`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
            )
        """)
        db.execSQL("""
            INSERT INTO `entries` (`id`, `accountId`, `amount`, `description`, `date`, `categoryId`, `isIncome`, `transferGroupId`)
            SELECT `id`, `accountId`, `amount`, `description`, `date`, `categoryId`, `isIncome`, NULL
            FROM `entries_bak`
        """)
        db.execSQL("DROP TABLE `entries_bak`")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_entries_accountId` ON `entries` (`accountId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_entries_categoryId` ON `entries` (`categoryId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_entries_transferGroupId` ON `entries` (`transferGroupId`)")

        // 6. Create budgets table
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `budgets` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `budgetKey` TEXT NOT NULL,
                `categoryId` INTEGER,
                `monthlyLimit` REAL NOT NULL,
                FOREIGN KEY(`categoryId`) REFERENCES `categories`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
            )
        """)
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_budgets_categoryId` ON `budgets` (`categoryId`)")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_budgets_budgetKey` ON `budgets` (`budgetKey`)")

        // 7. Create recurring_rules table
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `recurring_rules` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `accountId` INTEGER NOT NULL,
                `categoryId` INTEGER,
                `amount` REAL NOT NULL,
                `description` TEXT NOT NULL,
                `isIncome` INTEGER NOT NULL,
                `frequency` TEXT NOT NULL,
                `nextDueDate` INTEGER NOT NULL,
                `isActive` INTEGER NOT NULL DEFAULT 1,
                `autoPost` INTEGER NOT NULL DEFAULT 1,
                `lastPostedDate` INTEGER,
                FOREIGN KEY(`accountId`) REFERENCES `accounts`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                FOREIGN KEY(`categoryId`) REFERENCES `categories`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
            )
        """)
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_recurring_rules_accountId` ON `recurring_rules` (`accountId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_recurring_rules_categoryId` ON `recurring_rules` (`categoryId`)")
    }
}

@Database(
    entities = [
        AccountGroup::class,
        Account::class,
        ExpenseEntry::class,
        Category::class,
        Budget::class,
        RecurringRule::class
    ],
    version = 5,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun expenseDao(): ExpenseDao

    companion object {
        const val DATABASE_NAME = "expense_tracker_db"

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DATABASE_NAME
                )
                    .addMigrations(MIGRATION_3_4, MIGRATION_4_5)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}

object DefaultCategories {
    val expenseList = listOf(
        Category(name = "Food", icon = "fastfood", colorHex = "#FF6B6B", type = CategoryType.EXPENSE),
        Category(name = "Travel", icon = "flight", colorHex = "#3B82F6", type = CategoryType.EXPENSE),
        Category(name = "Shopping", icon = "shopping_bag", colorHex = "#A855F7", type = CategoryType.EXPENSE),
        Category(name = "Bills", icon = "receipt_long", colorHex = "#64748B", type = CategoryType.EXPENSE),
        Category(name = "Entertainment", icon = "movie", colorHex = "#EC4899", type = CategoryType.EXPENSE),
        Category(name = "Health", icon = "medical_services", colorHex = "#10B981", type = CategoryType.EXPENSE),
        Category(name = "Transport", icon = "directions_car", colorHex = "#F59E0B", type = CategoryType.EXPENSE),
        Category(name = "Other", icon = "more_horiz", colorHex = "#8B5CF6", type = CategoryType.EXPENSE)
    )

    val incomeList = listOf(
        Category(name = "Salary", icon = "payments", colorHex = "#10B981", type = CategoryType.INCOME),
        Category(name = "Freelance", icon = "work", colorHex = "#3B82F6", type = CategoryType.INCOME),
        Category(name = "Investments", icon = "savings", colorHex = "#06B6D4", type = CategoryType.INCOME),
        Category(name = "Refund", icon = "currency_exchange", colorHex = "#F59E0B", type = CategoryType.INCOME),
        Category(name = "Gift", icon = "gift", colorHex = "#EC4899", type = CategoryType.INCOME),
        Category(name = "Other Income", icon = "monetization_on", colorHex = "#8B5CF6", type = CategoryType.INCOME)
    )
}

object WalletIcons {
    val list = listOf(
        "account_balance_wallet",
        "savings",
        "payments",
        "credit_card",
        "account_balance",
        "attach_money",
        "monetization_on",
        "currency_exchange"
    )
}

object AccountGroupIcons {
    val list = listOf(
        "folder",
        "person",
        "work",
        "home",
        "school",
        "favorite",
        "savings",
        "account_balance"
    )
}
