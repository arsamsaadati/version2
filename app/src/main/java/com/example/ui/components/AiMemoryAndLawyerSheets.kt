package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AiConsultationMode
import com.example.data.AiMemoryCategory
import com.example.data.AiMemoryNote
import com.example.engine.AiSpecialtyPackId
import com.example.engine.AiSpecialtyPackState
import com.example.engine.ArchiveSectionId
import com.example.engine.OfflineAiSpecialtyEngine
import com.example.engine.SectionArchiveStatus
import com.example.i18n.AppStrings
import com.example.i18n.LocalAppStrings
import com.example.ui.theme.BlueprintMarkerGold
import com.example.ui.theme.BlueprintSafeGreen
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun AiConsultationMode.localizedTitle(strings: AppStrings): String =
  when (this) {
    AiConsultationMode.FRIEND_COACH -> strings.aiModeFriendLabel
    AiConsultationMode.FINANCE_MASTERMIND -> strings.aiModeFinanceLabel
    AiConsultationMode.IRANIAN_LAWYER -> strings.aiModeLawyerLabel
    AiConsultationMode.CAREER_GROWTH -> strings.aiModeCareerLabel
  }

fun AiMemoryCategory.localizedTitle(strings: AppStrings): String =
  when (this) {
    AiMemoryCategory.TRAIT -> strings.aiCatTrait
    AiMemoryCategory.BEHAVIOR -> strings.aiCatBehavior
    AiMemoryCategory.TAUGHT_RULE -> strings.aiCatTaughtRule
    AiMemoryCategory.LEGAL_MATTER -> strings.aiCatLegalMatter
    AiMemoryCategory.PERSONAL_FACT -> strings.aiCatPersonalFact
  }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiMemorySheetDialog(
  memories: List<AiMemoryNote>,
  onTeachMemory: (AiMemoryCategory, String, String, Boolean) -> Unit,
  onTogglePin: (AiMemoryNote) -> Unit,
  onDeleteMemory: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val strings = LocalAppStrings.current
  var selectedCat by remember { mutableStateOf(AiMemoryCategory.TAUGHT_RULE) }
  var title by remember { mutableStateOf("") }
  var content by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Outlined.Psychology,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
        )
        Text(strings.aiMemorySheetTitle, style = MaterialTheme.typography.titleMedium)
      }
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().heightIn(max = 520.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = strings.aiMemorySheetSubtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          AiMemoryCategory.entries.forEach { cat ->
            FilterChip(
              selected = selectedCat == cat,
              onClick = { selectedCat = cat },
              label = { Text(cat.localizedTitle(strings), style = MaterialTheme.typography.labelSmall) },
            )
          }
        }

        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text(strings.aiMemoryTitleHint, style = MaterialTheme.typography.labelSmall) },
          singleLine = true,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().testTag("ai_memory_title_input"),
        )
        OutlinedTextField(
          value = content,
          onValueChange = { content = it },
          label = { Text(strings.aiMemoryContentHint, style = MaterialTheme.typography.labelSmall) },
          minLines = 2,
          maxLines = 3,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().testTag("ai_memory_content_input"),
        )
        Button(
          onClick = {
            if (title.isNotBlank() && content.isNotBlank()) {
              onTeachMemory(selectedCat, title, content, true)
              title = ""
              content = ""
            }
          },
          enabled = title.isNotBlank() && content.isNotBlank(),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("ai_memory_save_btn"),
        ) {
          Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(strings.aiMemorySaveBtn, style = MaterialTheme.typography.labelMedium)
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

        if (memories.isEmpty()) {
          Text(
            text = strings.aiMemoryEmptyText,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        } else {
          LazyColumn(
            modifier = Modifier.fillMaxWidth().heightIn(max = 220.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            items(memories, key = { it.id }) { note ->
              val cat = AiMemoryCategory.fromCode(note.category)
              val isLearned = note.source == "AI_LEARNED"
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(
                  modifier = Modifier.padding(10.dp),
                  verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = note.title,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                      )
                      Text(
                        text =
                          "${cat.localizedTitle(strings)} • ${if (isLearned) strings.aiMemoryAutoLearnedBadge else strings.aiMemoryUserTaughtBadge}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isLearned) BlueprintMarkerGold else MaterialTheme.colorScheme.primary,
                      )
                    }
                    Row {
                      IconButton(onClick = { onTogglePin(note) }) {
                        Icon(
                          imageVector =
                            if (note.pinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                          contentDescription = null,
                          tint =
                            if (note.pinned) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                          modifier = Modifier.size(18.dp),
                        )
                      }
                      IconButton(onClick = { onDeleteMemory(note.id) }) {
                        Icon(
                          imageVector = Icons.Outlined.DeleteOutline,
                          contentDescription = strings.deleteLabel,
                          tint = MaterialTheme.colorScheme.error,
                          modifier = Modifier.size(18.dp),
                        )
                      }
                    }
                  }
                  Text(
                    text = note.content,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                }
              }
            }
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) { Text(strings.cancelLabel) }
    },
  )
}

