package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.TypeConverter
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

class Converters {
    @TypeConverter
    fun fromTransactionType(value: TransactionType): String = value.name

    @TypeConverter
    fun toTransactionType(value: String): TransactionType =
        runCatching { TransactionType.valueOf(value) }.getOrDefault(TransactionType.EXPENSE)

    @TypeConverter
    fun fromBudgetBucket(value: BudgetBucket): String = value.name

    @TypeConverter
    fun toBudgetBucket(value: String): BudgetBucket =
        runCatching { BudgetBucket.valueOf(value) }.getOrDefault(BudgetBucket.NEEDS)
}

@Dao
interface FinanceDao {
    // Transactions
    @Query("SELECT * FROM transactions ORDER BY timestamp DESC")
    fun observeTransactions(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions ORDER BY timestamp DESC")
    suspend fun getAllTransactionsOnce(): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    suspend fun getTransactionById(id: Long): TransactionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: TransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransactions(transactions: List<TransactionEntity>)

    @Update
    suspend fun updateTransaction(transaction: TransactionEntity)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteTransactionById(id: Long)

    @Query("SELECT COUNT(*) FROM transactions WHERE receiptImageUri = :uri AND id != :excludeTxId")
    suspend fun countTransactionsUsingReceipt(uri: String, excludeTxId: Long): Int

    @Query("SELECT * FROM transactions WHERE cloudId = :cloudId LIMIT 1")
    suspend fun getTransactionByCloudId(cloudId: String): TransactionEntity?

    @Query("DELETE FROM transactions WHERE cloudId = :cloudId")
    suspend fun deleteTransactionByCloudId(cloudId: String)

    @Query("DELETE FROM transactions")
    suspend fun clearTransactions()

    // Savings Goals
    @Query("SELECT * FROM savings_goals ORDER BY isPurchased ASC, createdAt DESC")
    fun observeGoals(): Flow<List<SavingsGoalEntity>>

    @Query("SELECT * FROM savings_goals ORDER BY createdAt DESC")
    suspend fun getAllGoalsOnce(): List<SavingsGoalEntity>

    @Query("SELECT * FROM savings_goals WHERE id = :id LIMIT 1")
    suspend fun getGoalById(id: Long): SavingsGoalEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGoal(goal: SavingsGoalEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGoals(goals: List<SavingsGoalEntity>)

    @Update
    suspend fun updateGoal(goal: SavingsGoalEntity)

    @Query("DELETE FROM savings_goals WHERE id = :id")
    suspend fun deleteGoalById(id: Long)

    @Query("SELECT COUNT(*) FROM savings_goals WHERE imageUri = :uri AND id != :excludeGoalId")
    suspend fun countGoalsUsingImage(uri: String, excludeGoalId: Long): Int

    @Query("SELECT * FROM savings_goals WHERE cloudId = :cloudId LIMIT 1")
    suspend fun getGoalByCloudId(cloudId: String): SavingsGoalEntity?

    @Query("DELETE FROM savings_goals WHERE cloudId = :cloudId")
    suspend fun deleteGoalByCloudId(cloudId: String)

    @Query("DELETE FROM savings_goals")
    suspend fun clearGoals()

    // Categories
    @Query("SELECT * FROM categories ORDER BY isDefault DESC, name ASC")
    fun observeCategories(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY isDefault DESC, name ASC")
    suspend fun getAllCategoriesOnce(): List<CategoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategory(category: CategoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategories(categories: List<CategoryEntity>)

    @Query("UPDATE categories SET budgetBucket = :bucket WHERE id = :id")
    suspend fun updateCategoryBucket(id: Long, bucket: BudgetBucket)

    @Query("DELETE FROM categories WHERE id = :id AND isDefault = 0")
    suspend fun deleteCustomCategoryById(id: Long)

    @Query("SELECT * FROM categories WHERE cloudId = :cloudId LIMIT 1")
    suspend fun getCategoryByCloudId(cloudId: String): CategoryEntity?

    @Query("SELECT * FROM categories WHERE id = :id LIMIT 1")
    suspend fun getCategoryById(id: Long): CategoryEntity?

    @Update
    suspend fun updateCategory(category: CategoryEntity)

    @Query("DELETE FROM categories WHERE cloudId = :cloudId")
    suspend fun deleteCategoryByCloudId(cloudId: String)

    @Query("DELETE FROM categories")
    suspend fun clearCategories()

    // Captured Bank Notifications (Review Queue)
    @Query("SELECT * FROM captured_transactions ORDER BY timestamp DESC")
    fun observeCapturedTransactions(): Flow<List<CapturedTransactionEntity>>

    @Query("SELECT * FROM captured_transactions WHERE id = :id LIMIT 1")
    suspend fun getCapturedById(id: Long): CapturedTransactionEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCapturedTransaction(item: CapturedTransactionEntity): Long

    @Query("DELETE FROM captured_transactions WHERE id = :id")
    suspend fun deleteCapturedById(id: Long)

    @Query("DELETE FROM captured_transactions")
    suspend fun clearCapturedTransactions()

    @Query(
        "SELECT COUNT(*) FROM transactions " +
            "WHERE ABS(amount - :amount) < 0.01 AND type = :type " +
            "AND ABS(timestamp - :timestamp) <= :windowMs"
    )
    suspend fun countMatchingRecentTransactions(
        amount: Double,
        type: TransactionType,
        timestamp: Long,
        windowMs: Long = 120_000L
    ): Int

    // BNPL Installments (Koko & Mintpay)
    @Query("SELECT * FROM installments ORDER BY isPaid ASC, dueDateMillis ASC")
    fun observeInstallments(): Flow<List<InstallmentEntity>>

    @Query("SELECT * FROM installments WHERE isPaid = 0 ORDER BY dueDateMillis ASC")
    fun observePendingInstallments(): Flow<List<InstallmentEntity>>

    @Query("SELECT * FROM installments WHERE isPaid = 0 ORDER BY dueDateMillis ASC")
    suspend fun getPendingInstallmentsOnce(): List<InstallmentEntity>

    @Query("SELECT * FROM installments WHERE id = :id LIMIT 1")
    suspend fun getInstallmentById(id: Long): InstallmentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInstallment(installment: InstallmentEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInstallments(installments: List<InstallmentEntity>)

    @Update
    suspend fun updateInstallment(installment: InstallmentEntity)

    @Query("DELETE FROM installments WHERE id = :id")
    suspend fun deleteInstallmentById(id: Long)

    @Query("SELECT * FROM installments ORDER BY isPaid ASC, dueDateMillis ASC")
    suspend fun getAllInstallmentsOnce(): List<InstallmentEntity>

    @Query("SELECT * FROM installments WHERE cloudId = :cloudId LIMIT 1")
    suspend fun getInstallmentByCloudId(cloudId: String): InstallmentEntity?

    @Query("DELETE FROM installments WHERE cloudId = :cloudId")
    suspend fun deleteInstallmentByCloudId(cloudId: String)

    @Query("DELETE FROM installments")
    suspend fun clearInstallments()
}
