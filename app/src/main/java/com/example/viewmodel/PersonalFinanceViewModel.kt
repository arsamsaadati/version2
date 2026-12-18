package com.example.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiChatRecord
import com.example.data.AiConsultationMode
import com.example.data.AiMemoryCategory
import com.example.data.AiMemoryNote
import com.example.data.CachedLiveRate
import com.example.data.LocalPrefsStore
import com.example.data.NetworkMonitor
import com.example.data.PersonalAccount
import com.example.data.PersonalFinanceEntry
import com.example.data.PersonalFinanceRepository
import com.example.data.PersonalPurchaseGoal
import com.example.data.SyncedCollection
import com.example.engine.AiSpecialtyPackId
import com.example.engine.AiSpecialtyPackState
import com.example.engine.ArchiveSectionId
import com.example.engine.OfflineAiSpecialtyEngine
import com.example.engine.OfflineBrainArchive
import com.example.engine.PersonalFinanceAnalytics
import com.example.engine.PersonalMastermindSummary
import com.example.engine.SectionArchiveStatus
import com.example.i18n.AppLanguage
import com.example.i18n.formatLiraAmount
import com.example.i18n.formatMoney
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout

data class AiAdvisorMessage(
  val id: String,
  val isFromUser: Boolean,
  val text: String,
  val mode: AiConsultationMode = AiConsultationMode.FRIEND_COACH,
  val status: String = "SYNCED", // SYNCED | PENDING_OFFLINE | OFFLINE_DRAFT
  val timestampMs: Long = 0L,
)

sealed interface AiAdvisorStatus {
  data object Idle : AiAdvisorStatus
  data object Loading : AiAdvisorStatus
  data class Streaming(val partialText: String) : AiAdvisorStatus
  data class Error(val message: String) : AiAdvisorStatus
}

data class PersonalFinanceUiState(
  val isLoading: Boolean = true,
  val isOnline: Boolean = true,
  val hasPendingSync: Boolean = false,
  val accounts: List<PersonalAccount> = emptyList(),
  val entries: List<PersonalFinanceEntry> = emptyList(),
  val goals: List<PersonalPurchaseGoal> = emptyList(),
  val summary: PersonalMastermindSummary = PersonalMastermindSummary(),
  val selectedAiMode: AiConsultationMode = AiConsultationMode.FRIEND_COACH,
  val memories: List<AiMemoryNote> = emptyList(),
  val messages: List<AiAdvisorMessage> = emptyList(),
  val aiStatus: AiAdvisorStatus = AiAdvisorStatus.Idle,
  val pendingOfflineQuestionCount: Int = 0,
  val archiveStatuses: List<SectionArchiveStatus> =
    ArchiveSectionId.entries.map { SectionArchiveStatus(id = it) },
  val specialtyPacks: List<AiSpecialtyPackState> =
    AiSpecialtyPackId.entries.map { AiSpecialtyPackState(id = it) },
  val isArchivingOffline: Boolean = false,
  val lastArchiveMillis: Long = 0L,
  val errorMessage: String? = null,
)

