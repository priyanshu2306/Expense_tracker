package com.example.expensetracker.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

object CategoryType {
    const val EXPENSE = "EXPENSE"
    const val INCOME = "INCOME"
    const val BOTH = "BOTH"
}

object RecurringFrequency {
    const val DAILY = "DAILY"
    const val WEEKLY = "WEEKLY"
    const val MONTHLY = "MONTHLY"
    const val YEARLY = "YEARLY"

    val all = listOf(DAILY, WEEKLY, MONTHLY, YEARLY)
}

@Entity(tableName = "categories")
data class Category(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val icon: String,
    val colorHex: String,
    @ColumnInfo(defaultValue = "'BOTH'") val type: String = CategoryType.BOTH
)

@Entity(tableName = "account_groups")
data class AccountGroup(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val icon: String = "folder"
)

@Entity(
    tableName = "accounts",
    foreignKeys = [
        ForeignKey(
            entity = AccountGroup::class,
            parentColumns = ["id"],
            childColumns = ["accountGroupId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["accountGroupId"])]
)
data class Account(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val totalAmount: Double = 0.0,
    val icon: String = "account_balance_wallet",
    val accountGroupId: Int,
    @ColumnInfo(defaultValue = "0.0") val openingBalance: Double = 0.0
)

@Entity(
    tableName = "entries",
    foreignKeys = [
        ForeignKey(
            entity = Account::class,
            parentColumns = ["id"],
            childColumns = ["accountId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Category::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["accountId"]),
        Index(value = ["categoryId"]),
        Index(value = ["transferGroupId"])
    ]
)
data class ExpenseEntry(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val accountId: Int,
    val amount: Double,
    val description: String,
    val date: Long,
    val categoryId: Int? = null,
    val isIncome: Boolean = false,
    val transferGroupId: String? = null
)

@Entity(
    tableName = "budgets",
    foreignKeys = [
        ForeignKey(
            entity = Category::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["categoryId"]),
        Index(value = ["budgetKey"], unique = true)
    ]
)
data class Budget(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val budgetKey: String,
    val categoryId: Int? = null,
    val monthlyLimit: Double
) {
    companion object {
        const val OVERALL_KEY = "OVERALL"
        fun keyForCategory(categoryId: Int?): String =
            if (categoryId == null) OVERALL_KEY else "CAT_$categoryId"
    }
}

@Entity(
    tableName = "recurring_rules",
    foreignKeys = [
        ForeignKey(
            entity = Account::class,
            parentColumns = ["id"],
            childColumns = ["accountId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Category::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["accountId"]),
        Index(value = ["categoryId"])
    ]
)
data class RecurringRule(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val accountId: Int,
    val categoryId: Int? = null,
    val amount: Double,
    val description: String,
    val isIncome: Boolean = false,
    val frequency: String = RecurringFrequency.MONTHLY,
    val nextDueDate: Long,
    @ColumnInfo(defaultValue = "1") val isActive: Boolean = true,
    @ColumnInfo(defaultValue = "1") val autoPost: Boolean = true,
    val lastPostedDate: Long? = null
)
