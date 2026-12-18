package com.example.engine

import com.example.model.AxisAlignment
import com.example.model.CutGroup
import com.example.model.LayingPattern
import com.example.model.LayoutPlan
import com.example.model.OptimizationBundle
import com.example.model.OrientationMode
import com.example.model.PlacedTile
import com.example.model.StartPointGuide
import com.example.model.StartStrategyMode
import com.example.model.TileProjectInput
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

object TileLayoutEngine {

  private const val EPS = 0.05 // 0.05 mm floating point tolerance
  private const val KERF_MM = 2.0 // Realistic wet-saw / cutter blade kerf when reusing offcuts

  fun optimize(input: TileProjectInput): OptimizationBundle {
    val safeInput = sanitize(input)

    val candidateOrientations =
      when (safeInput.orientationMode) {
        OrientationMode.HORIZONTAL -> listOf(false)
        OrientationMode.ROTATED_90 -> listOf(true)
        OrientationMode.AUTO ->
          if (abs(safeInput.tileLengthMm - safeInput.tileWidthMm) < EPS) listOf(false)
          else listOf(false, true)
      }

    // Generate all meaningful candidate plans for comparison & auto-selection
    val allCandidates = mutableListOf<LayoutPlan>()
    val alignmentPairs =
      listOf(
        Triple("شروع از گوشه پایین-چپ", AxisAlignment.NEAR_EDGE, AxisAlignment.NEAR_EDGE),
        Triple("شروع از گوشه پایین-راست", AxisAlignment.FAR_EDGE, AxisAlignment.NEAR_EDGE),
        Triple("شروع از گوشه بالا-چپ", AxisAlignment.NEAR_EDGE, AxisAlignment.FAR_EDGE),
        Triple("شروع از گوشه بالا-راست", AxisAlignment.FAR_EDGE, AxisAlignment.FAR_EDGE),
        Triple("چیدمان متقارن (محور بند وسط)", AxisAlignment.CENTER_JOINT, AxisAlignment.CENTER_JOINT),
        Triple("چیدمان متقارن (موزائیک وسط)", AxisAlignment.CENTER_TILE, AxisAlignment.CENTER_TILE),
        Triple("چیدمان متقارن ترکیبی (موزائیک/بند)", AxisAlignment.CENTER_TILE, AxisAlignment.CENTER_JOINT),
        Triple("چیدمان متقارن ترکیبی (بند/موزائیک)", AxisAlignment.CENTER_JOINT, AxisAlignment.CENTER_TILE),
        Triple("تراز بند وسط در عرض / لبه پایین", AxisAlignment.CENTER_JOINT, AxisAlignment.NEAR_EDGE),
        Triple("تراز موزائیک وسط در عرض / لبه پایین", AxisAlignment.CENTER_TILE, AxisAlignment.NEAR_EDGE),
        Triple("تراز بند وسط در عرض / لبه بالا", AxisAlignment.CENTER_JOINT, AxisAlignment.FAR_EDGE),
        Triple("تراز موزائیک وسط در عرض / لبه بالا", AxisAlignment.CENTER_TILE, AxisAlignment.FAR_EDGE),
        Triple("لبه چپ / تراز بند وسط در طول", AxisAlignment.NEAR_EDGE, AxisAlignment.CENTER_JOINT),
        Triple("لبه چپ / تراز موزائیک وسط در طول", AxisAlignment.NEAR_EDGE, AxisAlignment.CENTER_TILE),
        Triple("لبه راست / تراز بند وسط در طول", AxisAlignment.FAR_EDGE, AxisAlignment.CENTER_JOINT),
        Triple("لبه راست / تراز موزائیک وسط در طول", AxisAlignment.FAR_EDGE, AxisAlignment.CENTER_TILE),
      )

    for (rotated in candidateOrientations) {
      for ((label, alignX, alignY) in alignmentPairs) {
        allCandidates.add(
          buildPlan(
            input = safeInput,
            isRotated90 = rotated,
            alignX = alignX,
            alignY = alignY,
            customLabel = label,
          )
        )
      }
    }

    val bestAutoPlan = allCandidates.minBy { it.optimizationScore }

    val activePlan =
      when (safeInput.startStrategyMode) {
        StartStrategyMode.AUTO -> bestAutoPlan
        StartStrategyMode.CORNER_BOTTOM_LEFT ->
          selectForExplicitMode(
            safeInput,
            candidateOrientations,
            AxisAlignment.NEAR_EDGE,
            AxisAlignment.NEAR_EDGE,
            "شروع از گوشه پایین-چپ",
          )
        StartStrategyMode.CORNER_BOTTOM_RIGHT ->
          selectForExplicitMode(
            safeInput,
            candidateOrientations,
            AxisAlignment.FAR_EDGE,
            AxisAlignment.NEAR_EDGE,
            "شروع از گوشه پایین-راست",
          )
        StartStrategyMode.CORNER_TOP_LEFT ->
          selectForExplicitMode(
            safeInput,
            candidateOrientations,
            AxisAlignment.NEAR_EDGE,
            AxisAlignment.FAR_EDGE,
            "شروع از گوشه بالا-چپ",
          )
        StartStrategyMode.CORNER_TOP_RIGHT ->
          selectForExplicitMode(
            safeInput,
            candidateOrientations,
            AxisAlignment.FAR_EDGE,
            AxisAlignment.FAR_EDGE,
            "شروع از گوشه بالا-راست",
          )
        StartStrategyMode.CENTER_SYMMETRIC -> {
          listOf(
            selectForExplicitMode(
              safeInput,
              candidateOrientations,
              AxisAlignment.CENTER_JOINT,
              AxisAlignment.CENTER_JOINT,
              "چیدمان متقارن (بند وسط)",
            ),
            selectForExplicitMode(
              safeInput,
              candidateOrientations,
              AxisAlignment.CENTER_TILE,
              AxisAlignment.CENTER_TILE,
              "چیدمان متقارن (موزائیک وسط)",
            ),
            selectForExplicitMode(
              safeInput,
              candidateOrientations,
              AxisAlignment.CENTER_TILE,
              AxisAlignment.CENTER_JOINT,
              "چیدمان متقارن بهینه",
            ),
            selectForExplicitMode(
              safeInput,
              candidateOrientations,
              AxisAlignment.CENTER_JOINT,
              AxisAlignment.CENTER_TILE,
              "چیدمان متقارن بهینه",
            ),
          ).minBy { it.optimizationScore }
        }
      }

    // Distinct curated alternatives for the comparison list
    val alternatives =
      allCandidates
        .distinctBy {
          "${it.isRotated90}_${it.fullTileCount}_${it.cutPieceCount}_${it.exactPhysicalTilesNeeded}_${it.alignmentX}_${it.alignmentY}"
        }
        .sortedBy { it.optimizationScore }
        .take(5)

    return OptimizationBundle(
      activePlan = activePlan,
      bestAutoPlan = bestAutoPlan,
      alternativePlans = alternatives,
    )
  }

