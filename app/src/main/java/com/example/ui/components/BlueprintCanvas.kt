package com.example.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import com.example.engine.TileLayoutEngine
import com.example.model.LayoutPlan
import com.example.model.PlacedTile
import com.example.model.TileFinishPreset
import com.example.ui.theme.BlueprintChalkLine
import com.example.ui.theme.BlueprintCutWarning
import com.example.ui.theme.BlueprintMarkerGold
import kotlin.math.max
import kotlin.math.min

@Composable
fun BlueprintCanvas(
  plan: LayoutPlan,
  finishPreset: TileFinishPreset,
  visibleTileCount: Int,
  selectedTile: PlacedTile?,
  showDimensions: Boolean,
  showCutSizes: Boolean,
  showStartGuide: Boolean,
  zoomScale: Float,
  panOffset: Offset,
  onTransformChange: (Float, Offset) -> Unit,
  onDoubleTapReset: () -> Unit,
  onTileTapped: (PlacedTile?) -> Unit,
  modifier: Modifier = Modifier,
) {
  val bgColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
  val gridLineColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f)
  val rulerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f)
  val wallOutlineColor = MaterialTheme.colorScheme.primary

  val labelPaint = remember {
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      textAlign = Paint.Align.CENTER
      typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
    }
  }

  val dimPaint = remember {
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      textAlign = Paint.Align.CENTER
      typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
    }
  }

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(bgColor)
        .testTag("blueprint_canvas")
        .pointerInput(plan.id, zoomScale, panOffset) {
          detectTransformGestures { centroid, pan, zoom, _ ->
            val newScale = (zoomScale * zoom).coerceIn(1f, 12f)
            val scaleRatio = if (zoomScale > 0f) newScale / zoomScale else 1f
            val canvasCenter = Offset(size.width / 2f, size.height / 2f)
            val adjustedPan =
              if (newScale <= 1.01f) {
                Offset.Zero
              } else {
                (panOffset + pan - (centroid - canvasCenter) * (scaleRatio - 1f))
              }
            val maxPanX = size.width * 0.45f * newScale
            val maxPanY = size.height * 0.45f * newScale
            val clampedPan =
              Offset(
                adjustedPan.x.coerceIn(-maxPanX, maxPanX),
                adjustedPan.y.coerceIn(-maxPanY, maxPanY),
              )
            onTransformChange(newScale, clampedPan)
          }
        }
        .pointerInput(plan.id, zoomScale, panOffset, visibleTileCount, showDimensions) {
          detectTapGestures(
            onDoubleTap = { onDoubleTapReset() },
            onTap = { tapOffset ->
              val metrics =
                computeViewportMetrics(
                  canvasWidth = size.width.toFloat(),
                  canvasHeight = size.height.toFloat(),
                  roomWidthMm = plan.roomWidthMm,
                  roomLengthMm = plan.roomLengthMm,
                  zoomScale = zoomScale,
                  panOffset = panOffset,
                  showDimensions = showDimensions,
                )
              val xMm = (tapOffset.x - metrics.roomLeft) / metrics.effectiveScale
              val yMm = (metrics.roomBottom - tapOffset.y) / metrics.effectiveScale

              val tapped =
                if (xMm in 0.0..plan.roomWidthMm && yMm in 0.0..plan.roomLengthMm) {
                  plan.tiles.take(visibleTileCount).firstOrNull { t ->
                    xMm >= t.xMm &&
                      xMm <= t.xMm + t.widthMm &&
                      yMm >= t.yMm &&
                      yMm <= t.yMm + t.heightMm
                  }
                } else {
                  null
                }
              onTileTapped(tapped)
            },
          )
        }
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      // Subtle drafting paper grid background
      drawDraftingGrid(gridLineColor)

      val metrics =
        computeViewportMetrics(
          canvasWidth = size.width,
          canvasHeight = size.height,
          roomWidthMm = plan.roomWidthMm,
          roomLengthMm = plan.roomLengthMm,
          zoomScale = zoomScale,
          panOffset = panOffset,
          showDimensions = showDimensions,
        )

      val roomLeft = metrics.roomLeft
      val roomTop = metrics.roomTop
      val roomBottom = metrics.roomBottom
      val roomWpx = metrics.roomWpx
      val roomHpx = metrics.roomHpx
      val scale = metrics.effectiveScale

      // Drop shadow under floor plan
      drawRect(
        color = Color.Black.copy(alpha = 0.08f),
        topLeft = Offset(roomLeft + 5f, roomTop + 7f),
        size = Size(roomWpx, roomHpx),
      )

      // Fill entire room floor with exact grout color so all seams are 100% continuous & uniform
      drawRect(
        color = finishPreset.groutColor,
        topLeft = Offset(roomLeft, roomTop),
        size = Size(roomWpx, roomHpx),
      )

      // Calculate uniform visual grout inset so every joint is strictly identical across the floor
      val trueGroutPx = (plan.groutMm * scale).toFloat()
      val minSampleTilePx = (min(plan.placedTileWidthMm, plan.placedTileHeightMm) * scale).toFloat()
      val minVisibleJointPx =
        if (plan.groutMm > 0.0) min(1.8f, minSampleTilePx * 0.16f) else 0f
      val extraInsetPerSide =
        if (plan.groutMm > 0.0 && trueGroutPx < minVisibleJointPx) {
          (minVisibleJointPx - trueGroutPx) / 2f
        } else {
          0f
        }

      clipRect(
        left = roomLeft,
        top = roomTop,
        right = roomLeft + roomWpx,
        bottom = roomBottom,
      ) {
        val visibleTiles =
          if (visibleTileCount >= plan.tiles.size) plan.tiles
          else plan.tiles.take(visibleTileCount)

        for (tile in visibleTiles) {
          val rawL = roomLeft + (tile.xMm * scale).toFloat()
          val rawR = roomLeft + ((tile.xMm + tile.widthMm) * scale).toFloat()
          val rawB = roomBottom - (tile.yMm * scale).toFloat()
          val rawT = roomBottom - ((tile.yMm + tile.heightMm) * scale).toFloat()

          val hasLeftJoint = tile.xMm > 0.1
          val hasRightJoint = tile.xMm + tile.widthMm < plan.roomWidthMm - 0.1
          val hasBottomJoint = tile.yMm > 0.1
          val hasTopJoint = tile.yMm + tile.heightMm < plan.roomLengthMm - 0.1

          val drawL = if (hasLeftJoint) rawL + extraInsetPerSide else rawL
          val drawR = if (hasRightJoint) rawR - extraInsetPerSide else rawR
          val drawT = if (hasTopJoint) rawT + extraInsetPerSide else rawT
          val drawB = if (hasBottomJoint) rawB - extraInsetPerSide else rawB

          val drawW = (drawR - drawL).coerceAtLeast(0.5f)
          val drawH = (drawB - drawT).coerceAtLeast(0.5f)

          val fillColor =
            if (tile.isCut) finishPreset.cutTileColor else finishPreset.fullTileColor

          drawRect(
            color = fillColor,
            topLeft = Offset(drawL, drawT),
            size = Size(drawW, drawH),
          )

          // Butt-joint hairline seam when grout == 0 mm
          if (plan.groutMm <= 0.0) {
            drawRect(
              color = Color.Black.copy(alpha = 0.25f),
              topLeft = Offset(drawL, drawT),
              size = Size(drawW, drawH),
              style = Stroke(width = 1f),
            )
          }

          // Subtle bevel edge on large enough tiles
          if (drawW > 14f && drawH > 14f) {
            val bevelColor =
              if (tile.isCut) finishPreset.cutTileStripeColor.copy(alpha = 0.35f)
              else finishPreset.fullTileBevelColor
            drawLine(
              color = Color.White.copy(alpha = 0.32f),
              start = Offset(drawL + 1f, drawT + 1f),
              end = Offset(drawR - 1f, drawT + 1f),
              strokeWidth = 1.4f,
            )
            drawLine(
              color = Color.White.copy(alpha = 0.26f),
              start = Offset(drawL + 1f, drawT + 1f),
              end = Offset(drawL + 1f, drawB - 1f),
              strokeWidth = 1.4f,
            )
            drawLine(
              color = bevelColor,
              start = Offset(drawL + 1f, drawB - 1f),
              end = Offset(drawR - 1f, drawB - 1f),
              strokeWidth = 1.4f,
            )
            drawLine(
              color = bevelColor,
              start = Offset(drawR - 1f, drawT + 1f),
              end = Offset(drawR - 1f, drawB - 1f),
              strokeWidth = 1.4f,
            )
          }

          // Subtle corner slash marker for cut tiles + sliver highlight
          if (tile.isCut && drawW > 8f && drawH > 8f) {
            val cutColor =
              if (tile.isSliver) BlueprintCutWarning else finishPreset.cutTileStripeColor
            val notch = min(min(drawW, drawH) * 0.25f, 12f)
            drawLine(
              color = cutColor.copy(alpha = 0.85f),
              start = Offset(drawL + 2f, drawT + notch + 2f),
              end = Offset(drawL + notch + 2f, drawT + 2f),
              strokeWidth = 1.8f,
              cap = StrokeCap.Round,
            )
          }

          // Highlight selected tile
          if (selectedTile?.index == tile.index) {
            drawRect(
              color = BlueprintMarkerGold,
              topLeft = Offset(drawL, drawT),
              size = Size(drawW, drawH),
              style = Stroke(width = 4f),
            )
          }

          // Draw cut dimensions inside cut tiles (or all tiles when zoomed well in)
          if (showCutSizes && tile.isCut && drawW > 42f && drawH > 22f) {
            val dimLabel =
              "${TileLayoutEngine.formatCm(tile.widthMm)}×${TileLayoutEngine.formatCm(tile.heightMm)}"
            labelPaint.color =
              if (tile.isSliver) BlueprintCutWarning.toArgb() else Color(0xFF23282B).toArgb()
            labelPaint.textSize = min(drawH * 0.34f, min(drawW * 0.20f, 26f)).coerceAtLeast(15f)
            drawIntoCanvas { canvas ->
              val centerY =
                drawT + drawH / 2f - (labelPaint.descent() + labelPaint.ascent()) / 2f
              canvas.nativeCanvas.drawText(dimLabel, drawL + drawW / 2f, centerY, labelPaint)
            }
          }
        }

        // Chalk lines & optimal starting point guide
        if (showStartGuide) {
          drawStartPointOverlay(
            plan = plan,
            roomLeft = roomLeft,
            roomTop = roomTop,
            roomBottom = roomBottom,
            roomWpx = roomWpx,
            roomHpx = roomHpx,
            scale = scale,
          )
        }
      }

      // Crisp room boundary wall frame
      drawRect(
        color = wallOutlineColor,
        topLeft = Offset(roomLeft, roomTop),
        size = Size(roomWpx, roomHpx),
        style = Stroke(width = 3f),
      )

      // Outer dimension callouts
      if (showDimensions) {
        drawOuterDimensionRulers(
          plan = plan,
          roomLeft = roomLeft,
          roomTop = roomTop,
          roomBottom = roomBottom,
          roomWpx = roomWpx,
          roomHpx = roomHpx,
          rulerColor = rulerColor,
          dimPaint = dimPaint,
        )
      }
    }
  }
}

