package com.example.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.LocalPrefsStore
import com.example.data.MlmVpnProfile
import com.example.data.NetworkMonitor
import com.example.data.SyncedCollection
import com.example.mlmvpn.MlmConfigParser
import com.example.mlmvpn.MlmEngineType
import com.example.mlmvpn.MlmSplitMode
import com.example.mlmvpn.MlmSubUsageInfo
import com.example.mlmvpn.MlmVpnRepository
import com.example.mlmvpn.StudioHealthResponse
import com.example.vpn.MozaikSmartVpnService
import com.example.vpn.SmartVpnStats
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MlmVpnUiState(
  val isLoading: Boolean = true,
  val isOnline: Boolean = true,
  val hasPendingSync: Boolean = false,
  val activeEngine: MlmEngineType = MlmEngineType.MAE_ADAPTIVE,
  val splitMode: MlmSplitMode = MlmSplitMode.AUTO_GEO,
  val selectedProfileId: String = "",
  val profiles: List<MlmVpnProfile> = emptyList(),
  val subscriptionUrl: String = "",
  val subscriptionUsage: MlmSubUsageInfo? = null,
  val studioEndpoint: String = "",
  val studioToken: String = "",
  val studioHealth: StudioHealthResponse? = null,
  val customBypassDomainsCsv: String = "tgju.org,alanchand.com,app.kafineteiran.com",
  val vpnStats: SmartVpnStats = SmartVpnStats(),
  val isSyncingSubOrStudio: Boolean = false,
  val isScanningNodes: Boolean = false,
  val lastScannedCount: Int = 0,
  val statusMessage: String? = null,
  val errorMessage: String? = null,
) {
  val selectedProfile: MlmVpnProfile?
    get() = profiles.firstOrNull { it.id == selectedProfileId } ?: profiles.firstOrNull()

  val healthyNodeCount: Int
    get() = profiles.count { it.isHealthy }
}