  private fun selectForExplicitMode(
    input: TileProjectInput,
    orientations: List<Boolean>,
    alignX: AxisAlignment,
    alignY: AxisAlignment,
    label: String,
  ): LayoutPlan {
    return orientations
      .map { rotated -> buildPlan(input, rotated, alignX, alignY, label) }
      .minBy { it.optimizationScore }
  }

  private fun sanitize(input: TileProjectInput): TileProjectInput {
    return input.copy(
      roomLengthMm = input.roomLengthMm.coerceIn(100.0, 100_000.0),
      roomWidthMm = input.roomWidthMm.coerceIn(100.0, 100_000.0),
      tileLengthMm = input.tileLengthMm.coerceIn(20.0, 5_000.0),
      tileWidthMm = input.tileWidthMm.coerceIn(20.0, 5_000.0),
      groutMm = input.groutMm.coerceIn(0.0, 50.0),
      wastePercent = input.wastePercent.coerceIn(0, 30),
    )
  }

  fun buildPlan(
    input: TileProjectInput,
    isRotated90: Boolean,
    alignX: AxisAlignment,
    alignY: AxisAlignment,
    customLabel: String,
  ): LayoutPlan {
    // Room X = width, Room Y = length
    val roomW = input.roomWidthMm
    val roomL = input.roomLengthMm
    val tileW = if (isRotated90) input.tileLengthMm else input.tileWidthMm
    val tileH = if (isRotated90) input.tileWidthMm else input.tileLengthMm
    val grout = input.groutMm

    val pitchX = tileW + grout
    val pitchY = tileH + grout

    val baseOffsetX = computeAxisOffset(roomW, tileW, grout, alignX)
    val baseOffsetY = computeAxisOffset(roomL, tileH, grout, alignY)

    val rowMin = floor((EPS - baseOffsetY - tileH) / pitchY).toInt() + 1
    val rowMax = ceil((roomL - EPS - baseOffsetY) / pitchY).toInt() - 1

    val minSafeCutMm = min(50.0, 0.18 * min(tileW, tileH))

    val rawTiles = mutableListOf<PlacedTile>()

    // Laying order should start from the chosen reference corner/axis so the step-by-step
    // animation shows the craftsman's real working sequence!
    val rowIndices =
      if (alignY == AxisAlignment.FAR_EDGE) (rowMax downTo rowMin).toList()
      else (rowMin..rowMax).toList()

    var seqIndex = 0
    for (row in rowIndices) {
      val yStartRaw = baseOffsetY + row * pitchY
      val yEndRaw = yStartRaw + tileH
      val y0 = max(0.0, yStartRaw)
      val y1 = min(roomL, yEndRaw)
      val clippedH = y1 - y0
      if (clippedH <= EPS) continue

      val patternShiftX =
        when (input.pattern) {
          LayingPattern.GRID -> 0.0
          LayingPattern.BRICK_HALF ->
            if (Math.floorMod(row, 2) == 1) 0.5 * pitchX else 0.0
          LayingPattern.OFFSET_THIRD ->
            Math.floorMod(row, 3) * (pitchX / 3.0)
        }

      val rowOffsetX = baseOffsetX + patternShiftX
      val colMin = floor((EPS - rowOffsetX - tileW) / pitchX).toInt() + 1
      val colMax = ceil((roomW - EPS - rowOffsetX) / pitchX).toInt() - 1

      val colIndices =
        if (alignX == AxisAlignment.FAR_EDGE) (colMax downTo colMin).toList()
        else (colMin..colMax).toList()

      for (col in colIndices) {
        val xStartRaw = rowOffsetX + col * pitchX
        val xEndRaw = xStartRaw + tileW
        val x0 = max(0.0, xStartRaw)
        val x1 = min(roomW, xEndRaw)
        val clippedW = x1 - x0
        if (clippedW <= EPS) continue

        val isCutX = clippedW < tileW - 0.2
        val isCutY = clippedH < tileH - 0.2
        val isSliver =
          (isCutX && clippedW < minSafeCutMm) || (isCutY && clippedH < minSafeCutMm)

        rawTiles.add(
          PlacedTile(
            index = seqIndex++,
            row = row,
            col = col,
            xMm = x0,
            yMm = y0,
            widthMm = clippedW,
            heightMm = clippedH,
            nominalTileWMm = tileW,
            nominalTileHMm = tileH,
            isCutX = isCutX,
            isCutY = isCutY,
            isSliver = isSliver,
          )
        )
      }
    }

    val fullCount = rawTiles.count { it.isFull }
    val cutTiles = rawTiles.filter { it.isCut }
    val cutCount = cutTiles.size
    val sliverCount = cutTiles.count { it.isSliver }

    val exactPhysicalTiles = calculateExactTilesWithOffcutReuse(fullCount, cutTiles, tileW, tileH)
    val tilesWithWaste =
      ceil(exactPhysicalTiles * (1.0 + input.wastePercent / 100.0)).toInt()

    val minCutDim =
      cutTiles.flatMap { t ->
        buildList {
          if (t.isCutX) add(t.widthMm)
          if (t.isCutY) add(t.heightMm)
        }
      }.minOrNull()

    val cutGroups = buildCutGroups(cutTiles, roomW, roomL)
    val startGuide =
      buildStartPointGuide(
        roomW = roomW,
        roomL = roomL,
        tileW = tileW,
        tileH = tileH,
        grout = grout,
        alignX = alignX,
        alignY = alignY,
        baseOffsetX = baseOffsetX,
        baseOffsetY = baseOffsetY,
        rawTiles = rawTiles,
        isRotated90 = isRotated90,
        pattern = input.pattern,
      )

    // Optimization score: lower is better
    // Heavy penalty for fragile slivers, then minimize total cut pieces, then physical tiles
    val sliverPenalty = sliverCount * 1_000.0
    val cutPenalty = cutCount * 25.0
    val tilePenalty = exactPhysicalTiles * 10.0
    val minCutBonus = if (minCutDim != null) -min(minCutDim, 300.0) * 0.02 else -10.0
    val centerTieBreaker =
      (if (alignX == AxisAlignment.CENTER_JOINT || alignX == AxisAlignment.CENTER_TILE) 1.5 else 0.0) +
        (if (alignY == AxisAlignment.CENTER_JOINT || alignY == AxisAlignment.CENTER_TILE) 1.5 else 0.0)
    val orientationTieBreaker = if (isRotated90) 0.3 else 0.0
    val cornerPreference =
      (if (alignX == AxisAlignment.FAR_EDGE) 0.2 else 0.0) +
        (if (alignY == AxisAlignment.FAR_EDGE) 0.2 else 0.0)

    val score =
      sliverPenalty +
        cutPenalty +
        tilePenalty +
        minCutBonus +
        centerTieBreaker +
        orientationTieBreaker +
        cornerPreference

    val reasons = buildOptimizationReasons(cutCount, sliverCount, minCutDim, alignX, alignY, isRotated90, input)

    return LayoutPlan(
      id = "${isRotated90}_${alignX}_${alignY}",
      labelFa = customLabel,
      roomWidthMm = roomW,
      roomLengthMm = roomL,
      placedTileWidthMm = tileW,
      placedTileHeightMm = tileH,
      groutMm = grout,
      isRotated90 = isRotated90,
      alignmentX = alignX,
      alignmentY = alignY,
      pattern = input.pattern,
      tiles = rawTiles,
      fullTileCount = fullCount,
      cutPieceCount = cutCount,
      sliverPieceCount = sliverCount,
      exactPhysicalTilesNeeded = exactPhysicalTiles,
      tilesWithWaste = tilesWithWaste,
      wastePercent = input.wastePercent,
      minCutDimensionMm = minCutDim,
      cutGroups = cutGroups,
      startGuide = startGuide,
      optimizationScore = score,
      optimizationReasonsFa = reasons,
    )
  }

