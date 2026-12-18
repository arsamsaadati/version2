package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AspectRatio
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.TileLayoutEngine
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.i18n.localizedLabel
import com.example.i18n.localizedShort
import com.example.i18n.localizedSubtitle
import com.example.i18n.localizedTitle
import com.example.model.LayingPattern
import com.example.model.LengthUnit
import com.example.model.OrientationMode
import com.example.model.StartStrategyMode
import com.example.ui.theme.BlueprintMarkerGold
import com.example.ui.theme.NumericDisplayStyle
import com.example.ui.theme.NumericLabelStyle
import com.example.viewmodel.TilePlannerUiState

private data class DimensionPreset(val labelFa: String, val labelTr: String, val lengthCm: Double, val widthCm: Double)

private val RoomPresets =
  listOf(
    DimensionPreset("اتاق ۳×۴", "Oda 3×4", 400.0, 300.0),
    DimensionPreset("نمونه ۴.۲×۳.۴", "Örnek 4.2×3.4", 420.0, 340.0),
    DimensionPreset("پذیرایی ۴×۶", "Salon 4×6", 600.0, 400.0),
    DimensionPreset("آشپزخانه ۳×۳.۵", "Mutfak 3×3.5", 350.0, 300.0),
    DimensionPreset("سرویس ۲×۲.۵", "Banyo 2×2.5", 250.0, 200.0),
  )

private val TilePresets =
  listOf(
    DimensionPreset("۳۰×۳۰", "30×30", 30.0, 30.0),
    DimensionPreset("۴۰×۴۰", "40×40", 40.0, 40.0),
    DimensionPreset("۵۰×۵۰", "50×50", 50.0, 50.0),
    DimensionPreset("۶۰×۶۰", "60×60", 60.0, 60.0),
    DimensionPreset("۳۰×۶۰", "30×60", 60.0, 30.0),
    DimensionPreset("۶۰×۱۲۰", "60×120", 120.0, 60.0),
  )

