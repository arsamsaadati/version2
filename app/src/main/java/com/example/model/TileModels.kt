package com.example.model

import androidx.compose.ui.graphics.Color

enum class LengthUnit(val labelFa: String, val shortLabelFa: String) {
  CENTIMETERS("سانتی‌متر", "سم"),
  METERS("متر", "متر"),
}

enum class LayingPattern(val titleFa: String, val subtitleFa: String) {
  GRID("شبکه‌ای منظم", "بندهای صاف و هم‌راستا"),
  BRICK_HALF("آجری (نصفه‌بند)", "جابه‌جایی ۵۰٪ در هر ردیف"),
  OFFSET_THIRD("یک‌سوم‌بند", "جابه‌جایی ۳۳٪ برای موزائیک مستطیلی"),
}

enum class OrientationMode(val titleFa: String) {
  AUTO("بهینه (خودکار)"),
  HORIZONTAL("افقی (طول در طول)"),
  ROTATED_90("عمودی (چرخش ۹۰°)"),
}

enum class StartStrategyMode(val titleFa: String) {
  AUTO("پیشنهاد هوشمند (کمترین برش)"),
  CORNER_BOTTOM_LEFT("گوشه پایین-چپ"),
  CORNER_BOTTOM_RIGHT("گوشه پایین-راست"),
  CORNER_TOP_LEFT("گوشه بالا-چپ"),
  CORNER_TOP_RIGHT("گوشه بالا-راست"),
  CENTER_SYMMETRIC("چیدمان متقارن از محور وسط"),
}

enum class AxisAlignment {
  NEAR_EDGE,
  FAR_EDGE,
  CENTER_JOINT,
  CENTER_TILE,
}

enum class TileFinishPreset(
  val titleFa: String,
  val fullTileColor: Color,
  val fullTileBevelColor: Color,
  val cutTileColor: Color,
  val cutTileStripeColor: Color,
  val groutColor: Color,
) {
  TRAVERTINE_CREAM(
    titleFa = "تراورتن کرم",
    fullTileColor = Color(0xFFF0E6D2),
    fullTileBevelColor = Color(0xFFE0D1B4),
    cutTileColor = Color(0xFFF5D8C8),
    cutTileStripeColor = Color(0xFFD9724B),
    groutColor = Color(0xFF8C8275),
  ),
  TERRACOTTA_WARM(
    titleFa = "آجری / سفالی",
    fullTileColor = Color(0xFFD47B56),
    fullTileBevelColor = Color(0xFFB55D3A),
    cutTileColor = Color(0xFFE8B49A),
    cutTileStripeColor = Color(0xFF9C3D1A),
    groutColor = Color(0xFFE6DFD3),
  ),
  SLATE_STONE(
    titleFa = "سنگ طوسی",
    fullTileColor = Color(0xFFCFD6DA),
    fullTileBevelColor = Color(0xFFAEBAC2),
    cutTileColor = Color(0xFFF0C9B8),
    cutTileStripeColor = Color(0xFFC85A32),
    groutColor = Color(0xFF47545C),
  ),
  TURQUOISE_MOSAIC(
    titleFa = "فیروزه‌ای سنتی",
    fullTileColor = Color(0xFF4A9AA8),
    fullTileBevelColor = Color(0xFF337885),
    cutTileColor = Color(0xFFF2C8B6),
    cutTileStripeColor = Color(0xFFC85A32),
    groutColor = Color(0xFFF4F1EA),
  ),
}

data class TileProjectInput(
  val roomLengthMm: Double = 4200.0,
  val roomWidthMm: Double = 3400.0,
  val tileLengthMm: Double = 600.0,
  val tileWidthMm: Double = 600.0,
  val groutMm: Double = 3.0,
  val pattern: LayingPattern = LayingPattern.GRID,
  val orientationMode: OrientationMode = OrientationMode.AUTO,
  val startStrategyMode: StartStrategyMode = StartStrategyMode.AUTO,
  val wastePercent: Int = 5,
)

data class PlacedTile(
  val index: Int,
  val row: Int,
  val col: Int,
  val xMm: Double,
  val yMm: Double,
  val widthMm: Double,
  val heightMm: Double,
  val nominalTileWMm: Double,
  val nominalTileHMm: Double,
  val isCutX: Boolean,
  val isCutY: Boolean,
  val isSliver: Boolean,
) {
  val isCut: Boolean
    get() = isCutX || isCutY

  val isFull: Boolean
    get() = !isCut
}

data class CutGroup(
  val cutWidthMm: Double,
  val cutHeightMm: Double,
  val count: Int,
  val locationLabelFa: String,
  val isSliver: Boolean,
)

data class StartPointGuide(
  val titleFa: String,
  val startXFromLeftMm: Double,
  val startYFromBottomMm: Double,
  val anchorLabelFa: String,
  val instructionStepsFa: List<String>,
  val chalkLineXMm: Double?,
  val chalkLineYMm: Double?,
  val arrowDirX: Int, // +1 right, -1 left
  val arrowDirY: Int, // +1 up, -1 down
)

data class LayoutPlan(
  val id: String,
  val labelFa: String,
  val roomWidthMm: Double,
  val roomLengthMm: Double,
  val placedTileWidthMm: Double,
  val placedTileHeightMm: Double,
  val groutMm: Double,
  val isRotated90: Boolean,
  val alignmentX: AxisAlignment,
  val alignmentY: AxisAlignment,
  val pattern: LayingPattern,
  val tiles: List<PlacedTile>,
  val fullTileCount: Int,
  val cutPieceCount: Int,
  val sliverPieceCount: Int,
  val exactPhysicalTilesNeeded: Int,
  val tilesWithWaste: Int,
  val wastePercent: Int,
  val minCutDimensionMm: Double?,
  val cutGroups: List<CutGroup>,
  val startGuide: StartPointGuide,
  val optimizationScore: Double,
  val optimizationReasonsFa: List<String>,
) {
  val totalInstalledPieces: Int
    get() = fullTileCount + cutPieceCount

  val roomAreaSqM: Double
    get() = (roomWidthMm * roomLengthMm) / 1_000_000.0

  val exactTilesAreaSqM: Double
    get() = (exactPhysicalTilesNeeded * placedTileWidthMm * placedTileHeightMm) / 1_000_000.0

  val wasteMaterialPercentActual: Double
    get() {
      val neededArea = exactTilesAreaSqM
      return if (neededArea <= 0.0) 0.0
      else ((neededArea - roomAreaSqM).coerceAtLeast(0.0) / neededArea) * 100.0
    }
}

data class OptimizationBundle(
  val activePlan: LayoutPlan,
  val bestAutoPlan: LayoutPlan,
  val alternativePlans: List<LayoutPlan>,
)