  /**
   * Computes exact grid offset in [0, pitch) or shifted so tile 0's left/bottom edge sits at `offset`.
   * Adjacent tiles always remain strictly separated by `grout` mm.
   */
  private fun computeAxisOffset(
    roomSpanMm: Double,
    tileSpanMm: Double,
    groutMm: Double,
    alignment: AxisAlignment,
  ): Double {
    val pitch = tileSpanMm + groutMm
    return when (alignment) {
      AxisAlignment.NEAR_EDGE -> 0.0
      AxisAlignment.FAR_EDGE -> {
        // Align a tile's far edge flush to roomSpanMm
        val raw = (roomSpanMm - tileSpanMm) % pitch
        if (raw < 0) raw + pitch else raw
      }
      AxisAlignment.CENTER_JOINT -> {
        // Align a grout line center strictly with roomSpanMm / 2
        val targetStart = roomSpanMm / 2.0 + groutMm / 2.0
        val raw = targetStart % pitch
        if (raw < 0) raw + pitch else raw
      }
      AxisAlignment.CENTER_TILE -> {
        // Align a tile center strictly with roomSpanMm / 2
        val targetStart = roomSpanMm / 2.0 - tileSpanMm / 2.0
        val raw = targetStart % pitch
        if (raw < 0) raw + pitch else raw
      }
    }
  }