private data class ViewportMetrics(
  val effectiveScale: Double,
  val roomLeft: Float,
  val roomTop: Float,
  val roomBottom: Float,
  val roomWpx: Float,
  val roomHpx: Float,
)

private fun computeViewportMetrics(
  canvasWidth: Float,
  canvasHeight: Float,
  roomWidthMm: Double,
  roomLengthMm: Double,
  zoomScale: Float,
  panOffset: Offset,
  showDimensions: Boolean,
): ViewportMetrics {
  val paddingH = if (showDimensions) 88f else 28f
  val paddingV = if (showDimensions) 84f else 28f
  val availW = (canvasWidth - paddingH * 2f).coerceAtLeast(60f)
  val availH = (canvasHeight - paddingV * 2f).coerceAtLeast(60f)

  val fitScale = min(availW / roomWidthMm, availH / roomLengthMm)
  val effectiveScale = fitScale * zoomScale
  val roomWpx = (roomWidthMm * effectiveScale).toFloat()
  val roomHpx = (roomLengthMm * effectiveScale).toFloat()

  val roomLeft = (canvasWidth - roomWpx) / 2f + panOffset.x
  val roomTop = (canvasHeight - roomHpx) / 2f + panOffset.y
  return ViewportMetrics(
    effectiveScale = effectiveScale,
    roomLeft = roomLeft,
    roomTop = roomTop,
    roomBottom = roomTop + roomHpx,
    roomWpx = roomWpx,
    roomHpx = roomHpx,
  )
}

