package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.data.local.BudgetBucket
import com.example.data.local.CapturedTransactionEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.FinanceDao
import com.example.data.local.InstallmentEntity
import com.example.data.local.SavingsGoalEntity
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.preferences.UserPrefs
import com.example.data.remote.CloudSyncCoordinator
import com.example.data.remote.CloudSyncState
import com.example.ui.theme.ThemeMode
import com.example.util.BackupPayload
import com.example.util.BankNotificationParser
import com.example.util.BnplCalculator
import com.example.util.ImageStorageHelper
import com.example.util.LkrFormatter
import com.example.widget.refreshPocketwiseWidgets
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.UUID
import kotlin.math.abs

class FinanceRepository(
    private val dao: FinanceDao,
    private val prefsRepo: UserPreferencesRepository,
    private val appContext: Context? = null,
    private val syncCoordinator: CloudSyncCoordinator? = null
) {
    val syncState: StateFlow<CloudSyncState> =
        syncCoordinator?.syncState ?: MutableStateFlow(CloudSyncState.Idle)

    suspend fun syncAllNow(): Result<Unit> =
        syncCoordinator?.syncAllNow() ?: Result.success(Unit)
    val transactions: Flow<List<TransactionEntity>> = dao.observeTransactions()
    val goals: Flow<List<SavingsGoalEntity>> = dao.observeGoals()
    val categories: Flow<List<CategoryEntity>> = dao.observeCategories()
    val capturedTransactions: Flow<List<CapturedTransactionEntity>> = dao.observeCapturedTransactions()
    val installments: Flow<List<InstallmentEntity>> = dao.observeInstallments()
    val pendingInstallments: Flow<List<InstallmentEntity>> = dao.observePendingInstallments()
    val userPrefs: Flow<UserPrefs> = prefsRepo.userPrefs

    suspend fun ensureDefaultCategories() {
        val existingCategories = dao.getAllCategoriesOnce()
        if (existingCategories.isEmpty()) {
            dao.insertCategories(defaultCategories())
        }
    }

    private suspend fun refreshWidget() {
        val ctx = appContext ?: return
        refreshPocketwiseWidgets(ctx)
    }

    suspend fun setBankBalance(amount: Double, bankName: String? = null) {
        prefsRepo.setBankBalance(amount.coerceAtLeast(0.0), bankName)
        syncCoordinator?.pushProfile()
        refreshWidget()
    }

    suspend fun setUserProfile(userName: String, bankName: String) {
        prefsRepo.setUserProfile(userName, bankName)
        syncCoordinator?.pushProfile()
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        prefsRepo.setThemeMode(mode)
    }

    suspend fun setMonthlySalaryBudget(amount: Double) {
        prefsRepo.setMonthlySalaryBudget(amount)
        syncCoordinator?.pushProfile()
        refreshWidget()
    }

    suspend fun setAutoCaptureEnabled(enabled: Boolean) {
        prefsRepo.setAutoCaptureEnabled(enabled)
    }

    suspend fun setAutoCaptureAutoSave(autoSave: Boolean) {
        prefsRepo.setAutoCaptureAutoSave(autoSave)
    }

    suspend fun setAutoCaptureSources(sms: Boolean, banks: Boolean, wallets: Boolean) {
        prefsRepo.setAutoCaptureSources(sms, banks, wallets)
    }

    suspend fun approveCaptured(item: CapturedTransactionEntity) {
        if (item.type == TransactionType.EXPENSE && BnplCalculator.isBnplMethod(item.paymentMethod)) {
            val matched = dao.getPendingInstallmentsOnce().firstOrNull { pending ->
                pending.provider.equals(item.paymentMethod, ignoreCase = true) &&
                    abs(pending.amount - item.amount) <= 1.0
            }
            if (matched != null) {
                markInstallmentPaid(matched, paidTimestamp = item.timestamp)
                dao.deleteCapturedById(item.id)
                return
            }
        }
        saveTransaction(
            TransactionEntity(
                title = item.title,
                amount = item.amount,
                type = item.type,
                categoryName = item.suggestedCategory,
                paymentMethod = item.paymentMethod,
                timestamp = item.timestamp,
                notes = "Auto-captured from ${item.sourceLabel}"
            )
        )
        dao.deleteCapturedById(item.id)
    }

    suspend fun saveBnplPurchase(
        title: String,
        baseAmount: Double,
        feeAmount: Double,
        categoryName: String,
        provider: String,
        timestamp: Long,
        receiptImageUri: String? = null,
        notes: String = ""
    ) {
        val split = BnplCalculator.splitIntoThree(baseAmount, feeAmount)
        val planId = UUID.randomUUID().toString()
        val feeNote = if (split.feeAmount > 0.0) {
            " · incl. ${LkrFormatter.format(split.feeAmount)} fee"
        } else {
            ""
        }
        val combinedNotes = buildString {
            append("$provider 3-part plan (Total ${LkrFormatter.format(split.totalAmount)}$feeNote)")
            if (notes.isNotBlank()) {
                append("\n")
                append(notes.trim())
            }
        }

        val firstTxCloudId = syncCoordinator?.generateTransactionCloudId() ?: "tx_${UUID.randomUUID()}"
        val firstTx = TransactionEntity(
            title = "$title (1/3)",
            amount = split.firstInstallment,
            type = TransactionType.EXPENSE,
            categoryName = categoryName,
            paymentMethod = provider,
            timestamp = timestamp,
            receiptImageUri = receiptImageUri,
            notes = combinedNotes,
            cloudId = firstTxCloudId
        )
        val firstTxId = dao.insertTransaction(firstTx)
        val delta = bankBalanceEffect(firstTx)
        if (delta != 0.0) {
            prefsRepo.adjustBankBalance(delta)
        }

        val firstInstallment = InstallmentEntity(
            planId = planId,
            provider = provider,
            title = title,
            categoryName = categoryName,
            installmentNumber = 1,
            totalInstallments = 3,
            amount = split.firstInstallment,
            totalPurchaseAmount = split.totalAmount,
            feeAmount = split.feeAmount,
            dueDateMillis = timestamp,
            isPaid = true,
            paidAtMillis = timestamp,
            linkedTransactionId = firstTxId,
            notes = combinedNotes,
            cloudId = syncCoordinator?.generateInstallmentCloudId() ?: "inst_${UUID.randomUUID()}"
        )
        val secondInstallment = InstallmentEntity(
            planId = planId,
            provider = provider,
            title = title,
            categoryName = categoryName,
            installmentNumber = 2,
            totalInstallments = 3,
            amount = split.secondInstallment,
            totalPurchaseAmount = split.totalAmount,
            feeAmount = split.feeAmount,
            dueDateMillis = BnplCalculator.dueDatePlusDays(timestamp, BnplCalculator.DEFAULT_INTERVAL_DAYS),
            isPaid = false,
            notes = combinedNotes,
            cloudId = syncCoordinator?.generateInstallmentCloudId() ?: "inst_${UUID.randomUUID()}"
        )
        val thirdInstallment = InstallmentEntity(
            planId = planId,
            provider = provider,
            title = title,
            categoryName = categoryName,
            installmentNumber = 3,
            totalInstallments = 3,
            amount = split.thirdInstallment,
            totalPurchaseAmount = split.totalAmount,
            feeAmount = split.feeAmount,
            dueDateMillis = BnplCalculator.dueDatePlusDays(timestamp, BnplCalculator.DEFAULT_INTERVAL_DAYS * 2),
            isPaid = false,
            notes = combinedNotes,
            cloudId = syncCoordinator?.generateInstallmentCloudId() ?: "inst_${UUID.randomUUID()}"
        )
        dao.insertInstallments(listOf(firstInstallment, secondInstallment, thirdInstallment))
        syncCoordinator?.pushBnplPurchaseWithBalanceAtomic(
            firstTx = firstTx,
            installments = listOf(
                firstInstallment to firstTxCloudId,
                secondInstallment to null,
                thirdInstallment to null
            ),
            balanceDelta = delta
        )
        refreshWidget()
    }

    suspend fun markInstallmentPaid(
        installment: InstallmentEntity,
        paidTimestamp: Long = System.currentTimeMillis()
    ) {
        if (installment.isPaid) return
        val txCloudId = syncCoordinator?.generateTransactionCloudId() ?: "tx_${UUID.randomUUID()}"
        val tx = TransactionEntity(
            title = "${installment.title} (${installment.installmentNumber}/${installment.totalInstallments})",
            amount = installment.amount,
            type = TransactionType.EXPENSE,
            categoryName = installment.categoryName,
            paymentMethod = installment.provider,
            timestamp = paidTimestamp,
            notes = installment.notes.ifBlank {
                "${installment.provider} installment ${installment.installmentNumber}/${installment.totalInstallments}"
            },
            cloudId = txCloudId
        )
        val txId = dao.insertTransaction(tx)
        val delta = bankBalanceEffect(tx)
        if (delta != 0.0) {
            prefsRepo.adjustBankBalance(delta)
        }
        val updatedInstallment = installment.copy(
            isPaid = true,
            paidAtMillis = paidTimestamp,
            linkedTransactionId = txId,
            cloudId = installment.cloudId.ifBlank {
                syncCoordinator?.generateInstallmentCloudId() ?: "inst_${UUID.randomUUID()}"
            }
        )
        dao.updateInstallment(updatedInstallment)
        syncCoordinator?.pushMarkInstallmentPaidWithBalanceAtomic(
            installment = updatedInstallment,
            tx = tx,
            balanceDelta = delta
        )
        refreshWidget()
    }

    suspend fun deleteInstallment(installment: InstallmentEntity) {
        dao.deleteInstallmentById(installment.id)
        syncCoordinator?.deleteInstallment(installment.cloudId)
    }

    suspend fun approveAllCaptured(items: List<CapturedTransactionEntity>) {
        items.forEach { approveCaptured(it) }
    }

    suspend fun dismissCaptured(id: Long) {
        dao.deleteCapturedById(id)
    }

    suspend fun clearAllCaptured() {
        dao.clearCapturedTransactions()
    }

    suspend fun testAndQueueAlert(sampleText: String, sourceTitle: String): Result<CapturedTransactionEntity> {
        val cats = dao.getAllCategoriesOnce().map { it.name }
        val parsed = BankNotificationParser.parse(
            packageName = "com.google.android.apps.messaging",
            notificationTitle = sourceTitle,
            notificationText = sampleText,
            timestamp = System.currentTimeMillis(),
            availableCategories = cats.ifEmpty {
                listOf("Food", "Salary", "Transport", "Bills", "Shopping", "Health", "Entertainment", "Other")
            },
            allowSms = true,
            allowBanks = true,
            allowWallets = true
        ) ?: return Result.failure(
            IllegalArgumentException("No valid LKR transaction found (OTPs, promos, and declined alerts are ignored).")
        )
        val entity = parsed.toEntity()
        val insertedId = dao.insertCapturedTransaction(entity)
        return if (insertedId == -1L) {
            Result.failure(IllegalStateException("This alert is already in your review queue."))
        } else {
            Result.success(entity.copy(id = insertedId))
        }
    }

    suspend fun saveTransaction(transaction: TransactionEntity) {
        if (transaction.id == 0L) {
            val withCloudId = transaction.copy(
                cloudId = transaction.cloudId.ifBlank {
                    syncCoordinator?.generateTransactionCloudId() ?: "tx_${UUID.randomUUID()}"
                }
            )
            dao.insertTransaction(withCloudId)
            val delta = bankBalanceEffect(withCloudId)
            if (delta != 0.0) {
                prefsRepo.adjustBankBalance(delta)
            }
            syncCoordinator?.pushTransactionWithBalanceAtomic(withCloudId, delta)
        } else {
            val previous = dao.getTransactionById(transaction.id)
            val withCloudId = transaction.copy(
                cloudId = transaction.cloudId.ifBlank {
                    previous?.cloudId?.takeIf { it.isNotBlank() }
                        ?: syncCoordinator?.generateTransactionCloudId()
                        ?: "tx_${UUID.randomUUID()}"
                }
            )
            dao.updateTransaction(withCloudId)
            val netDelta = if (previous != null) {
                bankBalanceEffect(withCloudId) - bankBalanceEffect(previous)
            } else 0.0
            if (previous != null) {
                if (netDelta != 0.0) {
                    prefsRepo.adjustBankBalance(netDelta)
                }
                val prevUri = previous.receiptImageUri
                if (appContext != null && !prevUri.isNullOrBlank() && prevUri != withCloudId.receiptImageUri) {
                    if (dao.countTransactionsUsingReceipt(prevUri, withCloudId.id) == 0) {
                        ImageStorageHelper.deleteOwnedImage(appContext, prevUri)
                    }
                }
            }
            syncCoordinator?.pushTransactionWithBalanceAtomic(withCloudId, netDelta)
        }
        refreshWidget()
    }

    suspend fun deleteTransaction(transaction: TransactionEntity) {
        dao.deleteTransactionById(transaction.id)
        val revertDelta = -bankBalanceEffect(transaction)
        if (revertDelta != 0.0) {
            prefsRepo.adjustBankBalance(revertDelta)
        }
        syncCoordinator?.deleteTransactionWithBalanceAtomic(transaction.cloudId, revertDelta)
        refreshWidget()
    }

    suspend fun restoreDeletedTransaction(transaction: TransactionEntity) {
        val restored = transaction.copy(
            id = 0L,
            cloudId = transaction.cloudId.ifBlank {
                syncCoordinator?.generateTransactionCloudId() ?: "tx_${UUID.randomUUID()}"
            }
        )
        dao.insertTransaction(restored)
        val applyDelta = bankBalanceEffect(restored)
        if (applyDelta != 0.0) {
            prefsRepo.adjustBankBalance(applyDelta)
        }
        syncCoordinator?.pushTransactionWithBalanceAtomic(restored, applyDelta)
        refreshWidget()
    }

    suspend fun saveGoal(goal: SavingsGoalEntity) {
        if (goal.id == 0L) {
            val withCloudId = goal.copy(
                cloudId = goal.cloudId.ifBlank {
                    syncCoordinator?.generateGoalCloudId() ?: "goal_${UUID.randomUUID()}"
                }
            )
            dao.insertGoal(withCloudId)
            syncCoordinator?.pushGoal(withCloudId)
        } else {
            val previous = dao.getGoalById(goal.id)
            val withCloudId = goal.copy(
                cloudId = goal.cloudId.ifBlank {
                    previous?.cloudId?.takeIf { it.isNotBlank() }
                        ?: syncCoordinator?.generateGoalCloudId()
                        ?: "goal_${UUID.randomUUID()}"
                }
            )
            dao.updateGoal(withCloudId)
            val prevUri = previous?.imageUri
            if (appContext != null && !prevUri.isNullOrBlank() && prevUri != withCloudId.imageUri) {
                if (dao.countGoalsUsingImage(prevUri, withCloudId.id) == 0) {
                    ImageStorageHelper.deleteOwnedImage(appContext, prevUri)
                }
            }
            syncCoordinator?.pushGoal(withCloudId)
        }
    }

    suspend fun allocateToGoal(goal: SavingsGoalEntity, addedAmount: Double) {
        val updated = goal.copy(
            allocatedAmount = (goal.allocatedAmount + addedAmount).coerceAtLeast(0.0).coerceAtMost(goal.targetAmount),
            cloudId = goal.cloudId.ifBlank {
                syncCoordinator?.generateGoalCloudId() ?: "goal_${UUID.randomUUID()}"
            }
        )
        dao.updateGoal(updated)
        syncCoordinator?.pushGoal(updated)
    }

    suspend fun markGoalBought(goal: SavingsGoalEntity) {
        val updatedGoal = goal.copy(
            isPurchased = true,
            allocatedAmount = goal.targetAmount,
            cloudId = goal.cloudId.ifBlank {
                syncCoordinator?.generateGoalCloudId() ?: "goal_${UUID.randomUUID()}"
            }
        )
        dao.updateGoal(updatedGoal)
        val tx = TransactionEntity(
            title = "Purchased: ${goal.name}",
            amount = goal.targetAmount,
            type = TransactionType.EXPENSE,
            categoryName = "Shopping",
            paymentMethod = "Debit Card",
            timestamp = System.currentTimeMillis(),
            notes = goal.notes,
            cloudId = syncCoordinator?.generateTransactionCloudId() ?: "tx_${UUID.randomUUID()}"
        )
        dao.insertTransaction(tx)
        prefsRepo.adjustBankBalance(-goal.targetAmount)
        syncCoordinator?.pushMarkGoalBoughtWithBalanceAtomic(
            goal = updatedGoal,
            tx = tx,
            balanceDelta = -goal.targetAmount
        )
        refreshWidget()
    }

    suspend fun deleteGoal(goalId: Long) {
        val existing = dao.getGoalById(goalId)
        dao.deleteGoalById(goalId)
        val uri = existing?.imageUri
        if (appContext != null && !uri.isNullOrBlank()) {
            if (dao.countGoalsUsingImage(uri, goalId) == 0) {
                ImageStorageHelper.deleteOwnedImage(appContext, uri)
            }
        }
        if (existing != null) {
            syncCoordinator?.deleteGoal(existing.cloudId)
        }
    }

    suspend fun migrateUnpersistedImages() {
        val ctx = appContext ?: return
        dao.getAllGoalsOnce().forEach { goal ->
            val rawUri = goal.imageUri ?: return@forEach
            val persisted = when {
                rawUri.startsWith("content://") -> ImageStorageHelper.persistPickedImage(
                    context = ctx,
                    sourceUri = Uri.parse(rawUri),
                    subdirectory = ImageStorageHelper.GOAL_IMAGES_DIR
                )
                rawUri.startsWith("http://", ignoreCase = true) ||
                    rawUri.startsWith("https://", ignoreCase = true) -> ImageStorageHelper.persistImageFromUrl(
                    context = ctx,
                    urlString = rawUri,
                    subdirectory = ImageStorageHelper.GOAL_IMAGES_DIR
                )
                else -> null
            }
            if (!persisted.isNullOrBlank() && persisted != rawUri) {
                dao.updateGoal(goal.copy(imageUri = persisted))
            }
        }

        dao.getAllTransactionsOnce().forEach { tx ->
            val rawUri = tx.receiptImageUri ?: return@forEach
            val persisted = when {
                rawUri.startsWith("content://") -> ImageStorageHelper.persistPickedImage(
                    context = ctx,
                    sourceUri = Uri.parse(rawUri),
                    subdirectory = ImageStorageHelper.RECEIPT_IMAGES_DIR
                )
                rawUri.startsWith("http://", ignoreCase = true) ||
                    rawUri.startsWith("https://", ignoreCase = true) -> ImageStorageHelper.persistImageFromUrl(
                    context = ctx,
                    urlString = rawUri,
                    subdirectory = ImageStorageHelper.RECEIPT_IMAGES_DIR
                )
                else -> null
            }
            if (!persisted.isNullOrBlank() && persisted != rawUri) {
                dao.updateTransaction(tx.copy(receiptImageUri = persisted))
            }
        }
    }

    suspend fun addCategory(
        name: String,
        iconKey: String,
        colorHex: Long,
        budgetBucket: BudgetBucket = BudgetBucket.NEEDS
    ) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val category = CategoryEntity(
            name = trimmed,
            iconKey = iconKey,
            colorHex = colorHex,
            isDefault = false,
            budgetBucket = budgetBucket,
            cloudId = syncCoordinator?.categoryCloudIdFor(trimmed) ?: ""
        )
        dao.insertCategory(category)
        syncCoordinator?.pushCategory(category)
    }

    suspend fun updateCategoryBucket(categoryId: Long, bucket: BudgetBucket) {
        dao.updateCategoryBucket(categoryId, bucket)
        val updated = dao.getCategoryById(categoryId)
        if (updated != null) {
            syncCoordinator?.pushCategory(updated)
        }
    }

    suspend fun deleteCategory(categoryId: Long) {
        val existing = dao.getCategoryById(categoryId)
        dao.deleteCustomCategoryById(categoryId)
        if (existing != null && !existing.isDefault) {
            syncCoordinator?.deleteCategory(existing.cloudId)
        }
    }

    suspend fun getSnapshotData(): Triple<List<TransactionEntity>, List<SavingsGoalEntity>, List<CategoryEntity>> {
        return Triple(
            dao.getAllTransactionsOnce(),
            dao.getAllGoalsOnce(),
            dao.getAllCategoriesOnce()
        )
    }

    suspend fun restoreFromBackup(payload: BackupPayload) {
        dao.clearTransactions()
        dao.clearGoals()
        dao.clearCategories()
        if (payload.categories.isNotEmpty()) {
            dao.insertCategories(payload.categories)
        } else {
            dao.insertCategories(defaultCategories())
        }
        dao.insertTransactions(payload.transactions)
        dao.insertGoals(payload.goals)
        prefsRepo.setBankBalance(payload.bankBalance, payload.bankName)
        prefsRepo.setUserProfile(payload.userName, payload.bankName)
        prefsRepo.setMonthlySalaryBudget(payload.monthlySalaryBudget)
        migrateUnpersistedImages()
        syncCoordinator?.pushBackupRestore()
        refreshWidget()
    }

    suspend fun clearAllLocalData() {
        dao.clearTransactions()
        dao.clearGoals()
        dao.clearInstallments()
        dao.clearCapturedTransactions()
        dao.clearCategories()
        prefsRepo.resetLocalProfile()
        refreshWidget()
    }

    suspend fun deleteAllUserCloudData(): Result<Unit> =
        syncCoordinator?.deleteAllUserCloudData() ?: Result.success(Unit)

    private fun defaultCategories(): List<CategoryEntity> = listOf(
        CategoryEntity(name = "Food", iconKey = "food", colorHex = 0xFF005048L, isDefault = true, budgetBucket = BudgetBucket.NEEDS),
        CategoryEntity(name = "Salary", iconKey = "salary", colorHex = 0xFF076D2EL, isDefault = true, budgetBucket = BudgetBucket.SAVINGS),
        CategoryEntity(name = "Transport", iconKey = "transport", colorHex = 0xFF076D2EL, isDefault = true, budgetBucket = BudgetBucket.NEEDS),
        CategoryEntity(name = "Bills", iconKey = "bills", colorHex = 0xFFB91919L, isDefault = true, budgetBucket = BudgetBucket.NEEDS),
        CategoryEntity(name = "Shopping", iconKey = "shopping", colorHex = 0xFF016A60L, isDefault = true, budgetBucket = BudgetBucket.WANTS),
        CategoryEntity(name = "Health", iconKey = "health", colorHex = 0xFF147434L, isDefault = true, budgetBucket = BudgetBucket.NEEDS),
        CategoryEntity(name = "Entertainment", iconKey = "entertainment", colorHex = 0xFF3E4947L, isDefault = true, budgetBucket = BudgetBucket.WANTS),
        CategoryEntity(name = "Other", iconKey = "other", colorHex = 0xFF6E7977L, isDefault = true, budgetBucket = BudgetBucket.WANTS)
    )

    companion object {
        internal fun bankBalanceEffect(transaction: TransactionEntity): Double {
            if (transaction.paymentMethod.equals("Cash", ignoreCase = true)) {
                return 0.0
            }
            return if (transaction.type == TransactionType.INCOME) {
                transaction.amount
            } else {
                -transaction.amount
            }
        }
    }
}