  /**
   * Realistic 1D+corner offcut reuse bin packing:
   * - Horizontal edge cuts (width == tileW, height < tileH) can pair along height if h1 + h2 + kerf <= tileH
   * - Vertical edge cuts (height == tileH, width < tileW) can pair along width if w1 + w2 + kerf <= tileW
   * - Corner cuts (width < tileW && height < tileH) can try fitting in remaining offcuts or consume 1 tile each
   */
  private fun calculateExactTilesWithOffcutReuse(
    fullCount: Int,
    cutTiles: List<PlacedTile>,
    tileW: Double,
    tileH: Double,
  ): Int {
    val verticalCuts = cutTiles.filter { it.isCutX && !it.isCutY }.map { it.widthMm }.sortedDescending()
    val horizontalCuts = cutTiles.filter { !it.isCutX && it.isCutY }.map { it.heightMm }.sortedDescending()
    val cornerCuts = cutTiles.filter { it.isCutX && it.isCutY }

    val (tilesForV, remV) = pack1DOffcuts(verticalCuts, tileW)
    val (tilesForH, remH) = pack1DOffcuts(horizontalCuts, tileH)

    // Try placing corner cuts into leftover strips from vertical/horizontal cuts first
    val availableRects = mutableListOf<Pair<Double, Double>>()
    remV.forEach { availW -> if (availW > EPS) availableRects.add(availW to tileH) }
    remH.forEach { availH -> if (availH > EPS) availableRects.add(tileW to availH) }

    var extraForCorners = 0
    for (corner in cornerCuts.sortedByDescending { it.widthMm * it.heightMm }) {
      val idx =
        availableRects.indexOfFirst { (rw, rh) ->
          (corner.widthMm <= rw + EPS && corner.heightMm <= rh + EPS) ||
            (corner.heightMm <= rw + EPS && corner.widthMm <= rh + EPS)
        }
      if (idx >= 0) {
        availableRects.removeAt(idx)
      } else {
        extraForCorners++
        // Add remaining strip from new corner tile for possible next corner
        val remW = tileW - corner.widthMm - KERF_MM
        if (remW > 10.0) availableRects.add(remW to tileH)
      }
    }

    return fullCount + tilesForV + tilesForH + extraForCorners
  }

