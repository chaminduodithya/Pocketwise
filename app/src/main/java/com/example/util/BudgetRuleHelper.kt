package com.example.util

import com.example.data.local.BudgetBucket
import com.example.data.local.CategoryEntity
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import java.util.Locale

data class BucketSummary(
    val bucket: BudgetBucket,
    val actualAmount: Double = 0.0,
    val targetAmount: Double = 0.0,
    val actualPercent: Float = 0f,
    val targetPercent: Int = bucket.targetPercent,
    val remainingOrDelta: Double = 0.0,
    val isOnTrack: Boolean = true
)

data class SalaryRuleSummary(
    val salaryBase: Double = 0.0,
    val isCustomSalary: Boolean = false,
    val needs: BucketSummary = BucketSummary(BudgetBucket.NEEDS),
    val wants: BucketSummary = BucketSummary(BudgetBucket.WANTS),
    val savings: BucketSummary = BucketSummary(BudgetBucket.SAVINGS),
    val totalExpenses: Double = 0.0
) {
    val hasSalaryBase: Boolean get() = salaryBase > 0.0
    val isOverallOnTrack: Boolean
        get() = hasSalaryBase && needs.isOnTrack && wants.isOnTrack && savings.isOnTrack
}

object BudgetRuleHelper {

    fun defaultBucketForCategoryName(name: String): BudgetBucket {
        return when (name.trim().lowercase(Locale.US)) {
            "food", "food & groceries", "food & dining", "groceries",
            "bills", "bills & utilities", "utilities", "rent",
            "transport", "commute", "fuel",
            "health", "medical", "insurance" -> BudgetBucket.NEEDS

            "salary", "savings", "emergency fund", "investment", "fixed deposit" -> BudgetBucket.SAVINGS

            else -> BudgetBucket.WANTS
        }
    }

    fun calculate(
        monthTransactions: List<TransactionEntity>,
        categories: List<CategoryEntity>,
        customSalaryBudget: Double
    ): SalaryRuleSummary {
        val monthIncome = monthTransactions
            .filter { it.type == TransactionType.INCOME }
            .sumOf { it.amount }
        val isCustomSalary = customSalaryBudget > 0.0
        val salaryBase = if (isCustomSalary) customSalaryBudget else monthIncome

        val categoryBucketMap = categories.associate {
            it.name.trim().lowercase(Locale.US) to it.budgetBucket
        }

        val expenses = monthTransactions.filter { it.type == TransactionType.EXPENSE }
        var needsSpent = 0.0
        var wantsSpent = 0.0

        expenses.forEach { tx ->
            val key = tx.categoryName.trim().lowercase(Locale.US)
            val bucket = categoryBucketMap[key] ?: defaultBucketForCategoryName(tx.categoryName)
            when (bucket) {
                BudgetBucket.NEEDS -> needsSpent += tx.amount
                BudgetBucket.WANTS -> wantsSpent += tx.amount
                BudgetBucket.SAVINGS -> Unit // Explicit savings transfers remain part of total savings
            }
        }

        val totalExpenses = expenses.sumOf { it.amount }
        val savingsActual = if (salaryBase > 0.0) {
            salaryBase - needsSpent - wantsSpent
        } else {
            0.0
        }

        val needsTarget = salaryBase * 0.50
        val wantsTarget = salaryBase * 0.30
        val savingsTarget = salaryBase * 0.20

        fun pctOfSalary(amount: Double): Float {
            if (salaryBase <= 0.0) return 0f
            return ((amount / salaryBase) * 100.0).toFloat()
        }

        val needsSummary = BucketSummary(
            bucket = BudgetBucket.NEEDS,
            actualAmount = needsSpent,
            targetAmount = needsTarget,
            actualPercent = pctOfSalary(needsSpent),
            targetPercent = 50,
            remainingOrDelta = needsTarget - needsSpent,
            isOnTrack = salaryBase <= 0.0 || needsSpent <= needsTarget
        )
        val wantsSummary = BucketSummary(
            bucket = BudgetBucket.WANTS,
            actualAmount = wantsSpent,
            targetAmount = wantsTarget,
            actualPercent = pctOfSalary(wantsSpent),
            targetPercent = 30,
            remainingOrDelta = wantsTarget - wantsSpent,
            isOnTrack = salaryBase <= 0.0 || wantsSpent <= wantsTarget
        )
        val savingsSummary = BucketSummary(
            bucket = BudgetBucket.SAVINGS,
            actualAmount = savingsActual,
            targetAmount = savingsTarget,
            actualPercent = pctOfSalary(savingsActual),
            targetPercent = 20,
            remainingOrDelta = savingsActual - savingsTarget,
            isOnTrack = salaryBase <= 0.0 || savingsActual >= savingsTarget
        )

        return SalaryRuleSummary(
            salaryBase = salaryBase,
            isCustomSalary = isCustomSalary,
            needs = needsSummary,
            wants = wantsSummary,
            savings = savingsSummary,
            totalExpenses = totalExpenses
        )
    }
}
