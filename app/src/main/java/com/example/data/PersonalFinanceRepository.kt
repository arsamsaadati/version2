package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class PersonalFinanceRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private fun requireUserId(): String {
    return auth.currentUser?.uid
      ?: throw IllegalStateException("User must be signed in before accessing personal finance.")
  }

  private fun userDoc(uid: String) = db.collection("users").document(uid)

  fun observePersonalAccounts(userId: String): Flow<SyncedCollection<PersonalAccount>> = flow {
    val uid = requireUserId()
    check(uid == userId)
    val path = "users/$uid/personalAccounts"
    emitAll(
      userDoc(uid)
        .collection("personalAccounts")
        .snapshots(MetadataChanges.INCLUDE)
        .map { snap ->
          SyncedCollection(
            items =
              snap
                .toObjects(
                  PersonalAccount::class.java,
                  DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                )
                .sortedWith(
                  compareByDescending<PersonalAccount> { it.isDefault }.thenBy { it.name }
                ),
            hasPendingWrites = snap.metadata.hasPendingWrites(),
            isFromCache = snap.metadata.isFromCache,
          )
        }
        .catch { error -> rethrowOrLog(error, OperationType.LIST, path, uid) }
    )
  }

  suspend fun savePersonalAccount(userId: String, account: PersonalAccount): Result<String> {
    val isNew = account.id.isBlank()
    val path = "users/$userId/personalAccounts/${account.id}"
    return try {
      val uid = requireUserId()
      check(uid == userId)
      val col = userDoc(uid).collection("personalAccounts")
      val docRef = if (isNew) col.document() else col.document(account.id)
      val cleanName = account.name.trim().take(80)
      require(cleanName.isNotEmpty()) { "Account name cannot be empty" }
      val cleanType = PersonalAccountType.fromCode(account.accountType).code
      val cleanOpening = account.openingBalanceToman.coerceIn(-10_000_000_000L, 10_000_000_000L)
      val cleanBank = account.bankName?.trim()?.take(60)
      val cleanCard = account.cardLast4?.trim()?.take(8)
      val cleanNote = account.note?.trim()?.take(300)

      if (isNew) {
        val payload =
          mapOf<String, Any?>(
            "name" to cleanName,
            "accountType" to cleanType,
            "openingBalanceToman" to cleanOpening,
            "bankName" to cleanBank?.takeIf { it.isNotEmpty() },
            "cardLast4" to cleanCard?.takeIf { it.isNotEmpty() },
            "isDefault" to account.isDefault,
            "note" to cleanNote?.takeIf { it.isNotEmpty() },
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ).filterValues { it != null }
        docRef.set(payload).await()
      } else {
        val updates =
          mapOf<String, Any?>(
            "name" to cleanName,
            "accountType" to cleanType,
            "openingBalanceToman" to cleanOpening,
            "bankName" to (cleanBank ?: ""),
            "cardLast4" to (cleanCard ?: ""),
            "isDefault" to account.isDefault,
            "note" to (cleanNote ?: ""),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        docRef.update(updates).await()
      }
      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun deletePersonalAccount(userId: String, accountId: String): Result<Unit> {
    val path = "users/$userId/personalAccounts/$accountId"
    return try {
      val uid = requireUserId()
      check(uid == userId)
      require(accountId.isNotBlank())
      userDoc(uid).collection("personalAccounts").document(accountId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  fun observePersonalEntries(userId: String): Flow<SyncedCollection<PersonalFinanceEntry>> = flow {
    val uid = requireUserId()
    check(uid == userId)
    val path = "users/$uid/personalEntries"
    emitAll(
      userDoc(uid)
        .collection("personalEntries")
        .snapshots(MetadataChanges.INCLUDE)
        .map { snap ->
          SyncedCollection(
            items =
              snap
                .toObjects(
                  PersonalFinanceEntry::class.java,
                  DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                )
                .sortedByDescending { it.dateIso },
            hasPendingWrites = snap.metadata.hasPendingWrites(),
            isFromCache = snap.metadata.isFromCache,
          )
        }
        .catch { error -> rethrowOrLog(error, OperationType.LIST, path, uid) }
    )
  }

  suspend fun savePersonalEntry(userId: String, entry: PersonalFinanceEntry): Result<Unit> {
    val isNew = entry.id.isBlank()
    val path = "users/$userId/personalEntries/${entry.id}"
    return try {
      val uid = requireUserId()
      check(uid == userId)
      val col = userDoc(uid).collection("personalEntries")
      val docRef = if (isNew) col.document() else col.document(entry.id)
      val cleanTitle = entry.title.trim().take(100)
      require(cleanTitle.isNotEmpty()) { "Title cannot be empty" }
      val cleanAmountToman = entry.amountToman.coerceIn(1L, 10_000_000_000L)
      val cleanAmountLira = entry.amountLira.coerceIn(0.0, 100_000_000.0)
      val cleanType = PersonalEntryType.fromCode(entry.entryType).code
      val cleanCategory = PersonalCategory.fromCode(entry.category).code
      val cleanCounterparty = entry.counterparty?.trim()?.take(80)
      val cleanAccountId = entry.accountId?.trim()?.take(128)
      val cleanToAccountId = entry.toAccountId?.trim()?.take(128)
      val cleanInstrument =
        entry.paymentInstrument?.let { PaymentInstrument.fromCode(it).code }
      val cleanRefNo = entry.referenceNo?.trim()?.take(60)
      val cleanDueIso = entry.dueDateIso?.trim()?.take(10)
      val cleanJalaliDue = entry.jalaliDueDateStr?.trim()?.take(10)
      val cleanNote = entry.note?.trim()?.take(300)

      if (isNew) {
        val payload =
          mapOf<String, Any?>(
            "entryType" to cleanType,
            "title" to cleanTitle,
            "category" to cleanCategory,
            "amountToman" to cleanAmountToman,
            "amountLira" to cleanAmountLira,
            "dateIso" to entry.dateIso.take(10),
            "jalaliDateStr" to entry.jalaliDateStr.take(10),
            "settled" to entry.settled,
            "counterparty" to cleanCounterparty?.takeIf { it.isNotEmpty() },
            "accountId" to cleanAccountId?.takeIf { it.isNotEmpty() },
            "toAccountId" to cleanToAccountId?.takeIf { it.isNotEmpty() },
            "paymentInstrument" to cleanInstrument,
            "referenceNo" to cleanRefNo?.takeIf { it.isNotEmpty() },
            "dueDateIso" to cleanDueIso?.takeIf { it.length == 10 },
            "jalaliDueDateStr" to cleanJalaliDue?.takeIf { it.length == 10 },
            "note" to cleanNote?.takeIf { it.isNotEmpty() },
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ).filterValues { it != null }
        docRef.set(payload).await()
      } else {
        val updates =
          mapOf<String, Any?>(
            "entryType" to cleanType,
            "title" to cleanTitle,
            "category" to cleanCategory,
            "amountToman" to cleanAmountToman,
            "amountLira" to cleanAmountLira,
            "dateIso" to entry.dateIso.take(10),
            "jalaliDateStr" to entry.jalaliDateStr.take(10),
            "settled" to entry.settled,
            "counterparty" to (cleanCounterparty ?: ""),
            "accountId" to (cleanAccountId ?: ""),
            "toAccountId" to (cleanToAccountId ?: ""),
            "paymentInstrument" to (cleanInstrument ?: PaymentInstrument.CASH.code),
            "referenceNo" to (cleanRefNo ?: ""),
            "dueDateIso" to (cleanDueIso?.takeIf { it.length == 10 } ?: ""),
            "jalaliDueDateStr" to (cleanJalaliDue?.takeIf { it.length == 10 } ?: ""),
            "note" to (cleanNote ?: ""),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        docRef.update(updates).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun togglePersonalEntrySettled(userId: String, entry: PersonalFinanceEntry): Result<Unit> {
    return savePersonalEntry(userId, entry.copy(settled = !entry.settled))
  }

  suspend fun deletePersonalEntry(userId: String, entryId: String): Result<Unit> {
    val path = "users/$userId/personalEntries/$entryId"
    return try {
      val uid = requireUserId()
      check(uid == userId)
      require(entryId.isNotBlank())
      userDoc(uid).collection("personalEntries").document(entryId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  fun observePersonalGoals(userId: String): Flow<SyncedCollection<PersonalPurchaseGoal>> = flow {
    val uid = requireUserId()
    check(uid == userId)
    val path = "users/$uid/personalGoals"
    emitAll(
      userDoc(uid)
        .collection("personalGoals")
        .snapshots(MetadataChanges.INCLUDE)
        .map { snap ->
          SyncedCollection(
            items =
              snap
                .toObjects(
                  PersonalPurchaseGoal::class.java,
                  DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                )
                .sortedWith(
                  compareBy<PersonalPurchaseGoal> {
                    when (GoalPriority.fromCode(it.priority)) {
                      GoalPriority.HIGH -> 0
                      GoalPriority.MEDIUM -> 1
                      GoalPriority.LOW -> 2
                    }
                  }.thenBy { it.targetToman }
                ),
            hasPendingWrites = snap.metadata.hasPendingWrites(),
            isFromCache = snap.metadata.isFromCache,
          )
        }
        .catch { error -> rethrowOrLog(error, OperationType.LIST, path, uid) }
    )
  }

  suspend fun savePersonalGoal(userId: String, goal: PersonalPurchaseGoal): Result<Unit> {
    val isNew = goal.id.isBlank()
    val path = "users/$userId/personalGoals/${goal.id}"
    return try {
      val uid = requireUserId()
      check(uid == userId)
      val col = userDoc(uid).collection("personalGoals")
      val docRef = if (isNew) col.document() else col.document(goal.id)
      val cleanTitle = goal.title.trim().take(100)
      require(cleanTitle.isNotEmpty()) { "Goal title cannot be empty" }
      val cleanTarget = goal.targetToman.coerceIn(1L, 10_000_000_000L)
      val cleanSaved = goal.savedToman.coerceIn(0L, 10_000_000_000L)
      val cleanPriority = GoalPriority.fromCode(goal.priority).code
      val cleanNote = goal.note?.trim()?.take(300)

      if (isNew) {
        val payload =
          mapOf<String, Any?>(
            "title" to cleanTitle,
            "targetToman" to cleanTarget,
            "savedToman" to cleanSaved,
            "priority" to cleanPriority,
            "note" to cleanNote?.takeIf { it.isNotEmpty() },
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ).filterValues { it != null }
        docRef.set(payload).await()
      } else {
        val updates =
          mapOf<String, Any?>(
            "title" to cleanTitle,
            "targetToman" to cleanTarget,
            "savedToman" to cleanSaved,
            "priority" to cleanPriority,
            "note" to (cleanNote ?: ""),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        docRef.update(updates).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun deletePersonalGoal(userId: String, goalId: String): Result<Unit> {
    val path = "users/$userId/personalGoals/$goalId"
    return try {
      val uid = requireUserId()
      check(uid == userId)
      require(goalId.isNotBlank())
      userDoc(uid).collection("personalGoals").document(goalId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  fun observeAiMemory(userId: String): Flow<SyncedCollection<AiMemoryNote>> = flow {
    val uid = requireUserId()
    check(uid == userId)
    val path = "users/$uid/aiMemory"
    emitAll(
      userDoc(uid)
        .collection("aiMemory")
        .snapshots(MetadataChanges.INCLUDE)
        .map { snap ->
          SyncedCollection(
            items =
              snap
                .toObjects(
                  AiMemoryNote::class.java,
                  DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                )
                .sortedWith(
                  compareByDescending<AiMemoryNote> { it.pinned }
                    .thenByDescending { it.clientTimeMs }
                ),
            hasPendingWrites = snap.metadata.hasPendingWrites(),
            isFromCache = snap.metadata.isFromCache,
          )
        }
        .catch { error -> rethrowOrLog(error, OperationType.LIST, path, uid) }
    )
  }

  suspend fun saveAiMemory(userId: String, note: AiMemoryNote): Result<String> {
    val isNew = note.id.isBlank()
    val path = "users/$userId/aiMemory/${note.id}"
    return try {
      val uid = requireUserId()
      check(uid == userId)
      val col = userDoc(uid).collection("aiMemory")
      val docRef = if (isNew) col.document() else col.document(note.id)
      val cleanTitle = note.title.trim().take(100)
      val cleanContent = note.content.trim().take(600)
      require(cleanTitle.isNotEmpty() && cleanContent.isNotEmpty()) {
        "Memory title and content must not be empty"
      }
      val cleanCategory = AiMemoryCategory.fromCode(note.category).code
      val cleanSource = if (note.source == "AI_LEARNED") "AI_LEARNED" else "USER_TAUGHT"
      val nowMs = if (note.clientTimeMs > 0L) note.clientTimeMs else System.currentTimeMillis()

      if (isNew) {
        val payload =
          mapOf<String, Any?>(
            "category" to cleanCategory,
            "title" to cleanTitle,
            "content" to cleanContent,
            "source" to cleanSource,
            "pinned" to note.pinned,
            "clientTimeMs" to nowMs,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        docRef.set(payload).await()
      } else {
        val updates =
          mapOf<String, Any?>(
            "category" to cleanCategory,
            "title" to cleanTitle,
            "content" to cleanContent,
            "source" to cleanSource,
            "pinned" to note.pinned,
            "clientTimeMs" to nowMs,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        docRef.update(updates).await()
      }
      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteAiMemory(userId: String, memoryId: String): Result<Unit> {
    val path = "users/$userId/aiMemory/$memoryId"
    return try {
      val uid = requireUserId()
      check(uid == userId)
      require(memoryId.isNotBlank())
      userDoc(uid).collection("aiMemory").document(memoryId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  fun observeAiMessages(userId: String): Flow<SyncedCollection<AiChatRecord>> = flow {
    val uid = requireUserId()
    check(uid == userId)
    val path = "users/$uid/aiMessages"
    emitAll(
      userDoc(uid)
        .collection("aiMessages")
        .snapshots(MetadataChanges.INCLUDE)
        .map { snap ->
          SyncedCollection(
            items =
              snap
                .toObjects(
                  AiChatRecord::class.java,
                  DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                )
                .sortedBy { it.clientTimeMs },
            hasPendingWrites = snap.metadata.hasPendingWrites(),
            isFromCache = snap.metadata.isFromCache,
          )
        }
        .catch { error -> rethrowOrLog(error, OperationType.LIST, path, uid) }
    )
  }

  suspend fun saveAiMessage(userId: String, record: AiChatRecord): Result<String> {
    val isNew = record.id.isBlank()
    val path = "users/$userId/aiMessages/${record.id}"
    return try {
      val uid = requireUserId()
      check(uid == userId)
      val col = userDoc(uid).collection("aiMessages")
      val docRef = if (isNew) col.document() else col.document(record.id)
      val cleanRole = if (record.role == "MODEL") "MODEL" else "USER"
      val cleanMode = AiConsultationMode.fromCode(record.mode).code
      val cleanText = record.text.trim().take(6_000)
      require(cleanText.isNotEmpty()) { "Message text cannot be empty" }
      val cleanStatus =
        when (record.status) {
          "PENDING_OFFLINE",
          "OFFLINE_DRAFT" -> record.status
          else -> "SYNCED"
        }
      val nowMs = if (record.clientTimeMs > 0L) record.clientTimeMs else System.currentTimeMillis()

      if (isNew) {
        val payload =
          mapOf<String, Any?>(
            "role" to cleanRole,
            "mode" to cleanMode,
            "text" to cleanText,
            "status" to cleanStatus,
            "clientTimeMs" to nowMs,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        docRef.set(payload).await()
      } else {
        val updates =
          mapOf<String, Any?>(
            "role" to cleanRole,
            "mode" to cleanMode,
            "text" to cleanText,
            "status" to cleanStatus,
            "clientTimeMs" to nowMs,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        docRef.update(updates).await()
      }
      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteAiMessage(userId: String, messageId: String): Result<Unit> {
    val path = "users/$userId/aiMessages/$messageId"
    return try {
      val uid = requireUserId()
      check(uid == userId)
      require(messageId.isNotBlank())
      userDoc(uid).collection("aiMessages").document(messageId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteAiMessagesForUser(userId: String, messageIds: List<String>): Result<Unit> {
    val path = "users/$userId/aiMessages"
    return try {
      val uid = requireUserId()
      check(uid == userId)
      val col = userDoc(uid).collection("aiMessages")
      messageIds.filter { it.isNotBlank() }.chunked(400).forEach { chunk ->
        val batch = db.batch()
        chunk.forEach { id -> batch.delete(col.document(id)) }
        batch.commit().await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  private fun rethrowOrLog(
    error: Throwable,
    op: OperationType,
    path: String,
    uid: String,
  ): Nothing {
    val firestoreError =
      generateSequence(error) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
    if (firestoreError == null && error is CancellationException) throw error
    val toLog = firestoreError ?: (error as? Exception)
    if (toLog != null && auth.currentUser?.uid == uid) {
      handleFirestoreError(toLog, op, path)
    }
    throw firestoreError ?: error
  }
}