  /**
   * First-Fit Decreasing bin packing along 1D span, accounting for blade kerf between cuts.
   * Returns (tilesUsed, remainingUsableOffcuts).
   */
  private fun pack1DOffcuts(cuts: List<Double>, tileSpan: Double): Pair<Int, List<Double>> {
    val bins = mutableListOf<Double>() // remaining usable length in each cut tile
    for (cut in cuts) {
      val needed = cut
      var placed = false
      for (i in bins.indices) {
        if (bins[i] >= needed + KERF_MM - EPS) {
          bins[i] = bins[i] - needed - KERF_MM
          placed = true
          break
        } else if (abs(bins[i] - needed) <= EPS) {
          bins[i] = 0.0
          placed = true
          break
        }
      }
      if (!placed) {
        val leftover = (tileSpan - needed - KERF_MM).coerceAtLeast(0.0)
        bins.add(leftover)
      }
    }
    return bins.size to bins.filter { it > 10.0 }
  }

  private fun buildCutGroups(
    cutTiles: List<PlacedTile>,
    roomW: Double,
    roomL: Double,
  ): List<CutGroup> {
    if (cutTiles.isEmpty()) return emptyList()

    fun roundTenthMm(v: Double): Double = kotlin.math.round(v * 10.0) / 10.0

    fun edgeLabel(t: PlacedTile): String {
      val onLeft = t.xMm < 1.0
      val onRight = abs((t.xMm + t.widthMm) - roomW) < 1.0
      val onBottom = t.yMm < 1.0
      val onTop = abs((t.yMm + t.heightMm) - roomL) < 1.0
      return when {
        onLeft && onBottom -> "گوشه پایین-چپ"
        onRight && onBottom -> "گوشه پایین-راست"
        onLeft && onTop -> "گوشه بالا-چپ"
        onRight && onTop -> "گوشه بالا-راست"
        onLeft -> "حاشیه دیوار چپ"
        onRight -> "حاشیه دیوار راست"
        onBottom -> "حاشیه دیوار پایین"
        onTop -> "حاشیه دیوار بالا"
        else -> "حاشیه پیرامونی"
      }
    }

    return cutTiles
      .groupBy {
        Triple(roundTenthMm(it.widthMm), roundTenthMm(it.heightMm), edgeLabel(it))
      }
      .map { (key, list) ->
        CutGroup(
          cutWidthMm = key.first,
          cutHeightMm = key.second,
          count = list.size,
          locationLabelFa = key.third,
          isSliver = list.any { it.isSliver },
        )
      }
      .sortedByDescending { it.count }
  }