class MlmVpnViewModel(
  private val repository: MlmVpnRepository,
  private val prefsStore: LocalPrefsStore,
  appContext: Context,
  private val currentUserId: String,
) : ViewModel() {

  private val ctx = appContext.applicationContext
  private val onlineFlow = NetworkMonitor.observeIsOnline(ctx)
  private val isSyncingFlow = MutableStateFlow(false)
  private val isScanningFlow = MutableStateFlow(false)
  private val lastScannedCountFlow = MutableStateFlow(0)
  private val subUsageFlow = MutableStateFlow<MlmSubUsageInfo?>(null)
  private val studioHealthFlow = MutableStateFlow<StudioHealthResponse?>(null)
  private val feedbackFlow = MutableStateFlow<Pair<String?, String?>>(null to null)

  private val corePrefsFlow =
    combine(
      prefsStore.vpnActiveEngineFlow,
      prefsStore.vpnSplitModeFlow,
      prefsStore.vpnSelectedProfileIdFlow,
      prefsStore.vpnCustomBypassDomainsFlow,
    ) { engineCode, splitCode, profileId, bypassCsv ->
      CoreVpnPrefs(
        engine = MlmEngineType.fromCode(engineCode),
        split = MlmSplitMode.fromCode(splitCode),
        profileId = profileId,
        bypassCsv = bypassCsv,
      )
    }

  private val remotePrefsFlow =
    combine(
      prefsStore.vpnSubscriptionUrlFlow,
      prefsStore.vpnStudioEndpointFlow,
      prefsStore.vpnStudioTokenFlow,
    ) { subUrl, studioUrl, studioToken ->
      Triple(subUrl, studioUrl, studioToken)
    }

  private val activityBundleFlow =
    combine(
      isSyncingFlow,
      isScanningFlow,
      lastScannedCountFlow,
      subUsageFlow,
      studioHealthFlow,
    ) { syncing, scanning, scannedCount, usage, health ->
      ActivityBundle(syncing, scanning, scannedCount, usage, health)
    }

  private val profilesFlow =
    repository.observeProfiles(currentUserId).catch { error ->
      if (error is CancellationException) throw error
      if (error !is FirebaseFirestoreException) {
        feedbackFlow.value = null to (error.localizedMessage ?: "VPN profiles load failed")
      }
      emit(SyncedCollection(emptyList(), hasPendingWrites = false, isFromCache = true))
    }

  private val localAndNetFlow =
    combine(
      onlineFlow,
      MozaikSmartVpnService.statsFlow,
      corePrefsFlow,
      remotePrefsFlow,
    ) { isOnline, stats, core, remote ->
      LocalNetBundle(isOnline, stats, core, remote)
    }

  private val stateAndActivityFlow =
    combine(profilesFlow, activityBundleFlow, feedbackFlow) { col, act, fb ->
      Triple(col, act, fb)
    }

  val uiState: StateFlow<MlmVpnUiState> =
    combine(localAndNetFlow, stateAndActivityFlow) { localNet, triple ->
      val (col, act, fb) = triple
      MlmVpnUiState(
        isLoading = false,
        isOnline = localNet.isOnline,
        hasPendingSync = col.hasPendingWrites,
        activeEngine = localNet.core.engine,
        splitMode = localNet.core.split,
        selectedProfileId = localNet.core.profileId,
        profiles = col.items,
        subscriptionUrl = localNet.remote.first,
        subscriptionUsage = act.usage,
        studioEndpoint = localNet.remote.second,
        studioToken = localNet.remote.third,
        studioHealth = act.health,
        customBypassDomainsCsv = localNet.core.bypassCsv,
        vpnStats = localNet.stats,
        isSyncingSubOrStudio = act.syncing,
        isScanningNodes = act.scanning,
        lastScannedCount = act.scannedCount,
        statusMessage = fb.first,
        errorMessage = fb.second,
      )
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000L),
      initialValue = MlmVpnUiState(),
    )

  fun clearMessages() {
    feedbackFlow.value = null to null
  }

  fun selectEngine(engine: MlmEngineType) {
    viewModelScope.launch {
      prefsStore.setVpnActiveEngine(engine.code)
      if (uiState.value.vpnStats.isRunning) {
        startVpnTunnel()
      }
    }
  }

  fun selectSplitMode(mode: MlmSplitMode) {
    viewModelScope.launch {
      prefsStore.setVpnSplitMode(mode.code)
      if (uiState.value.vpnStats.isRunning) {
        startVpnTunnel()
      }
    }
  }

  fun selectProfile(profileId: String) {
    viewModelScope.launch {
      prefsStore.setVpnSelectedProfileId(profileId)
      if (uiState.value.vpnStats.isRunning) {
        startVpnTunnel()
      }
    }
  }

  fun saveCustomBypassDomains(csv: String) {
    viewModelScope.launch {
      prefsStore.setVpnCustomBypassDomains(csv)
      feedbackFlow.value = "قوانین تفکیک دامنه ذخیره شد" to null
      if (uiState.value.vpnStats.isRunning) {
        startVpnTunnel()
      }
    }
  }

  fun startVpnTunnel() {
    val state = uiState.value
    val activeNode = state.selectedProfile
    MozaikSmartVpnService.start(
      context = ctx,
      engineCode = state.activeEngine.code,
      splitModeCode = state.splitMode.code,
      profileName = activeNode?.name ?: "MLM ${state.activeEngine.displayName}",
      endpointHost = activeNode?.host ?: "1.1.1.1",
      endpointPort = activeNode?.port ?: state.activeEngine.defaultPort,
      customBypassCsv = state.customBypassDomainsCsv,
    )
  }

  fun stopVpnTunnel() {
    MozaikSmartVpnService.stop(ctx)
  }

  fun importConfigsFromText(rawText: String) {
    viewModelScope.launch {
      val parsed = MlmConfigParser.parseAnyConfigInput(rawText, source = "CUSTOM")
      if (parsed.isEmpty()) {
        feedbackFlow.value = null to "هیچ کانفیگ معتبری (vless/vmess/trojan/ss/wg) پیدا نشد"
        return@launch
      }
      var savedCount = 0
      var firstId = ""
      parsed.forEach { p ->
        val withEngine = p.copy(engineType = uiState.value.activeEngine.code)
        val res = repository.saveProfile(currentUserId, withEngine)
        res.onSuccess { id ->
          savedCount++
          if (firstId.isBlank()) firstId = id
        }
      }
      if (firstId.isNotBlank() && uiState.value.selectedProfileId.isBlank()) {
        prefsStore.setVpnSelectedProfileId(firstId)
      }
      feedbackFlow.value = "$savedCount کانفیگ با موفقیت ذخیره شد" to null
    }
  }

  fun saveManualProfile(
    name: String,
    protocol: String,
    host: String,
    port: Int,
    sni: String,
    engine: MlmEngineType,
  ) {
    viewModelScope.launch {
      val profile =
        MlmVpnProfile(
          name = name.ifBlank { "$protocol • $host:$port" },
          protocol = protocol,
          host = host.trim(),
          port = port,
          sni = sni.trim().ifBlank { host.trim() },
          engineType = engine.code,
          source = "CUSTOM",
          clientTimeMs = System.currentTimeMillis(),
        )
      val builtUri = MlmConfigParser.buildShareableUri(profile, engine)
      val res = repository.saveProfile(currentUserId, profile.copy(rawUri = builtUri))
      res.onSuccess { id ->
        prefsStore.setVpnSelectedProfileId(id)
        feedbackFlow.value = "پروفایل سرور اختصاصی ذخیره شد" to null
      }.onFailure { e ->
        feedbackFlow.value = null to (e.localizedMessage ?: "خطا در ذخیره پروفایل")
      }
    }
  }

  fun deleteProfile(profileId: String) {
    viewModelScope.launch {
      repository.deleteProfile(currentUserId, profileId)
    }
  }

  fun syncSubscriptionUrl(url: String) {
    if (isSyncingFlow.value) return
    viewModelScope.launch {
      isSyncingFlow.value = true
      prefsStore.setVpnSubscriptionUrl(url)
      val result = repository.fetchSubscription(url)
      result
        .onSuccess { fetched ->
          subUsageFlow.value = fetched.usageInfo
          if (fetched.profiles.isEmpty()) {
            feedbackFlow.value = null to "اشتراک باز شد اما کانفیگی در آن نبود"
          } else {
            var count = 0
            fetched.profiles.forEach { prof ->
              repository.saveProfile(currentUserId, prof).onSuccess { count++ }
            }
            feedbackFlow.value = "$count سرور از لینک اشتراک همگام‌سازی شد" to null
          }
        }
        .onFailure { e ->
          feedbackFlow.value = null to ("خطا در دریافت اشتراک: ${e.localizedMessage ?: "نامشخص"}")
        }
      isSyncingFlow.value = false
    }
  }

  fun saveAndSyncStudio(baseUrl: String, bearerToken: String) {
    if (isSyncingFlow.value) return
    viewModelScope.launch {
      isSyncingFlow.value = true
      prefsStore.setVpnStudioEndpoint(baseUrl)
      prefsStore.setVpnStudioToken(bearerToken)

      val healthRes = repository.checkStudioHealth(baseUrl, bearerToken)
      healthRes.onSuccess { studioHealthFlow.value = it }

      val nodesRes = repository.fetchStudioNodes(baseUrl, bearerToken)
      nodesRes
        .onSuccess { nodes ->
          var saved = 0
          var firstId = ""
          nodes.forEach { n ->
            repository.saveProfile(currentUserId, n).onSuccess { id ->
              saved++
              if (firstId.isBlank()) firstId = id
            }
          }
          if (firstId.isNotBlank()) prefsStore.setVpnSelectedProfileId(firstId)
          feedbackFlow.value = "اتصال به سرور استودیو برقرار شد ($saved نود همگام شد)" to null
        }
        .onFailure { e ->
          feedbackFlow.value = null to ("خطا در اتصال به سرور استودیو: ${e.localizedMessage ?: "ناموفق"}")
        }
      isSyncingFlow.value = false
    }
  }

  fun scanAllNodesLatency() {
    if (isScanningFlow.value) return
    val currentProfiles = uiState.value.profiles
    if (currentProfiles.isEmpty()) return
    viewModelScope.launch {
      isScanningFlow.value = true
      lastScannedCountFlow.value = 0
      var bestId = uiState.value.selectedProfileId
      var bestLatency = Long.MAX_VALUE
      var healthyCount = 0

      currentProfiles.forEachIndexed { idx, prof ->
        val (latency, ok) = repository.probeProfileLatency(prof)
        lastScannedCountFlow.value = idx + 1
        if (ok) {
          healthyCount++
          if (latency in 1..bestLatency) {
            bestLatency = latency
            bestId = prof.id
          }
        }
        repository.saveProfile(
          currentUserId,
          prof.copy(latencyMs = latency, isHealthy = ok),
        )
      }
      if (bestId.isNotBlank() && bestLatency < Long.MAX_VALUE) {
        prefsStore.setVpnSelectedProfileId(bestId)
      }
      feedbackFlow.value = "اسکن کامل شد: $healthyCount سرور سالم از ${currentProfiles.size}" to null
      isScanningFlow.value = false
    }
  }

  private data class CoreVpnPrefs(
    val engine: MlmEngineType,
    val split: MlmSplitMode,
    val profileId: String,
    val bypassCsv: String,
  )

  private data class ActivityBundle(
    val syncing: Boolean,
    val scanning: Boolean,
    val scannedCount: Int,
    val usage: MlmSubUsageInfo?,
    val health: StudioHealthResponse?,
  )

  private data class LocalNetBundle(
    val isOnline: Boolean,
    val stats: SmartVpnStats,
    val core: CoreVpnPrefs,
    val remote: Triple<String, String, String>,
  )
}
