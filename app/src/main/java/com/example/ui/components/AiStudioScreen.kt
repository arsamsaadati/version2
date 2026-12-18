package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkAdded
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ModelTraining
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AiConsultationMode
import com.example.data.AiMemoryCategory
import com.example.data.AiMemoryNote
import com.example.data.AiTrainingSample
import com.example.engine.ModelPartId
import com.example.engine.ModelPartState
import com.example.engine.OfflineModelPartsManager
import com.example.i18n.AppStrings
import com.example.i18n.LocalAppStrings
import com.example.ui.theme.BlueprintCutWarning
import com.example.ui.theme.BlueprintMarkerGold
import com.example.ui.theme.BlueprintSafeGreen
import com.example.ui.theme.NumericLabelStyle
import com.example.util.VoiceAssistantController
import com.example.viewmodel.AiAdvisorMessage
import com.example.viewmodel.AiAdvisorStatus
import com.example.viewmodel.AiCreativityLevel
import com.example.viewmodel.AiStudioUiState
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun AiStudioScreen(
  uiState: AiStudioUiState,
  onSelectMode: (AiConsultationMode) -> Unit,
  onToggleOfflineOnly: (Boolean) -> Unit,
  onSaveCustomRule: (String) -> Unit,
  onSelectCreativity: (AiCreativityLevel) -> Unit,
  onSaveTrainingSample: (AiMemoryCategory, String, String, String, Int) -> Unit,
  onToggleSampleActive: (AiTrainingSample) -> Unit,
  onDeleteTrainingSample: (String) -> Unit,
  onReinforceReply: (String, String, Boolean) -> Unit,
  onTeachMemory: (AiMemoryCategory, String, String, Boolean) -> Unit,
  onTogglePinMemory: (AiMemoryNote) -> Unit,
  onDeleteMemory: (String) -> Unit,
  onDownloadPart: (ModelPartId) -> Unit,
  onRemovePart: (ModelPartId) -> Unit,
  onDownloadAllParts: () -> Unit,
  onSendMessage: (String) -> Unit,
  onRetryMessage: () -> Unit,
  onClearChat: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  var subTab by remember { mutableIntStateOf(0) }
  var showMemorySheet by remember { mutableStateOf(false) }

  Column(modifier = modifier.fillMaxSize().testTag("ai_studio_screen")) {
    // Top Trainer Readiness Strip + 3 clean sub-tabs
    Surface(
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f),
          ) {
            Icon(
              imageVector = Icons.Outlined.AutoAwesome,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Column {
              Text(
                text = strings.aiStudioTitle,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text =
                  "${strings.aiPartsReadyLabel}: ${uiState.downloadedPartsCount}/${ModelPartId.entries.size} • ${uiState.trainingSamples.size} ${strings.aiTrainingExamplesUnit}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = BlueprintSafeGreen.copy(alpha = 0.14f),
          ) {
            Text(
              text = "${strings.aiModelScoreLabel} ${uiState.trainingReadinessPercent}%",
              style = NumericLabelStyle,
              color = BlueprintSafeGreen,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            )
          }
        }

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
          val tabs =
            listOf(
              strings.aiTabChatTest,
              strings.aiTabTrainStudio,
              strings.aiTabDownloadParts,
            )
          tabs.forEachIndexed { idx, label ->
            SegmentedButton(
              selected = subTab == idx,
              onClick = { subTab = idx },
              shape = SegmentedButtonDefaults.itemShape(index = idx, count = tabs.size),
              modifier = Modifier.testTag("ai_studio_subtab_$idx"),
            ) {
              Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }

    when (subTab) {
      0 ->
        AiChatAndInferenceTab(
          uiState = uiState,
          onSelectMode = onSelectMode,
          onToggleOfflineOnly = onToggleOfflineOnly,
          onOpenMemorySheet = { showMemorySheet = true },
          onOpenPartsTab = { subTab = 2 },
          onReinforceReply = onReinforceReply,
          onSend = onSendMessage,
          onRetry = onRetryMessage,
          onClearChat = onClearChat,
          modifier = Modifier.weight(1f),
        )
      1 ->
        AiModelTrainingTab(
          uiState = uiState,
          onSaveCustomRule = onSaveCustomRule,
          onSelectCreativity = onSelectCreativity,
          onSaveTrainingSample = onSaveTrainingSample,
          onToggleSampleActive = onToggleSampleActive,
          onDeleteSample = onDeleteTrainingSample,
          onOpenMemorySheet = { showMemorySheet = true },
          modifier = Modifier.weight(1f),
        )
      2 ->
        AiOfflinePartsDownloadTab(
          uiState = uiState,
          onDownloadPart = onDownloadPart,
          onRemovePart = onRemovePart,
          onDownloadAllParts = onDownloadAllParts,
          modifier = Modifier.weight(1f),
        )
    }
  }

  if (showMemorySheet) {
    AiMemorySheetDialog(
      memories = uiState.memories,
      onTeachMemory = onTeachMemory,
      onTogglePin = onTogglePinMemory,
      onDeleteMemory = onDeleteMemory,
      onDismiss = { showMemorySheet = false },
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiChatAndInferenceTab(
  uiState: AiStudioUiState,
  onSelectMode: (AiConsultationMode) -> Unit,
  onToggleOfflineOnly: (Boolean) -> Unit,
  onOpenMemorySheet: () -> Unit,
  onOpenPartsTab: () -> Unit,
  onReinforceReply: (String, String, Boolean) -> Unit,
  onSend: (String) -> Unit,
  onRetry: () -> Unit,
  onClearChat: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  val context = LocalContext.current
  val messages = uiState.messages
  val aiStatus = uiState.aiStatus
  var inputText by remember { mutableStateOf("") }
  val listState = rememberLazyListState()
  val isBusy = aiStatus is AiAdvisorStatus.Loading || aiStatus is AiAdvisorStatus.Streaming

  val voiceController = remember(context) { VoiceAssistantController(context) }
  val voiceState by voiceController.state.collectAsStateWithLifecycle()
  var lastSpokenAiId by remember { mutableStateOf<String?>(null) }

  DisposableEffect(voiceController) { onDispose { voiceController.release() } }

  val startVoiceListening = {
    voiceController.startListening(strings.language) { transcript ->
      if (transcript.isNotBlank() && !isBusy) onSend(transcript)
    }
  }
  val micLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      if (granted) startVoiceListening()
    }
  val toggleMicAction = {
    if (voiceState.isListening) {
      voiceController.stopListening()
    } else {
      val hasPerm =
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
          PackageManager.PERMISSION_GRANTED
      if (hasPerm) startVoiceListening() else micLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }
  }

  LaunchedEffect(messages.lastOrNull()?.id, aiStatus, voiceState.handsFreeLoop) {
    val latest = messages.lastOrNull()
    if (voiceState.handsFreeLoop && latest != null && !latest.isFromUser && aiStatus == AiAdvisorStatus.Idle) {
      if (lastSpokenAiId != latest.id) {
        lastSpokenAiId = latest.id
        voiceController.speakText(latest.id, latest.text, strings.language)
      }
    }
  }

  LaunchedEffect(messages.size, aiStatus) {
    val total = messages.size + if (aiStatus != AiAdvisorStatus.Idle) 1 else 0
    if (total > 0) listState.animateScrollToItem(total - 1)
  }

  Column(modifier = modifier.fillMaxSize()) {
    Surface(
      color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          FilterChip(
            selected = uiState.offlineOnlyMode,
            onClick = { onToggleOfflineOnly(!uiState.offlineOnlyMode) },
            label = {
              Text(
                text =
                  if (uiState.offlineOnlyMode) strings.aiOfflineModeOnBadge
                  else strings.aiCloudHybridBadge,
                style = MaterialTheme.typography.labelSmall,
              )
            },
            modifier = Modifier.testTag("ai_offline_only_chip"),
          )
          FilterChip(
            selected = false,
            onClick = onOpenMemorySheet,
            leadingIcon = { Icon(Icons.Outlined.BookmarkAdded, null, Modifier.size(16.dp)) },
            label = {
              Text("${strings.aiTeachMemoryBtn} (${uiState.memories.size})", style = MaterialTheme.typography.labelSmall)
            },
          )
          FilterChip(
            selected = false,
            onClick = onOpenPartsTab,
            leadingIcon = { Icon(Icons.Outlined.CloudDownload, null, Modifier.size(16.dp)) },
            label = {
              Text("${uiState.downloadedPartsCount}/5 ${strings.aiPartsShortLabel}", style = MaterialTheme.typography.labelSmall)
            },
          )
          FilterChip(
            selected = voiceState.handsFreeLoop,
            onClick = {
              val next = !voiceState.handsFreeLoop
              voiceController.setHandsFreeLoop(next)
              if (!next) voiceController.stopSpeaking()
            },
            leadingIcon = { Icon(Icons.Rounded.GraphicEq, null, Modifier.size(16.dp)) },
            label = { Text(strings.aiVoiceHandsFreeLabel, style = MaterialTheme.typography.labelSmall) },
          )
          if (messages.isNotEmpty()) {
            IconButton(onClick = onClearChat) {
              Icon(Icons.Rounded.Refresh, contentDescription = strings.aiClearChatLabel, modifier = Modifier.size(18.dp))
            }
          }
        }

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          AiConsultationMode.entries.forEach { mode ->
            FilterChip(
              selected = uiState.selectedMode == mode,
              onClick = { onSelectMode(mode) },
              label = { Text(mode.localizedTitle(strings), style = MaterialTheme.typography.labelSmall) },
            )
          }
        }
      }
    }

    if (voiceState.isListening) {
      Surface(color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          LivePulseDot()
          Text(
            text = voiceState.partialTranscript.ifBlank { strings.aiVoiceListeningLabel },
            style = MaterialTheme.typography.labelMedium,
          )
        }
      }
    }

    LazyColumn(
      state = listState,
      modifier = Modifier.weight(1f).fillMaxWidth(),
      contentPadding = PaddingValues(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      if (messages.isEmpty()) {
        item {
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Text(
                text = strings.aiStarterTitle,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
              )
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                listOf(
                  strings.aiQuickFriendAnalyze,
                  strings.aiQuickLawyerContract,
                  strings.aiQuickLawyerCheck,
                  strings.aiQuickCareerAdvice,
                ).forEach { prompt ->
                  FilterChip(
                    selected = false,
                    onClick = { onSend(prompt) },
                    label = { Text(prompt, style = MaterialTheme.typography.labelSmall) },
                  )
                }
              }
            }
          }
        }
      }

      items(messages, key = { it.id }) { msg ->
        val idx = messages.indexOf(msg)
        val precedingUserPrompt =
          if (!msg.isFromUser && idx > 0) {
            messages.subList(0, idx).lastOrNull { it.isFromUser }?.text.orEmpty()
          } else ""
        val isSpeakingThis = voiceState.isSpeaking && voiceState.speakingMessageId == msg.id
        StudioChatBubble(
          msg = msg,
          isSpeaking = isSpeakingThis,
          onToggleSpeak =
            if (!msg.isFromUser) {
              {
                if (isSpeakingThis) voiceController.stopSpeaking()
                else voiceController.speakText(msg.id, msg.text, strings.language)
              }
            } else null,
          onReinforce =
            if (!msg.isFromUser && precedingUserPrompt.isNotBlank()) {
              { positive -> onReinforceReply(precedingUserPrompt, msg.text, positive) }
            } else null,
        )
      }

      when (aiStatus) {
        AiAdvisorStatus.Loading ->
          item {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
              Text(strings.aiThinkingLabel, style = MaterialTheme.typography.labelMedium)
            }
          }
        is AiAdvisorStatus.Streaming ->
          item {
            StudioChatBubble(
              msg = AiAdvisorMessage(id = "streaming", isFromUser = false, text = aiStatus.partialText),
              isSpeaking = false,
              onToggleSpeak = null,
              onReinforce = null,
            )
          }
        is AiAdvisorStatus.Error ->
          item {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.errorContainer,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = aiStatus.message,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onErrorContainer,
                  modifier = Modifier.weight(1f),
                )
                OutlinedButton(onClick = onRetry, modifier = Modifier.height(48.dp)) {
                  Text(strings.aiRetryBtn, style = MaterialTheme.typography.labelSmall)
                }
              }
            }
          }
        AiAdvisorStatus.Idle -> Unit
      }
    }

    Surface(
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Surface(
          onClick = toggleMicAction,
          enabled = !isBusy,
          shape = CircleShape,
          color =
            if (voiceState.isListening) BlueprintCutWarning
            else MaterialTheme.colorScheme.secondaryContainer,
          modifier = Modifier.size(48.dp).testTag("ai_studio_mic_btn"),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = if (voiceState.isListening) Icons.Rounded.MicOff else Icons.Rounded.Mic,
              contentDescription = strings.aiVoiceMicHint,
              tint =
                if (voiceState.isListening) Color.White
                else MaterialTheme.colorScheme.onSecondaryContainer,
              modifier = Modifier.size(20.dp),
            )
          }
        }
        OutlinedTextField(
          value = inputText,
          onValueChange = { inputText = it },
          placeholder = { Text(strings.aiInputPlaceholder, style = MaterialTheme.typography.bodySmall) },
          maxLines = 3,
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.weight(1f).testTag("ai_studio_chat_input"),
        )
        Surface(
          onClick = {
            val clean = inputText.trim()
            if (clean.isNotEmpty() && !isBusy) {
              inputText = ""
              onSend(clean)
            }
          },
          enabled = inputText.isNotBlank() && !isBusy,
          shape = CircleShape,
          color =
            if (inputText.isNotBlank() && !isBusy) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.surfaceVariant,
          modifier = Modifier.size(48.dp).testTag("ai_studio_send_btn"),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.Send,
              contentDescription = strings.aiSendBtnLabel,
              tint =
                if (inputText.isNotBlank() && !isBusy) MaterialTheme.colorScheme.onPrimary
                else MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(20.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun StudioChatBubble(
  msg: AiAdvisorMessage,
  isSpeaking: Boolean,
  onToggleSpeak: (() -> Unit)?,
  onReinforce: ((Boolean) -> Unit)?,
) {
  val strings = LocalAppStrings.current
  var rated by remember(msg.id) { mutableIntStateOf(0) }
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = if (msg.isFromUser) Arrangement.End else Arrangement.Start,
  ) {
    Surface(
      shape =
        RoundedCornerShape(
          topStart = 18.dp,
          topEnd = 18.dp,
          bottomStart = if (msg.isFromUser) 18.dp else 4.dp,
          bottomEnd = if (msg.isFromUser) 4.dp else 18.dp,
        ),
      color =
        if (msg.isFromUser) MaterialTheme.colorScheme.primaryContainer
        else MaterialTheme.colorScheme.surface,
      border =
        if (msg.isFromUser) null
        else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
      modifier = Modifier.widthIn(max = 335.dp),
    ) {
      Column(
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
      ) {
        Text(
          text = msg.text,
          style = MaterialTheme.typography.bodyMedium,
          color =
            if (msg.isFromUser) MaterialTheme.colorScheme.onPrimaryContainer
            else MaterialTheme.colorScheme.onSurface,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (msg.status == "PENDING_OFFLINE" || msg.status == "OFFLINE_DRAFT") {
            Text(
              text =
                if (msg.status == "PENDING_OFFLINE") strings.aiPendingQueueBadge
                else strings.aiOfflineDraftBadge,
              style = MaterialTheme.typography.labelSmall,
              color = BlueprintMarkerGold,
              modifier = Modifier.weight(1f),
            )
          } else {
            Spacer(Modifier.weight(1f))
          }
          if (onReinforce != null) {
            IconButton(
              onClick = {
                rated = 1
                onReinforce(true)
              }
            ) {
              Icon(
                imageVector = Icons.Outlined.ThumbUp,
                contentDescription = strings.aiReinforceGoodDesc,
                tint = if (rated == 1) BlueprintSafeGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
              )
            }
            IconButton(
              onClick = {
                rated = -1
                onReinforce(false)
              }
            ) {
              Icon(
                imageVector = Icons.Outlined.ThumbDown,
                contentDescription = strings.aiReinforceBadDesc,
                tint = if (rated == -1) BlueprintCutWarning else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
              )
            }
          }
          if (onToggleSpeak != null) {
            IconButton(onClick = onToggleSpeak) {
              Icon(
                imageVector = if (isSpeaking) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                contentDescription = if (isSpeaking) strings.aiVoiceStopBtn else strings.aiVoiceSpeakBtn,
                tint = if (isSpeaking) BlueprintCutWarning else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
              )
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiModelTrainingTab(
  uiState: AiStudioUiState,
  onSaveCustomRule: (String) -> Unit,
  onSelectCreativity: (AiCreativityLevel) -> Unit,
  onSaveTrainingSample: (AiMemoryCategory, String, String, String, Int) -> Unit,
  onToggleSampleActive: (AiTrainingSample) -> Unit,
  onDeleteSample: (String) -> Unit,
  onOpenMemorySheet: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  var ruleText by remember(uiState.customSystemRule) { mutableStateOf(uiState.customSystemRule) }
  var samplePrompt by remember { mutableStateOf("") }
  var sampleIdeal by remember { mutableStateOf("") }
  var sampleNote by remember { mutableStateOf("") }
  var sampleWeight by remember { mutableIntStateOf(4) }
  var sampleCat by remember { mutableStateOf(AiMemoryCategory.TAUGHT_RULE) }

  LazyColumn(
    modifier = modifier.fillMaxSize().testTag("ai_model_training_tab"),
    contentPadding = PaddingValues(14.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // 1. Custom Base Persona & Creativity Dial
    item {
      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(Icons.Outlined.ModelTraining, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(
              text = strings.aiBaseRuleTitle,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
          }
          OutlinedTextField(
            value = ruleText,
            onValueChange = { ruleText = it },
            label = { Text(strings.aiBaseRuleHint, style = MaterialTheme.typography.labelSmall) },
            minLines = 3,
            maxLines = 5,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().testTag("ai_custom_rule_input"),
          )
          SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            val opts =
              listOf(
                AiCreativityLevel.STRICT to strings.aiTempStrict,
                AiCreativityLevel.BALANCED to strings.aiTempBalanced,
                AiCreativityLevel.CREATIVE to strings.aiTempCreative,
              )
            opts.forEachIndexed { idx, (lvl, lbl) ->
              SegmentedButton(
                selected = uiState.creativityLevel == lvl,
                onClick = { onSelectCreativity(lvl) },
                shape = SegmentedButtonDefaults.itemShape(index = idx, count = opts.size),
              ) {
                Text(lbl, style = MaterialTheme.typography.labelSmall)
              }
            }
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
              onClick = { onSaveCustomRule(ruleText) },
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.weight(1f).height(48.dp).testTag("ai_save_rule_btn"),
            ) {
              Text(strings.saveLabel, style = MaterialTheme.typography.labelMedium)
            }
            OutlinedButton(
              onClick = onOpenMemorySheet,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.weight(1f).height(48.dp),
            ) {
              Text("${strings.aiTeachMemoryBtn} (${uiState.memories.size})", style = MaterialTheme.typography.labelSmall)
            }
          }
        }
      }
    }

    // 2. Add New Q&A Training Pair
    item {
      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = strings.aiAddSampleTitle,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            AiMemoryCategory.entries.forEach { cat ->
              FilterChip(
                selected = sampleCat == cat,
                onClick = { sampleCat = cat },
                label = { Text(cat.localizedTitle(strings), style = MaterialTheme.typography.labelSmall) },
              )
            }
          }
          OutlinedTextField(
            value = samplePrompt,
            onValueChange = { samplePrompt = it },
            label = { Text(strings.aiSamplePromptHint, style = MaterialTheme.typography.labelSmall) },
            minLines = 2,
            maxLines = 3,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().testTag("ai_sample_prompt_input"),
          )
          OutlinedTextField(
            value = sampleIdeal,
            onValueChange = { sampleIdeal = it },
            label = { Text(strings.aiSampleIdealHint, style = MaterialTheme.typography.labelSmall) },
            minLines = 2,
            maxLines = 4,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().testTag("ai_sample_ideal_input"),
          )
          OutlinedTextField(
            value = sampleNote,
            onValueChange = { sampleNote = it },
            label = { Text(strings.aiSampleNoteHint, style = MaterialTheme.typography.labelSmall) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "${strings.aiSampleWeightLabel}: $sampleWeight/5",
              style = NumericLabelStyle,
              fontWeight = FontWeight.Bold,
            )
            Slider(
              value = sampleWeight.toFloat(),
              onValueChange = { sampleWeight = it.roundToInt().coerceIn(1, 5) },
              valueRange = 1f..5f,
              steps = 3,
              modifier = Modifier.weight(1f).padding(start = 12.dp),
            )
          }
          Button(
            onClick = {
              if (samplePrompt.isNotBlank() && sampleIdeal.isNotBlank()) {
                onSaveTrainingSample(sampleCat, samplePrompt, sampleIdeal, sampleNote, sampleWeight)
                samplePrompt = ""
                sampleIdeal = ""
                sampleNote = ""
              }
            },
            enabled = samplePrompt.isNotBlank() && sampleIdeal.isNotBlank(),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("ai_save_sample_btn"),
          ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(strings.aiTrainExampleBtn, style = MaterialTheme.typography.labelMedium)
          }
        }
      }
    }

    // 3. Trained Q&A Dataset List
    items(uiState.trainingSamples, key = { it.id }) { sample ->
      Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = sample.userPrompt,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "${AiMemoryCategory.fromCode(sample.category).localizedTitle(strings)} • ${strings.aiSampleWeightLabel} ${sample.weight}/5",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
              )
            }
            Switch(checked = sample.active, onCheckedChange = { onToggleSampleActive(sample) })
            IconButton(onClick = { onDeleteSample(sample.id) }) {
              Icon(
                Icons.Outlined.DeleteOutline,
                contentDescription = strings.deleteLabel,
                tint = MaterialTheme.colorScheme.error,
              )
            }
          }
          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
          Text(
            text = sample.idealResponse,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      }
    }

    item { Spacer(Modifier.height(12.dp)) }
  }
}