  private fun buildStartPointGuide(
    roomW: Double,
    roomL: Double,
    tileW: Double,
    tileH: Double,
    grout: Double,
    alignX: AxisAlignment,
    alignY: AxisAlignment,
    baseOffsetX: Double,
    baseOffsetY: Double,
    rawTiles: List<PlacedTile>,
    isRotated90: Boolean,
    pattern: LayingPattern,
  ): StartPointGuide {
    val pitchX = tileW + grout
    val pitchY = tileH + grout

    // Find the ideal first FULL tile in the layout near the preferred anchor corner/center
    val fullTiles = rawTiles.filter { it.isFull }
    val anchorTile =
      when {
        alignX == AxisAlignment.NEAR_EDGE && alignY == AxisAlignment.NEAR_EDGE ->
          fullTiles.minByOrNull { it.xMm + it.yMm }
        alignX == AxisAlignment.FAR_EDGE && alignY == AxisAlignment.NEAR_EDGE ->
          fullTiles.minByOrNull { (roomW - (it.xMm + it.widthMm)) + it.yMm }
        alignX == AxisAlignment.NEAR_EDGE && alignY == AxisAlignment.FAR_EDGE ->
          fullTiles.minByOrNull { it.xMm + (roomL - (it.yMm + it.heightMm)) }
        alignX == AxisAlignment.FAR_EDGE && alignY == AxisAlignment.FAR_EDGE ->
          fullTiles.minByOrNull {
            (roomW - (it.xMm + it.widthMm)) + (roomL - (it.yMm + it.heightMm))
          }
        else ->
          fullTiles.minByOrNull {
            abs((it.xMm + it.widthMm / 2.0) - roomW / 2.0) +
              abs((it.yMm + it.heightMm / 2.0) - roomL / 2.0)
          }
      } ?: rawTiles.firstOrNull()

    val startX = anchorTile?.xMm ?: baseOffsetX
    val startY = anchorTile?.yMm ?: baseOffsetY

    val isCenteredX = alignX == AxisAlignment.CENTER_JOINT || alignX == AxisAlignment.CENTER_TILE
    val isCenteredY = alignY == AxisAlignment.CENTER_JOINT || alignY == AxisAlignment.CENTER_TILE

    val arrowX = if (alignX == AxisAlignment.FAR_EDGE) -1 else 1
    val arrowY = if (alignY == AxisAlignment.FAR_EDGE) -1 else 1

    val chalkX = if (isCenteredX) startX else null
    val chalkY = if (isCenteredY) startY else null

    val anchorLabel =
      when {
        !isCenteredX && !isCenteredY -> {
          val xName = if (alignX == AxisAlignment.NEAR_EDGE) "چپ" else "راست"
          val yName = if (alignY == AxisAlignment.NEAR_EDGE) "پایین" else "بالا"
          "گوشه $yName-$xName محیط"
        }
        isCenteredX && isCenteredY -> "نقطه ریسمان‌کشی مرکزی"
        isCenteredX -> "تراز وسط عرض + شروع از دیوار ${if (alignY == AxisAlignment.FAR_EDGE) "بالا" else "پایین"}"
        else -> "تراز وسط طول + شروع از دیوار ${if (alignX == AxisAlignment.FAR_EDGE) "راست" else "چپ"}"
      }

    val titleFa =
      when {
        !isCenteredX && !isCenteredY -> "نقطه شروع: $anchorLabel"
        else -> "نقطه شروع بهینه: $anchorLabel"
      }

    val steps = buildList {
      if (!isCenteredX && !isCenteredY) {
        val xWall = if (alignX == AxisAlignment.NEAR_EDGE) "دیوار چپ" else "دیوار راست"
        val yWall = if (alignY == AxisAlignment.NEAR_EDGE) "دیوار پایین (ابتدای طول)" else "دیوار بالا (انتهای طول)"
        add("اولین موزائیک کامل را دقیقاً چسبیده به $xWall و $yWall قرار دهید.")
        add(
          "جهت موزائیک: ضلع ${formatCm(tileW)} سانتی‌متری در امتداد عرض و ضلع ${formatCm(tileH)} سانتی‌متری در امتداد طول${if (isRotated90) " (چرخش ۹۰ درجه)" else ""}."
        )
      } else {
        add(
          "از دیوار چپ به اندازه ${formatCm(startX)} سانتی‌متر و از دیوار پایین به اندازه ${formatCm(startY)} سانتی‌متر علامت بزنید و ریسمان گونیا بکشید."
        )
        add("اولین موزائیک کامل را دقیقاً روی این نقطه ریسمان‌کشی نصب کنید تا برش‌های هر دو طرف متقارن و بدون باریکه‌برش شوند.")
      }
      if (grout > 0.0) {
        add(
          "بین تمام موزائیک‌ها بدون استثنا از صلیب/اسپیسر ${formatMm(grout)} میلی‌متری استفاده کنید (فاصله مرکز تا مرکز: ${formatCm(pitchX)} × ${formatCm(pitchY)} سم)."
        )
      } else {
        add("چیدمان بدون بند (لب‌به‌لب)؛ کناره‌های هر موزائیک را با تراز لیزری هم‌خط نگه دارید.")
      }
      when (pattern) {
        LayingPattern.GRID -> add("ردیف اول را کامل بچینید و ردیف بعدی را دقیقاً روی همان بند طولی ادامه دهید.")
        LayingPattern.BRICK_HALF -> add("در ردیف‌های زوج از لبه ریسمان و در ردیف‌های فرد با جابه‌جایی نصف موزائیک (${formatCm(pitchX * 0.5)} سم) شروع کنید.")
        LayingPattern.OFFSET_THIRD -> add("هر ردیف جدید را به اندازه یک‌سوم گام (${formatCm(pitchX / 3.0)} سم) نسبت به ردیف قبلی جابه‌جا کنید.")
      }
    }

    return StartPointGuide(
      titleFa = titleFa,
      startXFromLeftMm = startX,
      startYFromBottomMm = startY,
      anchorLabelFa = anchorLabel,
      instructionStepsFa = steps,
      chalkLineXMm = chalkX,
      chalkLineYMm = chalkY,
      arrowDirX = arrowX,
      arrowDirY = arrowY,
    )
  }

