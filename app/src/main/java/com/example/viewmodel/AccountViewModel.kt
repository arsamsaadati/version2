package com.example.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CachedLiveRate
import com.example.data.Craftsman
import com.example.data.CraftsmanRepository
import com.example.data.CraftsmanSettings
import com.example.data.GoalMetricMode
import com.example.data.LiveExchangeRateService
import com.example.data.LocalPrefsStore
import com.example.data.NetworkMonitor
import com.example.data.NetworkStatusSnapshot
import com.example.data.PaymentEntry
import com.example.data.RateSourcePreference
import com.example.data.SitePhotoEntry
import com.example.data.SyncedCollection
import com.example.data.SyncedDocument
import com.example.data.WorkLogEntry
import com.example.data.WorkShiftType
import com.example.util.JalaliCalendar
import com.example.util.PasswordHasher
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToLong
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class GoalPacingStatus {
  REACHED,
  AHEAD,
  ON_TRACK,
  BEHIND,
}

data class TargetFundProgress(
  val goalLira: Double,
  val currentLira: Double,
  val remainingLira: Double,
  val dailyWageLira: Double,
  val totalWorkDaysForGoal: Int,
  val workedDaysInCycle: Int,
  val offDaysInCycle: Int,
  val autoCalcGoalDays: Boolean,
  val metricMode: GoalMetricMode,
  val cycleDays: Int,
  val daysElapsed: Int,
  val daysRemaining: Int,
  val startDateIso: String,
  val endDateIso: String,
  val projectedFinishDateIso: String,
  val moneyProgress: Float,
  val timeProgress: Float,
  val requiredDailyLira: Double,
  val currentDailyPaceLira: Double,
  val estimatedWorkDaysLeft: Int,
  val pacingStatus: GoalPacingStatus,
)

data class CraftsmanBalanceSummary(
  val craftsmanId: String,
  val craftsmanName: String,
  val workedDays: Int,
  val offDays: Int,
  val areaSqM: Double,
  val earnedLira: Double,
  val receivedLira: Double,
  val earnedToman: Long,
  val receivedToman: Long,
) {
  val netBalanceLira: Double
    get() = earnedLira - receivedLira

  val netBalanceToman: Long
    get() = earnedToman - receivedToman
}

