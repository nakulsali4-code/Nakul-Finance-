package com.example.data

import android.content.Context
import android.util.Log
import com.example.R
import com.example.model.DebtEntry
import com.example.model.DebtStatus
import com.example.model.DebtType
import com.example.model.DefaultCategories
import com.example.model.FinanceCategory
import com.example.model.FinanceTransaction
import com.example.model.NoteEntry
import com.example.model.PaymentMode
import com.example.model.SavingsEntry
import com.example.model.SavingsTarget
import com.example.model.TaskEntry
import com.example.model.TaskPriority
import com.example.model.TransactionType
import com.google.android.gms.tasks.Task
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

class FinanceRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) { "User must be signed in with Google before accessing Firestore." }
        return uid
    }

    fun isUserAuthenticated(expectedUserId: String): Boolean =
        auth.currentUser?.uid == expectedUserId

    fun observeUserMatches(expectedUserId: String): Flow<Boolean> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser?.uid == expectedUserId)
        }
        trySend(auth.currentUser?.uid == expectedUserId)
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }.distinctUntilChanged()

    private suspend fun awaitWriteOfflineSafe(task: Task<*>) {
        // Firestore persists mutations to local disk cache immediately and syncs to the cloud
        // automatically once internet returns; bounding await lets offline saves finish instantly
        // without cancelling the underlying Firestore Task.
        withTimeoutOrNull(OFFLINE_WRITE_AWAIT_TIMEOUT_MS) {
            task.await()
        }
    }

    suspend fun ensureValidAuthToken(forceRefresh: Boolean = false): Boolean {
        val user = auth.currentUser ?: return false
        return try {
            val tokenResult = withTimeoutOrNull(AUTH_TOKEN_TIMEOUT_MS) {
                user.getIdToken(forceRefresh).await()
            }
            if (tokenResult != null) {
                true
            } else {
                // Offline or slow network: allow Firestore to serve cached session immediately
                withTimeoutOrNull(1_200L) { user.getIdToken(false).await() } != null
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("FinanceRepo", "Failed to fetch Firebase ID token (forceRefresh=$forceRefresh)", e)
            false
        }
    }

    fun observeTransactions(userId: String): Flow<List<FinanceTransaction>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Authenticated UID mismatch." }
        val path = "users/$uid/transactions"
        emitAll(
            db.collection("users").document(uid).collection("transactions")
                .orderBy("timestampMillis", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FinanceTransaction::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.timestampMillis }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeCategories(userId: String): Flow<List<FinanceCategory>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Authenticated UID mismatch." }
        val path = "users/$uid/categories"
        emitAll(
            db.collection("users").document(uid).collection("categories")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FinanceCategory::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(compareBy<FinanceCategory> { it.type }.thenBy { it.name })
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeSavingsTargets(userId: String): Flow<List<SavingsTarget>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Authenticated UID mismatch." }
        val path = "users/$uid/savingsTargets"
        emitAll(
            db.collection("users").document(uid).collection("savingsTargets")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SavingsTarget::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.yearMonth }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeSavingsEntries(userId: String): Flow<List<SavingsEntry>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Authenticated UID mismatch." }
        val path = "users/$uid/savingsEntries"
        emitAll(
            db.collection("users").document(uid).collection("savingsEntries")
                .orderBy("timestampMillis", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SavingsEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.timestampMillis }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeDebtEntries(userId: String): Flow<List<DebtEntry>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Authenticated UID mismatch." }
        val path = "users/$uid/debtEntries"
        emitAll(
            db.collection("users").document(uid).collection("debtEntries")
                .orderBy("timestampMillis", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        DebtEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.timestampMillis }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeNotes(userId: String): Flow<List<NoteEntry>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Authenticated UID mismatch." }
        val path = "users/$uid/notes"
        emitAll(
            db.collection("users").document(uid).collection("notes")
                .orderBy("updatedMillis", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        NoteEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareByDescending<NoteEntry> { it.pinned }
                            .thenBy { it.completed }
                            .thenByDescending { it.updatedMillis }
                    )
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeTasks(userId: String): Flow<List<TaskEntry>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Authenticated UID mismatch." }
        val path = "users/$uid/tasks"
        emitAll(
            db.collection("users").document(uid).collection("tasks")
                .orderBy("dueAtMillis", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        TaskEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareBy<TaskEntry> { it.completed }
                            .thenBy { it.dueAtMillis }
                    )
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    private fun logStreamErrorIfActive(
        error: Throwable,
        opType: OperationType,
        path: String,
        uid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, opType, path)
        }
    }

    suspend fun ensureDefaultCategoriesSeeded(userId: String): Result<Unit> {
        if (!isUserAuthenticated(userId)) {
            return Result.success(Unit)
        }
        val path = "users/$userId/categories"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Authenticated UID mismatch." }
            val collectionRef = db.collection("users").document(uid).collection("categories")
            val existing = withTimeoutOrNull(OFFLINE_READ_AWAIT_TIMEOUT_MS) {
                collectionRef.limit(1).get().await()
            } ?: return Result.failure(IllegalStateException("Offline: category seed deferred"))
            if (!existing.isEmpty) {
                val missingBatch = db.batch()
                var hasMissing = false
                DefaultCategories.debtSystemDefaults.forEach { seed ->
                    val docRef = collectionRef.document(seed.id)
                    val snap = withTimeoutOrNull(OFFLINE_READ_AWAIT_TIMEOUT_MS) {
                        docRef.get().await()
                    } ?: return Result.failure(IllegalStateException("Offline: category seed deferred"))
                    if (!snap.exists()) {
                        val payload = mapOf(
                            "userId" to uid,
                            "name" to seed.name,
                            "type" to seed.type.name,
                            "iconKey" to seed.iconKey,
                            "colorHex" to seed.colorHex,
                            "systemDefault" to true,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                        missingBatch.set(docRef, payload)
                        hasMissing = true
                    }
                }
                if (hasMissing) {
                    awaitWriteOfflineSafe(missingBatch.commit())
                }
                return Result.success(Unit)
            }
            val batch = db.batch()
            DefaultCategories.allDefaults.forEach { seed ->
                val docRef = collectionRef.document(seed.id)
                val payload = mapOf(
                    "userId" to uid,
                    "name" to seed.name,
                    "type" to seed.type.name,
                    "iconKey" to seed.iconKey,
                    "colorHex" to seed.colorHex,
                    "systemDefault" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(docRef, payload)
            }
            awaitWriteOfflineSafe(batch.commit())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun addTransaction(
        transactionCode: String,
        type: TransactionType,
        amountPaise: Long,
        categoryId: String,
        categoryName: String,
        paymentMode: PaymentMode,
        dateKey: String,
        timeText: String,
        timestampMillis: Long,
        remark: String
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/transactions"
        return try {
            val uid = requireUserId()
            val cleanCode = transactionCode.trim().take(40)
            val cleanCatId = categoryId.trim().take(128)
            val cleanCatName = categoryName.trim().take(60)
            val cleanRemark = remark.trim().take(300)
            require(cleanCode.length in 3..40) { "અમાન્ય વ્યવહાર ID" }
            require(amountPaise > 0L && amountPaise <= 1_000_000_000_000L) { "માન્ય રકમ દાખલ કરો" }
            require(cleanCatId.isNotEmpty() && cleanCatName.isNotEmpty()) { "કેટેગરી પસંદ કરો" }
            require(dateKey.matches(Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$"))) { "અમાન્ય તારીખ" }
            require(timeText.matches(Regex("^[0-9]{2}:[0-9]{2}$"))) { "અમાન્ય સમય" }
            require(timestampMillis > 0L) { "અમાન્ય સમયગાળો" }

            val docRef = db.collection("users").document(uid).collection("transactions").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "transactionCode" to cleanCode,
                "type" to type.name,
                "amountPaise" to amountPaise,
                "categoryId" to cleanCatId,
                "categoryName" to cleanCatName,
                "paymentMode" to paymentMode.name,
                "dateKey" to dateKey,
                "timeText" to timeText,
                "timestampMillis" to timestampMillis,
                "remark" to cleanRemark,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            awaitWriteOfflineSafe(docRef.set(payload))
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateTransaction(
        transactionId: String,
        type: TransactionType,
        amountPaise: Long,
        categoryId: String,
        categoryName: String,
        paymentMode: PaymentMode,
        dateKey: String,
        timeText: String,
        timestampMillis: Long,
        remark: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/transactions/$transactionId"
        return try {
            val uid = requireUserId()
            require(transactionId.isNotBlank()) { "અમાન્ય વ્યવહાર" }
            val cleanCatId = categoryId.trim().take(128)
            val cleanCatName = categoryName.trim().take(60)
            val cleanRemark = remark.trim().take(300)
            require(amountPaise > 0L && amountPaise <= 1_000_000_000_000L) { "માન્ય રકમ દાખલ કરો" }
            require(cleanCatId.isNotEmpty() && cleanCatName.isNotEmpty()) { "કેટેગરી પસંદ કરો" }
            require(dateKey.matches(Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$"))) { "અમાન્ય તારીખ" }
            require(timeText.matches(Regex("^[0-9]{2}:[0-9]{2}$"))) { "અમાન્ય સમય" }
            require(timestampMillis > 0L) { "અમાન્ય સમયગાળો" }

            val docRef = db.collection("users").document(uid)
                .collection("transactions").document(transactionId)
            docPath = docRef.path
            val updates = mapOf(
                "type" to type.name,
                "amountPaise" to amountPaise,
                "categoryId" to cleanCatId,
                "categoryName" to cleanCatName,
                "paymentMode" to paymentMode.name,
                "dateKey" to dateKey,
                "timeText" to timeText,
                "timestampMillis" to timestampMillis,
                "remark" to cleanRemark,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            awaitWriteOfflineSafe(docRef.update(updates))
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteTransaction(transactionId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/transactions/$transactionId"
        return try {
            val uid = requireUserId()
            require(transactionId.isNotBlank()) { "અમાન્ય વ્યવહાર ID" }
            val docRef = db.collection("users").document(uid)
                .collection("transactions").document(transactionId)
            docPath = docRef.path
            awaitWriteOfflineSafe(docRef.delete())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addCategory(
        name: String,
        type: TransactionType,
        iconKey: String,
        colorHex: Long
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/categories"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(50)
            val cleanIcon = iconKey.trim().ifEmpty { "other" }.take(40)
            require(cleanName.isNotEmpty()) { "કેટેગરીનું નામ દાખલ કરો" }

            val docRef = db.collection("users").document(uid).collection("categories").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "name" to cleanName,
                "type" to type.name,
                "iconKey" to cleanIcon,
                "colorHex" to colorHex,
                "systemDefault" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            awaitWriteOfflineSafe(docRef.set(payload))
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateCategory(
        categoryId: String,
        name: String,
        type: TransactionType,
        iconKey: String,
        colorHex: Long
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/categories/$categoryId"
        return try {
            val uid = requireUserId()
            require(categoryId.isNotBlank()) { "અમાન્ય કેટેગરી" }
            val cleanName = name.trim().take(50)
            val cleanIcon = iconKey.trim().ifEmpty { "other" }.take(40)
            require(cleanName.isNotEmpty()) { "કેટેગરીનું નામ દાખલ કરો" }

            val docRef = db.collection("users").document(uid)
                .collection("categories").document(categoryId)
            docPath = docRef.path
            awaitWriteOfflineSafe(
                docRef.update(
                    mapOf(
                        "name" to cleanName,
                        "type" to type.name,
                        "iconKey" to cleanIcon,
                        "colorHex" to colorHex,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCategory(categoryId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/categories/$categoryId"
        return try {
            val uid = requireUserId()
            require(categoryId.isNotBlank()) { "અમાન્ય કેટેગરી" }
            val docRef = db.collection("users").document(uid)
                .collection("categories").document(categoryId)
            docPath = docRef.path
            awaitWriteOfflineSafe(docRef.delete())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun setMonthlySavingsTarget(
        yearMonth: String,
        targetAmountPaise: Long,
        note: String,
        existsAlready: Boolean
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/savingsTargets/$yearMonth"
        return try {
            val uid = requireUserId()
            require(yearMonth.matches(Regex("^[0-9]{4}-[0-9]{2}$"))) { "અમાન્ય મહિનો" }
            require(targetAmountPaise in 0L..1_000_000_000_000L) { "માન્ય લક્ષ્ય રકમ દાખલ કરો" }
            val cleanNote = note.trim().take(200)

            val docRef = db.collection("users").document(uid)
                .collection("savingsTargets").document(yearMonth)
            docPath = docRef.path
            if (existsAlready) {
                awaitWriteOfflineSafe(
                    docRef.update(
                        mapOf(
                            "targetAmountPaise" to targetAmountPaise,
                            "note" to cleanNote,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                )
            } else {
                awaitWriteOfflineSafe(
                    docRef.set(
                        mapOf(
                            "userId" to uid,
                            "yearMonth" to yearMonth,
                            "targetAmountPaise" to targetAmountPaise,
                            "note" to cleanNote,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (existsAlready) OperationType.UPDATE else OperationType.CREATE,
                docPath
            )
            Result.failure(e)
        }
    }

    suspend fun addSavingsEntry(
        title: String,
        amountPaise: Long,
        dateKey: String,
        timestampMillis: Long,
        note: String
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/savingsEntries"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(60)
            val cleanNote = note.trim().take(200)
            require(cleanTitle.isNotEmpty()) { "બચતનું શીર્ષક દાખલ કરો" }
            require(amountPaise > 0L && amountPaise <= 1_000_000_000_000L) { "માન્ય રકમ દાખલ કરો" }
            require(dateKey.matches(Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$"))) { "અમાન્ય તારીખ" }
            require(timestampMillis > 0L) { "અમાન્ય સમય" }

            val docRef = db.collection("users").document(uid)
                .collection("savingsEntries").document()
            docPath = docRef.path
            awaitWriteOfflineSafe(
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "title" to cleanTitle,
                        "amountPaise" to amountPaise,
                        "dateKey" to dateKey,
                        "timestampMillis" to timestampMillis,
                        "note" to cleanNote,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            )
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSavingsEntry(entryId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/savingsEntries/$entryId"
        return try {
            val uid = requireUserId()
            require(entryId.isNotBlank()) { "અમાન્ય બચત ID" }
            val docRef = db.collection("users").document(uid)
                .collection("savingsEntries").document(entryId)
            docPath = docRef.path
            awaitWriteOfflineSafe(docRef.delete())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addDebtEntry(
        type: DebtType,
        personName: String,
        amountPaise: Long,
        paidPaise: Long,
        dateKey: String,
        dueDateKey: String,
        timestampMillis: Long,
        note: String
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/debtEntries"
        return try {
            val uid = requireUserId()
            val cleanPerson = personName.trim().take(60)
            val cleanDue = dueDateKey.trim()
            val cleanNote = note.trim().take(200)
            require(cleanPerson.isNotEmpty()) { "વ્યક્તિ અથવા પાર્ટીનું નામ દાખલ કરો" }
            require(amountPaise > 0L && amountPaise <= 1_000_000_000_000L) { "માન્ય રકમ દાખલ કરો" }
            require(paidPaise in 0L..amountPaise) { "ચૂકવેલી રકમ કુલ રકમથી વધુ ન હોઈ શકે" }
            require(dateKey.matches(Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$"))) { "અમાન્ય તારીખ" }
            require(cleanDue.isEmpty() || cleanDue.matches(Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$"))) {
                "અમાન્ય નિયત તારીખ"
            }
            require(timestampMillis > 0L) { "અમાન્ય સમય" }

            val status = if (paidPaise >= amountPaise) DebtStatus.SETTLED else DebtStatus.PENDING
            val docRef = db.collection("users").document(uid)
                .collection("debtEntries").document()
            docPath = docRef.path
            awaitWriteOfflineSafe(
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "type" to type.name,
                        "personName" to cleanPerson,
                        "amountPaise" to amountPaise,
                        "paidPaise" to paidPaise,
                        "status" to status.name,
                        "dateKey" to dateKey,
                        "dueDateKey" to cleanDue,
                        "timestampMillis" to timestampMillis,
                        "note" to cleanNote,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            )
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateDebtEntry(
        entryId: String,
        type: DebtType,
        personName: String,
        amountPaise: Long,
        paidPaise: Long,
        dateKey: String,
        dueDateKey: String,
        timestampMillis: Long,
        note: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/debtEntries/$entryId"
        return try {
            val uid = requireUserId()
            require(entryId.isNotBlank()) { "અમાન્ય એન્ટ્રી ID" }
            val cleanPerson = personName.trim().take(60)
            val cleanDue = dueDateKey.trim()
            val cleanNote = note.trim().take(200)
            require(cleanPerson.isNotEmpty()) { "વ્યક્તિ અથવા પાર્ટીનું નામ દાખલ કરો" }
            require(amountPaise > 0L && amountPaise <= 1_000_000_000_000L) { "માન્ય રકમ દાખલ કરો" }
            require(paidPaise in 0L..amountPaise) { "ચૂકવેલી રકમ કુલ રકમથી વધુ ન હોઈ શકે" }
            require(dateKey.matches(Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$"))) { "અમાન્ય તારીખ" }
            require(cleanDue.isEmpty() || cleanDue.matches(Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$"))) {
                "અમાન્ય નિયત તારીખ"
            }
            require(timestampMillis > 0L) { "અમાન્ય સમય" }

            val status = if (paidPaise >= amountPaise) DebtStatus.SETTLED else DebtStatus.PENDING
            val docRef = db.collection("users").document(uid)
                .collection("debtEntries").document(entryId)
            docPath = docRef.path
            awaitWriteOfflineSafe(
                docRef.update(
                    mapOf(
                        "type" to type.name,
                        "personName" to cleanPerson,
                        "amountPaise" to amountPaise,
                        "paidPaise" to paidPaise,
                        "status" to status.name,
                        "dateKey" to dateKey,
                        "dueDateKey" to cleanDue,
                        "timestampMillis" to timestampMillis,
                        "note" to cleanNote,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordDebtPayment(
        entryId: String,
        newPaidPaise: Long,
        totalAmountPaise: Long
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/debtEntries/$entryId"
        return try {
            val uid = requireUserId()
            require(entryId.isNotBlank()) { "અમાન્ય એન્ટ્રી ID" }
            require(totalAmountPaise > 0L) { "અમાન્ય કુલ રકમ" }
            val clampedPaid = newPaidPaise.coerceIn(0L, totalAmountPaise)
            val status = if (clampedPaid >= totalAmountPaise) DebtStatus.SETTLED else DebtStatus.PENDING

            val docRef = db.collection("users").document(uid)
                .collection("debtEntries").document(entryId)
            docPath = docRef.path
            awaitWriteOfflineSafe(
                docRef.update(
                    mapOf(
                        "paidPaise" to clampedPaid,
                        "status" to status.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteDebtEntry(entryId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/debtEntries/$entryId"
        return try {
            val uid = requireUserId()
            require(entryId.isNotBlank()) { "અમાન્ય એન્ટ્રી ID" }
            val docRef = db.collection("users").document(uid)
                .collection("debtEntries").document(entryId)
            docPath = docRef.path
            awaitWriteOfflineSafe(docRef.delete())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addNote(
        title: String,
        content: String,
        pinned: Boolean,
        completed: Boolean,
        reminderEnabled: Boolean,
        reminderAtMillis: Long,
        reminderDateKey: String,
        reminderTimeText: String,
        updatedMillis: Long
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/notes"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(100)
            val cleanContent = content.trim().take(2000)
            val cleanDate = if (reminderEnabled) reminderDateKey.trim() else ""
            val cleanTime = if (reminderEnabled) reminderTimeText.trim() else ""
            val cleanReminderMillis = if (reminderEnabled) reminderAtMillis.coerceAtLeast(0L) else 0L

            require(cleanTitle.isNotEmpty()) { "નોંધનું શીર્ષક દાખલ કરો" }
            require(cleanDate.isEmpty() || cleanDate.matches(Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$"))) {
                "અમાન્ય રિમાઇન્ડર તારીખ"
            }
            require(cleanTime.isEmpty() || cleanTime.matches(Regex("^[0-9]{2}:[0-9]{2}$"))) {
                "અમાન્ય રિમાઇન્ડર સમય"
            }
            require(updatedMillis > 0L) { "અમાન્ય સમય" }

            val docRef = db.collection("users").document(uid).collection("notes").document()
            docPath = docRef.path
            awaitWriteOfflineSafe(
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "title" to cleanTitle,
                        "content" to cleanContent,
                        "pinned" to pinned,
                        "completed" to completed,
                        "reminderEnabled" to reminderEnabled,
                        "reminderAtMillis" to cleanReminderMillis,
                        "reminderDateKey" to cleanDate,
                        "reminderTimeText" to cleanTime,
                        "updatedMillis" to updatedMillis,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            )
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateNote(
        noteId: String,
        title: String,
        content: String,
        pinned: Boolean,
        completed: Boolean,
        reminderEnabled: Boolean,
        reminderAtMillis: Long,
        reminderDateKey: String,
        reminderTimeText: String,
        updatedMillis: Long
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/notes/$noteId"
        return try {
            val uid = requireUserId()
            require(noteId.isNotBlank()) { "અમાન્ય નોંધ ID" }
            val cleanTitle = title.trim().take(100)
            val cleanContent = content.trim().take(2000)
            val cleanDate = if (reminderEnabled) reminderDateKey.trim() else ""
            val cleanTime = if (reminderEnabled) reminderTimeText.trim() else ""
            val cleanReminderMillis = if (reminderEnabled) reminderAtMillis.coerceAtLeast(0L) else 0L

            require(cleanTitle.isNotEmpty()) { "નોંધનું શીર્ષક દાખલ કરો" }
            require(cleanDate.isEmpty() || cleanDate.matches(Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$"))) {
                "અમાન્ય રિમાઇન્ડર તારીખ"
            }
            require(cleanTime.isEmpty() || cleanTime.matches(Regex("^[0-9]{2}:[0-9]{2}$"))) {
                "અમાન્ય રિમાઇન્ડર સમય"
            }
            require(updatedMillis > 0L) { "અમાન્ય સમય" }

            val docRef = db.collection("users").document(uid).collection("notes").document(noteId)
            docPath = docRef.path
            awaitWriteOfflineSafe(
                docRef.update(
                    mapOf(
                        "title" to cleanTitle,
                        "content" to cleanContent,
                        "pinned" to pinned,
                        "completed" to completed,
                        "reminderEnabled" to reminderEnabled,
                        "reminderAtMillis" to cleanReminderMillis,
                        "reminderDateKey" to cleanDate,
                        "reminderTimeText" to cleanTime,
                        "updatedMillis" to updatedMillis,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteNote(noteId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/notes/$noteId"
        return try {
            val uid = requireUserId()
            require(noteId.isNotBlank()) { "અમાન્ય નોંધ ID" }
            val docRef = db.collection("users").document(uid).collection("notes").document(noteId)
            docPath = docRef.path
            awaitWriteOfflineSafe(docRef.delete())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addTask(
        title: String,
        description: String,
        priority: TaskPriority,
        completed: Boolean,
        dueDateKey: String,
        dueTimeText: String,
        dueAtMillis: Long,
        reminderEnabled: Boolean,
        repeatDaily: Boolean = false,
        updatedMillis: Long
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/tasks"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(100)
            val cleanDescription = description.trim().take(1000)
            val cleanDate = dueDateKey.trim()
            val cleanTime = dueTimeText.trim()

            require(cleanTitle.isNotEmpty()) { "ટાસ્કનું નામ દાખલ કરો" }
            require(cleanDate.matches(Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$"))) { "અમાન્ય તારીખ" }
            require(cleanTime.matches(Regex("^[0-9]{2}:[0-9]{2}$"))) { "અમાન્ય સમય" }
            require(dueAtMillis > 0L) { "અમાન્ય ટાસ્ક સમય" }
            require(updatedMillis > 0L) { "અમાન્ય સમય" }

            val docRef = db.collection("users").document(uid).collection("tasks").document()
            docPath = docRef.path
            awaitWriteOfflineSafe(
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "title" to cleanTitle,
                        "description" to cleanDescription,
                        "priority" to priority.name,
                        "completed" to completed,
                        "dueDateKey" to cleanDate,
                        "dueTimeText" to cleanTime,
                        "dueAtMillis" to dueAtMillis,
                        "reminderEnabled" to reminderEnabled,
                        "repeatDaily" to repeatDaily,
                        "updatedMillis" to updatedMillis,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            )
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateTask(
        taskId: String,
        title: String,
        description: String,
        priority: TaskPriority,
        completed: Boolean,
        dueDateKey: String,
        dueTimeText: String,
        dueAtMillis: Long,
        reminderEnabled: Boolean,
        repeatDaily: Boolean = false,
        updatedMillis: Long
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/tasks/$taskId"
        return try {
            val uid = requireUserId()
            require(taskId.isNotBlank()) { "અમાન્ય ટાસ્ક ID" }
            val cleanTitle = title.trim().take(100)
            val cleanDescription = description.trim().take(1000)
            val cleanDate = dueDateKey.trim()
            val cleanTime = dueTimeText.trim()

            require(cleanTitle.isNotEmpty()) { "ટાસ્કનું નામ દાખલ કરો" }
            require(cleanDate.matches(Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$"))) { "અમાન્ય તારીખ" }
            require(cleanTime.matches(Regex("^[0-9]{2}:[0-9]{2}$"))) { "અમાન્ય સમય" }
            require(dueAtMillis > 0L) { "અમાન્ય ટાસ્ક સમય" }
            require(updatedMillis > 0L) { "અમાન્ય સમય" }

            val docRef = db.collection("users").document(uid).collection("tasks").document(taskId)
            docPath = docRef.path
            awaitWriteOfflineSafe(
                docRef.update(
                    mapOf(
                        "title" to cleanTitle,
                        "description" to cleanDescription,
                        "priority" to priority.name,
                        "completed" to completed,
                        "dueDateKey" to cleanDate,
                        "dueTimeText" to cleanTime,
                        "dueAtMillis" to dueAtMillis,
                        "reminderEnabled" to reminderEnabled,
                        "repeatDaily" to repeatDaily,
                        "updatedMillis" to updatedMillis,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteTask(taskId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/tasks/$taskId"
        return try {
            val uid = requireUserId()
            require(taskId.isNotBlank()) { "અમાન્ય ટાસ્ક ID" }
            val docRef = db.collection("users").document(uid).collection("tasks").document(taskId)
            docPath = docRef.path
            awaitWriteOfflineSafe(docRef.delete())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private companion object {
        const val OFFLINE_WRITE_AWAIT_TIMEOUT_MS = 1_800L
        const val OFFLINE_READ_AWAIT_TIMEOUT_MS = 2_500L
        const val AUTH_TOKEN_TIMEOUT_MS = 3_000L
    }
}