  private fun buildOptimizationReasons(
    cutCount: Int,
    sliverCount: Int,
    minCutDimMm: Double?,
    alignX: AxisAlignment,
    alignY: AxisAlignment,
    isRotated90: Boolean,
    input: TileProjectInput,
  ): List<String> {
    val reasons = mutableListOf<String>()
    if (cutCount == 0) {
      reasons.add("تمام موزائیک‌ها کامل جا می‌گیرند و نیاز به هیچ‌گونه برش‌کاری نیست.")
    } else {
      val edgeWalls =
        (if (alignX == AxisAlignment.CENTER_JOINT || alignX == AxisAlignment.CENTER_TILE) 2 else 1) +
          (if (alignY == AxisAlignment.CENTER_JOINT || alignY == AxisAlignment.CENTER_TILE) 2 else 1)
      reasons.add("برش‌کاری فقط در $edgeWalls ضلع محیط انجام می‌شود (مجموعاً $cutCount قطعه برش‌خورده).")
    }

    if (sliverCount == 0) {
      if (minCutDimMm != null) {
        reasons.add("حداقل عرض قطعه برش‌خورده ${formatCm(minCutDimMm)} سانتی‌متر است؛ هیچ برش باریک و شکننده‌ای وجود ندارد.")
      }
    } else {
      reasons.add("هشدار: $sliverCount قطعه باریک‌تر از حد استاندارد وجود دارد؛ در صورت امکان چیدمان متقارن را بررسی کنید.")
    }

    if (abs(input.tileLengthMm - input.tileWidthMm) >= EPS) {
      reasons.add(
        if (isRotated90) "چرخش ۹۰ درجه موزائیک باعث کاهش تعداد برش‌ها و پرتی شد."
        else "قرارگیری افقی موزائیک کمترین میزان برش‌کاری را ایجاد می‌کند."
      )
    }
    return reasons
  }

  fun formatCm(mm: Double): String {
    val cm = mm / 10.0
    val rounded = kotlin.math.round(cm * 10.0) / 10.0
    return if (abs(rounded - rounded.toLong()) < 0.05) {
      rounded.toLong().toString()
    } else {
      String.format(java.util.Locale.US, "%.1f", rounded)
    }
  }

  fun formatMm(mm: Double): String {
    val rounded = kotlin.math.round(mm * 10.0) / 10.0
    return if (abs(rounded - rounded.toLong()) < 0.05) {
      rounded.toLong().toString()
    } else {
      String.format(java.util.Locale.US, "%.1f", rounded)
    }
  }
}
