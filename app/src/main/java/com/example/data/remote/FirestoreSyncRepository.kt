package com.example.data.remote

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirestoreSyncRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    fun currentSignedInUidOrNull(): String? = auth.currentUser?.uid?.takeIf { it.isNotBlank() }

    // --- Real-time Observations ---

    fun observeProfile(userId: String): Flow<CloudUserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            userDoc(userId).snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(CloudUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error -> unwrapAndLogListenerError(error, userId, OperationType.GET, path) }
        )
    }

    fun observeTransactions(userId: String): Flow<List<CloudTransaction>> = flow {
        val path = "users/$userId/transactions"
        emitAll(
            userDoc(userId).collection("transactions").snapshots()
                .map { snap -> snap.toObjects(CloudTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error -> unwrapAndLogListenerError(error, userId, OperationType.LIST, path) }
        )
    }

    fun observeGoals(userId: String): Flow<List<CloudGoal>> = flow {
        val path = "users/$userId/goals"
        emitAll(
            userDoc(userId).collection("goals").snapshots()
                .map { snap -> snap.toObjects(CloudGoal::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error -> unwrapAndLogListenerError(error, userId, OperationType.LIST, path) }
        )
    }

    fun observeCategories(userId: String): Flow<List<CloudCategory>> = flow {
        val path = "users/$userId/categories"
        emitAll(
            userDoc(userId).collection("categories").snapshots()
                .map { snap -> snap.toObjects(CloudCategory::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error -> unwrapAndLogListenerError(error, userId, OperationType.LIST, path) }
        )
    }

    fun observeInstallments(userId: String): Flow<List<CloudInstallment>> = flow {
        val path = "users/$userId/installments"
        emitAll(
            userDoc(userId).collection("installments").snapshots()
                .map { snap -> snap.toObjects(CloudInstallment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error -> unwrapAndLogListenerError(error, userId, OperationType.LIST, path) }
        )
    }

    private fun unwrapAndLogListenerError(
        error: Throwable,
        expectedUid: String,
        operationType: OperationType,
        path: String
    ): Nothing {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }

    // --- One-Shot Reads ---

    suspend fun getProfile(): Result<CloudUserProfile?> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid)
            path = docRef.path
            val snap = docRef.get().await()
            val profile = if (snap.exists()) {
                snap.toObject(CloudUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } else null
            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun fetchAllTransactions(): Result<List<CloudTransaction>> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/transactions"
        return try {
            val uid = requireUserId()
            path = "users/$uid/transactions"
            val snap = userDoc(uid).collection("transactions").get().await()
            Result.success(
                snap.toObjects(CloudTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun fetchAllGoals(): Result<List<CloudGoal>> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/goals"
        return try {
            val uid = requireUserId()
            path = "users/$uid/goals"
            val snap = userDoc(uid).collection("goals").get().await()
            Result.success(
                snap.toObjects(CloudGoal::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun fetchAllCategories(): Result<List<CloudCategory>> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/categories"
        return try {
            val uid = requireUserId()
            path = "users/$uid/categories"
            val snap = userDoc(uid).collection("categories").get().await()
            Result.success(
                snap.toObjects(CloudCategory::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun fetchAllInstallments(): Result<List<CloudInstallment>> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/installments"
        return try {
            val uid = requireUserId()
            path = "users/$uid/installments"
            val snap = userDoc(uid).collection("installments").get().await()
            Result.success(
                snap.toObjects(CloudInstallment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    // --- Upsert & Delete Mutations (All preserving immutable createdAt/userId) ---

    suspend fun upsertProfile(profile: CloudUserProfile): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid)
            path = docRef.path
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(profile.toUpdateMap()).await()
            } else {
                docRef.set(profile.toCreateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertTransaction(docId: String, tx: CloudTransaction): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/transactions/$docId"
        return try {
            val uid = requireUserId()
            val safeId = sanitizeValidFirestoreId(docId, "tx")
            val docRef = userDoc(uid).collection("transactions").document(safeId)
            path = docRef.path
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(tx.toUpdateMap()).await()
            } else {
                docRef.set(tx.toCreateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTransaction(docId: String): Result<Unit> =
        deleteSubDoc("transactions", docId)

    suspend fun upsertGoal(docId: String, goal: CloudGoal): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/goals/$docId"
        return try {
            val uid = requireUserId()
            val safeId = sanitizeValidFirestoreId(docId, "goal")
            val docRef = userDoc(uid).collection("goals").document(safeId)
            path = docRef.path
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(goal.toUpdateMap()).await()
            } else {
                docRef.set(goal.toCreateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteGoal(docId: String): Result<Unit> =
        deleteSubDoc("goals", docId)

    suspend fun upsertCategory(docId: String, category: CloudCategory): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/categories/$docId"
        return try {
            val uid = requireUserId()
            val safeId = sanitizeValidFirestoreId(docId, "cat")
            val docRef = userDoc(uid).collection("categories").document(safeId)
            path = docRef.path
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(category.toUpdateMap()).await()
            } else {
                docRef.set(category.toCreateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCategory(docId: String): Result<Unit> =
        deleteSubDoc("categories", docId)

    suspend fun upsertInstallment(docId: String, installment: CloudInstallment): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/installments/$docId"
        return try {
            val uid = requireUserId()
            val safeId = sanitizeValidFirestoreId(docId, "inst")
            val docRef = userDoc(uid).collection("installments").document(safeId)
            path = docRef.path
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(installment.toUpdateMap()).await()
            } else {
                docRef.set(installment.toCreateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteInstallment(docId: String): Result<Unit> =
        deleteSubDoc("installments", docId)

    // --- Atomic Balance-Updating Mutations (prevent app + MCP race conditions) ---

    suspend fun upsertTransactionWithBalanceAtomic(
        docId: String,
        tx: CloudTransaction,
        balanceDelta: Double,
        fallbackDisplayName: String,
        fallbackEmail: String,
        fallbackBankName: String
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/transactions/$docId"
        return try {
            val uid = requireUserId()
            val safeId = sanitizeValidFirestoreId(docId, "tx")
            val userRef = userDoc(uid)
            val txRef = userRef.collection("transactions").document(safeId)
            path = txRef.path

            db.runTransaction { txn ->
                val txSnap = txn.get(txRef)
                val profileSnap = if (balanceDelta != 0.0) txn.get(userRef) else null

                if (txSnap.exists()) {
                    txn.update(txRef, tx.toUpdateMap())
                } else {
                    txn.set(txRef, tx.toCreateMap(uid))
                }

                if (balanceDelta != 0.0 && profileSnap != null) {
                    applyBalanceDeltaInTransaction(
                        txn = txn,
                        userRef = userRef,
                        profileSnap = profileSnap,
                        uid = uid,
                        balanceDelta = balanceDelta,
                        fallbackDisplayName = fallbackDisplayName,
                        fallbackEmail = fallbackEmail,
                        fallbackBankName = fallbackBankName
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTransactionWithBalanceAtomic(
        docId: String,
        balanceDelta: Double
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/transactions/$docId"
        return try {
            val uid = requireUserId()
            if (docId.isBlank()) return Result.success(Unit)
            val safeId = sanitizeValidFirestoreId(docId, "tx")
            val userRef = userDoc(uid)
            val txRef = userRef.collection("transactions").document(safeId)
            path = txRef.path

            db.runTransaction { txn ->
                val profileSnap = if (balanceDelta != 0.0) txn.get(userRef) else null
                txn.delete(txRef)
                if (balanceDelta != 0.0 && profileSnap != null && profileSnap.exists()) {
                    val current = (profileSnap.get("bankBalance") as? Number)?.toDouble() ?: 0.0
                    val updated = (current + balanceDelta).coerceIn(0.0, 1_000_000_000.0)
                    txn.update(
                        userRef,
                        mapOf(
                            "bankBalance" to updated,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveBnplPurchaseWithBalanceAtomic(
        firstTxDocId: String,
        firstTx: CloudTransaction,
        installments: List<Pair<String, CloudInstallment>>,
        balanceDelta: Double,
        fallbackDisplayName: String,
        fallbackEmail: String,
        fallbackBankName: String
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/installments"
        return try {
            val uid = requireUserId()
            val userRef = userDoc(uid)
            val txRef = userRef.collection("transactions").document(sanitizeValidFirestoreId(firstTxDocId, "tx"))
            path = txRef.path

            db.runTransaction { txn ->
                val profileSnap = if (balanceDelta != 0.0) txn.get(userRef) else null
                txn.set(txRef, firstTx.toCreateMap(uid))
                for ((instId, inst) in installments) {
                    val instRef = userRef.collection("installments").document(sanitizeValidFirestoreId(instId, "inst"))
                    txn.set(instRef, inst.toCreateMap(uid))
                }
                if (balanceDelta != 0.0 && profileSnap != null) {
                    applyBalanceDeltaInTransaction(
                        txn = txn,
                        userRef = userRef,
                        profileSnap = profileSnap,
                        uid = uid,
                        balanceDelta = balanceDelta,
                        fallbackDisplayName = fallbackDisplayName,
                        fallbackEmail = fallbackEmail,
                        fallbackBankName = fallbackBankName
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun markInstallmentPaidWithBalanceAtomic(
        installmentDocId: String,
        updatedInstallment: CloudInstallment,
        newTxDocId: String,
        newTx: CloudTransaction,
        balanceDelta: Double,
        fallbackDisplayName: String,
        fallbackEmail: String,
        fallbackBankName: String
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/installments/$installmentDocId"
        return try {
            val uid = requireUserId()
            val userRef = userDoc(uid)
            val instRef = userRef.collection("installments").document(sanitizeValidFirestoreId(installmentDocId, "inst"))
            val txRef = userRef.collection("transactions").document(sanitizeValidFirestoreId(newTxDocId, "tx"))
            path = instRef.path

            db.runTransaction { txn ->
                val instSnap = txn.get(instRef)
                val profileSnap = if (balanceDelta != 0.0) txn.get(userRef) else null
                txn.set(txRef, newTx.toCreateMap(uid))
                if (instSnap.exists()) {
                    txn.update(instRef, updatedInstallment.toUpdateMap())
                } else {
                    txn.set(instRef, updatedInstallment.toCreateMap(uid))
                }
                if (balanceDelta != 0.0 && profileSnap != null) {
                    applyBalanceDeltaInTransaction(
                        txn = txn,
                        userRef = userRef,
                        profileSnap = profileSnap,
                        uid = uid,
                        balanceDelta = balanceDelta,
                        fallbackDisplayName = fallbackDisplayName,
                        fallbackEmail = fallbackEmail,
                        fallbackBankName = fallbackBankName
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun markGoalBoughtWithBalanceAtomic(
        goalDocId: String,
        updatedGoal: CloudGoal,
        newTxDocId: String,
        newTx: CloudTransaction,
        balanceDelta: Double,
        fallbackDisplayName: String,
        fallbackEmail: String,
        fallbackBankName: String
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/goals/$goalDocId"
        return try {
            val uid = requireUserId()
            val userRef = userDoc(uid)
            val goalRef = userRef.collection("goals").document(sanitizeValidFirestoreId(goalDocId, "goal"))
            val txRef = userRef.collection("transactions").document(sanitizeValidFirestoreId(newTxDocId, "tx"))
            path = goalRef.path

            db.runTransaction { txn ->
                val goalSnap = txn.get(goalRef)
                val profileSnap = if (balanceDelta != 0.0) txn.get(userRef) else null
                txn.set(txRef, newTx.toCreateMap(uid))
                if (goalSnap.exists()) {
                    txn.update(goalRef, updatedGoal.toUpdateMap())
                } else {
                    txn.set(goalRef, updatedGoal.toCreateMap(uid))
                }
                if (balanceDelta != 0.0 && profileSnap != null) {
                    applyBalanceDeltaInTransaction(
                        txn = txn,
                        userRef = userRef,
                        profileSnap = profileSnap,
                        uid = uid,
                        balanceDelta = balanceDelta,
                        fallbackDisplayName = fallbackDisplayName,
                        fallbackEmail = fallbackEmail,
                        fallbackBankName = fallbackBankName
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private fun applyBalanceDeltaInTransaction(
        txn: com.google.firebase.firestore.Transaction,
        userRef: com.google.firebase.firestore.DocumentReference,
        profileSnap: DocumentSnapshot,
        uid: String,
        balanceDelta: Double,
        fallbackDisplayName: String,
        fallbackEmail: String,
        fallbackBankName: String
    ) {
        if (profileSnap.exists()) {
            val current = (profileSnap.get("bankBalance") as? Number)?.toDouble() ?: 0.0
            val updated = (current + balanceDelta).coerceIn(0.0, 1_000_000_000.0)
            txn.update(
                userRef,
                mapOf(
                    "bankBalance" to updated,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        } else {
            val initial = balanceDelta.coerceIn(0.0, 1_000_000_000.0)
            val newProfile = CloudUserProfile(
                userId = uid,
                displayName = fallbackDisplayName,
                email = fallbackEmail,
                bankName = fallbackBankName,
                bankBalance = initial,
                monthlySalaryBudget = 0.0
            )
            txn.set(userRef, newProfile.toCreateMap(uid))
        }
    }

    suspend fun deleteAllUserDataForAccountDeletion(): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val userRef = userDoc(uid)
            for (sub in listOf("transactions", "goals", "installments", "categories")) {
                path = "users/$uid/$sub"
                while (true) {
                    val snap = userRef.collection(sub).limit(400).get().await()
                    if (snap.isEmpty) break
                    val batch = db.batch()
                    for (doc in snap.documents) {
                        batch.delete(doc.reference)
                    }
                    batch.commit().await()
                    if (snap.size() < 400) break
                }
            }
            path = userRef.path
            userRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private suspend fun deleteSubDoc(collectionName: String, docId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/$collectionName/$docId"
        return try {
            val uid = requireUserId()
            if (docId.isBlank()) return Result.success(Unit)
            val safeId = sanitizeValidFirestoreId(docId, collectionName)
            val docRef = userDoc(uid).collection(collectionName).document(safeId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