@Composable
private fun AiOfflinePartsDownloadTab(
  uiState: AiStudioUiState,
  onDownloadPart: (ModelPartId) -> Unit,
  onRemovePart: (ModelPartId) -> Unit,
  onDownloadAllParts: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  val totalKb = (uiState.totalDownloadedBytes / 1024.0)

  LazyColumn(
    modifier = modifier.fillMaxSize().testTag("ai_parts_download_tab"),
    contentPadding = PaddingValues(14.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = strings.aiPartsOverviewTitle,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = strings.aiPartsOverviewSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Text(
              text = "${uiState.downloadedPartsCount}/5",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.ExtraBold,
              color = MaterialTheme.colorScheme.primary,
            )
          }
          LinearProgressIndicator(
            progress = { uiState.downloadedPartsCount / 5f },
            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
          )
          Text(
            text = "${strings.aiDownloadedSizeLabel}: ${String.format(Locale.US, "%.1f", totalKb)} KB",
            style = NumericLabelStyle,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Button(
            onClick = onDownloadAllParts,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("ai_download_all_parts_btn"),
          ) {
            Icon(Icons.Outlined.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(strings.aiDownloadAllPartsBtn, style = MaterialTheme.typography.labelMedium)
          }
        }
      }
    }

    items(uiState.modelParts, key = { it.id.id }) { part ->
      ModelPartCard(
        part = part,
        onDownload = { onDownloadPart(part.id) },
        onRemove = { onRemovePart(part.id) },
      )
    }

    item { Spacer(Modifier.height(12.dp)) }
  }
}

