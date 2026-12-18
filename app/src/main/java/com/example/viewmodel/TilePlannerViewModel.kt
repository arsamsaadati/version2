package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.engine.TileLayoutEngine
import com.example.model.AxisAlignment
import com.example.model.LayingPattern
import com.example.model.LayoutPlan
import com.example.model.LengthUnit
import com.example.model.OptimizationBundle
import com.example.model.OrientationMode
import com.example.model.PlacedTile
import com.example.model.StartStrategyMode
import com.example.model.TileFinishPreset
import com.example.model.TileProjectInput
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class MainTab(val titleFa: String) {
  SETUP("ابعاد و تنظیمات"),
  BLUEPRINT("دموی نقشه"),
  SUMMARY("گزارش و برش"),
}

data class TilePlannerUiState(
  val activeTab: MainTab = MainTab.SETUP,
  val roomUnit: LengthUnit = LengthUnit.CENTIMETERS,
  val roomLengthText: String = "420",
  val roomWidthText: String = "340",
  val tileLengthText: String = "60",
  val tileWidthText: String = "60",
  val groutText: String = "3",
  val roomLengthError: String? = null,
  val roomWidthError: String? = null,
  val tileLengthError: String? = null,
  val tileWidthError: String? = null,
  val groutError: String? = null,
  val projectInput: TileProjectInput = TileProjectInput(),
  val optimization: OptimizationBundle = TileLayoutEngine.optimize(TileProjectInput()),
  val finishPreset: TileFinishPreset = TileFinishPreset.TRAVERTINE_CREAM,
  val showDimensionsOnCanvas: Boolean = true,
  val showCutSizesOnCanvas: Boolean = true,
  val showStartGuideOnCanvas: Boolean = true,
  val selectedTile: PlacedTile? = null,
  val isPlayingSequence: Boolean = false,
  val visibleTileCount: Int = Int.MAX_VALUE,
)

class TilePlannerViewModel : ViewModel() {

  private val _uiState = MutableStateFlow(TilePlannerUiState())
  val uiState: StateFlow<TilePlannerUiState> = _uiState.asStateFlow()

  private var playbackJob: Job? = null

  fun selectTab(tab: MainTab) {
    _uiState.update { it.copy(activeTab = tab) }
  }

  fun setRoomUnit(unit: LengthUnit) {
    val current = _uiState.value
    if (current.roomUnit == unit) return

    val factorFromMm = if (unit == LengthUnit.METERS) 1000.0 else 10.0
    val lenStr = formatDimension(current.projectInput.roomLengthMm / factorFromMm)
    val widStr = formatDimension(current.projectInput.roomWidthMm / factorFromMm)

    _uiState.update {
      it.copy(
        roomUnit = unit,
        roomLengthText = lenStr,
        roomWidthText = widStr,
        roomLengthError = null,
        roomWidthError = null,
      )
    }
  }

  fun updateRoomLength(raw: String) {
    val normalized = normalizeDigits(raw)
    val parsed = normalized.toDoubleOrNull()
    val unit = _uiState.value.roomUnit
    val mm = if (parsed != null) parsed * (if (unit == LengthUnit.METERS) 1000.0 else 10.0) else null
    val error =
      when {
        normalized.isBlank() -> "طول را وارد کنید"
        mm == null -> "عدد معتبر وارد کنید"
        mm < 100.0 -> "حداقل ۱۰ سانتی‌متر"
        mm > 100_000.0 -> "حداکثر ۱۰۰ متر"
        else -> null
      }

    _uiState.update { state ->
      val updatedInput =
        if (error == null && mm != null) state.projectInput.copy(roomLengthMm = mm)
        else state.projectInput
      recomputeState(
        state.copy(
          roomLengthText = raw,
          roomLengthError = error,
          projectInput = updatedInput,
        ),
        recalculate = error == null,
      )
    }
  }

  fun updateRoomWidth(raw: String) {
    val normalized = normalizeDigits(raw)
    val parsed = normalized.toDoubleOrNull()
    val unit = _uiState.value.roomUnit
    val mm = if (parsed != null) parsed * (if (unit == LengthUnit.METERS) 1000.0 else 10.0) else null
    val error =
      when {
        normalized.isBlank() -> "عرض را وارد کنید"
        mm == null -> "عدد معتبر وارد کنید"
        mm < 100.0 -> "حداقل ۱۰ سانتی‌متر"
        mm > 100_000.0 -> "حداکثر ۱۰۰ متر"
        else -> null
      }

    _uiState.update { state ->
      val updatedInput =
        if (error == null && mm != null) state.projectInput.copy(roomWidthMm = mm)
        else state.projectInput
      recomputeState(
        state.copy(
          roomWidthText = raw,
          roomWidthError = error,
          projectInput = updatedInput,
        ),
        recalculate = error == null,
      )
    }
  }