@Composable
fun GranularOfflineArchiveCard(
  statuses: List<SectionArchiveStatus>,
  isArchiving: Boolean,
  lastArchiveMillis: Long,
  onDownloadAllOffline: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  val timeLabel =
    remember(lastArchiveMillis, strings) {
      if (lastArchiveMillis <= 0L) strings.cbiNeverCheckedLabel
      else SimpleDateFormat("HH:mm • yyyy/MM/dd", Locale.US).format(Date(lastArchiveMillis))
    }

  Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
    modifier = modifier.fillMaxWidth().testTag("granular_offline_archive_card"),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Outlined.CloudDownload,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
        )
        Text(
          text = strings.offlineArchiveTitle,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
      }
      Text(
        text = strings.offlineArchiveSubtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      statuses.forEach { st ->
        val label =
          when (st.id) {
            ArchiveSectionId.WORK_LEDGER -> strings.offlineSectionWork
            ArchiveSectionId.PERSONAL_FINANCE -> strings.offlineSectionPersonal
            ArchiveSectionId.MARKET_RATES -> strings.offlineSectionMarketBanks
            ArchiveSectionId.AI_COMPANION -> strings.offlineSectionAiLegal
          }
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium,
              )
              Text(
                text =
                  if (st.ready) {
                    val kb = (st.sizeBytes / 1024.0).coerceAtLeast(0.5)
                    "${st.itemCount} ${strings.offlineItemsUnit} • ${String.format(Locale.US, "%.1f", kb)} KB"
                  } else {
                    strings.offlineNotDownloadedBadge
                  },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            if (st.ready) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.CheckCircle,
                  contentDescription = null,
                  tint = BlueprintSafeGreen,
                  modifier = Modifier.size(16.dp),
                )
                Text(
                  text = strings.offlineReadyBadge,
                  style = MaterialTheme.typography.labelSmall,
                  color = BlueprintSafeGreen,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
          }
        }
      }

      Text(
        text = "${strings.offlineLastSavedLabel} $timeLabel",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      Button(
        onClick = onDownloadAllOffline,
        enabled = !isArchiving,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("offline_download_all_btn"),
      ) {
        if (isArchiving) {
          CircularProgressIndicator(
            color = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(18.dp),
            strokeWidth = 2.dp,
          )
          Spacer(Modifier.width(8.dp))
          Text(strings.offlineDownloadingLabel, style = MaterialTheme.typography.labelMedium)
        } else {
          Icon(Icons.Outlined.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(strings.offlineDownloadAllBtn, style = MaterialTheme.typography.labelMedium)
        }
      }
    }
  }
}

fun AiSpecialtyPackId.localizedTitle(strings: AppStrings): String =
  when (this) {
    AiSpecialtyPackId.IRANIAN_LAW_PRO -> strings.aiPackLawTitle
    AiSpecialtyPackId.COMMERCIAL_ACCOUNTANT -> strings.aiPackAccTitle
    AiSpecialtyPackId.TILE_ENGINEER_MASTER -> strings.aiPackTileTitle
    AiSpecialtyPackId.PERSONAL_LIFE_FINANCE_COACH -> strings.aiPackCoachTitle
    AiSpecialtyPackId.TURKEY_IRAN_TRADE_BILINGUAL -> strings.aiPackTradeTitle
  }

fun AiSpecialtyPackId.localizedSubtitle(strings: AppStrings): String =
  when (this) {
    AiSpecialtyPackId.IRANIAN_LAW_PRO -> strings.aiPackLawDesc
    AiSpecialtyPackId.COMMERCIAL_ACCOUNTANT -> strings.aiPackAccDesc
    AiSpecialtyPackId.TILE_ENGINEER_MASTER -> strings.aiPackTileDesc
    AiSpecialtyPackId.PERSONAL_LIFE_FINANCE_COACH -> strings.aiPackCoachDesc
    AiSpecialtyPackId.TURKEY_IRAN_TRADE_BILINGUAL -> strings.aiPackTradeDesc
  }