private fun DrawScope.drawDraftingGrid(color: Color) {
  val step = 36f
  var x = 0f
  while (x < size.width) {
    drawLine(color = color, start = Offset(x, 0f), end = Offset(x, size.height), strokeWidth = 1f)
    x += step
  }
  var y = 0f
  while (y < size.height) {
    drawLine(color = color, start = Offset(0f, y), end = Offset(size.width, y), strokeWidth = 1f)
    y += step
  }
}

private fun DrawScope.drawStartPointOverlay(
  plan: LayoutPlan,
  roomLeft: Float,
  roomTop: Float,
  roomBottom: Float,
  roomWpx: Float,
  roomHpx: Float,
  scale: Double,
) {
  val guide = plan.startGuide
  val dash = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)

  guide.chalkLineXMm?.let { cxMm ->
    val cx = roomLeft + (cxMm * scale).toFloat()
    drawLine(
      color = BlueprintChalkLine,
      start = Offset(cx, roomTop),
      end = Offset(cx, roomBottom),
      strokeWidth = 2.4f,
      pathEffect = dash,
    )
  }

  guide.chalkLineYMm?.let { cyMm ->
    val cy = roomBottom - (cyMm * scale).toFloat()
    drawLine(
      color = BlueprintChalkLine,
      start = Offset(roomLeft, cy),
      end = Offset(roomLeft + roomWpx, cy),
      strokeWidth = 2.4f,
      pathEffect = dash,
    )
  }

  // Exact marker dot at the start point corner of the first full tile
  val startX =
    if (guide.arrowDirX < 0) guide.startXFromLeftMm + plan.placedTileWidthMm
    else guide.startXFromLeftMm
  val startY =
    if (guide.arrowDirY < 0) guide.startYFromBottomMm + plan.placedTileHeightMm
    else guide.startYFromBottomMm

  val px = (roomLeft + (startX * scale).toFloat()).coerceIn(roomLeft + 10f, roomLeft + roomWpx - 10f)
  val py = (roomBottom - (startY * scale).toFloat()).coerceIn(roomTop + 10f, roomBottom - 10f)

  // Outer halo
  drawCircle(
    color = BlueprintMarkerGold.copy(alpha = 0.28f),
    radius = 18f,
    center = Offset(px, py),
  )
  // Core marker
  drawCircle(
    color = BlueprintMarkerGold,
    radius = 9f,
    center = Offset(px, py),
  )
  drawCircle(
    color = Color.White,
    radius = 3.5f,
    center = Offset(px, py),
  )

  // Directional arrows showing first row direction
  val arrowLen = min(44f, min(roomWpx, roomHpx) * 0.22f).coerceAtLeast(22f)
  val endX = (px + guide.arrowDirX * arrowLen).coerceIn(roomLeft + 6f, roomLeft + roomWpx - 6f)
  val endY = (py - guide.arrowDirY * arrowLen).coerceIn(roomTop + 6f, roomBottom - 6f)

  drawLine(
    color = BlueprintMarkerGold,
    start = Offset(px, py),
    end = Offset(endX, py),
    strokeWidth = 3.2f,
    cap = StrokeCap.Round,
  )
  drawLine(
    color = BlueprintMarkerGold,
    start = Offset(px, py),
    end = Offset(px, endY),
    strokeWidth = 3.2f,
    cap = StrokeCap.Round,
  )

  // Small arrowheads
  val headSize = 8f
  val hxPath =
    Path().apply {
      moveTo(endX, py)
      lineTo(endX - guide.arrowDirX * headSize, py - headSize * 0.6f)
      lineTo(endX - guide.arrowDirX * headSize, py + headSize * 0.6f)
      close()
    }
  drawPath(hxPath, color = BlueprintMarkerGold)

  val hyPath =
    Path().apply {
      moveTo(px, endY)
      lineTo(px - headSize * 0.6f, endY + guide.arrowDirY * headSize)
      lineTo(px + headSize * 0.6f, endY + guide.arrowDirY * headSize)
      close()
    }
  drawPath(hyPath, color = BlueprintMarkerGold)
}