  fun applyRoomPreset(lengthCm: Double, widthCm: Double) {
    val unit = _uiState.value.roomUnit
    val divisor = if (unit == LengthUnit.METERS) 100.0 else 1.0
    _uiState.update { state ->
      val updatedInput =
        state.projectInput.copy(roomLengthMm = lengthCm * 10.0, roomWidthMm = widthCm * 10.0)
      recomputeState(
        state.copy(
          roomLengthText = formatDimension(lengthCm / divisor),
          roomWidthText = formatDimension(widthCm / divisor),
          roomLengthError = null,
          roomWidthError = null,
          projectInput = updatedInput,
        ),
        recalculate = true,
      )
    }
  }

  fun updateTileLength(raw: String) {
    val normalized = normalizeDigits(raw)
    val cm = normalized.toDoubleOrNull()
    val mm = cm?.times(10.0)
    val error =
      when {
        normalized.isBlank() -> "طول موزائیک را وارد کنید"
        mm == null -> "عدد معتبر وارد کنید"
        mm < 20.0 -> "حداقل ۲ سانتی‌متر"
        mm > 5000.0 -> "حداکثر ۵۰۰ سانتی‌متر"
        else -> null
      }

    _uiState.update { state ->
      val updatedInput =
        if (error == null && mm != null) state.projectInput.copy(tileLengthMm = mm)
        else state.projectInput
      recomputeState(
        state.copy(
          tileLengthText = raw,
          tileLengthError = error,
          projectInput = updatedInput,
        ),
        recalculate = error == null,
      )
    }
  }

  fun updateTileWidth(raw: String) {
    val normalized = normalizeDigits(raw)
    val cm = normalized.toDoubleOrNull()
    val mm = cm?.times(10.0)
    val error =
      when {
        normalized.isBlank() -> "عرض موزائیک را وارد کنید"
        mm == null -> "عدد معتبر وارد کنید"
        mm < 20.0 -> "حداقل ۲ سانتی‌متر"
        mm > 5000.0 -> "حداکثر ۵۰۰ سانتی‌متر"
        else -> null
      }

    _uiState.update { state ->
      val updatedInput =
        if (error == null && mm != null) state.projectInput.copy(tileWidthMm = mm)
        else state.projectInput
      recomputeState(
        state.copy(
          tileWidthText = raw,
          tileWidthError = error,
          projectInput = updatedInput,
        ),
        recalculate = error == null,
      )
    }
  }

  fun applyTilePreset(lengthCm: Double, widthCm: Double) {
    _uiState.update { state ->
      val updatedInput =
        state.projectInput.copy(tileLengthMm = lengthCm * 10.0, tileWidthMm = widthCm * 10.0)
      recomputeState(
        state.copy(
          tileLengthText = formatDimension(lengthCm),
          tileWidthText = formatDimension(widthCm),
          tileLengthError = null,
          tileWidthError = null,
          projectInput = updatedInput,
        ),
        recalculate = true,
      )
    }
  }

  fun updateGrout(raw: String) {
    val normalized = normalizeDigits(raw)
    val mm = normalized.toDoubleOrNull()
    val error =
      when {
        normalized.isBlank() -> "فاصله بند را وارد کنید (۰ برای بدون بند)"
        mm == null -> "عدد معتبر وارد کنید"
        mm < 0.0 -> "منفی مجاز نیست"
        mm > 50.0 -> "حداکثر ۵۰ میلی‌متر"
        else -> null
      }

    _uiState.update { state ->
      val updatedInput =
        if (error == null && mm != null) state.projectInput.copy(groutMm = mm)
        else state.projectInput
      recomputeState(
        state.copy(
          groutText = raw,
          groutError = error,
          projectInput = updatedInput,
        ),
        recalculate = error == null,
      )
    }
  }

  fun applyGroutPreset(groutMm: Double) {
    _uiState.update { state ->
      val updatedInput = state.projectInput.copy(groutMm = groutMm)
      recomputeState(
        state.copy(
          groutText = formatDimension(groutMm),
          groutError = null,
          projectInput = updatedInput,
        ),
        recalculate = true,
      )
    }
  }

  fun setPattern(pattern: LayingPattern) {
    _uiState.update { state ->
      recomputeState(
        state.copy(projectInput = state.projectInput.copy(pattern = pattern)),
        recalculate = true,
      )
    }
  }

  fun setOrientationMode(mode: OrientationMode) {
    _uiState.update { state ->
      recomputeState(
        state.copy(projectInput = state.projectInput.copy(orientationMode = mode)),
        recalculate = true,
      )
    }
  }

  fun setStartStrategyMode(mode: StartStrategyMode) {
    _uiState.update { state ->
      recomputeState(
        state.copy(projectInput = state.projectInput.copy(startStrategyMode = mode)),
        recalculate = true,
      )
    }
  }