@Composable
private fun ModelPartCard(
  part: ModelPartState,
  onDownload: () -> Unit,
  onRemove: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val (title, desc) = part.id.localizedText(strings)
  val expectedCount =
    remember(part.id) { OfflineModelPartsManager.catalogEntryCount(part.id) }

  Card(
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border =
      BorderStroke(
        width = 1.dp,
        color =
          if (part.isDownloaded) BlueprintSafeGreen.copy(alpha = 0.45f)
          else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
      ),
    modifier = Modifier.fillMaxWidth().testTag("model_part_card_${part.id.id}"),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector =
                if (part.isDownloaded) Icons.Rounded.CheckCircle else Icons.Outlined.Psychology,
              contentDescription = null,
              tint = if (part.isDownloaded) BlueprintSafeGreen else MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = title,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
          }
          Text(
            text = desc,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          val meta =
            if (part.isDownloaded) {
              val kb = (part.sizeBytes / 1024.0).coerceAtLeast(0.4)
              "${part.entryCount} ${strings.offlineItemsUnit} • ${String.format(Locale.US, "%.1f", kb)} KB • ${strings.offlineReadyBadge}"
            } else {
              "$expectedCount ${strings.offlineItemsUnit} • ${strings.offlineNotDownloadedBadge}"
            }
          Text(
            text = meta,
            style = MaterialTheme.typography.labelSmall,
            color = if (part.isDownloaded) BlueprintSafeGreen else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Medium,
          )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          OutlinedButton(
            onClick = onDownload,
            enabled = !part.isDownloading,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.height(48.dp).testTag("download_part_btn_${part.id.id}"),
          ) {
            Text(
              text =
                when {
                  part.isDownloading -> "${(part.progress * 100).roundToInt()}%"
                  part.isDownloaded -> strings.aiPackUpdateBtn
                  else -> strings.aiPackDownloadBtn
                },
              style = MaterialTheme.typography.labelSmall,
            )
          }
          if (part.isDownloaded) {
            IconButton(onClick = onRemove) {
              Icon(
                imageVector = Icons.Outlined.DeleteOutline,
                contentDescription = strings.deleteLabel,
                tint = MaterialTheme.colorScheme.error,
              )
            }
          }
        }
      }
      if (part.isDownloading) {
        LinearProgressIndicator(
          progress = { part.progress.coerceIn(0.05f, 1f) },
          modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
        )
      }
    }
  }
}

private fun ModelPartId.localizedText(strings: AppStrings): Pair<String, String> =
  when (this) {
    ModelPartId.CORE_BASE -> strings.aiPart1Title to strings.aiPart1Desc
    ModelPartId.TILE_CONTRACTING -> strings.aiPart2Title to strings.aiPart2Desc
    ModelPartId.IRAN_LAW -> strings.aiPart3Title to strings.aiPart3Desc
    ModelPartId.FINANCE_ECONOMICS -> strings.aiPart4Title to strings.aiPart4Desc
    ModelPartId.PERSONAL_WEIGHTS -> strings.aiPart5Title to strings.aiPart5Desc
  }