data class AccountUiState(
  val isLoading: Boolean = true,
  val settings: CraftsmanSettings = CraftsmanSettings(),
  val hasRemoteSettingsDoc: Boolean = false,
  val isUnlocked: Boolean = false,
  val loginError: Boolean = false,
  val isOnline: Boolean = true,
  val networkSnapshot: NetworkStatusSnapshot = NetworkStatusSnapshot(),
  val alwaysRunInBackground: Boolean = true,
  val hideWifiAs4GPlus: Boolean = false,
  val globalOverlay4GPlus: Boolean = true,
  val hasPendingSync: Boolean = false,
  val isFetchingRate: Boolean = false,
  val cachedLiveRate: CachedLiveRate = CachedLiveRate(),
  val craftsmen: List<Craftsman> = emptyList(),
  val workLogs: List<WorkLogEntry> = emptyList(),
  val payments: List<PaymentEntry> = emptyList(),
  val sitePhotos: List<SitePhotoEntry> = emptyList(),
  val errorMessage: String? = null,
  val statusMessage: String? = null,
) {
  val effectiveLiraRateToman: Long
    get() =
      if (settings.autoLiveRateEnabled && cachedLiveRate.liraRateToman > 1L) {
        cachedLiveRate.liraRateToman
      } else {
        settings.liraRateToman.coerceAtLeast(1L)
      }

  val effectiveDefaultDailyWageLira: Double
    get() =
      if (settings.defaultDailyWageLira > 0.0) {
        settings.defaultDailyWageLira
      } else {
        (settings.defaultDailyWageToman.toDouble() / effectiveLiraRateToman.coerceAtLeast(1L)).coerceAtLeast(0.0)
      }

  val totalEarnedLira: Double
    get() = workLogs.filter { it.worked }.sumOf { effectiveWorkLira(it) }

  val totalReceivedLira: Double
    get() = payments.sumOf { effectivePaymentLira(it) }

  val netBalanceLira: Double
    get() = totalEarnedLira - totalReceivedLira

  val totalEarnedToman: Long
    get() = (totalEarnedLira * effectiveLiraRateToman).roundToLong()

  val totalReceivedToman: Long
    get() = (totalReceivedLira * effectiveLiraRateToman).roundToLong()

  val netBalanceToman: Long
    get() = totalEarnedToman - totalReceivedToman

  val totalWorkedDays: Int
    get() = workLogs.count { it.worked }

  val totalOffDays: Int
    get() = workLogs.count { !it.worked }

  val totalAreaSqM: Double
    get() = workLogs.filter { it.worked }.sumOf { it.areaSqM }

  val hasLoggedToday: Boolean
    get() {
      val todayIso = JalaliCalendar.today().dateIso
      return workLogs.any { it.dateIso == todayIso }
    }

  val targetFundProgress: TargetFundProgress
    get() = computeTargetFundProgress(JalaliCalendar.today().dateIso)

  fun computeTargetFundProgress(todayIso: String): TargetFundProgress {
    val goal = settings.savingsGoalLira.coerceAtLeast(0.0)
    val wage = effectiveDefaultDailyWageLira
    val totalWorkDaysForGoal =
      if (wage > 0.0 && goal > 0.0) ceil(goal / wage).toInt() else 0

    val startIso =
      settings.cycleStartDateIso.takeIf { it.length == 10 }
        ?: workLogs.minOfOrNull { it.dateIso }?.takeIf { it.length == 10 }
        ?: todayIso

    val cycleLogs = workLogs.filter { it.dateIso >= startIso }
    val workedDaysInCycle = cycleLogs.count { it.worked }
    val offDaysInCycle = cycleLogs.count { !it.worked }

    val cycleDays =
      if (settings.autoCalcGoalDays && totalWorkDaysForGoal > 0) {
        (totalWorkDaysForGoal + offDaysInCycle).coerceIn(1, 3650)
      } else {
        settings.targetCycleDays.coerceIn(1, 3650)
      }

    val endIso = JalaliCalendar.addDaysIso(startIso, cycleDays)
    val elapsed = JalaliCalendar.daysBetweenIso(startIso, todayIso).coerceIn(0, cycleDays)
    val remainingDays = (cycleDays - elapsed).coerceAtLeast(0)
    val mode = GoalMetricMode.fromCode(settings.goalMetricMode)

    val current =
      when (mode) {
        GoalMetricMode.BALANCE -> netBalanceLira.coerceAtLeast(0.0)
        GoalMetricMode.EARNED -> totalEarnedLira
        GoalMetricMode.RECEIVED -> totalReceivedLira
      }
    val remainingLira = (goal - current).coerceAtLeast(0.0)
    val moneyPct = if (goal > 0.0) (current / goal).toFloat().coerceIn(0f, 1f) else 0f
    val timePct = (elapsed.toFloat() / cycleDays.toFloat()).coerceIn(0f, 1f)
    val reqDaily =
      if (remainingDays > 0) remainingLira / remainingDays.toDouble() else remainingLira
    val curPace = if (elapsed > 0) current / elapsed.toDouble() else current
    val estWorkDays = if (wage > 0.0) ceil(remainingLira / wage).toInt() else 0
    val projectedFinishIso = JalaliCalendar.addDaysIso(todayIso, estWorkDays)

    val pacing =
      when {
        goal > 0.0 && remainingLira <= 0.01 -> GoalPacingStatus.REACHED
        moneyPct >= timePct + 0.03f -> GoalPacingStatus.AHEAD
        moneyPct >= timePct - 0.06f -> GoalPacingStatus.ON_TRACK
        else -> GoalPacingStatus.BEHIND
      }

    return TargetFundProgress(
      goalLira = goal,
      currentLira = current,
      remainingLira = remainingLira,
      dailyWageLira = wage,
      totalWorkDaysForGoal = totalWorkDaysForGoal,
      workedDaysInCycle = workedDaysInCycle,
      offDaysInCycle = offDaysInCycle,
      autoCalcGoalDays = settings.autoCalcGoalDays,
      metricMode = mode,
      cycleDays = cycleDays,
      daysElapsed = elapsed,
      daysRemaining = remainingDays,
      startDateIso = startIso,
      endDateIso = endIso,
      projectedFinishDateIso = projectedFinishIso,
      moneyProgress = moneyPct,
      timeProgress = timePct,
      requiredDailyLira = reqDaily,
      currentDailyPaceLira = curPace,
      estimatedWorkDaysLeft = estWorkDays,
      pacingStatus = pacing,
    )
  }

  val craftsmanBalances: List<CraftsmanBalanceSummary>
    get() {
      val namesMap = linkedMapOf<String, String>()
      craftsmen.forEach { namesMap[it.id] = it.name }
      workLogs.forEach {
        if (it.craftsmanName.isNotBlank()) {
          namesMap.putIfAbsent(it.craftsmanId.ifBlank { it.craftsmanName }, it.craftsmanName)
        }
      }
      payments.forEach {
        if (it.craftsmanName.isNotBlank()) {
          namesMap.putIfAbsent(it.craftsmanId.ifBlank { it.craftsmanName }, it.craftsmanName)
        }
      }

      return namesMap.entries
        .map { (idKey, name) ->
          val logsFor =
            workLogs.filter {
              (it.craftsmanId.isNotBlank() && it.craftsmanId == idKey) ||
                (it.craftsmanId.isBlank() && it.craftsmanName == name)
            }
          val paysFor =
            payments.filter {
              (it.craftsmanId.isNotBlank() && it.craftsmanId == idKey) ||
                (it.craftsmanId.isBlank() && it.craftsmanName == name)
            }
          val eLira = logsFor.filter { it.worked }.sumOf { effectiveWorkLira(it) }
          val rLira = paysFor.sumOf { effectivePaymentLira(it) }
          CraftsmanBalanceSummary(
            craftsmanId = idKey,
            craftsmanName = name,
            workedDays = logsFor.count { it.worked },
            offDays = logsFor.count { !it.worked },
            areaSqM = logsFor.filter { it.worked }.sumOf { it.areaSqM },
            earnedLira = eLira,
            receivedLira = rLira,
            earnedToman = (eLira * effectiveLiraRateToman).roundToLong(),
            receivedToman = (rLira * effectiveLiraRateToman).roundToLong(),
          )
        }
        .sortedByDescending { abs(it.netBalanceLira) }
    }

  companion object {
    fun effectiveWorkLira(w: WorkLogEntry): Double {
      if (!w.worked) return 0.0
      return if (w.wageLira > 0.0 || w.bonusLira != 0.0) {
        (w.wageLira + w.bonusLira).coerceAtLeast(0.0)
      } else {
        w.wageToman.toDouble() / w.liraRateAtDate.coerceAtLeast(1L).toDouble()
      }
    }

    fun effectivePaymentLira(p: PaymentEntry): Double {
      return if (p.amountLira > 0.0) {
        p.amountLira
      } else {
        p.amountToman.toDouble() / p.liraRateAtDate.coerceAtLeast(1L).toDouble()
      }
    }
  }
}

