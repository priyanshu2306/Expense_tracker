package com.example.expensetracker

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

// --- 1. The Tables ---

@Entity(tableName = "categories")
data class Category(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val icon: String,       // Material icon identifier
    val colorHex: String    // Hex color for the category (e.g., "#FF5722")
)

@Entity(tableName = "accounts")
data class Account(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val totalAmount: Double = 0.0
)

@Entity(
    tableName = "entries",
    foreignKeys = [
        ForeignKey(
            entity = Account::class,
            parentColumns = ["id"],
            childColumns = ["accountId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class ExpenseEntry(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val accountId: Int,
    val amount: Double,
    val description: String,
    val date: Long,
    val categoryId: Int? = null,    // Nullable for uncategorized
    val isIncome: Boolean = false   // True = income, False = expense
)

// --- 2. The DAO (Commands) ---
@Dao
interface ExpenseDao {
    // Account operations
    @Query("SELECT * FROM accounts ORDER BY id DESC")
    fun getAllAccounts(): Flow<List<Account>>

    @Insert
    suspend fun insertAccount(account: Account)

    @Query("DELETE FROM accounts WHERE id = :id")
    suspend fun deleteAccountById(id: Int)

    @Query("UPDATE accounts SET totalAmount = totalAmount + :amount WHERE id = :accId")
    suspend fun updateAccountTotal(accId: Int, amount: Double)

    // Entry operations
    @Query("SELECT * FROM entries WHERE accountId = :accId ORDER BY date DESC")
    fun getEntriesForAccount(accId: Int): Flow<List<ExpenseEntry>>

    @Query("""
        SELECT * FROM entries 
        WHERE accountId = :accId 
        AND date >= :startDate 
        AND date <= :endDate 
        ORDER BY date DESC
    """)
    fun getEntriesForAccountInRange(accId: Int, startDate: Long, endDate: Long): Flow<List<ExpenseEntry>>

    @Insert
    suspend fun insertEntry(entry: ExpenseEntry)

    @Query("DELETE FROM entries WHERE id = :id")
    suspend fun deleteEntryById(id: Int)

    // Category operations
    @Query("SELECT * FROM categories ORDER BY name ASC")
    fun getAllCategories(): Flow<List<Category>>

    @Query("SELECT * FROM categories WHERE id = :id")
    suspend fun getCategoryById(id: Int): Category?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategory(category: Category)

    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun deleteCategoryById(id: Int)

    @Query("SELECT COUNT(*) FROM categories")
    suspend fun getCategoryCount(): Int
}

// --- 3. The Database Setup ---
@Database(
    entities = [Account::class, ExpenseEntry::class, Category::class],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun expenseDao(): ExpenseDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "expense_tracker_db"
                )
                    .fallbackToDestructiveMigration() // Allows DB reset on schema change
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}

// --- 4. Default Categories ---
object DefaultCategories {
    val list = listOf(
        Category(name = "Food", icon = "fastfood", colorHex = "#FF5722"),
        Category(name = "Travel", icon = "flight", colorHex = "#2196F3"),
        Category(name = "Shopping", icon = "shopping_bag", colorHex = "#9C27B0"),
        Category(name = "Bills", icon = "receipt_long", colorHex = "#607D8B"),
        Category(name = "Entertainment", icon = "movie", colorHex = "#E91E63"),
        Category(name = "Health", icon = "medical_services", colorHex = "#4CAF50"),
        Category(name = "Transport", icon = "directions_car", colorHex = "#FF9800"),
        Category(name = "Other", icon = "more_horiz", colorHex = "#795548")
    )
}