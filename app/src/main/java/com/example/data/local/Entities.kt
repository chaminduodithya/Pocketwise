package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class TransactionType {
    INCOME,
    EXPENSE
}

enum class BudgetBucket(
    val shortLabel: String,
    val targetPercent: Int,
    val description: String
) {
    NEEDS("Needs", 50, "Essentials: groceries, bills, transport, rent & health"),
    WANTS("Wants", 30, "Lifestyle: shopping, dining out, entertainment & hobbies"),
    SAVINGS("Savings", 20, "Savings deposits, investments, emergency fund & goals")
}

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val amount: Double,
    val type: TransactionType,
    val categoryName: String,
    val paymentMethod: String,
    val timestamp: Long,
    val receiptImageUri: String? = null,
    val notes: String = ""
)

@Entity(tableName = "savings_goals")
data class SavingsGoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val targetAmount: Double,
    val allocatedAmount: Double = 0.0,
    val storeUrl: String = "",
    val storeLabel: String = "",
    val imageUri: String? = null,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val isPurchased: Boolean = false
)

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val iconKey: String,
    val colorHex: Long,
    val isDefault: Boolean = false,
    val budgetBucket: BudgetBucket = BudgetBucket.NEEDS
)

@Entity(
    tableName = "captured_transactions",
    indices = [Index(value = ["dedupeKey"], unique = true)]
)
data class CapturedTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val sourcePackage: String,
    val sourceLabel: String,
    val rawText: String,
    val title: String,
    val amount: Double,
    val type: TransactionType,
    val suggestedCategory: String,
    val paymentMethod: String,
    val timestamp: Long,
    val dedupeKey: String
)