class AccountViewModel(
  private val repository: CraftsmanRepository,
  private val prefsStore: LocalPrefsStore,
  appContext: Context,
  private val currentUserId: String,
) : ViewModel() {

  private val ctx = appContext.applicationContext
  private val _localAuth = MutableStateFlow(LocalAuthState())
  private val _feedback = MutableStateFlow<Pair<String?, String?>>(null to null)
  private val _fetchingRate = MutableStateFlow(false)
  private var autoRateLoopJob: Job? = null

  private data class LocalAuthState(
    val unlocked: Boolean = false,
    val loginError: Boolean = false,
  )

  private val settingsFlow =
    repository.observeSettings(currentUserId).onEach { synced ->
      synced.data?.let { remote ->
        prefsStore.setLanguageCode(remote.languageCode)
        prefsStore.setSelectedThemeId(remote.selectedThemeId)
      }
    }

  private val networkSnapshotFlow = NetworkMonitor.observeNetworkStatus(appContext)
  private val onlineFlow = networkSnapshotFlow.map { it.isOnline }.distinctUntilChanged()

  private val displayPrefsStreams =
    combine(
      networkSnapshotFlow,
      prefsStore.alwaysRunInBackgroundFlow,
      prefsStore.hideWifiAs4GPlusFlow,
      prefsStore.globalOverlay4GPlusFlow,
    ) { netSnap, alwaysRun, hideWifi, globalOverlay ->
      DisplayPrefsBundle(netSnap, alwaysRun, hideWifi, globalOverlay)
    }

  private val primaryStreams =
    combine(
      settingsFlow,
      repository.observeCraftsmen(currentUserId),
      repository.observeWorkLogs(currentUserId),
      repository.observePayments(currentUserId),
      repository.observeSitePhotos(currentUserId),
    ) { settings, craftsmen, logs, payments, photos ->
      FiveStreams(settings, craftsmen, logs, payments, photos)
    }

  private val deviceStreams =
    combine(
      displayPrefsStreams,
      prefsStore.cachedLiveRateFlow,
      _fetchingRate,
      _localAuth,
      _feedback,
    ) { displayPrefs, cachedRate, fetchingRate, authState, feedback ->
      DeviceBundle(
        networkSnapshot = displayPrefs.networkSnapshot,
        alwaysRunInBackground = displayPrefs.alwaysRunInBackground,
        hideWifiAs4GPlus = displayPrefs.hideWifiAs4GPlus,
        globalOverlay4GPlus = displayPrefs.globalOverlay4GPlus,
        cachedRate = cachedRate,
        fetchingRate = fetchingRate,
        authState = authState,
        feedback = feedback,
      )
    }

  val uiState: StateFlow<AccountUiState> =
    combine(primaryStreams, deviceStreams) { cloud, dev ->
        val remoteSettings = cloud.settings.data
        val effectiveSettings = remoteSettings ?: CraftsmanSettings()
        val unlocked = !effectiveSettings.appLockEnabled || dev.authState.unlocked
        val pending =
          cloud.settings.hasPendingWrites ||
            cloud.craftsmen.hasPendingWrites ||
            cloud.logs.hasPendingWrites ||
            cloud.payments.hasPendingWrites ||
            cloud.photos.hasPendingWrites

        AccountUiState(
          isLoading = false,
          settings = effectiveSettings,
          hasRemoteSettingsDoc = remoteSettings != null,
          isUnlocked = unlocked,
          loginError = dev.authState.loginError,
          isOnline = dev.networkSnapshot.isOnline,
          networkSnapshot = dev.networkSnapshot,
          alwaysRunInBackground = dev.alwaysRunInBackground,
          hideWifiAs4GPlus = dev.hideWifiAs4GPlus,
          globalOverlay4GPlus = dev.globalOverlay4GPlus,
          hasPendingSync = pending,
          isFetchingRate = dev.fetchingRate,
          cachedLiveRate = dev.cachedRate,
          craftsmen = cloud.craftsmen.items,
          workLogs = cloud.logs.items,
          payments = cloud.payments.items,
          sitePhotos = cloud.photos.items,
          errorMessage = dev.feedback.first,
          statusMessage = dev.feedback.second,
        )
      }
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val root = firestoreError ?: error
        Log.w(TAG, "Error observing accounting streams", root)
        emit(
          AccountUiState(
            isLoading = false,
            errorMessage = root.localizedMessage ?: "خطا در بارگذاری اطلاعات",
          )
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = AccountUiState(isLoading = true),
      )

  init {
    viewModelScope.launch {
      combine(
        onlineFlow,
        settingsFlow.map { it.data?.autoLiveRateEnabled ?: true },
      ) { online, autoEnabled ->
        online && autoEnabled
      }
        .distinctUntilChanged()
        .collect { shouldAutoFetch ->
          autoRateLoopJob?.cancel()
          if (shouldAutoFetch) {
            autoRateLoopJob =
              viewModelScope.launch {
                // Immediate fetch on startup / reconnect, with automatic short retries if transient error
                var fetchedOk = false
                var attempt = 0
                while (isActive && !fetchedOk && attempt < 3) {
                  fetchedOk = performLiveRateFetch(silent = true)
                  attempt++
                  if (!fetchedOk) delay(4_000L)
                }
                // Keep live rate fresh automatically in the background every 3 minutes
                while (isActive) {
                  delay(180_000L)
                  performLiveRateFetch(silent = true)
                }
              }
          }
        }
    }
  }

  fun onAppForegrounded() {
    refreshLiveRateIfStale(maxAgeMs = 20_000L)
  }

  fun refreshLiveRateIfStale(maxAgeMs: Long = 20_000L) {
    val state = uiState.value
    if (!state.isOnline || !state.settings.autoLiveRateEnabled) return
    val age = System.currentTimeMillis() - state.cachedLiveRate.updatedAtMillis
    if (state.cachedLiveRate.updatedAtMillis <= 0L || age >= maxAgeMs) {
      refreshLiveRate(silent = true)
    }
  }

  fun refreshLiveRate(silent: Boolean = false) {
    if (_fetchingRate.value) return
    viewModelScope.launch { performLiveRateFetch(silent = silent) }
  }

  private suspend fun performLiveRateFetch(silent: Boolean): Boolean {
    if (_fetchingRate.value) return true
    _fetchingRate.value = true
    val preference = RateSourcePreference.fromCode(uiState.value.settings.rateSourceMode)
    val result = LiveExchangeRateService.fetchLiveTryToToman(preference = preference)
    _fetchingRate.value = false
    var succeeded = false
    result
      .onSuccess { live ->
        succeeded = true
        prefsStore.saveCachedLiveRate(
          CachedLiveRate(
            liraRateToman = live.liraRateToman,
            tgjuTryToman = live.tgjuTryToman,
            alanchandTryToman = live.alanchandTryToman,
            usdRateToman = live.usdRateToman,
            gold18Toman = live.gold18Toman,
            updatedAtMillis = live.fetchedAtMillis,
            sourceLabel = live.sourceLabel,
          )
        )
        val state = uiState.value
        if (state.settings.autoLiveRateEnabled && state.hasRemoteSettingsDoc) {
          repository.ensureOrSaveSettings(
            userId = currentUserId,
            settings = state.settings.copy(liraRateToman = live.liraRateToman),
            isCreate = false,
          )
        }
      }
      .onFailure { e ->
        if (!silent) {
          _feedback.value = (e.localizedMessage ?: "دریافت قیمت خرید از TGJU و الانچند ناموفق بود") to null
        }
      }
    return succeeded
  }

  fun setAlwaysRunInBackground(enabled: Boolean) {
    viewModelScope.launch { prefsStore.setAlwaysRunInBackground(enabled) }
  }

  fun setHideWifiAs4GPlus(enabled: Boolean) {
    viewModelScope.launch {
      prefsStore.setHideWifiAs4GPlus(enabled)
      if (uiState.value.alwaysRunInBackground) {
        com.example.service.KeepAliveService.refresh(ctx)
      }
    }
  }

  fun setGlobalOverlay4GPlus(enabled: Boolean) {
    viewModelScope.launch {
      prefsStore.setGlobalOverlay4GPlus(enabled)
      if (uiState.value.alwaysRunInBackground) {
        com.example.service.KeepAliveService.refresh(ctx)
      }
    }
  }

  fun attemptCraftsmanLogin(username: String, password: String) {
    val currentSettings = uiState.value.settings
    val cleanUser = username.trim()
    val validUser = cleanUser == currentSettings.appUsername
    val validPass = PasswordHasher.verifyPassword(password, currentSettings.appPasswordHash)
    if (validUser && validPass) {
      unlockWithBiometricOrCredentials()
    } else {
      _localAuth.update { it.copy(loginError = true) }
    }
  }

  fun unlockWithBiometricOrCredentials() {
    val state = uiState.value
    _localAuth.update { it.copy(unlocked = true, loginError = false) }
    refreshLiveRateIfStale(maxAgeMs = 15_000L)
    if (!state.hasRemoteSettingsDoc) {
      viewModelScope.launch {
        val todayIso = JalaliCalendar.today().dateIso
        val seeded =
          if (state.settings.cycleStartDateIso.isBlank()) {
            state.settings.copy(cycleStartDateIso = todayIso)
          } else {
            state.settings
          }
        repository.ensureOrSaveSettings(currentUserId, seeded, isCreate = true)
      }
    }
  }

  fun lockAppNow() {
    _localAuth.update { it.copy(unlocked = false, loginError = false) }
  }

  fun clearMessages() {
    _feedback.value = null to null
  }

  fun setLanguage(code: String) {
    val state = uiState.value
    viewModelScope.launch {
      prefsStore.setLanguageCode(code)
      val updated = state.settings.copy(languageCode = code)
      val res =
        repository.ensureOrSaveSettings(
          userId = currentUserId,
          settings = updated,
          isCreate = !state.hasRemoteSettingsDoc,
        )
      res.onFailure { e -> _feedback.value = (e.localizedMessage ?: "Error") to null }
    }
  }

  fun setSelectedThemeId(themeId: String) {
    val state = uiState.value
    viewModelScope.launch {
      prefsStore.setSelectedThemeId(themeId)
      val updated = state.settings.copy(selectedThemeId = themeId)
      val res =
        repository.ensureOrSaveSettings(
          userId = currentUserId,
          settings = updated,
          isCreate = !state.hasRemoteSettingsDoc,
        )
      res.onFailure { e -> _feedback.value = (e.localizedMessage ?: "Error") to null }
    }
  }

  fun setAppLockEnabled(enabled: Boolean) {
    val state = uiState.value
    viewModelScope.launch {
      val updated = state.settings.copy(appLockEnabled = enabled)
      val res =
        repository.ensureOrSaveSettings(
          userId = currentUserId,
          settings = updated,
          isCreate = !state.hasRemoteSettingsDoc,
        )
      res.onFailure { e -> _feedback.value = (e.localizedMessage ?: "Error") to null }
    }
  }

  fun setBiometricEnabled(enabled: Boolean) {
    val state = uiState.value
    viewModelScope.launch {
      prefsStore.setBiometricEnabled(enabled)
      val updated = state.settings.copy(biometricEnabled = enabled)
      val res =
        repository.ensureOrSaveSettings(
          userId = currentUserId,
          settings = updated,
          isCreate = !state.hasRemoteSettingsDoc,
        )
      res.onFailure { e -> _feedback.value = (e.localizedMessage ?: "Error") to null }
    }
  }

  fun setAutoLiveRateEnabled(enabled: Boolean) {
    val state = uiState.value
    viewModelScope.launch {
      val updated = state.settings.copy(autoLiveRateEnabled = enabled)
      val res =
        repository.ensureOrSaveSettings(
          userId = currentUserId,
          settings = updated,
          isCreate = !state.hasRemoteSettingsDoc,
        )
      res.onFailure { e -> _feedback.value = (e.localizedMessage ?: "Error") to null }
      if (enabled) refreshLiveRate(silent = true)
    }
  }

  fun setRateSourceMode(mode: RateSourcePreference) {
    val state = uiState.value
    viewModelScope.launch {
      prefsStore.setRateSourceMode(mode.code)
      val updated = state.settings.copy(rateSourceMode = mode.code)
      val res =
        repository.ensureOrSaveSettings(
          userId = currentUserId,
          settings = updated,
          isCreate = !state.hasRemoteSettingsDoc,
        )
      res.onFailure { e -> _feedback.value = (e.localizedMessage ?: "Error") to null }
      refreshLiveRate(silent = true)
    }
  }

  fun updateCredentials(newUsername: String, newPassword: String, successMsg: String) {
    val cleanUser = newUsername.trim()
    if (cleanUser.length < 2 || newPassword.length < 2) {
      _feedback.value = "حداقل ۲ کاراکتر برای نام کاربری و رمز وارد کنید" to null
      return
    }
    val state = uiState.value
    viewModelScope.launch {
      val newHash = PasswordHasher.hashPassword(newPassword)
      val updated =
        state.settings.copy(appUsername = cleanUser, appPasswordHash = newHash)
      val res =
        repository.ensureOrSaveSettings(
          userId = currentUserId,
          settings = updated,
          isCreate = !state.hasRemoteSettingsDoc,
        )
      res
        .onSuccess { _feedback.value = null to successMsg }
        .onFailure { e -> _feedback.value = (e.localizedMessage ?: "Error") to null }
    }
  }

  fun updateFinanceDefaultsLira(
    defaultWageLira: Double,
    manualLiraRateToman: Long,
    successMsg: String,
  ) {
    val state = uiState.value
    val cleanRate = manualLiraRateToman.coerceIn(1L, 10_000_000L)
    val cleanWageLira = defaultWageLira.coerceIn(0.0, 1_000_000.0)
    val syncedToman = (cleanWageLira * cleanRate).roundToLong()
    viewModelScope.launch {
      if (!state.settings.autoLiveRateEnabled) {
        prefsStore.saveCachedLiveRate(
          state.cachedLiveRate.copy(
            liraRateToman = cleanRate,
            updatedAtMillis = System.currentTimeMillis(),
            sourceLabel = "Manual",
          )
        )
      }
      val autoUpdatedDays =
        if (state.settings.autoCalcGoalDays && cleanWageLira > 0.0 && state.settings.savingsGoalLira > 0.0) {
          ceil(state.settings.savingsGoalLira / cleanWageLira).toInt().coerceIn(1, 3650)
        } else {
          state.settings.targetCycleDays
        }
      val updated =
        state.settings.copy(
          defaultDailyWageLira = cleanWageLira,
          defaultDailyWageToman = syncedToman,
          liraRateToman = cleanRate,
          targetCycleDays = autoUpdatedDays,
        )
      val res =
        repository.ensureOrSaveSettings(
          userId = currentUserId,
          settings = updated,
          isCreate = !state.hasRemoteSettingsDoc,
        )
      res
        .onSuccess { _feedback.value = null to successMsg }
        .onFailure { e -> _feedback.value = (e.localizedMessage ?: "Error") to null }
    }
  }

  fun updateTargetFundGoal(
    goalLira: Double,
    cycleDays: Int,
    autoCalcGoalDays: Boolean,
    startDateIso: String,
    metricMode: GoalMetricMode,
    successMsg: String,
  ) {
    val state = uiState.value
    val cleanGoal = goalLira.coerceIn(0.0, 100_000_000.0)
    val wage = state.effectiveDefaultDailyWageLira
    val cleanDays =
      if (autoCalcGoalDays && wage > 0.0 && cleanGoal > 0.0) {
        ceil(cleanGoal / wage).toInt().coerceIn(1, 3650)
      } else {
        cycleDays.coerceIn(1, 3650)
      }
    val cleanStart = startDateIso.takeIf { it.length == 10 } ?: JalaliCalendar.today().dateIso
    viewModelScope.launch {
      val updated =
        state.settings.copy(
          savingsGoalLira = cleanGoal,
          targetCycleDays = cleanDays,
          autoCalcGoalDays = autoCalcGoalDays,
          cycleStartDateIso = cleanStart,
          goalMetricMode = metricMode.code,
        )
      val res =
        repository.ensureOrSaveSettings(
          userId = currentUserId,
          settings = updated,
          isCreate = !state.hasRemoteSettingsDoc,
        )
      res
        .onSuccess { _feedback.value = null to successMsg }
        .onFailure { e -> _feedback.value = (e.localizedMessage ?: "Error") to null }
    }
  }

  fun setGoalMetricMode(metricMode: GoalMetricMode) {
    val state = uiState.value
    viewModelScope.launch {
      val updated = state.settings.copy(goalMetricMode = metricMode.code)
      val res =
        repository.ensureOrSaveSettings(
          userId = currentUserId,
          settings = updated,
          isCreate = !state.hasRemoteSettingsDoc,
        )
      res.onFailure { e -> _feedback.value = (e.localizedMessage ?: "Error") to null }
    }
  }

  fun restartCycleToday(successMsg: String) {
    val state = uiState.value
    val todayIso = JalaliCalendar.today().dateIso
    viewModelScope.launch {
      val updated = state.settings.copy(cycleStartDateIso = todayIso)
      val res =
        repository.ensureOrSaveSettings(
          userId = currentUserId,
          settings = updated,
          isCreate = !state.hasRemoteSettingsDoc,
        )
      res
        .onSuccess { _feedback.value = null to successMsg }
        .onFailure { e -> _feedback.value = (e.localizedMessage ?: "Error") to null }
    }
  }

  fun saveCraftsman(craftsman: Craftsman) {
    val rate = uiState.value.effectiveLiraRateToman
    val syncedToman =
      if (craftsman.dailyWageLira > 0.0) (craftsman.dailyWageLira * rate).roundToLong()
      else 0L
    viewModelScope.launch {
      val res = repository.saveCraftsman(currentUserId, craftsman.copy(dailyWageToman = syncedToman))
      res.onFailure { e -> _feedback.value = (e.localizedMessage ?: "Error") to null }
    }
  }

  fun deleteCraftsman(id: String) {
    viewModelScope.launch {
      val res = repository.deleteCraftsman(currentUserId, id)
      res.onFailure { e -> _feedback.value = (e.localizedMessage ?: "Error") to null }
    }
  }

  fun addWorkLog(entry: WorkLogEntry) {
    viewModelScope.launch {
      val res = repository.addWorkLog(currentUserId, entry)
      res.onFailure { e -> _feedback.value = (e.localizedMessage ?: "Error") to null }
    }
  }

  fun updateWorkLog(entry: WorkLogEntry) {
    viewModelScope.launch {
      val res = repository.updateWorkLog(currentUserId, entry)
      res.onFailure { e -> _feedback.value = (e.localizedMessage ?: "Error") to null }
    }
  }

  fun logQuickToday(worked: Boolean) {
    val state = uiState.value
    val today = JalaliCalendar.today()
    val rate = state.effectiveLiraRateToman
    val primaryCraftsman = state.craftsmen.firstOrNull()
    val baseWageLira =
      if (worked) {
        when {
          primaryCraftsman != null && primaryCraftsman.dailyWageLira > 0.0 -> primaryCraftsman.dailyWageLira
          else -> state.effectiveDefaultDailyWageLira
        }
      } else {
        0.0
      }
    addWorkLog(
      WorkLogEntry(
        dateIso = today.dateIso,
        jalaliDateStr = today.jalaliStr,
        worked = worked,
        shiftType = if (worked) WorkShiftType.FULL.code else WorkShiftType.OFF.code,
        craftsmanId = primaryCraftsman?.id ?: "",
        craftsmanName = primaryCraftsman?.name ?: "",
        wageLira = baseWageLira,
        wageToman = (baseWageLira * rate).roundToLong(),
        liraRateAtDate = rate,
      )
    )
  }

  fun repeatLastWorkLogForToday() {
    val lastWorked = uiState.value.workLogs.firstOrNull { it.worked } ?: return
    val today = JalaliCalendar.today()
    val rate = uiState.value.effectiveLiraRateToman
    val baseLira = AccountUiState.effectiveWorkLira(lastWorked)
    addWorkLog(
      lastWorked.copy(
        id = "",
        dateIso = today.dateIso,
        jalaliDateStr = today.jalaliStr,
        liraRateAtDate = rate,
        wageToman = (baseLira * rate).roundToLong(),
        photoPath = null,
        createdAt = null,
        updatedAt = null,
      )
    )
  }

  fun deleteWorkLog(id: String) {
    viewModelScope.launch {
      val res = repository.deleteWorkLog(currentUserId, id)
      res.onFailure { e -> _feedback.value = (e.localizedMessage ?: "Error") to null }
    }
  }

  fun addPayment(payment: PaymentEntry) {
    viewModelScope.launch {
      val res = repository.addPayment(currentUserId, payment)
      res.onFailure { e -> _feedback.value = (e.localizedMessage ?: "Error") to null }
    }
  }

  fun updatePayment(payment: PaymentEntry) {
    viewModelScope.launch {
      val res = repository.updatePayment(currentUserId, payment)
      res.onFailure { e -> _feedback.value = (e.localizedMessage ?: "Error") to null }
    }
  }

  fun deletePayment(id: String) {
    viewModelScope.launch {
      val res = repository.deletePayment(currentUserId, id)
      res.onFailure { e -> _feedback.value = (e.localizedMessage ?: "Error") to null }
    }
  }

  fun addSitePhoto(photo: SitePhotoEntry) {
    viewModelScope.launch {
      val res = repository.addSitePhoto(currentUserId, photo)
      res.onFailure { e -> _feedback.value = (e.localizedMessage ?: "Error") to null }
    }
  }

  fun deleteSitePhoto(id: String) {
    viewModelScope.launch {
      val res = repository.deleteSitePhoto(currentUserId, id)
      res.onFailure { e -> _feedback.value = (e.localizedMessage ?: "Error") to null }
    }
  }

  private data class FiveStreams(
    val settings: SyncedDocument<CraftsmanSettings>,
    val craftsmen: SyncedCollection<Craftsman>,
    val logs: SyncedCollection<WorkLogEntry>,
    val payments: SyncedCollection<PaymentEntry>,
    val photos: SyncedCollection<SitePhotoEntry>,
  )

  private data class DisplayPrefsBundle(
    val networkSnapshot: NetworkStatusSnapshot,
    val alwaysRunInBackground: Boolean,
    val hideWifiAs4GPlus: Boolean,
    val globalOverlay4GPlus: Boolean,
  )

  private data class DeviceBundle(
    val networkSnapshot: NetworkStatusSnapshot,
    val alwaysRunInBackground: Boolean,
    val hideWifiAs4GPlus: Boolean,
    val globalOverlay4GPlus: Boolean,
    val cachedRate: CachedLiveRate,
    val fetchingRate: Boolean,
    val authState: LocalAuthState,
    val feedback: Pair<String?, String?>,
  )

  private companion object {
    const val TAG = "AccountVM"
  }
}
