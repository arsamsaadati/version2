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

class AiTrainerRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private fun requireUserId(): String =
    auth.currentUser?.uid
      ?: throw IllegalStateException("User must be signed in before accessing AI trainer.")

  private fun col(uid: String) =
    db.collection("users").document(uid).collection("aiTrainingPairs")

  fun observeTrainingSamples(userId: String): Flow<SyncedCollection<AiTrainingSample>> = flow {
    val uid = requireUserId()
    check(uid == userId)
    val path = "users/$uid/aiTrainingPairs"
    emitAll(
      col(uid)
        .snapshots(MetadataChanges.INCLUDE)
        .map { snap ->
          SyncedCollection(
            items =
              snap
                .toObjects(
                  AiTrainingSample::class.java,
                  DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                )
                .sortedWith(
                  compareByDescending<AiTrainingSample> { it.active }
                    .thenByDescending { it.weight }
                    .thenByDescending { it.clientTimeMs }
                ),
            hasPendingWrites = snap.metadata.hasPendingWrites(),
            isFromCache = snap.metadata.isFromCache,
          )
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val toLog = firestoreError ?: (error as? Exception)
          if (toLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(toLog, OperationType.LIST, path)
          }
          throw firestoreError ?: error
        }
    )
  }

  suspend fun saveTrainingSample(userId: String, sample: AiTrainingSample): Result<String> {
    val isNew = sample.id.isBlank()
    val path = "users/$userId/aiTrainingPairs/${sample.id}"
    return try {
      val uid = requireUserId()
      check(uid == userId)
      val c = col(uid)
      val docRef = if (isNew) c.document() else c.document(sample.id)
      val cleanPrompt = sample.userPrompt.trim().take(800)
      val cleanResponse = sample.idealResponse.trim().take(2_000)
      require(cleanPrompt.isNotEmpty() && cleanResponse.isNotEmpty()) {
        "Training prompt and ideal response must not be empty"
      }
      val cleanCategory = AiMemoryCategory.fromCode(sample.category).code
      val cleanRuleNote = sample.ruleNote.trim().take(400)
      val cleanWeight = sample.weight.coerceIn(1, 5)
      val cleanFeedback = sample.feedbackScore.coerceIn(-1, 1)
      val nowMs = if (sample.clientTimeMs > 0L) sample.clientTimeMs else System.currentTimeMillis()

      if (isNew) {
        val payload =
          mapOf<String, Any?>(
            "category" to cleanCategory,
            "userPrompt" to cleanPrompt,
            "idealResponse" to cleanResponse,
            "ruleNote" to cleanRuleNote,
            "weight" to cleanWeight,
            "feedbackScore" to cleanFeedback,
            "active" to sample.active,
            "clientTimeMs" to nowMs,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        docRef.set(payload).await()
      } else {
        val updates =
          mapOf<String, Any?>(
            "category" to cleanCategory,
            "userPrompt" to cleanPrompt,
            "idealResponse" to cleanResponse,
            "ruleNote" to cleanRuleNote,
            "weight" to cleanWeight,
            "feedbackScore" to cleanFeedback,
            "active" to sample.active,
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

  suspend fun deleteTrainingSample(userId: String, sampleId: String): Result<Unit> {
    val path = "users/$userId/aiTrainingPairs/$sampleId"
    return try {
      val uid = requireUserId()
      check(uid == userId)
      require(sampleId.isNotBlank())
      col(uid).document(sampleId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }
}
