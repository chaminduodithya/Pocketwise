package com.example.data.remote

import com.example.data.local.BudgetBucket
import com.example.data.local.CategoryEntity
import com.example.data.local.FinanceDao
import com.example.data.local.InstallmentEntity
import com.example.data.local.SavingsGoalEntity
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.data.preferences.UserPreferencesRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID

sealed interface CloudSyncState {
    data object Idle : CloudSyncState
    data object Syncing : CloudSyncState
    data class Synced(val lastSyncedMillis: Long) : CloudSyncState
    data class Error(val message: String) : CloudSyncState
}

/**
 * Coordinates offline-first Room storage with the signed-in user's private Firestore tree.
 * Safe to invoke from repositories and background services: silently no-ops when signed out.
 */
class CloudSyncCoordinator(
    private val dao: FinanceDao,
    private val prefsRepo: UserPreferencesRepository,
    private val remote: FirestoreSyncRepository,
    private val onLocalDataChanged: suspend () -> Unit = {}
) {
    private val syncMutex = Mutex()
    private val _syncState = MutableStateFlow<CloudSyncState>(CloudSyncState.Idle)
    val syncState: StateFlow<CloudSyncState> = _syncState.asStateFlow()

    fun generateTransactionCloudId(): String = "tx_${UUID.randomUUID()}"
    fun generateGoalCloudId(): String = "goal_${UUID.randomUUID()}"
    fun generateInstallmentCloudId(): String = "inst_${UUID.randomUUID()}"
    fun categoryCloudIdFor(name: String): String = sanitizeValidFirestoreId("cat_$name", "cat_other")

    suspend fun syncAllNow(): Result<Unit> = syncMutex.withLock {
        val uid = remote.currentSignedInUidOrNull()
            ?: return@withLock Result.failure(IllegalStateException("Sign in with Google to sync."))

        _syncState.value = CloudSyncState.Syncing
        try {
            syncProfile(uid)
            syncCategories(uid)
            val txIdMap = syncTransactions(uid)
            syncGoals(uid)
            syncInstallments(uid, txIdMap)

            onLocalDataChanged()
            val now = System.currentTimeMillis()
            prefsRepo.setLastCloudSyncedMillis(now)
            _syncState.value = CloudSyncState.Synced(now)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val friendly = e.localizedMessage?.takeIf { it.isNotBlank() } ?: "Cloud sync failed."
            _syncState.value = CloudSyncState.Error(friendly)
            Result.failure(e)
        }
    }

    private suspend fun syncProfile(uid: String) {
        val localPrefs = prefsRepo.getPrefsOnce()
        val remoteProfile = remote.getProfile().getOrThrow()

        if (remoteProfile == null) {
            val hasLocalProfileData = localPrefs.lastUpdatedMillis > 0L && (
                localPrefs.userName.isNotBlank() ||
                    localPrefs.bankName.isNotBlank() ||
                    localPrefs.bankBalance > 0.0 ||
                    localPrefs.monthlySalaryBudget > 0.0
                )
            if (hasLocalProfileData) {
                remote.upsertProfile(
                    CloudUserProfile(
                        userId = uid,
                        displayName = localPrefs.userName,
                        bankName = localPrefs.bankName,
                        bankBalance = localPrefs.bankBalance,
                        monthlySalaryBudget = localPrefs.monthlySalaryBudget
                    )
                ).getOrThrow()
            }
        } else {
            val remoteUpdatedMillis = remoteProfile.updatedAt?.toDate()?.time ?: 0L
            if (localPrefs.lastUpdatedMillis == 0L || remoteUpdatedMillis > localPrefs.lastUpdatedMillis) {
                prefsRepo.setBankBalance(remoteProfile.bankBalance, remoteProfile.bankName)
                prefsRepo.setUserProfile(remoteProfile.displayName, remoteProfile.bankName)
                prefsRepo.setMonthlySalaryBudget(remoteProfile.monthlySalaryBudget)
            } else {
                remote.upsertProfile(
                    CloudUserProfile(
                        userId = uid,
                        displayName = localPrefs.userName,
                        bankName = localPrefs.bankName,
                        bankBalance = localPrefs.bankBalance,
                        monthlySalaryBudget = localPrefs.monthlySalaryBudget
                    )
                ).getOrThrow()
            }
        }
    }

    private suspend fun syncCategories(uid: String) {
        val remoteCats = remote.fetchAllCategories().getOrThrow()
        val remoteById = remoteCats.associateBy { it.id }

        val localCats = dao.getAllCategoriesOnce().map { cat ->
            if (cat.cloudId.isBlank()) {
                val assigned = cat.copy(cloudId = categoryCloudIdFor(cat.name))
                dao.updateCategory(assigned)
                assigned
            } else cat
        }
        val localByCloudId = localCats.associateBy { it.cloudId }

        // Push local categories missing in cloud
        for (local in localCats) {
            if (local.cloudId !in remoteById) {
                remote.upsertCategory(local.cloudId, local.toCloud(uid)).getOrThrow()
            }
        }

        // Pull remote categories into Room (update existing, insert missing)
        for (cloud in remoteCats) {
            val existing = localByCloudId[cloud.id]
            val bucket = enumValues<BudgetBucket>().firstOrNull { it.name == cloud.budgetBucket }
                ?: BudgetBucket.NEEDS
            if (existing == null) {
                dao.insertCategory(
                    CategoryEntity(
                        name = cloud.name,
                        iconKey = cloud.iconKey,
                        colorHex = cloud.colorHex,
                        isDefault = cloud.defaultCategory,
                        budgetBucket = bucket,
                        cloudId = cloud.id
                    )
                )
            } else if (existing.budgetBucket != bucket || existing.name != cloud.name || existing.iconKey != cloud.iconKey) {
                dao.updateCategory(
                    existing.copy(
                        name = cloud.name,
                        iconKey = cloud.iconKey,
                        colorHex = cloud.colorHex,
                        isDefault = cloud.defaultCategory,
                        budgetBucket = bucket
                    )
                )
            }
        }
    }

    private suspend fun syncTransactions(uid: String): Map<Long, String> {
        val remoteTxs = remote.fetchAllTransactions().getOrThrow()
        val remoteById = remoteTxs.associateBy { it.id }

        val localTxs = dao.getAllTransactionsOnce().map { tx ->
            if (tx.cloudId.isBlank()) {
                val assigned = tx.copy(cloudId = generateTransactionCloudId())
                dao.updateTransaction(assigned)
                assigned
            } else tx
        }
        val localByCloudId = localTxs.associateBy { it.cloudId }
        val localIdToCloudId = mutableMapOf<Long, String>()

        for (local in localTxs) {
            localIdToCloudId[local.id] = local.cloudId
            if (local.cloudId !in remoteById) {
                remote.upsertTransaction(local.cloudId, local.toCloud(uid)).getOrThrow()
            }
        }

        for (cloud in remoteTxs) {
            val existing = localByCloudId[cloud.id]
            val txType = enumValues<TransactionType>().firstOrNull { it.name == cloud.type }
                ?: TransactionType.EXPENSE
            if (existing == null) {
                val newId = dao.insertTransaction(
                    TransactionEntity(
                        title = cloud.title,
                        amount = cloud.amount,
                        type = txType,
                        categoryName = cloud.categoryName,
                        paymentMethod = cloud.paymentMethod,
                        timestamp = cloud.occurredAtMillis,
                        receiptImageUri = cloud.receiptImageUrl,
                        notes = cloud.notes,
                        cloudId = cloud.id
                    )
                )
                localIdToCloudId[newId] = cloud.id
            } else {
                val mergedReceipt = if (isRemoteHttpUrl(cloud.receiptImageUrl)) {
                    cloud.receiptImageUrl
                } else {
                    existing.receiptImageUri
                }
                dao.updateTransaction(
                    existing.copy(
                        title = cloud.title,
                        amount = cloud.amount,
                        type = txType,
                        categoryName = cloud.categoryName,
                        paymentMethod = cloud.paymentMethod,
                        timestamp = cloud.occurredAtMillis,
                        receiptImageUri = mergedReceipt,
                        notes = cloud.notes
                    )
                )
                localIdToCloudId[existing.id] = cloud.id
            }
        }
        return localIdToCloudId
    }

    private suspend fun syncGoals(uid: String) {
        val remoteGoals = remote.fetchAllGoals().getOrThrow()
        val remoteById = remoteGoals.associateBy { it.id }

        val localGoals = dao.getAllGoalsOnce().map { goal ->
            if (goal.cloudId.isBlank()) {
                val assigned = goal.copy(cloudId = generateGoalCloudId())
                dao.updateGoal(assigned)
                assigned
            } else goal
        }
        val localByCloudId = localGoals.associateBy { it.cloudId }

        for (local in localGoals) {
            if (local.cloudId !in remoteById) {
                remote.upsertGoal(local.cloudId, local.toCloud(uid)).getOrThrow()
            }
        }

        for (cloud in remoteGoals) {
            val existing = localByCloudId[cloud.id]
            if (existing == null) {
                dao.insertGoal(
                    SavingsGoalEntity(
                        name = cloud.name,
                        targetAmount = cloud.targetAmount,
                        allocatedAmount = cloud.allocatedAmount,
                        storeUrl = cloud.storeUrl,
                        storeLabel = cloud.storeLabel,
                        imageUri = cloud.imageUrl,
                        notes = cloud.notes,
                        createdAt = cloud.goalCreatedAtMillis,
                        isPurchased = cloud.purchased,
                        cloudId = cloud.id
                    )
                )
            } else {
                val mergedImg = if (isRemoteHttpUrl(cloud.imageUrl)) cloud.imageUrl else existing.imageUri
                dao.updateGoal(
                    existing.copy(
                        name = cloud.name,
                        targetAmount = cloud.targetAmount,
                        allocatedAmount = cloud.allocatedAmount,
                        storeUrl = cloud.storeUrl,
                        storeLabel = cloud.storeLabel,
                        imageUri = mergedImg,
                        notes = cloud.notes,
                        createdAt = cloud.goalCreatedAtMillis,
                        isPurchased = cloud.purchased
                    )
                )
            }
        }
    }

    private suspend fun syncInstallments(uid: String, txIdToCloudId: Map<Long, String>) {
        val remoteInsts = remote.fetchAllInstallments().getOrThrow()
        val remoteById = remoteInsts.associateBy { it.id }

        val localInsts = dao.getAllInstallmentsOnce().map { inst ->
            if (inst.cloudId.isBlank()) {
                val assigned = inst.copy(cloudId = generateInstallmentCloudId())
                dao.updateInstallment(assigned)
                assigned
            } else inst
        }
        val localByCloudId = localInsts.associateBy { it.cloudId }

        for (local in localInsts) {
            if (local.cloudId !in remoteById) {
                val linkedCloud = local.linkedTransactionId?.let { txIdToCloudId[it] }
                remote.upsertInstallment(local.cloudId, local.toCloud(uid, linkedCloud)).getOrThrow()
            }
        }

        for (cloud in remoteInsts) {
            val existing = localByCloudId[cloud.id]
            val localLinkedId = cloud.linkedTransactionCloudId?.let { dao.getTransactionByCloudId(it)?.id }
            if (existing == null) {
                dao.insertInstallment(
                    InstallmentEntity(
                        planId = cloud.planId,
                        provider = cloud.provider,
                        title = cloud.title,
                        categoryName = cloud.categoryName,
                        installmentNumber = cloud.installmentNumber.toInt(),
                        totalInstallments = cloud.totalInstallments.toInt(),
                        amount = cloud.amount,
                        totalPurchaseAmount = cloud.totalPurchaseAmount,
                        feeAmount = cloud.feeAmount,
                        dueDateMillis = cloud.dueDateMillis,
                        isPaid = cloud.paid,
                        paidAtMillis = cloud.paidAtMillis,
                        linkedTransactionId = localLinkedId,
                        notes = cloud.notes,
                        cloudId = cloud.id
                    )
                )
            } else {
                dao.updateInstallment(
                    existing.copy(
                        title = cloud.title,
                        categoryName = cloud.categoryName,
                        installmentNumber = cloud.installmentNumber.toInt(),
                        totalInstallments = cloud.totalInstallments.toInt(),
                        amount = cloud.amount,
                        totalPurchaseAmount = cloud.totalPurchaseAmount,
                        feeAmount = cloud.feeAmount,
                        dueDateMillis = cloud.dueDateMillis,
                        isPaid = cloud.paid,
                        paidAtMillis = cloud.paidAtMillis,
                        linkedTransactionId = localLinkedId ?: existing.linkedTransactionId,
                        notes = cloud.notes
                    )
                )
            }
        }
    }

    // --- Incremental Push Helpers (no-op silently if signed out) ---

    suspend fun pushProfile() {
        val uid = remote.currentSignedInUidOrNull() ?: return
        val prefs = prefsRepo.getPrefsOnce()
        remote.upsertProfile(
            CloudUserProfile(
                userId = uid,
                displayName = prefs.userName,
                bankName = prefs.bankName,
                bankBalance = prefs.bankBalance,
                monthlySalaryBudget = prefs.monthlySalaryBudget
            )
        )
    }

    suspend fun pushTransaction(tx: TransactionEntity) {
        val uid = remote.currentSignedInUidOrNull() ?: return
        val cloudId = tx.cloudId.ifBlank { generateTransactionCloudId() }
        remote.upsertTransaction(cloudId, tx.toCloud(uid))
    }

    suspend fun deleteTransaction(cloudId: String) {
        if (remote.currentSignedInUidOrNull() == null || cloudId.isBlank()) return
        remote.deleteTransaction(cloudId)
    }

    suspend fun pushGoal(goal: SavingsGoalEntity) {
        val uid = remote.currentSignedInUidOrNull() ?: return
        val cloudId = goal.cloudId.ifBlank { generateGoalCloudId() }
        remote.upsertGoal(cloudId, goal.toCloud(uid))
    }

    suspend fun deleteGoal(cloudId: String) {
        if (remote.currentSignedInUidOrNull() == null || cloudId.isBlank()) return
        remote.deleteGoal(cloudId)
    }

    suspend fun pushCategory(category: CategoryEntity) {
        val uid = remote.currentSignedInUidOrNull() ?: return
        val cloudId = category.cloudId.ifBlank { categoryCloudIdFor(category.name) }
        remote.upsertCategory(cloudId, category.toCloud(uid))
    }

    suspend fun deleteCategory(cloudId: String) {
        if (remote.currentSignedInUidOrNull() == null || cloudId.isBlank()) return
        remote.deleteCategory(cloudId)
    }

    suspend fun pushInstallment(installment: InstallmentEntity, linkedTxCloudId: String? = null) {
        val uid = remote.currentSignedInUidOrNull() ?: return
        val cloudId = installment.cloudId.ifBlank { generateInstallmentCloudId() }
        remote.upsertInstallment(cloudId, installment.toCloud(uid, linkedTxCloudId))
    }

    suspend fun deleteInstallment(cloudId: String) {
        if (remote.currentSignedInUidOrNull() == null || cloudId.isBlank()) return
        remote.deleteInstallment(cloudId)
    }

    private fun TransactionEntity.toCloud(uid: String) = CloudTransaction(
        userId = uid,
        title = title,
        amount = amount,
        type = type.name,
        categoryName = categoryName,
        paymentMethod = paymentMethod,
        occurredAtMillis = timestamp,
        receiptImageUrl = receiptImageUri?.takeIf { isRemoteHttpUrl(it) },
        notes = notes
    )

    private fun SavingsGoalEntity.toCloud(uid: String) = CloudGoal(
        userId = uid,
        name = name,
        targetAmount = targetAmount,
        allocatedAmount = allocatedAmount,
        storeUrl = storeUrl,
        storeLabel = storeLabel,
        imageUrl = imageUri?.takeIf { isRemoteHttpUrl(it) },
        notes = notes,
        purchased = isPurchased,
        goalCreatedAtMillis = createdAt
    )

    private fun CategoryEntity.toCloud(uid: String) = CloudCategory(
        userId = uid,
        name = name,
        iconKey = iconKey,
        colorHex = colorHex,
        defaultCategory = isDefault,
        budgetBucket = budgetBucket.name
    )

    private fun InstallmentEntity.toCloud(uid: String, linkedTxCloudId: String?) = CloudInstallment(
        userId = uid,
        planId = planId,
        provider = provider,
        title = title,
        categoryName = categoryName,
        installmentNumber = installmentNumber.toLong(),
        totalInstallments = totalInstallments.toLong(),
        amount = amount,
        totalPurchaseAmount = totalPurchaseAmount,
        feeAmount = feeAmount,
        dueDateMillis = dueDateMillis,
        paid = isPaid,
        paidAtMillis = paidAtMillis,
        linkedTransactionCloudId = linkedTxCloudId,
        notes = notes
    )
}
