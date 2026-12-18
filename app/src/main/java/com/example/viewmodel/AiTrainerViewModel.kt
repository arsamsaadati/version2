package com.example.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiChatRecord
import com.example.data.AiConsultationMode
import com.example.data.AiMemoryCategory
import com.example.data.AiMemoryNote
import com.example.data.AiTrainerRepository
import com.example.data.AiTrainingSample
import com.example.data.CachedLiveRate
import com.example.data.LocalPrefsStore
import com.example.data.NetworkMonitor
import com.example.data.PersonalFinanceRepository
import com.example.data.SyncedCollection
import com.example.engine.ModelPartId
import com.example.engine.ModelPartState
import com.example.engine.OfflineBrainArchive
import com.example.engine.OfflineModelPartsManager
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

enum class AiCreativityLevel(val code: String, val temp: Float) {
  STRICT("STRICT", 0.2f),
  BALANCED("BALANCED", 0.55f),
  CREATIVE("CREATIVE", 0.85f);

  companion object {
    fun fromCode(raw: String?): AiCreativityLevel =
      entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: BALANCED
  }
}

data class AiStudioUiState(
  val isLoading: Boolean = true,
  val isOnline: Boolean = true,
  val offlineOnlyMode: Boolean = false,
  val hasPendingSync: Boolean = false,
  val selectedMode: AiConsultationMode = AiConsultationMode.FRIEND_COACH,
  val customSystemRule: String = "",
  val creativityLevel: AiCreativityLevel = AiCreativityLevel.BALANCED,
  val memories: List<AiMemoryNote> = emptyList(),
  val trainingSamples: List<AiTrainingSample> = emptyList(),
  val messages: List<AiAdvisorMessage> = emptyList(),
  val modelParts: List<ModelPartState> = ModelPartId.entries.map { ModelPartState(id = it) },
  val aiStatus: AiAdvisorStatus = AiAdvisorStatus.Idle,
  val pendingOfflineCount: Int = 0,
  val errorMessage: String? = null,
) {
  val downloadedPartsCount: Int
    get() = modelParts.count { it.isDownloaded }

  val totalDownloadedBytes: Long
    get() = modelParts.filter { it.isDownloaded }.sumOf { it.sizeBytes }

  val trainingReadinessPercent: Int
    get() {
      val base = downloadedPartsCount * 12
      val rulePts = if (customSystemRule.isNotBlank()) 10 else 0
      val pairPts = (trainingSamples.count { it.active } * 5).coerceAtMost(20)
      val memPts = (memories.size * 2).coerceAtMost(10)
      return (base + rulePts + pairPts + memPts).coerceIn(0, 100)
    }
}

