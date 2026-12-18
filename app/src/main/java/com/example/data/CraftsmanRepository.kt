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
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.firestoreSettings
import com.google.firebase.firestore.snapshots
import kotlin.math.roundToLong
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

data class SyncedCollection<T>(
  val items: List<T> = emptyList(),
  val hasPendingWrites: Boolean = false,
  val isFromCache: Boolean = false,
)

data class SyncedDocument<T>(
  val data: T? = null,
  val hasPendingWrites: Boolean = false,
  val isFromCache: Boolean = false,
)

class CraftsmanRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(context: Context) : this(createOfflineEnabledFirestore(context))

  companion object {
    private fun createOfflineEnabledFirestore(context: Context): FirebaseFirestore {
      val dbId = context.applicationContext.getString(R.string.firestore_database_id)
      val instance = FirebaseFirestore.getInstance(dbId)
      try {
        instance.firestoreSettings = firestoreSettings {
          setLocalCacheSettings(
            PersistentCacheSettings.newBuilder()
              .setSizeBytes(FirebaseFirestoreSettings.CACHE_SIZE_UNLIMITED)
              .build()
          )
        }
      } catch (_: IllegalStateException) {
        // Firestore already initialized with settings; persistent disk cache is active by default
      }
      return instance
    }
  }

  private fun requireUserId(): String {
    return auth.currentUser?.uid
      ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
  }

  private fun userDoc(uid: String) = db.collection("users").document(uid)

  // --- Settings ---

  fun observeSettings(userId: String): Flow<SyncedDocument<CraftsmanSettings>> = flow {
    val uid = requireUserId()
    check(uid == userId)
    val docRef = userDoc(uid).collection("settings").document("profile")
    emitAll(
      docRef
        .snapshots(MetadataChanges.INCLUDE)
        .map { snap ->
          val data =
            if (snap.exists()) {
              snap.toObject(
                CraftsmanSettings::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
              )
            } else {
              null
            }
          SyncedDocument(
            data = data,
            hasPendingWrites = snap.metadata.hasPendingWrites(),
            isFromCache = snap.metadata.isFromCache,
          )
        }
        .catch { error -> rethrowOrLog(error, OperationType.GET, docRef.path, uid) }
    )
  }

  suspend fun ensureOrSaveSettings(
    userId: String,
    settings: CraftsmanSettings,
    isCreate: Boolean,
  ): Result<Unit> {
    val path = "users/$userId/settings/profile"
    return try {
      val uid = requireUserId()
      check(uid == userId)
      val docRef = userDoc(uid).collection("settings").document("profile")
      val liraRate = settings.liraRateToman.coerceIn(1L, 10_000_000L)
      val wageLira = settings.defaultDailyWageLira.coerceIn(0.0, 1_000_000.0)
      val syncedWageToman =
        if (wageLira > 0.0) (wageLira * liraRate).roundToLong().coerceIn(0L, 500_000_000L)
        else settings.defaultDailyWageToman.coerceIn(0L, 500_000_000L)

      val themeId = settings.selectedThemeId.trim().ifEmpty { "slate_terracotta" }.take(40)
      val goalLira = settings.savingsGoalLira.coerceIn(0.0, 100_000_000.0)
      val cycleDays = settings.targetCycleDays.coerceIn(1, 3650)
      val cycleStartIso = settings.cycleStartDateIso.trim().take(10)
      val metricMode = GoalMetricMode.fromCode(settings.goalMetricMode).code
      val rateSourceMode = RateSourcePreference.fromCode(settings.rateSourceMode).code

      if (isCreate) {
        val payload =
          mapOf(
            "languageCode" to settings.languageCode,
            "selectedThemeId" to themeId,
            "appLockEnabled" to settings.appLockEnabled,
            "biometricEnabled" to settings.biometricEnabled,
            "autoLiveRateEnabled" to settings.autoLiveRateEnabled,
            "rateSourceMode" to rateSourceMode,
            "appUsername" to settings.appUsername.trim().take(40),
            "appPasswordHash" to settings.appPasswordHash,
            "defaultDailyWageLira" to wageLira,
            "defaultDailyWageToman" to syncedWageToman,
            "liraRateToman" to liraRate,
            "savingsGoalLira" to goalLira,
            "targetCycleDays" to cycleDays,
            "autoCalcGoalDays" to settings.autoCalcGoalDays,
            "cycleStartDateIso" to cycleStartIso,
            "goalMetricMode" to metricMode,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        docRef.set(payload).await()
      } else {
        val updates =
          mapOf(
            "languageCode" to settings.languageCode,
            "selectedThemeId" to themeId,
            "appLockEnabled" to settings.appLockEnabled,
            "biometricEnabled" to settings.biometricEnabled,
            "autoLiveRateEnabled" to settings.autoLiveRateEnabled,
            "rateSourceMode" to rateSourceMode,
            "appUsername" to settings.appUsername.trim().take(40),
            "appPasswordHash" to settings.appPasswordHash,
            "defaultDailyWageLira" to wageLira,
            "defaultDailyWageToman" to syncedWageToman,
            "liraRateToman" to liraRate,
            "savingsGoalLira" to goalLira,
            "targetCycleDays" to cycleDays,
            "autoCalcGoalDays" to settings.autoCalcGoalDays,
            "cycleStartDateIso" to cycleStartIso,
            "goalMetricMode" to metricMode,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        docRef.update(updates).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, if (isCreate) OperationType.CREATE else OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  // --- Craftsmen ---

  fun observeCraftsmen(userId: String): Flow<SyncedCollection<Craftsman>> = flow {
    val uid = requireUserId()
    check(uid == userId)
    val path = "users/$uid/craftsmen"
    emitAll(
      userDoc(uid)
        .collection("craftsmen")
        .snapshots(MetadataChanges.INCLUDE)
        .map { snap ->
          SyncedCollection(
            items =
              snap
                .toObjects(
                  Craftsman::class.java,
                  DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                )
                .sortedBy { it.name },
            hasPendingWrites = snap.metadata.hasPendingWrites(),
            isFromCache = snap.metadata.isFromCache,
          )
        }
        .catch { error -> rethrowOrLog(error, OperationType.LIST, path, uid) }
    )
  }

  suspend fun saveCraftsman(userId: String, craftsman: Craftsman): Result<Unit> {
    val isNew = craftsman.id.isBlank()
    val path = "users/$userId/craftsmen/${craftsman.id}"
    return try {
      val uid = requireUserId()
      check(uid == userId)
      val col = userDoc(uid).collection("craftsmen")
      val docRef = if (isNew) col.document() else col.document(craftsman.id)
      val cleanName = craftsman.name.trim().take(80)
      require(cleanName.isNotEmpty()) { "Craftsman name cannot be empty" }
      val cleanPhone = craftsman.phone?.trim()?.take(30)?.takeIf { it.isNotEmpty() }
      val cleanSpec = craftsman.specialty?.trim()?.take(60)?.takeIf { it.isNotEmpty() }
      val wageLira = craftsman.dailyWageLira.coerceIn(0.0, 1_000_000.0)

      if (isNew) {
        val payload =
          mapOf<String, Any?>(
            "name" to cleanName,
            "phone" to cleanPhone,
            "specialty" to cleanSpec,
            "dailyWageLira" to wageLira,
            "dailyWageToman" to craftsman.dailyWageToman.coerceIn(0L, 500_000_000L),
            "active" to craftsman.active,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ).filterValues { it != null }
        docRef.set(payload).await()
      } else {
        val updates =
          mapOf<String, Any?>(
            "name" to cleanName,
            "phone" to cleanPhone,
            "specialty" to cleanSpec,
            "dailyWageLira" to wageLira,
            "dailyWageToman" to craftsman.dailyWageToman.coerceIn(0L, 500_000_000L),
            "active" to craftsman.active,
            "updatedAt" to FieldValue.serverTimestamp(),
          ).filterValues { it != null }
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

  suspend fun deleteCraftsman(userId: String, craftsmanId: String): Result<Unit> {
    val path = "users/$userId/craftsmen/$craftsmanId"
    return try {
      val uid = requireUserId()
      check(uid == userId)
      require(craftsmanId.isNotBlank())
      userDoc(uid).collection("craftsmen").document(craftsmanId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  // --- Work Logs ---

  fun observeWorkLogs(userId: String): Flow<SyncedCollection<WorkLogEntry>> = flow {
    val uid = requireUserId()
    check(uid == userId)
    val path = "users/$uid/workLogs"
    emitAll(
      userDoc(uid)
        .collection("workLogs")
        .snapshots(MetadataChanges.INCLUDE)
        .map { snap ->
          SyncedCollection(
            items =
              snap
                .toObjects(
                  WorkLogEntry::class.java,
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

  suspend fun addWorkLog(userId: String, entry: WorkLogEntry): Result<Unit> {
    val path = "users/$userId/workLogs"
    return try {
      val uid = requireUserId()
      check(uid == userId)
      val docRef = userDoc(uid).collection("workLogs").document()
      val liraRate = entry.liraRateAtDate.coerceIn(1L, 10_000_000L)
      val wageLira = if (entry.worked) entry.wageLira.coerceIn(0.0, 1_000_000.0) else 0.0
      val bonusLira = if (entry.worked) entry.bonusLira.coerceIn(-1_000_000.0, 1_000_000.0) else 0.0
      val netLira = (wageLira + bonusLira).coerceAtLeast(0.0)
      val computedToman =
        if (!entry.worked) 0L
        else if (netLira > 0.0) (netLira * liraRate).roundToLong().coerceIn(0L, 500_000_000L)
        else entry.wageToman.coerceIn(0L, 500_000_000L)

      val payload =
        mapOf<String, Any?>(
          "dateIso" to entry.dateIso.take(10),
          "jalaliDateStr" to entry.jalaliDateStr.take(10),
          "worked" to entry.worked,
          "shiftType" to WorkShiftType.fromCode(entry.shiftType).code,
          "craftsmanId" to entry.craftsmanId.take(128),
          "craftsmanName" to entry.craftsmanName.trim().take(80),
          "projectTitle" to entry.projectTitle?.trim()?.take(100)?.takeIf { it.isNotEmpty() },
          "areaSqM" to entry.areaSqM.coerceIn(0.0, 100_000.0),
          "wageLira" to wageLira,
          "bonusLira" to bonusLira,
          "wageToman" to computedToman,
          "liraRateAtDate" to liraRate,
          "photoPath" to entry.photoPath?.trim()?.take(350)?.takeIf { it.isNotEmpty() },
          "note" to entry.note?.trim()?.take(300)?.takeIf { it.isNotEmpty() },
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null }
      docRef.set(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun updateWorkLog(userId: String, entry: WorkLogEntry): Result<Unit> {
    val path = "users/$userId/workLogs/${entry.id}"
    return try {
      val uid = requireUserId()
      check(uid == userId)
      require(entry.id.isNotBlank())
      val docRef = userDoc(uid).collection("workLogs").document(entry.id)
      val liraRate = entry.liraRateAtDate.coerceIn(1L, 10_000_000L)
      val wageLira = if (entry.worked) entry.wageLira.coerceIn(0.0, 1_000_000.0) else 0.0
      val bonusLira = if (entry.worked) entry.bonusLira.coerceIn(-1_000_000.0, 1_000_000.0) else 0.0
      val netLira = (wageLira + bonusLira).coerceAtLeast(0.0)
      val computedToman =
        if (!entry.worked) 0L
        else if (netLira > 0.0) (netLira * liraRate).roundToLong().coerceIn(0L, 500_000_000L)
        else entry.wageToman.coerceIn(0L, 500_000_000L)

      val updates =
        mapOf<String, Any?>(
          "dateIso" to entry.dateIso.take(10),
          "jalaliDateStr" to entry.jalaliDateStr.take(10),
          "worked" to entry.worked,
          "shiftType" to WorkShiftType.fromCode(entry.shiftType).code,
          "craftsmanId" to entry.craftsmanId.take(128),
          "craftsmanName" to entry.craftsmanName.trim().take(80),
          "projectTitle" to (entry.projectTitle?.trim()?.take(100) ?: ""),
          "areaSqM" to entry.areaSqM.coerceIn(0.0, 100_000.0),
          "wageLira" to wageLira,
          "bonusLira" to bonusLira,
          "wageToman" to computedToman,
          "liraRateAtDate" to liraRate,
          "photoPath" to (entry.photoPath?.trim()?.take(350) ?: ""),
          "note" to (entry.note?.trim()?.take(300) ?: ""),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      docRef.update(updates).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteWorkLog(userId: String, logId: String): Result<Unit> {
    val path = "users/$userId/workLogs/$logId"
    return try {
      val uid = requireUserId()
      check(uid == userId)
      require(logId.isNotBlank())
      userDoc(uid).collection("workLogs").document(logId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  // --- Payments ---

  fun observePayments(userId: String): Flow<SyncedCollection<PaymentEntry>> = flow {
    val uid = requireUserId()
    check(uid == userId)
    val path = "users/$uid/payments"
    emitAll(
      userDoc(uid)
        .collection("payments")
        .snapshots(MetadataChanges.INCLUDE)
        .map { snap ->
          SyncedCollection(
            items =
              snap
                .toObjects(
                  PaymentEntry::class.java,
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

  suspend fun addPayment(userId: String, payment: PaymentEntry): Result<Unit> {
    val path = "users/$userId/payments"
    return try {
      val uid = requireUserId()
      check(uid == userId)
      val liraRate = payment.liraRateAtDate.coerceIn(1L, 10_000_000L)
      val amtLira = payment.amountLira.coerceIn(0.0, 10_000_000.0)
      val amtToman =
        if (payment.amountToman > 0L) payment.amountToman.coerceIn(1L, 2_000_000_000L)
        else (amtLira * liraRate).roundToLong().coerceIn(1L, 2_000_000_000L)
      require(amtToman > 0L) { "Payment amount must be > 0" }
      val docRef = userDoc(uid).collection("payments").document()
      val payload =
        mapOf<String, Any?>(
          "dateIso" to payment.dateIso.take(10),
          "jalaliDateStr" to payment.jalaliDateStr.take(10),
          "craftsmanId" to payment.craftsmanId.take(128),
          "craftsmanName" to payment.craftsmanName.trim().take(80),
          "amountLira" to amtLira,
          "amountToman" to amtToman,
          "liraRateAtDate" to liraRate,
          "paymentMethod" to PaymentMethod.fromCode(payment.paymentMethod).code,
          "note" to payment.note?.trim()?.take(300)?.takeIf { it.isNotEmpty() },
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null }
      docRef.set(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun updatePayment(userId: String, payment: PaymentEntry): Result<Unit> {
    val path = "users/$userId/payments/${payment.id}"
    return try {
      val uid = requireUserId()
      check(uid == userId)
      require(payment.id.isNotBlank())
      val liraRate = payment.liraRateAtDate.coerceIn(1L, 10_000_000L)
      val amtLira = payment.amountLira.coerceIn(0.0, 10_000_000.0)
      val amtToman =
        if (payment.amountToman > 0L) payment.amountToman.coerceIn(1L, 2_000_000_000L)
        else (amtLira * liraRate).roundToLong().coerceIn(1L, 2_000_000_000L)
      require(amtToman > 0L) { "Payment amount must be > 0" }
      val updates =
        mapOf<String, Any?>(
          "dateIso" to payment.dateIso.take(10),
          "jalaliDateStr" to payment.jalaliDateStr.take(10),
          "craftsmanId" to payment.craftsmanId.take(128),
          "craftsmanName" to payment.craftsmanName.trim().take(80),
          "amountLira" to amtLira,
          "amountToman" to amtToman,
          "liraRateAtDate" to liraRate,
          "paymentMethod" to PaymentMethod.fromCode(payment.paymentMethod).code,
          "note" to (payment.note?.trim()?.take(300) ?: ""),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      userDoc(uid).collection("payments").document(payment.id).update(updates).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun deletePayment(userId: String, paymentId: String): Result<Unit> {
    val path = "users/$userId/payments/$paymentId"
    return try {
      val uid = requireUserId()
      check(uid == userId)
      require(paymentId.isNotBlank())
      userDoc(uid).collection("payments").document(paymentId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  // --- Site Photos ---

  fun observeSitePhotos(userId: String): Flow<SyncedCollection<SitePhotoEntry>> = flow {
    val uid = requireUserId()
    check(uid == userId)
    val path = "users/$uid/sitePhotos"
    emitAll(
      userDoc(uid)
        .collection("sitePhotos")
        .snapshots(MetadataChanges.INCLUDE)
        .map { snap ->
          SyncedCollection(
            items =
              snap
                .toObjects(
                  SitePhotoEntry::class.java,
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

  suspend fun addSitePhoto(userId: String, photo: SitePhotoEntry): Result<Unit> {
    val path = "users/$userId/sitePhotos"
    return try {
      val uid = requireUserId()
      check(uid == userId)
      val docRef = userDoc(uid).collection("sitePhotos").document()
      val payload =
        mapOf<String, Any?>(
          "title" to photo.title.trim().take(100),
          "craftsmanName" to photo.craftsmanName?.trim()?.take(80)?.takeIf { it.isNotEmpty() },
          "dateIso" to photo.dateIso.take(10),
          "jalaliDateStr" to photo.jalaliDateStr.take(10),
          "localPath" to photo.localPath.take(350),
          "caption" to photo.caption?.trim()?.take(300)?.takeIf { it.isNotEmpty() },
          "createdAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null }
      docRef.set(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteSitePhoto(userId: String, photoId: String): Result<Unit> {
    val path = "users/$userId/sitePhotos/$photoId"
    return try {
      val uid = requireUserId()
      check(uid == userId)
      require(photoId.isNotBlank())
      userDoc(uid).collection("sitePhotos").document(photoId).delete().await()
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
