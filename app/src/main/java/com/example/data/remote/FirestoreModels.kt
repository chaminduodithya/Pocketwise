package com.example.data.remote

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

private const val MAX_AMOUNT = 1_000_000_000.0
private const val MAX_NOTES_LEN = 1000
private const val MAX_URL_LEN = 1000

internal fun isRemoteHttpUrl(uri: String?): Boolean {
    if (uri.isNullOrBlank()) return false
    return uri.startsWith("http://", ignoreCase = true) ||
        uri.startsWith("https://", ignoreCase = true)
}

internal fun sanitizeValidFirestoreId(raw: String, fallbackPrefix: String): String {
    val cleaned = raw.lowercase().replace(Regex("[^a-z0-9_\\-]+"), "_").trim('_', '-')
    val base = if (cleaned.isNotEmpty()) cleaned else fallbackPrefix
    return base.take(120)
}

@Keep
@IgnoreExtraProperties
data class CloudUserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val bankName: String = "",
    val bankBalance: Double = 0.0,
    val monthlySalaryBudget: Double = 0.0,
    val currency: String = "LKR",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @Suppress("UNCHECKED_CAST")
    fun toCreateMap(ownerUid: String): Map<String, Any> = (mapOf(
        "userId" to ownerUid,
        "displayName" to displayName.trim().ifBlank { "User" }.take(60),
        "email" to email.trim().take(254).takeIf { it.isNotEmpty() },
        "bankName" to bankName.trim().ifBlank { "Bank" }.take(80),
        "bankBalance" to bankBalance.coerceIn(0.0, MAX_AMOUNT),
        "monthlySalaryBudget" to monthlySalaryBudget.coerceIn(0.0, MAX_AMOUNT),
        "currency" to "LKR",
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )).filterValues { it != null } as Map<String, Any>

    @Suppress("UNCHECKED_CAST")
    fun toUpdateMap(): Map<String, Any> = (mapOf(
        "displayName" to displayName.trim().ifBlank { "User" }.take(60),
        "email" to email.trim().take(254).takeIf { it.isNotEmpty() },
        "bankName" to bankName.trim().ifBlank { "Bank" }.take(80),
        "bankBalance" to bankBalance.coerceIn(0.0, MAX_AMOUNT),
        "monthlySalaryBudget" to monthlySalaryBudget.coerceIn(0.0, MAX_AMOUNT),
        "currency" to "LKR",
        "updatedAt" to FieldValue.serverTimestamp()
    )).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class CloudTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val amount: Double = 0.0,
    val type: String = "EXPENSE",
    val categoryName: String = "Other",
    val paymentMethod: String = "Debit Card",
    val occurredAtMillis: Long = 0L,
    val receiptImageUrl: String? = null,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    private fun baseFields(): Map<String, Any?> = mapOf(
        "title" to title.trim().ifBlank { categoryName.ifBlank { "Entry" } }.take(120),
        "amount" to amount.coerceIn(0.01, MAX_AMOUNT),
        "type" to if (type == "INCOME") "INCOME" else "EXPENSE",
        "categoryName" to categoryName.trim().ifBlank { "Other" }.take(60),
        "paymentMethod" to paymentMethod.trim().ifBlank { "Debit Card" }.take(60),
        "occurredAtMillis" to occurredAtMillis.coerceAtLeast(1L),
        "receiptImageUrl" to receiptImageUrl?.takeIf { isRemoteHttpUrl(it) && it.length <= MAX_URL_LEN },
        "notes" to notes.take(MAX_NOTES_LEN)
    )

    @Suppress("UNCHECKED_CAST")
    fun toCreateMap(ownerUid: String): Map<String, Any> = (baseFields() + mapOf(
        "userId" to ownerUid,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )).filterValues { it != null } as Map<String, Any>

    @Suppress("UNCHECKED_CAST")
    fun toUpdateMap(): Map<String, Any> = (baseFields() + mapOf(
        "updatedAt" to FieldValue.serverTimestamp()
    )).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class CloudGoal(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val targetAmount: Double = 0.0,
    val allocatedAmount: Double = 0.0,
    val storeUrl: String = "",
    val storeLabel: String = "",
    val imageUrl: String? = null,
    val notes: String = "",
    val purchased: Boolean = false,
    val goalCreatedAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    private fun baseFields(): Map<String, Any?> = mapOf(
        "name" to name.trim().ifBlank { "Savings Goal" }.take(120),
        "targetAmount" to targetAmount.coerceIn(0.01, MAX_AMOUNT),
        "allocatedAmount" to allocatedAmount.coerceIn(0.0, MAX_AMOUNT),
        "storeUrl" to storeUrl.take(MAX_URL_LEN),
        "storeLabel" to storeLabel.take(120),
        "imageUrl" to imageUrl?.takeIf { isRemoteHttpUrl(it) && it.length <= MAX_URL_LEN },
        "notes" to notes.take(MAX_NOTES_LEN),
        "purchased" to purchased,
        "goalCreatedAtMillis" to goalCreatedAtMillis.coerceAtLeast(1L)
    )

    @Suppress("UNCHECKED_CAST")
    fun toCreateMap(ownerUid: String): Map<String, Any> = (baseFields() + mapOf(
        "userId" to ownerUid,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )).filterValues { it != null } as Map<String, Any>

    @Suppress("UNCHECKED_CAST")
    fun toUpdateMap(): Map<String, Any> = (baseFields() + mapOf(
        "updatedAt" to FieldValue.serverTimestamp()
    )).filterValues { it != null } as Map<String, Any>
}