@Composable
fun AiSpecialtyPacksCard(
  packs: List<AiSpecialtyPackState>,
  onDownloadPack: (AiSpecialtyPackId) -> Unit,
  onRemovePack: (AiSpecialtyPackId) -> Unit,
  onDownloadAllPacks: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
    modifier = modifier.fillMaxWidth().testTag("ai_specialty_packs_card"),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(Icons.Outlined.Psychology, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text(
          text = strings.aiSpecialtyPacksTitle,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
      }
      Text(
        text = strings.aiSpecialtyPacksSubtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      SpecialtyPackListItems(
        packs = packs,
        onDownloadPack = onDownloadPack,
        onRemovePack = onRemovePack,
      )
      Button(
        onClick = onDownloadAllPacks,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("ai_packs_download_all_btn"),
      ) {
        Icon(Icons.Outlined.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(strings.aiPackDownloadAllBtn, style = MaterialTheme.typography.labelMedium)
      }
    }
  }
}

@Composable
fun AiSpecialtyPacksManagerDialog(
  packs: List<AiSpecialtyPackState>,
  onDownloadPack: (AiSpecialtyPackId) -> Unit,
  onRemovePack: (AiSpecialtyPackId) -> Unit,
  onDownloadAllPacks: () -> Unit,
  onDismiss: () -> Unit,
) {
  val strings = LocalAppStrings.current
  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(Icons.Outlined.CloudDownload, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text(strings.aiSpecialtyPacksTitle, style = MaterialTheme.typography.titleMedium)
      }
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().heightIn(max = 500.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = strings.aiSpecialtyPacksSubtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LazyColumn(
          modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(packs, key = { it.id.id }) { pack ->
            SpecialtyPackRow(
              pack = pack,
              onDownload = { onDownloadPack(pack.id) },
              onRemove = { onRemovePack(pack.id) },
            )
          }
        }
        Button(
          onClick = onDownloadAllPacks,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().height(48.dp),
        ) {
          Icon(Icons.Outlined.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(strings.aiPackDownloadAllBtn, style = MaterialTheme.typography.labelMedium)
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) { Text(strings.cancelLabel) }
    },
  )
}

@Composable
private fun SpecialtyPackListItems(
  packs: List<AiSpecialtyPackState>,
  onDownloadPack: (AiSpecialtyPackId) -> Unit,
  onRemovePack: (AiSpecialtyPackId) -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    packs.forEach { pack ->
      SpecialtyPackRow(
        pack = pack,
        onDownload = { onDownloadPack(pack.id) },
        onRemove = { onRemovePack(pack.id) },
      )
    }
  }
}

@Composable
private fun SpecialtyPackRow(
  pack: AiSpecialtyPackState,
  onDownload: () -> Unit,
  onRemove: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val catalogCount = remember(pack.id) { OfflineAiSpecialtyEngine.catalogArticleCount(pack.id) }
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
    border =
      BorderStroke(
        width = 1.dp,
        color =
          if (pack.isDownloaded) BlueprintSafeGreen.copy(alpha = 0.45f)
          else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
      ),
    modifier = Modifier.fillMaxWidth().testTag("ai_pack_row_${pack.id.id}"),
  ) {
    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = pack.id.localizedTitle(strings),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = pack.id.localizedSubtitle(strings),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          val statusMeta =
            if (pack.isDownloaded) {
              val kb = (pack.sizeBytes / 1024.0).coerceAtLeast(0.5)
              "${pack.articleCount} ${strings.aiPackArticlesUnit} • ${String.format(Locale.US, "%.1f", kb)} KB"
            } else {
              "$catalogCount ${strings.aiPackArticlesUnit} • ${strings.offlineNotDownloadedBadge}"
            }
          Text(
            text = statusMeta,
            style = MaterialTheme.typography.labelSmall,
            color = if (pack.isDownloaded) BlueprintSafeGreen else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (pack.isDownloaded) FontWeight.Bold else FontWeight.Normal,
          )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          OutlinedButton(
            onClick = onDownload,
            enabled = !pack.isDownloading,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.height(48.dp).testTag("ai_pack_dl_${pack.id.id}"),
          ) {
            Text(
              text = if (pack.isDownloaded) strings.aiPackUpdateBtn else strings.aiPackDownloadBtn,
              style = MaterialTheme.typography.labelSmall,
            )
          }
          if (pack.isDownloaded) {
            IconButton(onClick = onRemove) {
              Icon(
                imageVector = Icons.Outlined.DeleteOutline,
                contentDescription = strings.aiPackDeleteBtn,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(18.dp),
              )
            }
          }
        }
      }
      if (pack.isDownloading) {
        LinearProgressIndicator(
          progress = { pack.progress.coerceIn(0.05f, 1f) },
          modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
        )
      }
    }
  }
}