class PersonalFinanceViewModel(
  private val repository: PersonalFinanceRepository,
  private val prefsStore: LocalPrefsStore,
  appContext: Context,
  private val currentUserId: String,
) : ViewModel() {

  private val ctx = appContext.applicationContext
  private val selectedAiModeFlow = MutableStateFlow(AiConsultationMode.FRIEND_COACH)
  private val aiStatusFlow = MutableStateFlow<AiAdvisorStatus>(AiAdvisorStatus.Idle)
  private val feedbackErrorFlow = MutableStateFlow<String?>(null)
  private val archiveStatusesFlow =
    MutableStateFlow<List<SectionArchiveStatus>>(
      ArchiveSectionId.entries.map { SectionArchiveStatus(id = it) }
    )
  private val specialtyPacksFlow =
    MutableStateFlow<List<AiSpecialtyPackState>>(
      AiSpecialtyPackId.entries.map { AiSpecialtyPackState(id = it) }
    )
  private val isArchivingFlow = MutableStateFlow(false)

  private val onlineFlow = NetworkMonitor.observeIsOnline(ctx)
  private val syncQueueMutex = Mutex()
  private var latestAccountSnapshot: AccountUiState = AccountUiState()
  private var latestMarketSnapshot: CachedLiveRate = CachedLiveRate()
  private var latestLanguage: AppLanguage = AppLanguage.PERSIAN
  private var lastFailedPrompt: String? = null

  private val systemPrompt =
    """
    You are a deeply loyal, observant Iranian friend, behavioral & personal analyst, strategic financial mastermind ("مغز متفکر"), and sharp, veteran Iranian lawyer ("وکیل پایه‌یک زرنگ و باتجربه") inside the craftsman's personal companion app.
    Core Principles:
    1) Respond in the exact requested language (Persian فارسی or Turkish Türkçe). Be warm, candid, practical, loyal like a close friend, and sharp-minded.
    2) Always read and honor the user's "Personal Memories & Taught Rules" provided in context. Never contradict rules the user explicitly taught you.
    3) Keep Personal Ledger (cash, expenses, debts, receivables, purchase goals like خرید یخچال) logically clear and distinct from daily site work wages unless advising on overall career growth.
    4) Mode Behavior:
       - FRIEND_COACH: Act like a smart close friend who analyzes the user's habits, motivation, personal issues, stress, decision-making, and daily balance.
       - FINANCE_MASTERMIND: Deep personal accounting analysis, trim percentages, cashflow prioritization, debt payoff sequence, and purchase timelines.
       - IRANIAN_LAWYER: Act like an experienced, street-smart Iranian attorney (حقوق ایران). Cover Sayyad checks (چک صیادی و ماده ۲۳ اجراییه), promissory notes (سفته و واخواست ۱۰ روزه), contracting/tile-laying agreements (قرارداد پیمانکاری و صورت‌وضعیت متراژ), Labor Law Art. 148 & workplace accident insurance (ماده ۱۴۸ قانون کار و بیمه حوادث), Civil Code Art. 377 (حق حبس), official Eblagh/Sana notices (اظهارنامه ثنا), and inflation delay damages (ماده ۵۲۲ تأخیر تأدیه). Always note that exact case filings should be reviewed with a local attorney when stakes are high.
       - CAREER_GROWTH: Practical tile/mosaic business growth, pricing per m² vs daily wage, contracts, portfolio showcase, and inflation hedging.
    5) Continuous Memory Learning: Whenever the user reveals a lasting personal trait, habit, financial preference, legal situation, or explicitly teaches you something new to remember, append 1 or 2 compact lines at the very end in this exact format:
       [MEMORY|CATEGORY|Short Title|Concise fact or rule]
       Where CATEGORY is strictly one of: TRAIT, BEHAVIOR, TAUGHT_RULE, LEGAL_MATTER, PERSONAL_FACT.
       Do NOT repeat facts already present in Personal Memories. Keep tags only at the very bottom.
    """.trimIndent()

  private fun buildModel(modelName: String, level: ThinkingLevel): GenerativeModel =
    Firebase.ai.generativeModel(
      modelName = modelName,
      generationConfig =
        generationConfig {
          thinkingConfig = thinkingConfig { thinkingLevel = level }
        },
      systemInstruction = content { text(systemPrompt) },
    )

  private val primaryModel: GenerativeModel by lazy {
    buildModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
  }

  private val fallbackModel: GenerativeModel by lazy {
    buildModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
  }

  private val cloudStreams =
    combine(
      repository.observePersonalAccounts(currentUserId),
      repository.observePersonalEntries(currentUserId),
      repository.observePersonalGoals(currentUserId),
      repository.observeAiMemory(currentUserId),
      repository.observeAiMessages(currentUserId),
    ) { accounts, entries, goals, memories, msgs ->
      CloudStreams(accounts, entries, goals, memories, msgs)
    }

  private val localControlStreams =
    combine(
      onlineFlow,
      selectedAiModeFlow,
      aiStatusFlow,
      archiveStatusesFlow,
      specialtyPacksFlow,
      isArchivingFlow,
      prefsStore.lastOfflineArchiveMsFlow,
      feedbackErrorFlow,
      prefsStore.categoryBudgetsFlow,
    ) { values ->
      LocalControlBundle(
        isOnline = values[0] as Boolean,
        selectedAiMode = values[1] as AiConsultationMode,
        aiStatus = values[2] as AiAdvisorStatus,
        archiveStatuses = @Suppress("UNCHECKED_CAST") (values[3] as List<SectionArchiveStatus>),
        specialtyPacks = @Suppress("UNCHECKED_CAST") (values[4] as List<AiSpecialtyPackState>),
        isArchivingOffline = values[5] as Boolean,
        lastArchiveMillis = values[6] as Long,
        feedbackError = values[7] as String?,
        categoryBudgets = @Suppress("UNCHECKED_CAST") (values[8] as Map<String, Long>),
      )
    }

  val uiState: StateFlow<PersonalFinanceUiState> =
    combine(cloudStreams, localControlStreams) { cloud, local ->
        val summary =
          PersonalFinanceAnalytics.analyze(
            entries = cloud.entries.items,
            goals = cloud.goals.items,
            accounts = cloud.accounts.items,
            categoryBudgets = local.categoryBudgets,
          )
        val advisorMessages =
          cloud.messages.items.map { rec ->
            AiAdvisorMessage(
              id = rec.id,
              isFromUser = rec.role == "USER",
              text = rec.text,
              mode = AiConsultationMode.fromCode(rec.mode),
              status = rec.status,
              timestampMs = rec.clientTimeMs,
            )
          }
        val pendingCount =
          cloud.messages.items.count { it.role == "USER" && it.status == "PENDING_OFFLINE" }

        PersonalFinanceUiState(
          isLoading = false,
          isOnline = local.isOnline,
          hasPendingSync =
            cloud.accounts.hasPendingWrites ||
              cloud.entries.hasPendingWrites ||
              cloud.goals.hasPendingWrites ||
              cloud.memories.hasPendingWrites ||
              cloud.messages.hasPendingWrites ||
              pendingCount > 0,
          accounts = cloud.accounts.items,
          entries = cloud.entries.items,
          goals = cloud.goals.items,
          summary = summary,
          selectedAiMode = local.selectedAiMode,
          memories = cloud.memories.items,
          messages = advisorMessages,
          aiStatus = local.aiStatus,
          pendingOfflineQuestionCount = pendingCount,
          archiveStatuses = local.archiveStatuses,
          specialtyPacks = local.specialtyPacks,
          isArchivingOffline = local.isArchivingOffline,
          lastArchiveMillis = local.lastArchiveMillis,
          errorMessage = local.feedbackError,
        )
      }
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val root = firestoreError ?: error
        Log.e(TAG, "Failed observing personal finance streams", root)
        emit(
          PersonalFinanceUiState(
            isLoading = false,
            errorMessage = root.localizedMessage ?: "خطا در دریافت اطلاعات",
          )
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = PersonalFinanceUiState(isLoading = true),
      )

  init {
    viewModelScope.launch {
      archiveStatusesFlow.value = OfflineBrainArchive.inspectStatuses(ctx)
      specialtyPacksFlow.value = OfflineAiSpecialtyEngine.inspectPackStates(ctx)
    }

    // Auto-sync any PENDING_OFFLINE AI prompts as soon as internet comes back
    viewModelScope.launch {
      onlineFlow
        .distinctUntilChanged()
        .collect { online ->
          if (online) {
            syncPendingOfflinePrompts()
          }
        }
    }
  }

  fun updateLiveContext(
    accountState: AccountUiState,
    liveMarket: CachedLiveRate,
    language: AppLanguage,
  ) {
    latestAccountSnapshot = accountState
    latestMarketSnapshot = liveMarket
    latestLanguage = language
  }

  fun clearError() {
    feedbackErrorFlow.value = null
  }

  fun saveAccount(account: PersonalAccount) {
    viewModelScope.launch {
      val res = repository.savePersonalAccount(currentUserId, account)
      res.onFailure { e -> feedbackErrorFlow.value = e.localizedMessage ?: "Error saving account" }
    }
  }

  fun deleteAccount(accountId: String) {
    viewModelScope.launch {
      val res = repository.deletePersonalAccount(currentUserId, accountId)
      res.onFailure { e -> feedbackErrorFlow.value = e.localizedMessage ?: "Error deleting account" }
    }
  }

  fun saveEntry(entry: PersonalFinanceEntry) {
    viewModelScope.launch {
      val res = repository.savePersonalEntry(currentUserId, entry)
      res.onFailure { e -> feedbackErrorFlow.value = e.localizedMessage ?: "Error saving entry" }
    }
  }

  fun toggleEntrySettled(entry: PersonalFinanceEntry) {
    viewModelScope.launch {
      val res = repository.togglePersonalEntrySettled(currentUserId, entry)
      res.onFailure { e -> feedbackErrorFlow.value = e.localizedMessage ?: "Error updating entry" }
    }
  }

  fun deleteEntry(entryId: String) {
    viewModelScope.launch {
      val res = repository.deletePersonalEntry(currentUserId, entryId)
      res.onFailure { e -> feedbackErrorFlow.value = e.localizedMessage ?: "Error deleting entry" }
    }
  }

  fun saveGoal(goal: PersonalPurchaseGoal) {
    viewModelScope.launch {
      val res = repository.savePersonalGoal(currentUserId, goal)
      res.onFailure { e -> feedbackErrorFlow.value = e.localizedMessage ?: "Error saving goal" }
    }
  }

  fun addSavingsToGoal(goal: PersonalPurchaseGoal, deltaToman: Long) {
    val updatedSaved = (goal.savedToman + deltaToman).coerceIn(0L, goal.targetToman.coerceAtLeast(1L))
    saveGoal(goal.copy(savedToman = updatedSaved))
  }

  fun deleteGoal(goalId: String) {
    viewModelScope.launch {
      val res = repository.deletePersonalGoal(currentUserId, goalId)
      res.onFailure { e -> feedbackErrorFlow.value = e.localizedMessage ?: "Error deleting goal" }
    }
  }

  fun setConsultationMode(mode: AiConsultationMode) {
    selectedAiModeFlow.value = mode
  }

  fun teachAiMemory(
    category: AiMemoryCategory,
    title: String,
    content: String,
    pinned: Boolean = true,
    existingId: String = "",
  ) {
    if (title.trim().isEmpty() || content.trim().isEmpty()) return
    viewModelScope.launch {
      val note =
        AiMemoryNote(
          id = existingId,
          category = category.code,
          title = title.trim(),
          content = content.trim(),
          source = "USER_TAUGHT",
          pinned = pinned,
          clientTimeMs = System.currentTimeMillis(),
        )
      repository.saveAiMemory(currentUserId, note).onFailure { e ->
        feedbackErrorFlow.value = e.localizedMessage ?: "Error saving memory"
      }
    }
  }

  fun togglePinMemory(note: AiMemoryNote) {
    viewModelScope.launch {
      repository.saveAiMemory(currentUserId, note.copy(pinned = !note.pinned))
    }
  }

  fun deleteMemory(memoryId: String) {
    viewModelScope.launch {
      repository.deleteAiMemory(currentUserId, memoryId).onFailure { e ->
        feedbackErrorFlow.value = e.localizedMessage ?: "Error deleting memory"
      }
    }
  }

  fun saveCategoryBudgets(budgets: Map<String, Long>) {
    viewModelScope.launch {
      prefsStore.saveCategoryBudgets(budgets)
    }
  }

  fun clearAiError() {
    if (aiStatusFlow.value is AiAdvisorStatus.Error) {
      aiStatusFlow.value = AiAdvisorStatus.Idle
    }
  }

  fun retryLastAdvisorMessage(
    language: AppLanguage = latestLanguage,
    liveMarket: CachedLiveRate = latestMarketSnapshot,
    accountState: AccountUiState = latestAccountSnapshot,
  ) {
    val prompt =
      lastFailedPrompt
        ?: uiState.value.messages.lastOrNull { it.isFromUser }?.text
        ?: return
    clearAiError()
    sendAdvisorMessage(
      userPrompt = prompt,
      language = language,
      liveMarket = liveMarket,
      accountState = accountState,
    )
  }

  fun clearChatHistory() {
    val ids = uiState.value.messages.map { it.id }
    lastFailedPrompt = null
    aiStatusFlow.value = AiAdvisorStatus.Idle
    viewModelScope.launch {
      repository.deleteAiMessagesForUser(currentUserId, ids)
    }
  }

  fun downloadFullOfflinePackage(accountState: AccountUiState) {
    if (isArchivingFlow.value) return
    viewModelScope.launch {
      isArchivingFlow.value = true
      try {
        val currentState = uiState.value
        val chatRecords =
          currentState.messages.map { m ->
            AiChatRecord(
              id = m.id,
              role = if (m.isFromUser) "USER" else "MODEL",
              mode = m.mode.code,
              text = m.text,
              status = m.status,
              clientTimeMs = m.timestampMs,
            )
          }
        val statuses =
          OfflineBrainArchive.downloadAllSectionsOffline(
            context = ctx,
            accountState = accountState,
            personalState = currentState,
            memories = currentState.memories,
            chatMessages = chatRecords,
          )
        prefsStore.setLastOfflineArchiveMs(System.currentTimeMillis())
        archiveStatusesFlow.value = statuses
      } catch (e: Exception) {
        feedbackErrorFlow.value = e.localizedMessage ?: "Offline download failed"
      } finally {
        isArchivingFlow.value = false
      }
    }
  }

  fun downloadSpecialtyPack(packId: AiSpecialtyPackId) {
    viewModelScope.launch {
      updatePackState(packId) { it.copy(isDownloading = true, progress = 0.05f) }
      try {
        val result =
          OfflineAiSpecialtyEngine.downloadPack(ctx, packId) { p ->
            updatePackState(packId) { it.copy(isDownloading = true, progress = p) }
          }
        updatePackState(packId) { result }
      } catch (e: Exception) {
        updatePackState(packId) { it.copy(isDownloading = false, progress = 0f) }
        feedbackErrorFlow.value = e.localizedMessage ?: "Specialty download failed"
      }
    }
  }

  fun removeSpecialtyPack(packId: AiSpecialtyPackId) {
    viewModelScope.launch {
      val removed = OfflineAiSpecialtyEngine.removePack(ctx, packId)
      updatePackState(packId) { removed }
    }
  }

  fun downloadAllSpecialtyPacks() {
    AiSpecialtyPackId.entries.forEach { downloadSpecialtyPack(it) }
  }

  private fun updatePackState(
    packId: AiSpecialtyPackId,
    transform: (AiSpecialtyPackState) -> AiSpecialtyPackState,
  ) {
    specialtyPacksFlow.value =
      specialtyPacksFlow.value.map { if (it.id == packId) transform(it) else it }
  }

  fun sendAdvisorMessage(
    userPrompt: String,
    language: AppLanguage,
    liveMarket: CachedLiveRate,
    accountState: AccountUiState = latestAccountSnapshot,
  ) {
    val trimmed = userPrompt.trim().take(4_000)
    if (trimmed.isEmpty()) return
    if (aiStatusFlow.value is AiAdvisorStatus.Loading || aiStatusFlow.value is AiAdvisorStatus.Streaming) {
      return
    }

    latestAccountSnapshot = accountState
    latestMarketSnapshot = liveMarket
    latestLanguage = language

    val snapshot = uiState.value
    val activeMode = snapshot.selectedAiMode
    val priorHistory = snapshot.messages
    val userTs = System.currentTimeMillis()

    aiStatusFlow.value = AiAdvisorStatus.Loading

    viewModelScope.launch {
      // 1. Always save user's prompt locally + queued in Firestore immediately (works 100% offline!)
      val userDocRes =
        repository.saveAiMessage(
          currentUserId,
          AiChatRecord(
            role = "USER",
            mode = activeMode.code,
            text = trimmed,
            status = if (snapshot.isOnline) "SYNCED" else "PENDING_OFFLINE",
            clientTimeMs = userTs,
          ),
        )
      if (userDocRes.isFailure) {
        Log.w(TAG, "Failed saving user prompt locally/Firestore", userDocRes.exceptionOrNull())
      }
      val userDocId = userDocRes.getOrNull().orEmpty()

      // 2. If offline, answer immediately using the smart OfflineBrainArchive & keep prompt queued
      if (!snapshot.isOnline) {
        val offlineText =
          OfflineBrainArchive.generateOfflineReply(
            question = trimmed,
            mode = activeMode,
            accountState = accountState,
            personalState = snapshot,
            memories = snapshot.memories,
            liveMarket = liveMarket,
            isTr = language == AppLanguage.TURKISH,
            context = ctx,
          )
        repository.saveAiMessage(
          currentUserId,
          AiChatRecord(
            role = "MODEL",
            mode = activeMode.code,
            text = offlineText,
            status = "OFFLINE_DRAFT",
            clientTimeMs = userTs + 1L,
          ),
        )
        lastFailedPrompt = trimmed
        aiStatusFlow.value = AiAdvisorStatus.Idle
        return@launch
      }

      val contextPrompt =
        buildRichContextPrompt(
          userQuestion = trimmed,
          mode = activeMode,
          state = snapshot,
          accountState = accountState,
          language = language,
          liveMarket = liveMarket,
        )
      val sdkHistory: List<Content> =
        normalizeAlternatingSyncedHistory(priorHistory).map { msg ->
          content(role = if (msg.isFromUser) "user" else "model") { text(msg.text.take(3_000)) }
        }

      try {
        val fullReply =
          runWithFallback { model ->
            val chat = model.startChat(history = sdkHistory)
            val sb = StringBuilder()
            chat.sendMessageStream(contextPrompt).collect { chunk ->
              val delta = chunk.text
              if (!delta.isNullOrEmpty()) {
                sb.append(delta)
                val cleanPreview =
                  OfflineBrainArchive.extractAndStripMemoryTags(sb.toString()).cleanReply
                if (cleanPreview.isNotBlank()) {
                  aiStatusFlow.value = AiAdvisorStatus.Streaming(cleanPreview)
                }
              }
            }
            sb.toString()
          }

        if (fullReply.isNotBlank()) {
          val parsed = OfflineBrainArchive.extractAndStripMemoryTags(fullReply)
          val finalAnswer = (parsed.cleanReply.ifBlank { fullReply.trim() }).take(5_800)

          val modelSaveRes =
            repository.saveAiMessage(
              currentUserId,
              AiChatRecord(
                role = "MODEL",
                mode = activeMode.code,
                text = finalAnswer,
                status = "SYNCED",
                clientTimeMs = System.currentTimeMillis().coerceAtLeast(userTs + 1L),
              ),
            )
          if (modelSaveRes.isFailure) {
            Log.e(TAG, "Failed persisting AI response", modelSaveRes.exceptionOrNull())
          }
          persistLearnedMemories(parsed.learnedNotes, snapshot.memories)
          lastFailedPrompt = null
          aiStatusFlow.value = AiAdvisorStatus.Idle
        } else {
          val emptyMsg =
            if (language == AppLanguage.TURKISH) "Yapay zeka boş yanıt döndürdü; çevrimdışı taslak eklendi."
            else "پاسخ خالی از سرور دریافت شد؛ پیش‌نویس آفلاین ثبت شد."
          fallbackToOfflineDraftAndQueue(
            userDocId = userDocId,
            userTs = userTs,
            trimmed = trimmed,
            mode = activeMode,
            snapshot = snapshot,
            accountState = accountState,
            liveMarket = liveMarket,
            language = language,
            errorReason = emptyMsg,
          )
        }
      } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "Gemini streaming timed out", e)
        val timeoutMsg =
          if (language == AppLanguage.TURKISH) {
            "Çevrimiçi yapay zeka yanıtı zaman aşımına uğradı. Çevrimdışı taslak kaydedildi."
          } else {
            "پاسخ هوش مصنوعی آنلاین زمان‌بر شد. پیش‌نویس آفلاین ثبت شد و با اتصال پایدار دوباره قابل تلاش است."
          }
        fallbackToOfflineDraftAndQueue(
          userDocId = userDocId,
          userTs = userTs,
          trimmed = trimmed,
          mode = activeMode,
          snapshot = snapshot,
          accountState = accountState,
          liveMarket = liveMarket,
          language = language,
          errorReason = timeoutMsg,
        )
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e(TAG, "Online Gemini call failed", e)
        val rawMsg = e.localizedMessage?.take(140).orEmpty()
        val isAppCheck = "app check" in rawMsg.lowercase() || "403" in rawMsg
        val friendlyReason =
          if (language == AppLanguage.TURKISH) {
            if (isAppCheck) "App Check / güvenlik doğrulaması hatası ($rawMsg)"
            else "Gemini bağlantı hatası: $rawMsg"
          } else {
            if (isAppCheck) "خطای امنیتی/App Check ($rawMsg)؛ پاسخ آفلاین آماده شد."
            else "خطای ارتباط با جمنای ($rawMsg)؛ پاسخ آفلاین ذخیره شد."
          }
        fallbackToOfflineDraftAndQueue(
          userDocId = userDocId,
          userTs = userTs,
          trimmed = trimmed,
          mode = activeMode,
          snapshot = snapshot,
          accountState = accountState,
          liveMarket = liveMarket,
          language = language,
          errorReason = friendlyReason,
        )
      }
    }
  }

  private suspend fun fallbackToOfflineDraftAndQueue(
    userDocId: String,
    userTs: Long,
    trimmed: String,
    mode: AiConsultationMode,
    snapshot: PersonalFinanceUiState,
    accountState: AccountUiState,
    liveMarket: CachedLiveRate,
    language: AppLanguage,
    errorReason: String,
  ) {
    lastFailedPrompt = trimmed
    if (userDocId.isNotBlank()) {
      repository.saveAiMessage(
        currentUserId,
        AiChatRecord(
          id = userDocId,
          role = "USER",
          mode = mode.code,
          text = trimmed,
          status = "PENDING_OFFLINE",
          clientTimeMs = userTs,
        ),
      )
    }
    val offlineText =
      OfflineBrainArchive.generateOfflineReply(
        question = trimmed,
        mode = mode,
        accountState = accountState,
        personalState = snapshot,
        memories = snapshot.memories,
        liveMarket = liveMarket,
        isTr = language == AppLanguage.TURKISH,
        context = ctx,
      )
    repository.saveAiMessage(
      currentUserId,
      AiChatRecord(
        role = "MODEL",
        mode = mode.code,
        text = offlineText,
        status = "OFFLINE_DRAFT",
        clientTimeMs = userTs + 1L,
      ),
    )
    aiStatusFlow.value = AiAdvisorStatus.Error(errorReason)
  }

  fun syncPendingOfflinePrompts() {
    viewModelScope.launch {
      syncQueueMutex.withLock {
        val currentOnline = onlineFlow.first()
        if (!currentOnline) return@withLock

        val snap = uiState.value
        val pendingUsers =
          snap.messages.filter { it.isFromUser && it.status == "PENDING_OFFLINE" }
        if (pendingUsers.isEmpty()) return@withLock

        for (pendingUser in pendingUsers) {
          try {
            val prompt =
              buildRichContextPrompt(
                userQuestion = pendingUser.text,
                mode = pendingUser.mode,
                state = uiState.value,
                accountState = latestAccountSnapshot,
                language = latestLanguage,
                liveMarket = latestMarketSnapshot,
              )
            val reply =
              runWithFallback { model ->
                model.generateContent(prompt).text.orEmpty()
              }
            if (reply.isNotBlank()) {
              val parsed = OfflineBrainArchive.extractAndStripMemoryTags(reply)
              val clean = parsed.cleanReply.ifBlank { reply.trim() }

              // Mark user prompt synced
              repository.saveAiMessage(
                currentUserId,
                AiChatRecord(
                  id = pendingUser.id,
                  role = "USER",
                  mode = pendingUser.mode.code,
                  text = pendingUser.text,
                  status = "SYNCED",
                  clientTimeMs = pendingUser.timestampMs,
                ),
              )
              // Replace any OFFLINE_DRAFT right after it, or append synced answer
              val existingDraft =
                uiState.value.messages.firstOrNull {
                  !it.isFromUser &&
                    it.status == "OFFLINE_DRAFT" &&
                    it.timestampMs >= pendingUser.timestampMs &&
                    it.timestampMs <= pendingUser.timestampMs + 50L
                }
              repository.saveAiMessage(
                currentUserId,
                AiChatRecord(
                  id = existingDraft?.id ?: "",
                  role = "MODEL",
                  mode = pendingUser.mode.code,
                  text = clean,
                  status = "SYNCED",
                  clientTimeMs = existingDraft?.timestampMs ?: (pendingUser.timestampMs + 2L),
                ),
              )
              persistLearnedMemories(parsed.learnedNotes, uiState.value.memories)
            }
          } catch (e: CancellationException) {
            throw e
          } catch (e: Exception) {
            Log.w(TAG, "Auto-sync of pending AI prompt failed (will retry later)", e)
            break
          }
        }
      }
    }
  }

  private suspend fun persistLearnedMemories(
    learned: List<AiMemoryNote>,
    existing: List<AiMemoryNote>,
  ) {
    learned.forEach { note ->
      val duplicate =
        existing.any {
          it.title.equals(note.title, ignoreCase = true) ||
            it.content.equals(note.content, ignoreCase = true)
        }
      if (!duplicate) {
        repository.saveAiMemory(currentUserId, note)
      }
    }
  }

  private fun buildRichContextPrompt(
    userQuestion: String,
    mode: AiConsultationMode,
    state: PersonalFinanceUiState,
    accountState: AccountUiState,
    language: AppLanguage,
    liveMarket: CachedLiveRate,
  ): String {
    val s = state.summary
    val langLabel = if (language == AppLanguage.TURKISH) "Turkish (Türkçe)" else "Persian (فارسی)"
    val categoriesText =
      if (s.categoryBreakdown.isEmpty()) "None logged yet"
      else {
        s.categoryBreakdown.joinToString("; ") { c ->
          val pct = (c.shareFraction * 100f).toInt()
          "${c.category.code}: ${formatMoney(c.totalToman)} Toman ($pct%, reducible=${c.suggestedCutPercent}%)"
        }
      }
    val goalsText =
      if (s.goalProjections.isEmpty()) "None logged yet"
      else {
        s.goalProjections.joinToString("; ") { gp ->
          "\"${gp.goal.title}\" Target=${formatMoney(gp.goal.targetToman)} Saved=${formatMoney(gp.goal.savedToman)} Remaining=${formatMoney(gp.remainingToman)} Priority=${gp.goal.priority}"
        }
      }
    val memoriesText =
      if (state.memories.isEmpty()) "No saved memories yet. Learn naturally from user's traits & facts."
      else {
        state.memories.take(25).joinToString("\n") { m ->
          "- [${m.category} | ${m.source}] ${m.title}: ${m.content}"
        }
      }

      val accountsText =
        if (s.accountsBreakdown.isEmpty()) "Single virtual cashbox"
        else s.accountsBreakdown.joinToString("; ") { "${it.account.name}=${formatMoney(it.computedBalanceToman)}" }
      val dueAlertsText =
        if (s.dueAlerts.isEmpty()) "No open dated cheques/debts"
        else s.dueAlerts.take(5).joinToString("; ") { "${it.entry.title}(${it.daysUntilDue}d, ${formatMoney(it.entry.amountToman)})" }
      val budgetsText =
        if (s.budgetStatuses.isEmpty()) "No monthly category caps set"
        else s.budgetStatuses.joinToString("; ") { b ->
          "${b.category.code}: ${formatMoney(b.spentThisMonthToman)}/${formatMoney(b.budgetCapToman)} (${(b.usageFraction * 100).toInt()}%)"
        }
      val ragSnippet =
        OfflineAiSpecialtyEngine.buildRagSnippet(
          context = ctx,
          query = userQuestion,
          mode = mode,
          isTr = language == AppLanguage.TURKISH,
        )

    return """
      Active Consultation Persona: ${mode.code}
      Response Language: $langLabel

      Personal Memories & Taught Rules (ALWAYS REMEMBER & HONOR):
      $memoriesText

      ${if (ragSnippet.isNotBlank()) "Downloaded Specialty Knowledge Context:\n$ragSnippet\n" else ""}
      User Personal Commercial Financial Snapshot (Toman):
      - Cash/Balance Available: ${formatMoney(s.cashAvailableToman)} Toman (Savings Rate=${s.savingsRatePercent}%, Liquidity=${String.format(java.util.Locale.US, "%.2fx", s.liquidityRatio)})
      - Accounts/Vaults: $accountsText
      - Personal Inflows Recorded: ${formatMoney(s.totalInflowToman)} Toman
      - Personal Expenses Recorded: ${formatMoney(s.totalExpenseToman)} Toman
      - Monthly Category Budgets: $budgetsText
      - Open Debts Owed: ${formatMoney(s.openDebtToman)} Toman (${s.openDebtCount} items)
      - Open Receivables Owed to User: ${formatMoney(s.openReceivableToman)} Toman (${s.openReceivableCount} items)
      - Upcoming/Overdue Cheques & Installments: $dueAlertsText
      - Net Personal Worth: ${formatMoney(s.netWorthToman)} Toman
      - Expense Breakdown: $categoriesText
      - Identified Optimization Potential: ${formatMoney(s.reducibleSavingsPotentialToman)} Toman
      - Personal Purchase Goals: $goalsText

      Craftsman Work & Market Snapshot (only reference if relevant to career/income/legal context):
      - Worked Days Logged: ${accountState.totalWorkedDays}, Off Days: ${accountState.totalOffDays}
      - Craftsman Work Balance: ${formatLiraAmount(accountState.netBalanceLira)} TRY (${formatMoney(accountState.netBalanceToman)} Toman)
      - Live Market Context: TRY=${formatMoney(liveMarket.liraRateToman)} Toman | USD=${formatMoney(liveMarket.usdRateToman)} Toman | Gold 18K=${formatMoney(liveMarket.gold18Toman)} Toman

      User Question:
      $userQuestion
    """.trimIndent()
  }

  private fun isTransientAiFailure(e: Exception): Boolean {
    if (e is RequestTimeoutException || e is QuotaExceededException) return true
    if (e is ServerException) {
      val msg = e.message.orEmpty().lowercase()
      if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) {
        return false
      }
      return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
        TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in msg }
    }
    return false
  }

  private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
    try {
      return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
    } catch (e: TimeoutCancellationException) {
      currentCoroutineContext().ensureActive()
      Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; switching to fallback", e)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      if (!isTransientAiFailure(e)) throw e
      Log.w(TAG, "Primary model hit transient error; switching to fallback", e)
    }
    return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
  }

  private data class CloudStreams(
    val accounts: SyncedCollection<PersonalAccount>,
    val entries: SyncedCollection<PersonalFinanceEntry>,
    val goals: SyncedCollection<PersonalPurchaseGoal>,
    val memories: SyncedCollection<AiMemoryNote>,
    val messages: SyncedCollection<AiChatRecord>,
  )

  private data class LocalControlBundle(
    val isOnline: Boolean,
    val selectedAiMode: AiConsultationMode,
    val aiStatus: AiAdvisorStatus,
    val archiveStatuses: List<SectionArchiveStatus>,
    val specialtyPacks: List<AiSpecialtyPackState>,
    val isArchivingOffline: Boolean,
    val lastArchiveMillis: Long,
    val feedbackError: String?,
    val categoryBudgets: Map<String, Long>,
  )

  companion object {
    private const val TAG = "PersonalFinanceVM"
    private const val PRIMARY_TIMEOUT_MS = 25_000L
    private const val FALLBACK_TIMEOUT_MS = 35_000L
    private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
    private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
    private val TRANSIENT_SERVER_ERROR_PHRASES =
      listOf(
        "unavailable",
        "overloaded",
        "high demand",
        "resource exhausted",
        "resource_exhausted",
        "quota",
        "rate limit",
        "too many requests",
        "deadline exceeded",
      )

    /**
     * Filters to SYNCED non-blank turns and enforces strictly alternating
     * user -> model -> user -> model history so Gemini startChat never rejects HTTP 400.
     */
    internal fun normalizeAlternatingSyncedHistory(
      priorHistory: List<AiAdvisorMessage>,
      maxItems: Int = 8,
    ): List<AiAdvisorMessage> {
      val synced = priorHistory.filter { it.status == "SYNCED" && it.text.isNotBlank() }
      val normalized = mutableListOf<AiAdvisorMessage>()
      for (msg in synced) {
        if (msg.isFromUser) {
          if (normalized.isEmpty() || !normalized.last().isFromUser) {
            normalized.add(msg)
          } else {
            // Replace unpaired consecutive user message with newer one
            normalized[normalized.lastIndex] = msg
          }
        } else {
          if (normalized.isNotEmpty() && normalized.last().isFromUser) {
            normalized.add(msg)
          }
        }
      }
      if (normalized.isNotEmpty() && normalized.last().isFromUser) {
        normalized.removeAt(normalized.lastIndex)
      }
      val cappedEven = maxItems.coerceAtLeast(2).let { if (it % 2 != 0) it - 1 else it }
      return if (normalized.size > cappedEven) normalized.takeLast(cappedEven) else normalized
    }
  }
}
