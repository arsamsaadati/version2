package com.example.mlmvpn

import android.content.Context
import com.example.R
import com.example.data.MlmVpnProfile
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
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject

class MlmVpnRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
  private val httpClient: OkHttpClient = defaultHttpClient,
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private fun requireUserId(): String =
    auth.currentUser?.uid
      ?: throw IllegalStateException("User must be signed in before accessing VPN profiles.")

  private fun profilesCol(uid: String) =
    db.collection("users").document(uid).collection("vpnProfiles")

  fun observeProfiles(userId: String): Flow<SyncedCollection<MlmVpnProfile>> = flow {
    val uid = requireUserId()
    check(uid == userId)
    val path = "users/$uid/vpnProfiles"
    emitAll(
      profilesCol(uid)
        .snapshots(MetadataChanges.INCLUDE)
        .map { snap ->
          SyncedCollection(
            items =
              snap
                .toObjects(
                  MlmVpnProfile::class.java,
                  DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                )
                .sortedWith(
                  compareByDescending<MlmVpnProfile> { it.isHealthy }
                    .thenBy { if (it.latencyMs in 1..60000) it.latencyMs else Long.MAX_VALUE }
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

  suspend fun saveProfile(userId: String, profile: MlmVpnProfile): Result<String> {
    val isNew = profile.id.isBlank()
    val path = "users/$userId/vpnProfiles/${profile.id}"
    return try {
      val uid = requireUserId()
      check(uid == userId)
      val col = profilesCol(uid)
      val docRef = if (isNew) col.document() else col.document(profile.id)
      val cleanHost = profile.host.trim().take(200)
      val cleanName = profile.name.trim().ifBlank { "${profile.protocol} • $cleanHost" }.take(120)
      require(cleanHost.isNotEmpty() && profile.port in 1..65535) {
        "Invalid server host or port"
      }
      val cleanProtocol = profile.protocol.uppercase().let {
        if (it in ALLOWED_PROTOCOLS) it else "VLESS"
      }
      val cleanEngine = MlmEngineType.fromCode(profile.engineType).code
      val cleanSource = profile.source.uppercase().let {
        if (it in ALLOWED_SOURCES) it else "CUSTOM"
      }
      val nowMs = if (profile.clientTimeMs > 0L) profile.clientTimeMs else System.currentTimeMillis()

      if (isNew) {
        val payload =
          mapOf<String, Any?>(
            "name" to cleanName,
            "protocol" to cleanProtocol,
            "host" to cleanHost,
            "port" to profile.port,
            "rawUri" to profile.rawUri.take(2000),
            "engineType" to cleanEngine,
            "sni" to profile.sni.trim().take(120),
            "country" to profile.country.trim().ifBlank { "GLOBAL" }.take(24),
            "latencyMs" to profile.latencyMs.coerceIn(-1L, 60000L),
            "isHealthy" to profile.isHealthy,
            "source" to cleanSource,
            "clientTimeMs" to nowMs,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        docRef.set(payload).await()
      } else {
        val updates =
          mapOf<String, Any?>(
            "name" to cleanName,
            "protocol" to cleanProtocol,
            "host" to cleanHost,
            "port" to profile.port,
            "rawUri" to profile.rawUri.take(2000),
            "engineType" to cleanEngine,
            "sni" to profile.sni.trim().take(120),
            "country" to profile.country.trim().ifBlank { "GLOBAL" }.take(24),
            "latencyMs" to profile.latencyMs.coerceIn(-1L, 60000L),
            "isHealthy" to profile.isHealthy,
            "source" to cleanSource,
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

  suspend fun deleteProfile(userId: String, profileId: String): Result<Unit> {
    val path = "users/$userId/vpnProfiles/$profileId"
    return try {
      val uid = requireUserId()
      check(uid == userId)
      require(profileId.isNotBlank())
      profilesCol(uid).document(profileId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  suspend fun fetchSubscription(url: String): Result<SubscriptionFetchResult> =
    withContext(Dispatchers.IO) {
      runCatching {
        val cleanUrl = url.trim()
        require(cleanUrl.startsWith("http://") || cleanUrl.startsWith("https://")) {
          "Invalid subscription URL"
        }
        val req =
          Request.Builder()
            .url(cleanUrl)
            .header("User-Agent", "MLMVPN-MozaikKar/3.0")
            .get()
            .build()
        httpClient.newCall(req).execute().use { resp ->
          if (!resp.isSuccessful) error("HTTP ${resp.code}")
          val body = resp.body?.string().orEmpty()
          val usageHeader = resp.header("Subscription-Userinfo")
          val usageInfo = MlmConfigParser.parseSubscriptionUserinfo(usageHeader)
          val profiles = MlmConfigParser.parseAnyConfigInput(body, source = "SUBSCRIPTION")
          SubscriptionFetchResult(profiles = profiles, usageInfo = usageInfo)
        }
      }
    }

  suspend fun checkStudioHealth(baseUrl: String, bearerToken: String): Result<StudioHealthResponse> =
    withContext(Dispatchers.IO) {
      runCatching {
        val root = normalizeStudioBase(baseUrl)
        val req =
          Request.Builder()
            .url("$root/v1/health")
            .apply {
              if (bearerToken.isNotBlank()) {
                header("Authorization", "Bearer ${bearerToken.trim()}")
              }
            }
            .get()
            .build()
        httpClient.newCall(req).execute().use { resp ->
          if (!resp.isSuccessful) error("Studio HTTP ${resp.code}")
          val json = JSONObject(resp.body?.string().orEmpty())
          StudioHealthResponse(
            ok = json.optBoolean("ok", true),
            version = json.optString("version", "mlm-studio-v1"),
            nodeCount = json.optInt("nodeCount", 0),
            message = json.optString("message", "Connected"),
          )
        }
      }
    }

  suspend fun fetchStudioNodes(baseUrl: String, bearerToken: String): Result<List<MlmVpnProfile>> =
    withContext(Dispatchers.IO) {
      runCatching {
        val root = normalizeStudioBase(baseUrl)
        val req =
          Request.Builder()
            .url("$root/v1/nodes")
            .apply {
              if (bearerToken.isNotBlank()) {
                header("Authorization", "Bearer ${bearerToken.trim()}")
              }
            }
            .get()
            .build()
        httpClient.newCall(req).execute().use { resp ->
          if (!resp.isSuccessful) error("Studio Nodes HTTP ${resp.code}")
          val raw = resp.body?.string().orEmpty()
          val arr =
            if (raw.trim().startsWith("[")) {
              JSONArray(raw)
            } else {
              JSONObject(raw).optJSONArray("nodes") ?: JSONArray()
            }
          val out = mutableListOf<MlmVpnProfile>()
          for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val host = obj.optString("host").trim()
            val port = obj.optInt("port", 443)
            if (host.isEmpty() || port !in 1..65535) continue
            val uri = obj.optString("uri").trim()
            val protocol = obj.optString("protocol", "VLESS").uppercase()
            val engine = MlmEngineType.fromCode(obj.optString("engine")).code
            out +=
              MlmVpnProfile(
                name = obj.optString("name", "$protocol • $host"),
                protocol = if (protocol in ALLOWED_PROTOCOLS) protocol else "VLESS",
                host = host,
                port = port,
                rawUri = uri,
                engineType = engine,
                sni = obj.optString("sni", host),
                country = obj.optString("country", "GLOBAL"),
                source = "STUDIO",
                clientTimeMs = System.currentTimeMillis(),
              )
          }
          out
        }
      }
    }

  suspend fun probeProfileLatency(profile: MlmVpnProfile): Pair<Long, Boolean> =
    withContext(Dispatchers.IO) {
      val host = profile.host.trim()
      val port = profile.port
      if (host.isEmpty() || port !in 1..65535) return@withContext (-1L to false)
      val t0 = System.currentTimeMillis()
      try {
        Socket().use { socket ->
          socket.connect(InetSocketAddress(host, port), 3500)
          if (port in TLS_PORTS && profile.protocol != "WIREGUARD") {
            val factory = SSLSocketFactory.getDefault() as SSLSocketFactory
            val ssl = factory.createSocket(socket, host, port, true) as SSLSocket
            ssl.soTimeout = 3000
            ssl.startHandshake()
            ssl.close()
          }
        }
        val elapsed = (System.currentTimeMillis() - t0).coerceAtLeast(1L)
        elapsed to true
      } catch (_: Exception) {
        -1L to false
      }
    }

  private fun normalizeStudioBase(baseUrl: String): String {
    val cleaned = baseUrl.trim().trimEnd('/')
    require(cleaned.startsWith("http://") || cleaned.startsWith("https://")) {
      "Studio URL must start with http:// or https://"
    }
    return cleaned
  }

  companion object {
    private val ALLOWED_PROTOCOLS = setOf("VLESS", "VMESS", "TROJAN", "SHADOWSOCKS", "WIREGUARD", "MASQUE")
    private val ALLOWED_SOURCES = setOf("CUSTOM", "SUBSCRIPTION", "STUDIO")
    private val TLS_PORTS = setOf(443, 8443, 2053, 2083, 2087, 2096)

    private val defaultHttpClient =
      OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()
  }
}