private val GroutPresetsMm = listOf(0.0, 2.0, 3.0, 4.0, 5.0)
private val WastePresets = listOf(0, 5, 10, 15)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SetupScreen(
  state: TilePlannerUiState,
  onUnitChange: (LengthUnit) -> Unit,
  onRoomLengthChange: (String) -> Unit,
  onRoomWidthChange: (String) -> Unit,
  onRoomPresetClick: (Double, Double) -> Unit,
  onTileLengthChange: (String) -> Unit,
  onTileWidthChange: (String) -> Unit,
  onTilePresetClick: (Double, Double) -> Unit,
  onGroutChange: (String) -> Unit,
  onGroutPresetClick: (Double) -> Unit,
  onPatternChange: (LayingPattern) -> Unit,
  onOrientationChange: (OrientationMode) -> Unit,
  onStartStrategyChange: (StartStrategyMode) -> Unit,
  onWastePercentChange: (Int) -> Unit,
  onOpenBlueprintClick: (() -> Unit)?,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  val isTr = strings.language == AppLanguage.TURKISH
  val activePlan = state.optimization.activePlan

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // Live Summary Banner
    item {
      StaggeredReveal {
        ArchitecturalHeroCard(modifier = Modifier.testTag("live_summary_banner")) {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = strings.calcHeroLive,
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.82f),
                )
                Spacer(Modifier.height(2.dp))
                Row(
                  verticalAlignment = Alignment.Bottom,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Text(
                    text = "${activePlan.exactPhysicalTilesNeeded}",
                    style = NumericDisplayStyle,
                    color = MaterialTheme.colorScheme.onPrimary,
                  )
                  Text(
                    text = strings.calcExactTiles,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.padding(bottom = 2.dp),
                  )
                }
              }

              Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f),
              ) {
                Column(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                  Text(
                    text = strings.calcFullCut,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f),
                  )
                  Text(
                    text = "${activePlan.fullTileCount} + ${activePlan.cutPieceCount}",
                    style = NumericLabelStyle,
                    color = MaterialTheme.colorScheme.onPrimary,
                  )
                }
              }
            }

            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.12f),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.AutoAwesome,
                  contentDescription = "نقطه شروع بهینه",
                  tint = BlueprintMarkerGold,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = if (isTr) "${activePlan.startGuide.anchorLabelFa} • ${activePlan.alignmentX.name}" else activePlan.startGuide.titleFa,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onPrimary,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }

            if (onOpenBlueprintClick != null) {
              Button(
                onClick = onOpenBlueprintClick,
                colors =
                  ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary,
                  ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("open_blueprint_cta"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Visibility,
                  contentDescription = null,
                  modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                  text = strings.calcOpenBlueprint,
                  style = MaterialTheme.typography.labelLarge,
                )
              }
            }
          }
        }
      }
    }

    // Section 1: Room Dimensions
    item {
      SectionCard(
        title = strings.calcRoomDimensions,
        icon = Icons.Outlined.AspectRatio,
      ) {
        SingleChoiceSegmentedButtonRow(
          modifier = Modifier.fillMaxWidth().testTag("unit_selector")
        ) {
          LengthUnit.entries.forEachIndexed { index, unit ->
            SegmentedButton(
              selected = state.roomUnit == unit,
              onClick = { onUnitChange(unit) },
              shape =
                SegmentedButtonDefaults.itemShape(
                  index = index,
                  count = LengthUnit.entries.size,
                ),
            ) {
              Text(unit.localizedLabel(strings.language), style = MaterialTheme.typography.labelLarge)
            }
          }
        }

        Spacer(Modifier.height(12.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          OutlinedTextField(
            value = state.roomLengthText,
            onValueChange = onRoomLengthChange,
            label = { Text("${strings.calcLengthLabel} (${state.roomUnit.localizedShort(strings.language)})") },
            isError = state.roomLengthError != null,
            supportingText = state.roomLengthError?.let { err -> { Text(err) } },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.weight(1f).testTag("room_length_input"),
          )
          OutlinedTextField(
            value = state.roomWidthText,
            onValueChange = onRoomWidthChange,
            label = { Text("${strings.calcWidthLabel} (${state.roomUnit.localizedShort(strings.language)})") },
            isError = state.roomWidthError != null,
            supportingText = state.roomWidthError?.let { err -> { Text(err) } },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.weight(1f).testTag("room_width_input"),
          )
        }

        Spacer(Modifier.height(10.dp))
        Text(
          text = if (isTr) "Hazır Alan Örnekleri:" else "نمونه‌های آماده محیط:",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(6.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(RoomPresets) { preset ->
            val selected =
              kotlin.math.abs(state.projectInput.roomLengthMm - preset.lengthCm * 10.0) < 1.0 &&
                kotlin.math.abs(state.projectInput.roomWidthMm - preset.widthCm * 10.0) < 1.0
            FilterChip(
              selected = selected,
              onClick = { onRoomPresetClick(preset.lengthCm, preset.widthCm) },
              label = { Text(if (isTr) preset.labelTr else preset.labelFa) },
            )
          }
        }
      }
    }

    // Section 2: Tile & Grout Dimensions
    item {
      SectionCard(
        title = strings.calcTileSpecs,
        icon = Icons.Outlined.GridOn,
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          OutlinedTextField(
            value = state.tileLengthText,
            onValueChange = onTileLengthChange,
            label = { Text(strings.calcTileLengthLabel) },
            isError = state.tileLengthError != null,
            supportingText = state.tileLengthError?.let { err -> { Text(err) } },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.weight(1f).testTag("tile_length_input"),
          )
          OutlinedTextField(
            value = state.tileWidthText,
            onValueChange = onTileWidthChange,
            label = { Text(strings.calcTileWidthLabel) },
            isError = state.tileWidthError != null,
            supportingText = state.tileWidthError?.let { err -> { Text(err) } },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.weight(1f).testTag("tile_width_input"),
          )
        }

        Spacer(Modifier.height(10.dp))
        Text(
          text = if (isTr) "Standart Mozaik Ölçüleri:" else "ابعاد استاندارد موزائیک و سرامیک:",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(6.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(TilePresets) { preset ->
            val selected =
              kotlin.math.abs(state.projectInput.tileLengthMm - preset.lengthCm * 10.0) < 1.0 &&
                kotlin.math.abs(state.projectInput.tileWidthMm - preset.widthCm * 10.0) < 1.0
            FilterChip(
              selected = selected,
              onClick = { onTilePresetClick(preset.lengthCm, preset.widthCm) },
              label = { Text(if (isTr) preset.labelTr else preset.labelFa) },
            )
          }
        }

        Spacer(Modifier.height(14.dp))

        OutlinedTextField(
          value = state.groutText,
          onValueChange = onGroutChange,
          label = { Text(strings.calcGroutLabel) },
          isError = state.groutError != null,
          supportingText =
            state.groutError?.let { err -> { Text(err) } }
              ?: {
                Text(
                  if (isTr) "Tüm planda eşit derz (${TileLayoutEngine.formatMm(state.projectInput.groutMm)} mm) uygulanır."
                  else "بندها در کل نقشه با دقت یکسان (${TileLayoutEngine.formatMm(state.projectInput.groutMm)} میلی‌متر) چیده می‌شوند."
                )
              },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().testTag("grout_input"),
        )

        Spacer(Modifier.height(6.dp))
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          GroutPresetsMm.forEach { g ->
            val selected = kotlin.math.abs(state.projectInput.groutMm - g) < 0.05
            FilterChip(
              selected = selected,
              onClick = { onGroutPresetClick(g) },
              label = {
                Text(
                  if (g == 0.0) (if (isTr) "Derzsiz (0)" else "بدون بند (۰)")
                  else "${TileLayoutEngine.formatMm(g)} ${if (isTr) "mm" else "م‌م"}"
                )
              },
            )
          }
        }
      }
    }

    // Section 3: Pattern, Orientation & Start Strategy
    item {
      SectionCard(
        title = if (isTr) "Desen, Yön ve Başlangıç" else "الگو، جهت و نحوه شروع کار",
        icon = Icons.Outlined.Explore,
      ) {
        Text(
          text = strings.calcPatternTitle,
          style = MaterialTheme.typography.titleSmall,
        )
        Spacer(Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          LayingPattern.entries.forEach { pattern ->
            val selected = state.projectInput.pattern == pattern
            Surface(
              onClick = { onPatternChange(pattern) },
              shape = RoundedCornerShape(14.dp),
              color =
                if (selected) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
              border =
                if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
              modifier = Modifier.fillMaxWidth().testTag("pattern_${pattern.name}"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = pattern.localizedTitle(strings.language),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                  )
                  Text(
                    text = pattern.localizedSubtitle(strings.language),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                if (selected) {
                  Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                  )
                }
              }
            }
          }
        }

        Spacer(Modifier.height(16.dp))
        Text(
          text = strings.calcOrientationTitle,
          style = MaterialTheme.typography.titleSmall,
        )
        Spacer(Modifier.height(8.dp))
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          OrientationMode.entries.forEach { mode ->
            FilterChip(
              selected = state.projectInput.orientationMode == mode,
              onClick = { onOrientationChange(mode) },
              label = { Text(mode.localizedTitle(strings.language)) },
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                  selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
            )
          }
        }

        Spacer(Modifier.height(14.dp))
        Text(
          text = strings.calcStartStrategyTitle,
          style = MaterialTheme.typography.titleSmall,
        )
        Spacer(Modifier.height(8.dp))
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          StartStrategyMode.entries.forEach { mode ->
            FilterChip(
              selected = state.projectInput.startStrategyMode == mode,
              onClick = { onStartStrategyChange(mode) },
              label = { Text(mode.localizedTitle(strings.language)) },
            )
          }
        }

        Spacer(Modifier.height(14.dp))
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = Icons.Outlined.Straighten,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = strings.calcWasteMarginTitle,
            style = MaterialTheme.typography.titleSmall,
          )
        }
        Spacer(Modifier.height(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          WastePresets.forEach { pct ->
            FilterChip(
              selected = state.projectInput.wastePercent == pct,
              onClick = { onWastePercentChange(pct) },
              label = {
                Text(
                  if (pct == 0) (if (isTr) "Net (0%)" else "دقیق (۰٪)")
                  else "+$pct%"
                )
              },
            )
          }
        }
      }
    }

    item { Spacer(Modifier.height(16.dp)) }
  }
}

@Composable
private fun SectionCard(
  title: String,
  icon: ImageVector,
  content: @Composable () -> Unit,
) {
  Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Box(
          modifier =
            Modifier.size(34.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(MaterialTheme.colorScheme.primaryContainer),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
          )
        }
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }
      Spacer(Modifier.height(14.dp))
      content()
    }
  }
}