  fun applyAlternativePlan(plan: LayoutPlan) {
    val startMode =
      when {
        plan.alignmentX == AxisAlignment.NEAR_EDGE && plan.alignmentY == AxisAlignment.NEAR_EDGE ->
          StartStrategyMode.CORNER_BOTTOM_LEFT
        plan.alignmentX == AxisAlignment.FAR_EDGE && plan.alignmentY == AxisAlignment.NEAR_EDGE ->
          StartStrategyMode.CORNER_BOTTOM_RIGHT
        plan.alignmentX == AxisAlignment.NEAR_EDGE && plan.alignmentY == AxisAlignment.FAR_EDGE ->
          StartStrategyMode.CORNER_TOP_LEFT
        plan.alignmentX == AxisAlignment.FAR_EDGE && plan.alignmentY == AxisAlignment.FAR_EDGE ->
          StartStrategyMode.CORNER_TOP_RIGHT
        else -> StartStrategyMode.CENTER_SYMMETRIC
      }
    val orientMode =
      if (plan.isRotated90) OrientationMode.ROTATED_90 else OrientationMode.HORIZONTAL

    _uiState.update { state ->
      recomputeState(
        state.copy(
          projectInput =
            state.projectInput.copy(
              orientationMode = orientMode,
              startStrategyMode = startMode,
            )
        ),
        recalculate = true,
      )
    }
  }

  fun setWastePercent(percent: Int) {
    _uiState.update { state ->
      recomputeState(
        state.copy(projectInput = state.projectInput.copy(wastePercent = percent)),
        recalculate = true,
      )
    }
  }

  fun setFinishPreset(preset: TileFinishPreset) {
    _uiState.update { it.copy(finishPreset = preset) }
  }

  fun toggleShowDimensions() {
    _uiState.update { it.copy(showDimensionsOnCanvas = !it.showDimensionsOnCanvas) }
  }

  fun toggleShowCutSizes() {
    _uiState.update { it.copy(showCutSizesOnCanvas = !it.showCutSizesOnCanvas) }
  }

  fun toggleShowStartGuide() {
    _uiState.update { it.copy(showStartGuideOnCanvas = !it.showStartGuideOnCanvas) }
  }

  fun selectTile(tile: PlacedTile?) {
    _uiState.update { it.copy(selectedTile = tile) }
  }

  fun setVisibleTileCount(count: Int) {
    stopPlayback()
    _uiState.update { it.copy(visibleTileCount = count) }
  }

  fun togglePlaySequence() {
    if (_uiState.value.isPlayingSequence) {
      stopPlayback()
      return
    }
    val total = _uiState.value.optimization.activePlan.tiles.size
    if (total == 0) return

    playbackJob?.cancel()
    _uiState.update {
      val startAt = if (it.visibleTileCount >= total) 1 else it.visibleTileCount.coerceAtLeast(1)
      it.copy(isPlayingSequence = true, visibleTileCount = startAt, selectedTile = null)
    }

    playbackJob =
      viewModelScope.launch {
        val delayMs =
          when {
            total <= 30 -> 140L
            total <= 100 -> 65L
            total <= 250 -> 30L
            else -> 16L
          }
        val step = if (total > 300) (total / 180).coerceAtLeast(1) else 1
        while (_uiState.value.visibleTileCount < total) {
          delay(delayMs)
          _uiState.update { st ->
            val next = (st.visibleTileCount + step).coerceAtMost(total)
            st.copy(
              visibleTileCount = next,
              isPlayingSequence = next < total,
            )
          }
        }
        _uiState.update { it.copy(isPlayingSequence = false, visibleTileCount = Int.MAX_VALUE) }
      }
  }

  fun showAllTiles() {
    stopPlayback()
    _uiState.update { it.copy(visibleTileCount = Int.MAX_VALUE) }
  }

  private fun stopPlayback() {
    playbackJob?.cancel()
    playbackJob = null
    _uiState.update { it.copy(isPlayingSequence = false) }
  }

  private fun recomputeState(state: TilePlannerUiState, recalculate: Boolean): TilePlannerUiState {
    if (!recalculate) return state
    stopPlayback()
    val bundle = TileLayoutEngine.optimize(state.projectInput)
    return state.copy(
      optimization = bundle,
      selectedTile = null,
      visibleTileCount = Int.MAX_VALUE,
    )
  }

  private fun normalizeDigits(input: String): String {
    val sb = StringBuilder(input.length)
    for (ch in input) {
      when (ch) {
        in '۰'..'۹' -> sb.append(('0'.code + (ch.code - '۰'.code)).toChar())
        in '٠'..'٩' -> sb.append(('0'.code + (ch.code - '٠'.code)).toChar())
        '٫', ',' -> sb.append('.')
        else -> sb.append(ch)
      }
    }
    return sb.toString().trim()
  }

  private fun formatDimension(value: Double): String {
    val rounded = kotlin.math.round(value * 100.0) / 100.0
    return if (kotlin.math.abs(rounded - rounded.toLong()) < 0.005) {
      rounded.toLong().toString()
    } else {
      String.format(java.util.Locale.US, "%.2f", rounded).trimEnd('0').trimEnd('.')
    }
  }
}
