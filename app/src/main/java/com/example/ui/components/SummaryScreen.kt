package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.TileLayoutEngine
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.model.LayoutPlan
import com.example.ui.theme.BlueprintCutWarning
import com.example.ui.theme.BlueprintMarkerGold
import com.example.ui.theme.BlueprintSafeGreen
import com.example.ui.theme.NumericDisplayStyle
import com.example.ui.theme.NumericLabelStyle
import com.example.viewmodel.TilePlannerUiState
import java.util.Locale

@Composable
fun SummaryScreen(
  state: TilePlannerUiState,
  onSelectAlternativePlan: (LayoutPlan) -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  val isTr = strings.language == AppLanguage.TURKISH
  val plan = state.optimization.activePlan
  val bestPlan = state.optimization.bestAutoPlan

  LazyColumn(
    modifier = modifier.fillMaxSize().testTag("summary_screen"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // 1. Optimal Start Point Hero Card
    item {
      Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, BlueprintMarkerGold.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth().testTag("start_point_card"),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Box(
              modifier =
                Modifier.size(40.dp)
                  .clip(CircleShape)
                  .background(BlueprintMarkerGold.copy(alpha = 0.16f)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.GpsFixed,
                contentDescription = "نقطه شروع",
                tint = BlueprintMarkerGold,
              )
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = strings.summaryStartCardTitle,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = plan.startGuide.anchorLabelFa,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }

          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(12.dp),
              horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                  text = "فاصله از دیوار چپ",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  text = "${TileLayoutEngine.formatCm(plan.startGuide.startXFromLeftMm)} سم",
                  style = NumericLabelStyle,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                  text = "فاصله از دیوار پایین",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  text = "${TileLayoutEngine.formatCm(plan.startGuide.startYFromBottomMm)} سم",
                  style = NumericLabelStyle,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
            }
          }

          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            plan.startGuide.instructionStepsFa.forEachIndexed { idx, step ->
              Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top,
              ) {
                Surface(
                  shape = CircleShape,
                  color = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(22.dp),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Text(
                      text = "${idx + 1}",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onPrimary,
                    )
                  }
                }
                Text(
                  text = step,
                  style = MaterialTheme.typography.bodyMedium,
                  modifier = Modifier.weight(1f),
                )
              }
            }
          }

          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            plan.optimizationReasonsFa.forEach { reason ->
              val isWarning = reason.startsWith("هشدار")
              Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  imageVector =
                    if (isWarning) Icons.Rounded.Warning else Icons.Rounded.CheckCircle,
                  contentDescription = null,
                  tint = if (isWarning) BlueprintCutWarning else BlueprintSafeGreen,
                  modifier = Modifier.size(16.dp),
                )
                Text(
                  text = reason,
                  style = MaterialTheme.typography.bodySmall,
                  color =
                    if (isWarning) BlueprintCutWarning
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }
    }

    // 2. Exact Quantities Grid
    item {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = if (isTr) "Net Mozaik ve Malzeme Özeti" else "آمار دقیق تعداد موزائیک و مصالح",
          style = MaterialTheme.typography.titleMedium,
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          MetricTileCard(
            label = strings.summaryBuyExact,
            value = "${plan.exactPhysicalTilesNeeded}",
            unit = strings.calcExactTiles,
            highlight = true,
            modifier = Modifier.weight(1f).testTag("exact_tiles_card"),
          )
          MetricTileCard(
            label =
              if (plan.wastePercent > 0) "+${plan.wastePercent}%"
              else (if (isTr) "Net" else "بدون حاشیه پرتی"),
            value = "${plan.tilesWithWaste}",
            unit = strings.summaryWithWaste,
            highlight = false,
            modifier = Modifier.weight(1f),
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          MetricTileCard(
            label = strings.summaryFullTiles,
            value = "${plan.fullTileCount}",
            unit = strings.blueprintPiecesCount,
            highlight = false,
            modifier = Modifier.weight(1f),
          )
          MetricTileCard(
            label = strings.summaryCutPieces,
            value = "${plan.cutPieceCount}",
            unit = strings.blueprintPiecesCount,
            highlight = false,
            modifier = Modifier.weight(1f),
          )
        }

        Card(
          shape = RoundedCornerShape(14.dp),
          colors =
            CardDefaults.cardColors(
              containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
            ),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column {
              Text(
                text = if (isTr) "Toplam Alan" else "مساحت محیط",
                style = MaterialTheme.typography.labelSmall,
              )
              Text(
                text = String.format(Locale.US, "%.2f m²", plan.roomAreaSqM),
                style = NumericLabelStyle,
              )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text("عرض بندکشی دقیق", style = MaterialTheme.typography.labelSmall)
              Text(
                text = "${TileLayoutEngine.formatMm(plan.groutMm)} mm",
                style = NumericLabelStyle,
              )
            }
            Column(horizontalAlignment = Alignment.End) {
              Text("پرتی محاسبه‌شده", style = MaterialTheme.typography.labelSmall)
              Text(
                text = String.format(Locale.US, "%.1f%%", plan.wasteMaterialPercentActual),
                style = NumericLabelStyle,
              )
            }
          }
        }
      }
    }

    // 3. Alternative Start Strategies Comparison
    item {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.AutoAwesome,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = "مقایسه روش‌های شروع چیدمان",
            style = MaterialTheme.typography.titleMedium,
          )
        }
        Text(
          text = "روی هر گزینه بزنید تا نقشه فوراً با آن نقطه شروع به‌روزرسانی شود:",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    items(state.optimization.alternativePlans, key = { it.id }) { alt ->
      val isActive = alt.id == plan.id
      val isBest = alt.id == bestPlan.id
      Surface(
        onClick = { onSelectAlternativePlan(alt) },
        shape = RoundedCornerShape(14.dp),
        color =
          if (isActive) MaterialTheme.colorScheme.primaryContainer
          else MaterialTheme.colorScheme.surface,
        border =
          if (isActive) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
          else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth().testTag("alt_plan_${alt.id}"),
      ) {
        Row(
          modifier = Modifier.padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Text(
                text = alt.labelFa,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
              )
              if (isBest) {
                Surface(
                  shape = RoundedCornerShape(6.dp),
                  color = BlueprintSafeGreen.copy(alpha = 0.16f),
                ) {
                  Text(
                    text = "کمترین برش",
                    style = MaterialTheme.typography.labelSmall,
                    color = BlueprintSafeGreen,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                  )
                }
              }
            }
            Text(
              text =
                buildString {
                  append("${alt.exactPhysicalTilesNeeded} موزائیک • ${alt.cutPieceCount} برش")
                  if (alt.isRotated90) append(" • چرخش ۹۰°")
                  if (alt.minCutDimensionMm != null) {
                    append(" • کوچک‌ترین برش: ${TileLayoutEngine.formatCm(alt.minCutDimensionMm)} سم")
                  }
                },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          if (alt.sliverPieceCount > 0) {
            Icon(
              imageVector = Icons.Rounded.Warning,
              contentDescription = "دارای برش باریک",
              tint = BlueprintCutWarning,
              modifier = Modifier.size(20.dp),
            )
          } else if (isActive) {
            Icon(
              imageVector = Icons.Rounded.CheckCircle,
              contentDescription = "فعال",
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp),
            )
          }
        }
      }
    }

    // 4. Cut Schedule
    item {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Icon(
          imageVector = Icons.Outlined.ContentCut,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.secondary,
          modifier = Modifier.size(18.dp),
        )
        Text(
          text = strings.summaryCutSchedule,
          style = MaterialTheme.typography.titleMedium,
        )
      }
    }

    if (plan.cutGroups.isEmpty()) {
      item {
        Card(
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(containerColor = BlueprintSafeGreen.copy(alpha = 0.12f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.CheckCircle,
              contentDescription = null,
              tint = BlueprintSafeGreen,
            )
            Text(
              text = strings.summaryZeroCuts,
              style = MaterialTheme.typography.bodyMedium,
            )
          }
        }
      }
    } else {
      items(plan.cutGroups) { group ->
        Card(
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border =
            BorderStroke(
              1.dp,
              if (group.isSliver) BlueprintCutWarning.copy(alpha = 0.55f)
              else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
            ),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
              Text(
                text =
                  "${TileLayoutEngine.formatCm(group.cutWidthMm)} × ${TileLayoutEngine.formatCm(group.cutHeightMm)} سانتی‌متر",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
              )
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(
                  imageVector = Icons.Outlined.Info,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(14.dp),
                )
                Text(
                  text = group.locationLabelFa,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }

            Surface(
              shape = RoundedCornerShape(10.dp),
              color =
                if (group.isSliver) BlueprintCutWarning.copy(alpha = 0.14f)
                else MaterialTheme.colorScheme.secondaryContainer,
            ) {
              Text(
                text = "${group.count} عدد",
                style = MaterialTheme.typography.labelLarge,
                color =
                  if (group.isSliver) BlueprintCutWarning
                  else MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
              )
            }
          }
        }
      }
    }

    item { Spacer(Modifier.height(16.dp)) }
  }
}

@Composable
private fun MetricTileCard(
  label: String,
  value: String,
  unit: String,
  highlight: Boolean,
  modifier: Modifier = Modifier,
) {
  Card(
    shape = RoundedCornerShape(16.dp),
    colors =
      CardDefaults.cardColors(
        containerColor =
          if (highlight) MaterialTheme.colorScheme.primary
          else MaterialTheme.colorScheme.surface
      ),
    border =
      if (highlight) null
      else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color =
          if (highlight) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
          else MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = value,
        style = NumericDisplayStyle,
        color =
          if (highlight) MaterialTheme.colorScheme.onPrimary
          else MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = unit,
        style = MaterialTheme.typography.bodySmall,
        color =
          if (highlight) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
          else MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
