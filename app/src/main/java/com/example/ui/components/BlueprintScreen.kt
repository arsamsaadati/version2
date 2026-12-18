package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.TileLayoutEngine
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.i18n.localizedTitle
import com.example.model.PlacedTile
import com.example.model.TileFinishPreset
import com.example.ui.theme.BlueprintCutWarning
import com.example.ui.theme.BlueprintMarkerGold
import com.example.ui.theme.NumericLabelStyle
import com.example.viewmodel.TilePlannerUiState

@Composable
fun BlueprintScreen(
  state: TilePlannerUiState,
  onSelectFinishPreset: (TileFinishPreset) -> Unit,
  onToggleDimensions: () -> Unit,
  onToggleCutSizes: () -> Unit,
  onToggleStartGuide: () -> Unit,
  onTileTapped: (PlacedTile?) -> Unit,
  onTogglePlaySequence: () -> Unit,
  onSeekSequence: (Int) -> Unit,
  onShowAllTiles: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  val isTr = strings.language == AppLanguage.TURKISH
  val plan = state.optimization.activePlan
  val totalTiles = plan.tiles.size
  val effectiveVisible = state.visibleTileCount.coerceAtMost(totalTiles)

  var zoomScale by remember(plan.id) { mutableFloatStateOf(1f) }
  var panOffset by remember(plan.id) { mutableStateOf(Offset.Zero) }

  Column(modifier = modifier.fillMaxSize().testTag("blueprint_screen")) {
    // Top Quick Toolbar: Finish Presets & Layer Toggles
    LazyRow(
      contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      items(TileFinishPreset.entries) { preset ->
        val selected = state.finishPreset == preset
        Surface(
          shape = RoundedCornerShape(20.dp),
          color =
            if (selected) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surface,
          border =
            if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
            else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
          modifier =
            Modifier.minimumInteractiveComponentSize()
              .clip(RoundedCornerShape(20.dp))
              .clickable { onSelectFinishPreset(preset) }
              .testTag("finish_${preset.name}"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Box(
              modifier =
                Modifier.size(16.dp)
                  .clip(CircleShape)
                  .background(preset.fullTileColor)
                  .border(1.5.dp, preset.groutColor, CircleShape)
            )
            Text(text = preset.localizedTitle(strings.language), style = MaterialTheme.typography.labelMedium)
          }
        }
      }

      item {
        FilterChip(
          selected = state.showStartGuideOnCanvas,
          onClick = onToggleStartGuide,
          label = { Text(strings.blueprintStartGuideToggle) },
          leadingIcon = {
            Icon(
              imageVector = Icons.Rounded.GpsFixed,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
          },
        )
      }

      item {
        FilterChip(
          selected = state.showCutSizesOnCanvas,
          onClick = onToggleCutSizes,
          label = { Text(strings.blueprintCutSizeToggle) },
        )
      }

      item {
        FilterChip(
          selected = state.showDimensionsOnCanvas,
          onClick = onToggleDimensions,
          label = { Text(strings.blueprintRulerToggle) },
          leadingIcon = {
            Icon(
              imageVector = Icons.Outlined.Straighten,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
          },
        )
      }
    }

    // Main Canvas Area with Floating HUD
    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
      BlueprintCanvas(
        plan = plan,
        finishPreset = state.finishPreset,
        visibleTileCount = effectiveVisible,
        selectedTile = state.selectedTile,
        showDimensions = state.showDimensionsOnCanvas,
        showCutSizes = state.showCutSizesOnCanvas,
        showStartGuide = state.showStartGuideOnCanvas,
        zoomScale = zoomScale,
        panOffset = panOffset,
        onTransformChange = { newZoom, newPan ->
          zoomScale = newZoom
          panOffset = newPan
        },
        onDoubleTapReset = {
          zoomScale = 1f
          panOffset = Offset.Zero
        },
        onTileTapped = onTileTapped,
      )

      // Top-Right Info Badge (Grout precision & zoom)
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        shadowElevation = 2.dp,
        modifier = Modifier.align(Alignment.TopStart).padding(10.dp),
      ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
          Text(
            text = "${strings.blueprintUniformGrout}: ${TileLayoutEngine.formatMm(plan.groutMm)} ${if (isTr) "mm" else "م‌م"}",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
          )
          Text(
            text =
              if (isTr) "Toplam: ${plan.exactPhysicalTilesNeeded} • Tam: ${plan.fullTileCount} • Kesim: ${plan.cutPieceCount}"
              else "کل: ${plan.exactPhysicalTilesNeeded} موزائیک • سالم: ${plan.fullTileCount} • برشی: ${plan.cutPieceCount}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      // Floating Zoom Controls
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        shadowElevation = 3.dp,
        modifier = Modifier.align(Alignment.TopEnd).padding(10.dp),
      ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          IconButton(
            onClick = { zoomScale = (zoomScale * 1.4f).coerceAtMost(12f) },
            modifier = Modifier.testTag("zoom_in_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.ZoomIn,
              contentDescription = "بزرگ‌نمایی",
              modifier = Modifier.size(20.dp),
            )
          }
          IconButton(
            onClick = {
              val next = (zoomScale / 1.4f).coerceAtLeast(1f)
              zoomScale = next
              if (next <= 1.01f) panOffset = Offset.Zero
            },
            modifier = Modifier.testTag("zoom_out_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.ZoomOut,
              contentDescription = "کوچک‌نمایی",
              modifier = Modifier.size(20.dp),
            )
          }
          IconButton(
            onClick = {
              zoomScale = 1f
              panOffset = Offset.Zero
            },
            modifier = Modifier.testTag("zoom_reset_button"),
          ) {
            Icon(
              imageVector = Icons.Outlined.CenterFocusStrong,
              contentDescription = "تنظیم در کادر",
              modifier = Modifier.size(20.dp),
            )
          }
        }
      }

      // Selected Tile Inspector Card
      androidx.compose.animation.AnimatedVisibility(
        visible = state.selectedTile != null,
        modifier = Modifier.align(Alignment.BottomCenter).padding(12.dp),
      ) {
        state.selectedTile?.let { tile ->
          Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
            border = BorderStroke(1.5.dp, BlueprintMarkerGold),
            modifier = Modifier.fillMaxWidth().testTag("tile_inspector_card"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Text(
                    text = "موزائیک شماره ${tile.index + 1}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                  )
                  Surface(
                    shape = RoundedCornerShape(6.dp),
                    color =
                      if (tile.isCut) MaterialTheme.colorScheme.secondaryContainer
                      else MaterialTheme.colorScheme.primaryContainer,
                  ) {
                    Text(
                      text =
                        when {
                          tile.isSliver -> "برش باریک!"
                          tile.isCut -> "قطعه برشی"
                          else -> "موزائیک سالم"
                        },
                      style = MaterialTheme.typography.labelSmall,
                      color =
                        if (tile.isSliver) BlueprintCutWarning
                        else if (tile.isCut) MaterialTheme.colorScheme.onSecondaryContainer
                        else MaterialTheme.colorScheme.onPrimaryContainer,
                      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                  }
                }
                Text(
                  text =
                    "ابعاد: ${TileLayoutEngine.formatCm(tile.widthMm)} × ${TileLayoutEngine.formatCm(tile.heightMm)} سم  •  فاصله از چپ: ${TileLayoutEngine.formatCm(tile.xMm)} سم  •  از پایین: ${TileLayoutEngine.formatCm(tile.yMm)} سم",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }

              IconButton(onClick = { onTileTapped(null) }) {
                Icon(
                  imageVector = Icons.Rounded.Close,
                  contentDescription = "بستن جزئیات",
                  modifier = Modifier.size(20.dp),
                )
              }
            }
          }
        }
      }
    }

    // Bottom Step-by-Step Laying Simulation Bar + Legend
    Surface(
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 2.dp,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
        // Legend Row
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LegendItem(color = state.finishPreset.fullTileColor, label = if (isTr) "Tam (${plan.fullTileCount})" else "سالم (${plan.fullTileCount})")
            LegendItem(color = state.finishPreset.cutTileColor, label = if (isTr) "Kesim (${plan.cutPieceCount})" else "برشی (${plan.cutPieceCount})")
            LegendItem(color = BlueprintMarkerGold, label = strings.blueprintStartGuideToggle)
          }
          Text(
            text = "${effectiveVisible} / $totalTiles ${strings.blueprintPiecesCount}",
            style = NumericLabelStyle,
            color = MaterialTheme.colorScheme.primary,
          )
        }

        Spacer(Modifier.height(4.dp))

        // Laying Order Playback Scrubber
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          IconButton(
            onClick = onTogglePlaySequence,
            modifier = Modifier.testTag("play_sequence_button"),
          ) {
            Icon(
              imageVector =
                if (state.isPlayingSequence) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
              contentDescription = if (state.isPlayingSequence) "توقف نمایش" else "پخش ترتیب چیدمان",
              tint = MaterialTheme.colorScheme.primary,
            )
          }

          Slider(
            value = effectiveVisible.toFloat(),
            onValueChange = { onSeekSequence(it.toInt().coerceIn(0, totalTiles)) },
            valueRange = 0f..totalTiles.coerceAtLeast(1).toFloat(),
            modifier = Modifier.weight(1f).testTag("sequence_slider"),
          )

          IconButton(
            onClick = onShowAllTiles,
            modifier = Modifier.testTag("show_all_tiles_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Replay,
              contentDescription = "نمایش کل نقشه",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(20.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun LegendItem(color: androidx.compose.ui.graphics.Color, label: String) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Box(
      modifier =
        Modifier.size(11.dp)
          .clip(RoundedCornerShape(3.dp))
          .background(color)
          .border(0.8.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(3.dp))
    )
    Text(text = label, style = MaterialTheme.typography.labelSmall)
  }
}