private fun DrawScope.drawOuterDimensionRulers(
  plan: LayoutPlan,
  roomLeft: Float,
  roomTop: Float,
  roomBottom: Float,
  roomWpx: Float,
  roomHpx: Float,
  rulerColor: Color,
  dimPaint: Paint,
) {
  dimPaint.color = rulerColor.toArgb()
  dimPaint.textSize = 26f

  // Top width ruler
  val topY = roomTop - 24f
  if (topY > 18f) {
    drawLine(
      color = rulerColor,
      start = Offset(roomLeft, topY),
      end = Offset(roomLeft + roomWpx, topY),
      strokeWidth = 1.8f,
    )
    drawLine(
      color = rulerColor,
      start = Offset(roomLeft, topY - 7f),
      end = Offset(roomLeft, topY + 7f),
      strokeWidth = 1.8f,
    )
    drawLine(
      color = rulerColor,
      start = Offset(roomLeft + roomWpx, topY - 7f),
      end = Offset(roomLeft + roomWpx, topY + 7f),
      strokeWidth = 1.8f,
    )
    val widthText = "${TileLayoutEngine.formatCm(plan.roomWidthMm)} cm"
    drawIntoCanvas { canvas ->
      canvas.nativeCanvas.drawText(widthText, roomLeft + roomWpx / 2f, topY - 10f, dimPaint)
    }
  }

  // Left length ruler (rotated text)
  val leftX = roomLeft - 24f
  if (leftX > 18f) {
    drawLine(
      color = rulerColor,
      start = Offset(leftX, roomTop),
      end = Offset(leftX, roomBottom),
      strokeWidth = 1.8f,
    )
    drawLine(
      color = rulerColor,
      start = Offset(leftX - 7f, roomTop),
      end = Offset(leftX + 7f, roomTop),
      strokeWidth = 1.8f,
    )
    drawLine(
      color = rulerColor,
      start = Offset(leftX - 7f, roomBottom),
      end = Offset(leftX + 7f, roomBottom),
      strokeWidth = 1.8f,
    )
    val lengthText = "${TileLayoutEngine.formatCm(plan.roomLengthMm)} cm"
    drawIntoCanvas { canvas ->
      canvas.nativeCanvas.save()
      canvas.nativeCanvas.rotate(-90f, leftX - 12f, roomTop + roomHpx / 2f)
      canvas.nativeCanvas.drawText(lengthText, leftX - 12f, roomTop + roomHpx / 2f, dimPaint)
      canvas.nativeCanvas.restore()
    }
  }
}