@Keep
@IgnoreExtraProperties
data class CloudCategory(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val iconKey: String = "other",
    val colorHex: Long = 0xFF6E7977L,
    val defaultCategory: Boolean = false,
    val budgetBucket: String = "NEEDS",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    private fun baseFields(): Map<String, Any> {
        val safeBucket = when (budgetBucket) {
            "NEEDS", "WANTS", "SAVINGS" -> budgetBucket
            else -> "NEEDS"
        }
        return mapOf(
            "name" to name.trim().ifBlank { "Other" }.take(50),
            "iconKey" to iconKey.trim().ifBlank { "other" }.take(40),
            "colorHex" to colorHex,
            "defaultCategory" to defaultCategory,
            "budgetBucket" to safeBucket
        )
    }

    fun toCreateMap(ownerUid: String): Map<String, Any> = baseFields() + mapOf(
        "userId" to ownerUid,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = baseFields() + mapOf(
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class CloudInstallment(
    @DocumentId val id: String = "",
    val userId: String = "",
    val planId: String = "",
    val provider: String = "Koko",
    val title: String = "",
    val categoryName: String = "Shopping",
    val installmentNumber: Long = 1L,
    val totalInstallments: Long = 3L,
    val amount: Double = 0.0,
    val totalPurchaseAmount: Double = 0.0,
    val feeAmount: Double = 0.0,
    val dueDateMillis: Long = 0L,
    val paid: Boolean = false,
    val paidAtMillis: Long? = null,
    val linkedTransactionCloudId: String? = null,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    private fun baseMutableFields(): Map<String, Any?> {
        val safeTotal = totalInstallments.coerceIn(1L, 12L)
        val safeNumber = installmentNumber.coerceIn(1L, safeTotal)
        return mapOf(
            "title" to title.trim().ifBlank { "Installment" }.take(120),
            "categoryName" to categoryName.trim().ifBlank { "Shopping" }.take(60),
            "installmentNumber" to safeNumber,
            "totalInstallments" to safeTotal,
            "amount" to amount.coerceIn(0.01, MAX_AMOUNT),
            "totalPurchaseAmount" to totalPurchaseAmount.coerceIn(0.01, MAX_AMOUNT),
            "feeAmount" to feeAmount.coerceIn(0.0, MAX_AMOUNT),
            "dueDateMillis" to dueDateMillis.coerceAtLeast(1L),
            "paid" to paid,
            "paidAtMillis" to paidAtMillis?.takeIf { it > 0L },
            "linkedTransactionCloudId" to linkedTransactionCloudId?.takeIf {
                it.isNotBlank() && it.matches(Regex("^[a-zA-Z0-9_\\-]+$")) && it.length <= 128
            },
            "notes" to notes.take(MAX_NOTES_LEN)
        )
    }

    @Suppress("UNCHECKED_CAST")
    fun toCreateMap(ownerUid: String): Map<String, Any> {
        val safeProvider = if (provider.equals("Mintpay", ignoreCase = true)) "Mintpay" else "Koko"
        return (baseMutableFields() + mapOf(
            "userId" to ownerUid,
            "planId" to sanitizeValidFirestoreId(planId, "plan"),
            "provider" to safeProvider,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )).filterValues { it != null } as Map<String, Any>
    }

    @Suppress("UNCHECKED_CAST")
    fun toUpdateMap(): Map<String, Any> = (baseMutableFields() + mapOf(
        "updatedAt" to FieldValue.serverTimestamp()
    )).filterValues { it != null } as Map<String, Any>
}
