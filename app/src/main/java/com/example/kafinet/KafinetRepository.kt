package com.example.kafinet

import android.content.Context
import com.example.R
import com.example.data.KafinetOrder
import com.example.data.KafinetOrderStatus
import com.example.data.OperationType
import com.example.data.SyncedCollection
import com.example.data.handleFirestoreError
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

class KafinetRepository(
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
      ?: throw IllegalStateException("User must be signed in before accessing Kafinet orders.")

  private fun ordersCol(uid: String) =
    db.collection("users").document(uid).collection("kafinetOrders")

  fun observeOrders(userId: String): Flow<SyncedCollection<KafinetOrder>> = flow {
    val uid = requireUserId()
    check(uid == userId)
    val path = "users/$uid/kafinetOrders"
    emitAll(
      ordersCol(uid)
        .snapshots(MetadataChanges.INCLUDE)
        .map { snap ->
          SyncedCollection(
            items =
              snap
                .toObjects(
                  KafinetOrder::class.java,
                  DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                )
                .sortedByDescending { it.clientTimeMs },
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

  suspend fun submitOrder(userId: String, order: KafinetOrder): Result<String> {
    val isNew = order.id.isBlank()
    val path = "users/$userId/kafinetOrders/${order.id}"
    return try {
      val uid = requireUserId()
      check(uid == userId)
      val col = ordersCol(uid)
      val docRef = if (isNew) col.document() else col.document(order.id)
      val cleanTitle = order.serviceTitle.trim().take(120)
      val cleanApplicant = order.applicantName.trim().take(80)
      require(cleanTitle.isNotEmpty() && cleanApplicant.isNotEmpty()) {
        "Service title and applicant name must not be empty"
      }
      val cleanStatus = KafinetOrderStatus.fromCode(order.status).code
      val nowMs = if (order.clientTimeMs > 0L) order.clientTimeMs else System.currentTimeMillis()

      if (isNew) {
        val payload =
          mapOf<String, Any?>(
            "serviceId" to order.serviceId.trim().take(80),
            "serviceTitle" to cleanTitle,
            "category" to order.category.trim().take(40),
            "applicantName" to cleanApplicant,
            "nationalCodeOrRef" to order.nationalCodeOrRef.trim().take(60),
            "phone" to order.phone.trim().take(30),
            "description" to order.description.trim().take(1000),
            "attachmentName" to order.attachmentName.trim().take(160),
            "attachmentMime" to order.attachmentMime.trim().take(80),
            "feeToman" to order.feeToman.coerceIn(0L, 1_000_000_000L),
            "status" to cleanStatus,
            "adminReply" to order.adminReply.trim().take(1000),
            "jalaliDateStr" to order.jalaliDateStr.trim().take(12),
            "clientTimeMs" to nowMs,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        docRef.set(payload).await()
      } else {
        val updates =
          mapOf<String, Any?>(
            "applicantName" to cleanApplicant,
            "nationalCodeOrRef" to order.nationalCodeOrRef.trim().take(60),
            "phone" to order.phone.trim().take(30),
            "description" to order.description.trim().take(1000),
            "attachmentName" to order.attachmentName.trim().take(160),
            "attachmentMime" to order.attachmentMime.trim().take(80),
            "status" to cleanStatus,
            "adminReply" to order.adminReply.trim().take(1000),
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

  suspend fun deleteOrder(userId: String, orderId: String): Result<Unit> {
    val path = "users/$userId/kafinetOrders/$orderId"
    return try {
      val uid = requireUserId()
      check(uid == userId)
      require(orderId.isNotBlank())
      ordersCol(uid).document(orderId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }
}
