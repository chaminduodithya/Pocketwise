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
    private val currentUserEmailProvider: () -> String = { "" },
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
            // Firestore is the single source of truth on sync/launch.
            // Never upload pre-existing local records or local default profile values during sync.
            syncProfileFromCloud()
            syncCategoriesFromCloud()
            syncTransactionsFromCloud()
            syncGoalsFromCloud()
            syncInstallmentsFromCloud()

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

    private suspend fun syncProfileFromCloud() {
        val remoteProfile = remote.getProfile().getOrThrow()
        if (remoteProfile == null) {
            prefsRepo.resetLocalProfile()
            return
        }
        val remoteUpdatedMillis = remoteProfile.updatedAt?.toDate()?.time ?: 0L
        prefsRepo.applyCloudProfile(
            userName = remoteProfile.displayName,
            bankName = remoteProfile.bankName,
            bankBalance = remoteProfile.bankBalance,
            monthlySalaryBudget = remoteProfile.monthlySalaryBudget,
            updatedAtMillis = remoteUpdatedMillis
        )
    }

    private suspend fun syncCategoriesFromCloud() {
        val remoteCats = remote.fetchAllCategories().getOrThrow()
        if (remoteCats.isEmpty()) {
            // Keep local default categories only; never push defaults to Firestore during sync.
            return
        }

        val remoteById = remoteCats.associateBy { it.id }
        val localCats = dao.getAllCategoriesOnce()

        // Remove stale local categories that no longer exist in Firestore.
        for (local in localCats) {
            if (local.cloudId.isNotBlank() && local.cloudId !in remoteById) {
                dao.deleteCategoryByCloudId(local.cloudId)
            } else if (local.cloudId.isBlank() && !local.isDefault) {
                dao.deleteCustomCategoryById(local.id)
            }
        }

        val remainingLocal = dao.getAllCategoriesOnce()
        val localByCloudId = remainingLocal.filter { it.cloudId.isNotBlank() }.associateBy { it.cloudId }
        val localByName = remainingLocal.filter { it.cloudId.isBlank() }.associateBy { it.name.lowercase() }

        for (cloud in remoteCats) {
            val existing = localByCloudId[cloud.id] ?: localByName[cloud.name.lowercase()]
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
            } else {
                dao.updateCategory(
                    existing.copy(
                        name = cloud.name,
                        iconKey = cloud.iconKey,
                        colorHex = cloud.colorHex,
                        isDefault = cloud.defaultCategory,
                        budgetBucket = bucket,
                        cloudId = cloud.id
                    )
                )
            }
        }
    }

    private suspend fun syncTransactionsFromCloud() {
        val remoteTxs = remote.fetchAllTransactions().getOrThrow()
        val remoteById = remoteTxs.associateBy { it.id }
        val localTxs = dao.getAllTransactionsOnce()

        // Delete any local rows that are not present in Firestore (including stale old-build sample rows).
        for (local in localTxs) {
            if (local.cloudId.isBlank() || local.cloudId !in remoteById) {
                dao.deleteTransactionById(local.id)
            }
        }

        val localByCloudId = dao.getAllTransactionsOnce()
            .filter { it.cloudId.isNotBlank() }
            .associateBy { it.cloudId }

        for (cloud in remoteTxs) {
            val existing = localByCloudId[cloud.id]
            val txType = enumValues<TransactionType>().firstOrNull { it.name == cloud.type }
                ?: TransactionType.EXPENSE
            if (existing == null) {
                dao.insertTransaction(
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
            }
        }
    }

    private suspend fun syncGoalsFromCloud() {
        val remoteGoals = remote.fetchAllGoals().getOrThrow()
        val remoteById = remoteGoals.associateBy { it.id }
        val localGoals = dao.getAllGoalsOnce()

        // Delete any local goals that are not present in Firestore (including stale old-build sample goals).
        for (local in localGoals) {
            if (local.cloudId.isBlank() || local.cloudId !in remoteById) {
                dao.deleteGoalById(local.id)
            }
        }

        val localByCloudId = dao.getAllGoalsOnce()
            .filter { it.cloudId.isNotBlank() }
            .associateBy { it.cloudId }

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

    private suspend fun syncInstallmentsFromCloud() {
        val remoteInsts = remote.fetchAllInstallments().getOrThrow()
        val remoteById = remoteInsts.associateBy { it.id }
        val localInsts = dao.getAllInstallmentsOnce()

        // Delete any local installments that are not present in Firestore.
        for (local in localInsts) {
            if (local.cloudId.isBlank() || local.cloudId !in remoteById) {
                dao.deleteInstallmentById(local.id)
            }
        }

        val localByCloudId = dao.getAllInstallmentsOnce()
            .filter { it.cloudId.isNotBlank() }
            .associateBy { it.cloudId }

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

    /**
     * Explicit user-triggered upload used ONLY after restoring a JSON backup file from Settings.
     * Never invoked on launch or normal sync.
     */
    suspend fun pushBackupRestore(): Result<Unit> = syncMutex.withLock {
        val uid = remote.currentSignedInUidOrNull() ?: return@withLock Result.success(Unit)
        _syncState.value = CloudSyncState.Syncing
        try {
            val prefs = prefsRepo.getPrefsOnce()
            remote.upsertProfile(
                CloudUserProfile(
                    userId = uid,
                    displayName = prefs.userName,
                    email = currentUserEmailProvider(),
                    bankName = prefs.bankName,
                    bankBalance = prefs.bankBalance,
                    monthlySalaryBudget = prefs.monthlySalaryBudget
                )
            ).getOrThrow()

            for (cat in dao.getAllCategoriesOnce()) {
                val withId = if (cat.cloudId.isBlank()) {
                    val assigned = cat.copy(cloudId = categoryCloudIdFor(cat.name))
                    dao.updateCategory(assigned)
                    assigned
                } else cat
                remote.upsertCategory(withId.cloudId, withId.toCloud(uid)).getOrThrow()
            }

            for (tx in dao.getAllTransactionsOnce()) {
                val withId = if (tx.cloudId.isBlank()) {
                    val assigned = tx.copy(cloudId = generateTransactionCloudId())
                    dao.updateTransaction(assigned)
                    assigned
                } else tx
                remote.upsertTransaction(withId.cloudId, withId.toCloud(uid)).getOrThrow()
            }

            for (goal in dao.getAllGoalsOnce()) {
                val withId = if (goal.cloudId.isBlank()) {
                    val assigned = goal.copy(cloudId = generateGoalCloudId())
                    dao.updateGoal(assigned)
                    assigned
                } else goal
                remote.upsertGoal(withId.cloudId, withId.toCloud(uid)).getOrThrow()
            }

            val now = System.currentTimeMillis()
            prefsRepo.setLastCloudSyncedMillis(now)
            _syncState.value = CloudSyncState.Synced(now)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val friendly = e.localizedMessage?.takeIf { it.isNotBlank() } ?: "Backup sync failed."
            _syncState.value = CloudSyncState.Error(friendly)
            Result.failure(e)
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
                email = currentUserEmailProvider(),
                bankName = prefs.bankName,
                bankBalance = prefs.bankBalance,
                monthlySalaryBudget = prefs.monthlySalaryBudget
            )
        )
    }

    suspend fun pushTransactionWithBalanceAtomic(tx: TransactionEntity, balanceDelta: Double) {
        val uid = remote.currentSignedInUidOrNull() ?: return
        val prefs = prefsRepo.getPrefsOnce()
        val cloudId = tx.cloudId.ifBlank { generateTransactionCloudId() }
        remote.upsertTransactionWithBalanceAtomic(
            docId = cloudId,
            tx = tx.toCloud(uid),
            balanceDelta = balanceDelta,
            fallbackDisplayName = prefs.userName,
            fallbackEmail = currentUserEmailProvider(),
            fallbackBankName = prefs.bankName
        )
    }

    suspend fun deleteTransactionWithBalanceAtomic(cloudId: String, balanceDelta: Double) {
        if (remote.currentSignedInUidOrNull() == null || cloudId.isBlank()) return
        remote.deleteTransactionWithBalanceAtomic(cloudId, balanceDelta)
    }

    suspend fun pushBnplPurchaseWithBalanceAtomic(
        firstTx: TransactionEntity,
        installments: List<Pair<InstallmentEntity, String?>>,
        balanceDelta: Double
    ) {
        val uid = remote.currentSignedInUidOrNull() ?: return
        val prefs = prefsRepo.getPrefsOnce()
        val firstTxCloudId = firstTx.cloudId.ifBlank { generateTransactionCloudId() }
        remote.saveBnplPurchaseWithBalanceAtomic(
            firstTxDocId = firstTxCloudId,
            firstTx = firstTx.toCloud(uid),
            installments = installments.map { (inst, linkedCloudId) ->
                val instCloudId = inst.cloudId.ifBlank { generateInstallmentCloudId() }
                instCloudId to inst.toCloud(uid, linkedCloudId)
            },
            balanceDelta = balanceDelta,
            fallbackDisplayName = prefs.userName,
            fallbackEmail = currentUserEmailProvider(),
            fallbackBankName = prefs.bankName
        )
    }

    suspend fun pushMarkInstallmentPaidWithBalanceAtomic(
        installment: InstallmentEntity,
        tx: TransactionEntity,
        balanceDelta: Double
    ) {
        val uid = remote.currentSignedInUidOrNull() ?: return
        val prefs = prefsRepo.getPrefsOnce()
        val txCloudId = tx.cloudId.ifBlank { generateTransactionCloudId() }
        val instCloudId = installment.cloudId.ifBlank { generateInstallmentCloudId() }
        remote.markInstallmentPaidWithBalanceAtomic(
            installmentDocId = instCloudId,
            updatedInstallment = installment.toCloud(uid, txCloudId),
            newTxDocId = txCloudId,
            newTx = tx.toCloud(uid),
            balanceDelta = balanceDelta,
            fallbackDisplayName = prefs.userName,
            fallbackEmail = currentUserEmailProvider(),
            fallbackBankName = prefs.bankName
        )
    }

    suspend fun pushMarkGoalBoughtWithBalanceAtomic(
        goal: SavingsGoalEntity,
        tx: TransactionEntity,
        balanceDelta: Double
    ) {
        val uid = remote.currentSignedInUidOrNull() ?: return
        val prefs = prefsRepo.getPrefsOnce()
        val goalCloudId = goal.cloudId.ifBlank { generateGoalCloudId() }
        val txCloudId = tx.cloudId.ifBlank { generateTransactionCloudId() }
        remote.markGoalBoughtWithBalanceAtomic(
            goalDocId = goalCloudId,
            updatedGoal = goal.toCloud(uid),
            newTxDocId = txCloudId,
            newTx = tx.toCloud(uid),
            balanceDelta = balanceDelta,
            fallbackDisplayName = prefs.userName,
            fallbackEmail = currentUserEmailProvider(),
            fallbackBankName = prefs.bankName
        )
    }

    suspend fun deleteAllUserCloudData(): Result<Unit> =
        remote.deleteAllUserDataForAccountDeletion()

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