class AiTrainerViewModel(
  private val financeRepository: PersonalFinanceRepository,
  private val trainerRepository: AiTrainerRepository,
  private val prefsStore: LocalPrefsStore,
  appContext: Context,
  private val currentUserId: String,
) : ViewModel() {

  private val ctx = appContext.applicationContext
  private val selectedModeFlow = MutableStateFlow(AiConsultationMode.FRIEND_COACH)
  private val aiStatusFlow = MutableStateFlow<AiAdvisorStatus>(AiAdvisorStatus.Idle)
  private val modelPartsFlow =
    MutableStateFlow<List<ModelPartState>>(ModelPartId.entries.map { ModelPartState(id = it) })
  private val feedbackErrorFlow = MutableStateFlow<String?>(null)

  private val onlineFlow = NetworkMonitor.observeIsOnline(ctx)
  private val syncQueueMutex = Mutex()
  private var latestAccountSnapshot: AccountUiState = AccountUiState()
  private var latestPersonalSnapshot: PersonalFinanceUiState = PersonalFinanceUiState()
  private var latestMarketSnapshot: CachedLiveRate = CachedLiveRate()
  private var latestLanguage: AppLanguage = AppLanguage.PERSIAN
  private var lastFailedPrompt: String? = null

  private val baseSystemInstruction =
    """
    You are a dedicated, personal, adaptive AI system built on a strong base foundation that the user directly trains, customizes, and runs alongside offline model parts.
    Core Behavior:
    1) Strictly honor the user's Custom System Persona/Rule, Active Q&A Training Examples, and Pinned Memories as authoritative ground truth.
    2) Match language cleanly to the user's prompt & app language (Persian فارسی or Turkish Türkçe).
    3) Adapt behavior to active mode (FRIEND_COACH, FINANCE_MASTERMIND, IRANIAN_LAWYER, CAREER_GROWTH).
    4) Whenever the user explicitly teaches a new lasting preference, rule, or fact, append up to 2 compact tags at the very end:
       [MEMORY|CATEGORY|Short Title|Concise fact or rule]
       Where CATEGORY is one of: TRAIT, BEHAVIOR, TAUGHT_RULE, LEGAL_MATTER, PERSONAL_FACT.
    """.trimIndent()

  private fun createCloudModel(
    modelName: String,
    level: ThinkingLevel,
    temp: Float,
  ): GenerativeModel =
    Firebase.ai.generativeModel(
      modelName = modelName,
      generationConfig =
        generationConfig {
          temperature = temp
          thinkingConfig = thinkingConfig { thinkingLevel = level }
        },
      systemInstruction = content { text(baseSystemInstruction) },
    )

  private val cloudStreams =
    combine(
      financeRepository.observeAiMemory(currentUserId),
      trainerRepository.observeTrainingSamples(currentUserId),
      financeRepository.observeAiMessages(currentUserId),
    ) { memories, samples, messages ->
      TrainerCloudBundle(memories, samples, messages)
    }

  private val prefsBundleFlow =
    combine(
      onlineFlow,
      prefsStore.aiOfflineOnlyModeFlow,
      prefsStore.aiCustomSystemRuleFlow,
      prefsStore.aiCreativityLevelFlow,
    ) { isOnline, offlineOnly, customRule, creativityRaw ->
      TrainerPrefsBundle(
        isOnline = isOnline,
        offlineOnly = offlineOnly,
        customRule = customRule,
        creativity = AiCreativityLevel.fromCode(creativityRaw),
      )
    }

  private val localUiBundleFlow =
    combine(
      prefsBundleFlow,
      selectedModeFlow,
      aiStatusFlow,
      modelPartsFlow,
      feedbackErrorFlow,
    ) { prefs, mode, status, parts, err ->
      TrainerLocalBundle(prefs, mode, status, parts, err)
    }

  val uiState: StateFlow<AiStudioUiState> =
    combine(cloudStreams, localUiBundleFlow) { cloud, local ->
        val msgs =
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

        AiStudioUiState(
          isLoading = false,
          isOnline = local.prefs.isOnline,
          offlineOnlyMode = local.prefs.offlineOnly,
          hasPendingSync =
            cloud.memories.hasPendingWrites ||
              cloud.samples.hasPendingWrites ||
              cloud.messages.hasPendingWrites ||
              pendingCount > 0,
          selectedMode = local.mode,
          customSystemRule = local.prefs.customRule,
          creativityLevel = local.prefs.creativity,
          memories = cloud.memories.items,
          trainingSamples = cloud.samples.items,
          messages = msgs,
          modelParts = local.parts,
          aiStatus = local.status,
          pendingOfflineCount = pendingCount,
          errorMessage = local.err,
        )
      }
      .catch { error ->
        val fsErr =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsErr == null && error is CancellationException) throw error
        Log.e(TAG, "AI Trainer stream failure", fsErr ?: error)
        emit(
          AiStudioUiState(
            isLoading = false,
            errorMessage = (fsErr ?: error).localizedMessage ?: "خطا در بارگذاری استودیو هوش مصنوعی",
          )
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = AiStudioUiState(isLoading = true),
      )

  init {
    viewModelScope.launch {
      modelPartsFlow.value = OfflineModelPartsManager.inspectPartStates(ctx)
    }

    viewModelScope.launch {
      onlineFlow
        .distinctUntilChanged()
        .collect { online ->
          if (online && !uiState.value.offlineOnlyMode) {
            syncPendingOfflinePrompts()
          }
        }
    }
  }

  fun updateLiveContext(
    accountState: AccountUiState,
    personalState: PersonalFinanceUiState,
    liveMarket: CachedLiveRate,
    language: AppLanguage,
  ) {
    latestAccountSnapshot = accountState
    latestPersonalSnapshot = personalState
    latestMarketSnapshot = liveMarket
    latestLanguage = language
  }

  fun clearError() {
    feedbackErrorFlow.value = null
    if (aiStatusFlow.value is AiAdvisorStatus.Error) {
      aiStatusFlow.value = AiAdvisorStatus.Idle
    }
  }

  fun setMode(mode: AiConsultationMode) {
    selectedModeFlow.value = mode
  }

  fun setOfflineOnlyMode(enabled: Boolean) {
    viewModelScope.launch { prefsStore.setAiOfflineOnlyMode(enabled) }
  }

  fun saveCustomSystemRule(rule: String) {
    viewModelScope.launch { prefsStore.setAiCustomSystemRule(rule) }
  }

  fun setCreativityLevel(level: AiCreativityLevel) {
    viewModelScope.launch { prefsStore.setAiCreativityLevel(level.code) }
  }

  fun saveTrainingSample(
    category: AiMemoryCategory,
    prompt: String,
    idealResponse: String,
    ruleNote: String = "",
    weight: Int = 3,
    existingId: String = "",
  ) {
    if (prompt.isBlank() || idealResponse.isBlank()) return
    viewModelScope.launch {
      trainerRepository
        .saveTrainingSample(
          currentUserId,
          AiTrainingSample(
            id = existingId,
            category = category.code,
            userPrompt = prompt.trim(),
            idealResponse = idealResponse.trim(),
            ruleNote = ruleNote.trim(),
            weight = weight.coerceIn(1, 5),
            active = true,
            clientTimeMs = System.currentTimeMillis(),
          ),
        )
        .onFailure { e -> feedbackErrorFlow.value = e.localizedMessage ?: "خطا در ذخیره نمونه آموزشی" }
    }
  }

  fun toggleTrainingSampleActive(sample: AiTrainingSample) {
    viewModelScope.launch {
      trainerRepository.saveTrainingSample(
        currentUserId,
        sample.copy(active = !sample.active),
      )
    }
  }

  fun deleteTrainingSample(sampleId: String) {
    viewModelScope.launch {
      trainerRepository.deleteTrainingSample(currentUserId, sampleId).onFailure { e ->
        feedbackErrorFlow.value = e.localizedMessage ?: "خطا در حذف نمونه آموزشی"
      }
    }
  }

  fun reinforceModelResponse(
    userPromptText: String,
    modelReplyText: String,
    positive: Boolean,
  ) {
    if (userPromptText.isBlank() || modelReplyText.isBlank()) return
    viewModelScope.launch {
      val existing =
        uiState.value.trainingSamples.firstOrNull {
          it.userPrompt.equals(userPromptText.trim(), ignoreCase = true)
        }
      val updated =
        existing?.copy(
          feedbackScore = if (positive) 1 else -1,
          weight = if (positive) (existing.weight + 1).coerceAtMost(5) else (existing.weight - 1).coerceAtLeast(1),
          active = positive,
        )
          ?: AiTrainingSample(
            category = AiMemoryCategory.TAUGHT_RULE.code,
            userPrompt = userPromptText.trim(),
            idealResponse = modelReplyText.trim().take(1_500),
            ruleNote = if (positive) "تأییدشده با بازخورد مستقیم کاربر" else "نیازمند اصلاح پاسخ",
            weight = if (positive) 4 else 1,
            feedbackScore = if (positive) 1 else -1,
            active = positive,
            clientTimeMs = System.currentTimeMillis(),
          )
      trainerRepository.saveTrainingSample(currentUserId, updated)
    }
  }

  fun teachMemory(
    category: AiMemoryCategory,
    title: String,
    content: String,
    pinned: Boolean = true,
  ) {
    if (title.isBlank() || content.isBlank()) return
    viewModelScope.launch {
      financeRepository.saveAiMemory(
        currentUserId,
        AiMemoryNote(
          category = category.code,
          title = title.trim(),
          content = content.trim(),
          source = "USER_TAUGHT",
          pinned = pinned,
          clientTimeMs = System.currentTimeMillis(),
        ),
      )
    }
  }

  fun togglePinMemory(note: AiMemoryNote) {
    viewModelScope.launch {
      financeRepository.saveAiMemory(currentUserId, note.copy(pinned = !note.pinned))
    }
  }

  fun deleteMemory(memoryId: String) {
    viewModelScope.launch {
      financeRepository.deleteAiMemory(currentUserId, memoryId)
    }
  }

  fun downloadModelPart(partId: ModelPartId) {
    viewModelScope.launch {
      updatePartState(partId) { it.copy(isDownloading = true, progress = 0.05f) }
      try {
        val snap = uiState.value
        val result =
          OfflineModelPartsManager.downloadPart(
            context = ctx,
            partId = partId,
            memories = snap.memories,
            trainingPairs = snap.trainingSamples,
            customSystemRule = snap.customSystemRule,
          ) { progress ->
            updatePartState(partId) { it.copy(isDownloading = true, progress = progress) }
          }
        updatePartState(partId) { result }
      } catch (e: Exception) {
        updatePartState(partId) { it.copy(isDownloading = false, progress = 0f) }
        feedbackErrorFlow.value = e.localizedMessage ?: "دانلود پارت مدل ناموفق بود"
      }
    }
  }

  fun removeModelPart(partId: ModelPartId) {
    viewModelScope.launch {
      val reset = OfflineModelPartsManager.removePart(ctx, partId)
      updatePartState(partId) { reset }
    }
  }

  fun downloadAllModelPartsSequentially() {
    viewModelScope.launch {
      val snap = uiState.value
      for (partId in ModelPartId.entries) {
        updatePartState(partId) { it.copy(isDownloading = true, progress = 0.05f) }
        try {
          val result =
            OfflineModelPartsManager.downloadPart(
              context = ctx,
              partId = partId,
              memories = snap.memories,
              trainingPairs = snap.trainingSamples,
              customSystemRule = snap.customSystemRule,
            ) { progress ->
              updatePartState(partId) { it.copy(isDownloading = true, progress = progress) }
            }
          updatePartState(partId) { result }
        } catch (e: Exception) {
          updatePartState(partId) { it.copy(isDownloading = false, progress = 0f) }
          feedbackErrorFlow.value = e.localizedMessage ?: "خطا در دانلود پارت‌به‌پارت"
          break
        }
      }
    }
  }

  private fun updatePartState(
    partId: ModelPartId,
    transform: (ModelPartState) -> ModelPartState,
  ) {
    modelPartsFlow.value =
      modelPartsFlow.value.map { if (it.id == partId) transform(it) else it }
  }

  fun clearChatHistory() {
    val ids = uiState.value.messages.map { it.id }
    lastFailedPrompt = null
    aiStatusFlow.value = AiAdvisorStatus.Idle
    viewModelScope.launch {
      financeRepository.deleteAiMessagesForUser(currentUserId, ids)
    }
  }

  fun retryLastMessage(language: AppLanguage = latestLanguage) {
    val prompt =
      lastFailedPrompt
        ?: uiState.value.messages.lastOrNull { it.isFromUser }?.text
        ?: return
    clearError()
    sendMessage(userPrompt = prompt, language = language)
  }

  fun sendMessage(
    userPrompt: String,
    language: AppLanguage = latestLanguage,
  ) {
    val trimmed = userPrompt.trim().take(4_000)
    if (trimmed.isEmpty()) return
    if (aiStatusFlow.value is AiAdvisorStatus.Loading || aiStatusFlow.value is AiAdvisorStatus.Streaming) {
      return
    }
    latestLanguage = language

    val snap = uiState.value
    val activeMode = snap.selectedMode
    val priorHistory = snap.messages
    val userTs = System.currentTimeMillis()
    val useOfflineInference = !snap.isOnline || snap.offlineOnlyMode

    aiStatusFlow.value = AiAdvisorStatus.Loading

    viewModelScope.launch {
      val userDocRes =
        financeRepository.saveAiMessage(
          currentUserId,
          AiChatRecord(
            role = "USER",
            mode = activeMode.code,
            text = trimmed,
            status = if (useOfflineInference) "PENDING_OFFLINE" else "SYNCED",
            clientTimeMs = userTs,
          ),
        )
      val userDocId = userDocRes.getOrNull().orEmpty()

      if (useOfflineInference) {
        val offlineText =
          OfflineModelPartsManager.answerOfflineWithTrainedModel(
            context = ctx,
            query = trimmed,
            mode = activeMode,
            isTr = language == AppLanguage.TURKISH,
            memories = snap.memories,
            trainingPairs = snap.trainingSamples,
            customSystemRule = snap.customSystemRule,
            accountState = latestAccountSnapshot,
            personalState = latestPersonalSnapshot,
            liveMarket = latestMarketSnapshot,
          )
        financeRepository.saveAiMessage(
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

      val promptPayload =
        buildTrainedPrompt(
          userQuestion = trimmed,
          mode = activeMode,
          state = snap,
          language = language,
        )
      val sdkHistory: List<Content> =
        PersonalFinanceViewModel.normalizeAlternatingSyncedHistory(priorHistory).map { msg ->
          content(role = if (msg.isFromUser) "user" else "model") { text(msg.text.take(3_000)) }
        }

      try {
        val fullReply =
          runWithFallback(temp = snap.creativityLevel.temp) { model ->
            val chat = model.startChat(history = sdkHistory)
            val sb = StringBuilder()
            chat.sendMessageStream(promptPayload).collect { chunk ->
              val delta = chunk.text
              if (!delta.isNullOrEmpty()) {
                sb.append(delta)
                val preview = OfflineBrainArchive.extractAndStripMemoryTags(sb.toString()).cleanReply
                if (preview.isNotBlank()) {
                  aiStatusFlow.value = AiAdvisorStatus.Streaming(preview)
                }
              }
            }
            sb.toString()
          }

        if (fullReply.isNotBlank()) {
          val parsed = OfflineBrainArchive.extractAndStripMemoryTags(fullReply)
          val finalAnswer = (parsed.cleanReply.ifBlank { fullReply.trim() }).take(5_800)
          financeRepository.saveAiMessage(
            currentUserId,
            AiChatRecord(
              role = "MODEL",
              mode = activeMode.code,
              text = finalAnswer,
              status = "SYNCED",
              clientTimeMs = System.currentTimeMillis().coerceAtLeast(userTs + 1L),
            ),
          )
          parsed.learnedNotes.forEach { note ->
            val exists =
              snap.memories.any {
                it.title.equals(note.title, ignoreCase = true) ||
                  it.content.equals(note.content, ignoreCase = true)
              }
            if (!exists) financeRepository.saveAiMemory(currentUserId, note)
          }
          lastFailedPrompt = null
          aiStatusFlow.value = AiAdvisorStatus.Idle
        } else {
          saveOfflineFallback(
            userDocId = userDocId,
            userTs = userTs,
            trimmed = trimmed,
            snap = snap,
            language = language,
            reason = "پاسخ خالی دریافت شد؛ پاسخ آفلاین ذخیره شد.",
          )
        }
      } catch (e: TimeoutCancellationException) {
        saveOfflineFallback(
          userDocId = userDocId,
          userTs = userTs,
          trimmed = trimmed,
          snap = snap,
          language = language,
          reason = "زمان پاسخ مدل آنلاین تمام شد؛ از پارت‌های آفلاین پاسخ داده شد.",
        )
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        saveOfflineFallback(
          userDocId = userDocId,
          userTs = userTs,
          trimmed = trimmed,
          snap = snap,
          language = language,
          reason = e.localizedMessage?.take(120) ?: "خطای ارتباط با مدل ابری؛ پاسخ آفلاین آماده شد.",
        )
      }
    }
  }

  private suspend fun saveOfflineFallback(
    userDocId: String,
    userTs: Long,
    trimmed: String,
    snap: AiStudioUiState,
    language: AppLanguage,
    reason: String,
  ) {
    lastFailedPrompt = trimmed
    if (userDocId.isNotBlank()) {
      financeRepository.saveAiMessage(
        currentUserId,
        AiChatRecord(
          id = userDocId,
          role = "USER",
          mode = snap.selectedMode.code,
          text = trimmed,
          status = "PENDING_OFFLINE",
          clientTimeMs = userTs,
        ),
      )
    }
    val offlineText =
      OfflineModelPartsManager.answerOfflineWithTrainedModel(
        context = ctx,
        query = trimmed,
        mode = snap.selectedMode,
        isTr = language == AppLanguage.TURKISH,
        memories = snap.memories,
        trainingPairs = snap.trainingSamples,
        customSystemRule = snap.customSystemRule,
        accountState = latestAccountSnapshot,
        personalState = latestPersonalSnapshot,
        liveMarket = latestMarketSnapshot,
      )
    financeRepository.saveAiMessage(
      currentUserId,
      AiChatRecord(
        role = "MODEL",
        mode = snap.selectedMode.code,
        text = offlineText,
        status = "OFFLINE_DRAFT",
        clientTimeMs = userTs + 1L,
      ),
    )
    aiStatusFlow.value = AiAdvisorStatus.Error(reason)
  }

  fun syncPendingOfflinePrompts() {
    viewModelScope.launch {
      syncQueueMutex.withLock {
        val online = onlineFlow.first()
        val snap = uiState.value
        if (!online || snap.offlineOnlyMode) return@withLock
        val pendingUsers = snap.messages.filter { it.isFromUser && it.status == "PENDING_OFFLINE" }
        if (pendingUsers.isEmpty()) return@withLock

        for (pendingUser in pendingUsers) {
          try {
            val prompt =
              buildTrainedPrompt(
                userQuestion = pendingUser.text,
                mode = pendingUser.mode,
                state = uiState.value,
                language = latestLanguage,
              )
            val reply = runWithFallback(temp = snap.creativityLevel.temp) { it.generateContent(prompt).text.orEmpty() }
            if (reply.isNotBlank()) {
              val parsed = OfflineBrainArchive.extractAndStripMemoryTags(reply)
              val clean = parsed.cleanReply.ifBlank { reply.trim() }
              financeRepository.saveAiMessage(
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
              val existingDraft =
                uiState.value.messages.firstOrNull {
                  !it.isFromUser &&
                    it.status == "OFFLINE_DRAFT" &&
                    it.timestampMs >= pendingUser.timestampMs &&
                    it.timestampMs <= pendingUser.timestampMs + 50L
                }
              financeRepository.saveAiMessage(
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
            }
          } catch (e: CancellationException) {
            throw e
          } catch (_: Exception) {
            break
          }
        }
      }
    }
  }

  private fun buildTrainedPrompt(
    userQuestion: String,
    mode: AiConsultationMode,
    state: AiStudioUiState,
    language: AppLanguage,
  ): String {
    val langLabel = if (language == AppLanguage.TURKISH) "Turkish (Türkçe)" else "Persian (فارسی)"
    val customRuleBlock =
      if (state.customSystemRule.isBlank()) "None specified yet."
      else state.customSystemRule
    val fewShotBlock =
      state.trainingSamples
        .filter { it.active }
        .take(15)
        .joinToString("\n\n") { s ->
          "[Weight ${s.weight}/5] User asks: ${s.userPrompt}\nIdeal trained answer: ${s.idealResponse}" +
            (if (s.ruleNote.isNotBlank()) "\nRule note: ${s.ruleNote}" else "")
        }
        .ifBlank { "No custom Q&A training pairs yet." }
    val memoryBlock =
      state.memories
        .take(20)
        .joinToString("\n") { "- [${it.category}] ${it.title}: ${it.content}" }
        .ifBlank { "No saved memories yet." }
    val downloadedSnippet =
      OfflineModelPartsManager.loadDownloadedEntries(ctx)
        .take(6)
        .joinToString("\n") { "- ${it.titleFa}: ${it.answerFa.take(200)}" }

    val s = latestPersonalSnapshot.summary
    return """
      Active Persona Mode: ${mode.code}
      Response Language: $langLabel

      [USER CUSTOM SYSTEM PERSONA & RULES]
      $customRuleBlock

      [USER-TRAINED FEW-SHOT Q&A EXAMPLES — FOLLOW STYLE & LOGIC]
      $fewShotBlock

      [PERSONAL MEMORIES]
      $memoryBlock

      ${if (downloadedSnippet.isNotBlank()) "[ACTIVE LOCAL MODEL PART SNIPPETS]\n$downloadedSnippet\n" else ""}
      [LIVE USER WORK & MARKET SNAPSHOT]
      - Craftsman Work Balance: ${formatLiraAmount(latestAccountSnapshot.netBalanceLira)} TRY (${formatMoney(latestAccountSnapshot.netBalanceToman)} Toman), Worked Days: ${latestAccountSnapshot.totalWorkedDays}
      - Personal Cash: ${formatMoney(s.cashAvailableToman)} Toman | Net Worth: ${formatMoney(s.netWorthToman)} Toman | Debts: ${formatMoney(s.openDebtToman)} Toman
      - Market (TGJU/Alanchand): 1 TRY = ${formatMoney(latestMarketSnapshot.liraRateToman)} Toman | USD = ${formatMoney(latestMarketSnapshot.usdRateToman)} Toman

      User Prompt:
      $userQuestion
    """.trimIndent()
  }

  private fun isTransientAiFailure(e: Exception): Boolean {
    if (e is RequestTimeoutException || e is QuotaExceededException) return true
    if (e is ServerException) {
      val msg = e.message.orEmpty().lowercase()
      if ("app check" in msg || Regex("\\b(?:400|401|403)\\b").containsMatchIn(msg)) return false
      return true
    }
    return false
  }

  private suspend fun <T> runWithFallback(temp: Float, block: suspend (GenerativeModel) -> T): T {
    val primary = createCloudModel("gemini-4-hydrogen", ThinkingLevel.LOW, temp)
    val fallback = createCloudModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, temp)
    try {
      return withTimeout(25_000L) { block(primary) }
    } catch (e: TimeoutCancellationException) {
      currentCoroutineContext().ensureActive()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      if (!isTransientAiFailure(e)) throw e
    }
    return withTimeout(35_000L) { block(fallback) }
  }

  private data class TrainerCloudBundle(
    val memories: SyncedCollection<AiMemoryNote>,
    val samples: SyncedCollection<AiTrainingSample>,
    val messages: SyncedCollection<AiChatRecord>,
  )

  private data class TrainerPrefsBundle(
    val isOnline: Boolean,
    val offlineOnly: Boolean,
    val customRule: String,
    val creativity: AiCreativityLevel,
  )

  private data class TrainerLocalBundle(
    val prefs: TrainerPrefsBundle,
    val mode: AiConsultationMode,
    val status: AiAdvisorStatus,
    val parts: List<ModelPartState>,
    val err: String?,
  )

  private companion object {
    const val TAG = "AiTrainerVM"
  }
}
