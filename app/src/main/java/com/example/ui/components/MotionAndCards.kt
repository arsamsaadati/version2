package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.GoalMetricMode
import com.example.i18n.LocalAppStrings
import com.example.i18n.formatLiraAmount
import com.example.i18n.formatTomanFromLira
import com.example.ui.theme.BlueprintCutWarning
import com.example.ui.theme.BlueprintMarkerGold
import com.example.ui.theme.BlueprintSafeGreen
import com.example.ui.theme.NumericLabelStyle
import com.example.viewmodel.GoalPacingStatus
import com.example.viewmodel.TargetFundProgress
import kotlin.math.roundToInt

@Composable
fun ArchitecturalHeroCard(
  modifier: Modifier = Modifier,
  content: @Composable BoxScope.() -> Unit,
) {
  val primary = MaterialTheme.colorScheme.primary
  val secondary = MaterialTheme.colorScheme.secondary
  val gridTint = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.08f)
  val shimmerTint = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.10f)

  val infiniteTransition = rememberInfiniteTransition(label = "heroShimmer")
  val shimmerShift by
    infiniteTransition.animateFloat(
      initialValue = -0.35f,
      targetValue = 1.35f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 4800, easing = LinearEasing),
          repeatMode = RepeatMode.Restart,
        ),
      label = "shimmerOffset",
    )

  Card(
    shape = RoundedCornerShape(24.dp),
    elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
    modifier = modifier.fillMaxWidth(),
  ) {
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .background(
            Brush.linearGradient(
              colors = listOf(primary, primary.copy(alpha = 0.90f), secondary.copy(alpha = 0.72f))
            )
          )
          .drawBehind {
            val step = 34.dp.toPx()
            var x = 0f
            while (x < size.width) {
              drawLine(gridTint, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
              x += step
            }
            var y = 0f
            while (y < size.height) {
              drawLine(gridTint, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
              y += step
            }

            // Subtle architectural sheen sweep
            val center = size.width * shimmerShift
            val band = size.width * 0.42f
            drawRect(
              brush =
                Brush.linearGradient(
                  colors = listOf(Color.Transparent, shimmerTint, Color.Transparent),
                  start = Offset(center - band, 0f),
                  end = Offset(center + band, size.height),
                )
            )
          }
          .padding(18.dp),
      content = content,
    )
  }
}

@Composable
fun LivePulseDot(
  color: Color = BlueprintSafeGreen,
  modifier: Modifier = Modifier,
) {
  val infiniteTransition = rememberInfiniteTransition(label = "liveDot")
  val haloScale by
    infiniteTransition.animateFloat(
      initialValue = 0.8f,
      targetValue = 1.75f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 1400, easing = LinearEasing),
          repeatMode = RepeatMode.Restart,
        ),
      label = "haloScale",
    )
  val haloAlpha by
    infiniteTransition.animateFloat(
      initialValue = 0.55f,
      targetValue = 0f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 1400, easing = LinearEasing),
          repeatMode = RepeatMode.Restart,
        ),
      label = "haloAlpha",
    )

  Box(modifier = modifier.size(16.dp), contentAlignment = Alignment.Center) {
    Box(
      modifier =
        Modifier.size(10.dp)
          .graphicsLayer {
            scaleX = haloScale
            scaleY = haloScale
            alpha = haloAlpha
          }
          .clip(CircleShape)
          .background(color)
    )
    Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(color))
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TargetFundGoalCard(
  progress: TargetFundProgress,
  liraRate: Long,
  onSelectMetricMode: (GoalMetricMode) -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  val animMoney by
    animateFloatAsState(
      targetValue = progress.moneyProgress,
      animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow),
      label = "goalMoneyProgress",
    )
  val animTime by
    animateFloatAsState(
      targetValue = progress.timeProgress,
      animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow),
      label = "goalTimeProgress",
    )

  val (statusText, statusColor) =
    when (progress.pacingStatus) {
      GoalPacingStatus.REACHED -> strings.goalReachedLabel to BlueprintSafeGreen
      GoalPacingStatus.AHEAD -> strings.pacingAheadLabel to BlueprintSafeGreen
      GoalPacingStatus.ON_TRACK -> strings.pacingOnTrackLabel to BlueprintMarkerGold
      GoalPacingStatus.BEHIND -> strings.pacingBehindLabel to BlueprintCutWarning
    }

  val ringTrack = MaterialTheme.colorScheme.surfaceVariant
  val ringColor by animateColorAsState(targetValue = statusColor, label = "ringColor")
  val timeColor = MaterialTheme.colorScheme.secondary

  Card(
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.2.dp, statusColor.copy(alpha = 0.42f)),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    modifier = modifier.fillMaxWidth().testTag("target_fund_goal_card"),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      // Header + Pacing Badge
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
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = statusColor.copy(alpha = 0.14f),
            modifier = Modifier.size(34.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector =
                  if (progress.pacingStatus == GoalPacingStatus.REACHED) Icons.Rounded.EmojiEvents
                  else Icons.Rounded.TrackChanges,
                contentDescription = null,
                tint = statusColor,
                modifier = Modifier.size(19.dp),
              )
            }
          }
          Text(
            text = strings.targetFundTitle,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
        }

        Surface(
          shape = RoundedCornerShape(12.dp),
          color = statusColor.copy(alpha = 0.14f),
          border = BorderStroke(1.dp, statusColor.copy(alpha = 0.35f)),
        ) {
          Text(
            text = statusText,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = statusColor,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
          )
        }
      }

      // Main Ring + Progress Details
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(modifier = Modifier.size(92.dp), contentAlignment = Alignment.Center) {
          Canvas(modifier = Modifier.size(92.dp)) {
            val stroke = 9.dp.toPx()
            val arcSize = Size(size.width - stroke, size.height - stroke)
            val topLeft = Offset(stroke / 2f, stroke / 2f)
            drawArc(
              color = ringTrack,
              startAngle = -90f,
              sweepAngle = 360f,
              useCenter = false,
              topLeft = topLeft,
              size = arcSize,
              style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
            // Inner subtle time ring
            val innerInset = stroke + 6.dp.toPx()
            drawArc(
              color = timeColor.copy(alpha = 0.25f),
              startAngle = -90f,
              sweepAngle = 360f * animTime.coerceIn(0f, 1f),
              useCenter = false,
              topLeft = Offset(innerInset, innerInset),
              size = Size(size.width - innerInset * 2f, size.height - innerInset * 2f),
              style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round),
            )
            // Outer money arc
            drawArc(
              color = ringColor,
              startAngle = -90f,
              sweepAngle = 360f * animMoney.coerceIn(0f, 1f),
              useCenter = false,
              topLeft = topLeft,
              size = arcSize,
              style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
          }
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
              text = "${(animMoney * 100f).roundToInt()}%",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.ExtraBold,
              color = ringColor,
            )
          }
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text =
              "${formatLiraAmount(progress.currentLira)} / ${formatLiraAmount(progress.goalLira)} ${strings.liraUnit}",
            style = NumericLabelStyle,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text =
              "${strings.remainingToGoalLabel}: ${formatLiraAmount(progress.remainingLira)} ${strings.liraUnit} (≈ ${formatTomanFromLira(progress.remainingLira, liraRate)} ${strings.tomanUnit})",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
          )
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Schedule,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.secondary,
              modifier = Modifier.size(15.dp),
            )
            Text(
              text =
                if (progress.totalWorkDaysForGoal > 0) {
                  "${strings.totalRequiredWorkDaysLabel}: ${progress.totalWorkDaysForGoal} ${strings.workedDaysUnit} (${progress.workedDaysInCycle}✓ • ${progress.offDaysInCycle}✕)"
                } else {
                  "${strings.daysRemainingLabel}: ${progress.daysRemaining} ${strings.dayUnit}"
                },
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      // Dual Animated Comparison Bars: Fund vs Work Days Completed
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        GoalComparisonBar(
          label = "${strings.targetFundTitle} (${(animMoney * 100f).roundToInt()}%)",
          fraction = animMoney,
          color = ringColor,
        )
        val workDayFraction =
          if (progress.totalWorkDaysForGoal > 0) {
            (progress.workedDaysInCycle.toFloat() / progress.totalWorkDaysForGoal.toFloat()).coerceIn(0f, 1f)
          } else {
            animTime
          }
        GoalComparisonBar(
          label =
            if (progress.totalWorkDaysForGoal > 0) {
              "${strings.loggedWorkSummaryLabel}: ${progress.workedDaysInCycle}/${progress.totalWorkDaysForGoal} ${strings.workedDaysUnit} • ${progress.offDaysInCycle} ${strings.offDaysUnit}"
            } else {
              "${strings.daysElapsedLabel} (${progress.daysElapsed}/${progress.cycleDays} ${strings.dayUnit})"
            },
          fraction = workDayFraction,
          color = timeColor,
        )
      }

      // Required Remaining Work Days (Goal ÷ Daily Wage) & Projected End Date Pills
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
          modifier = Modifier.weight(1f),
        ) {
          Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.TrendingUp,
                contentDescription = null,
                tint = statusColor,
                modifier = Modifier.size(14.dp),
              )
              Text(
                text = strings.estimatedWorkDaysNeededLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Text(
              text = "${progress.estimatedWorkDaysLeft} ${strings.workedDaysUnit}",
              style = NumericLabelStyle,
              fontWeight = FontWeight.Bold,
              color = statusColor,
            )
            Text(
              text =
                "${formatLiraAmount(progress.dailyWageLira)} ${strings.liraUnit}/${strings.dayUnit}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }

        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
          modifier = Modifier.weight(1f),
        ) {
          Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = strings.projectedFinishDateLabel,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = com.example.util.JalaliCalendar.fromIsoString(progress.endDateIso).jalaliStr,
              style = NumericLabelStyle,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.secondary,
            )
            Text(
              text =
                "${strings.daysRemainingLabel}: ${progress.daysRemaining} ${strings.dayUnit} (${progress.offDaysInCycle} ${strings.offDaysUnit})",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      // Metric Mode Chips (Net Balance | Earned | Received)
      FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(
          GoalMetricMode.BALANCE to strings.goalMetricBalance,
          GoalMetricMode.EARNED to strings.goalMetricEarned,
          GoalMetricMode.RECEIVED to strings.goalMetricReceived,
        ).forEach { (mode, label) ->
          FilterChip(
            selected = progress.metricMode == mode,
            onClick = { onSelectMetricMode(mode) },
            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
          )
        }
      }
    }
  }
}

@Composable
private fun GoalComparisonBar(
  label: String,
  fraction: Float,
  color: Color,
) {
  Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .height(7.dp)
          .clip(RoundedCornerShape(4.dp))
          .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
      Box(
        modifier =
          Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f))
            .height(7.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(color)
      )
    }
  }
}

@Composable
fun SyncStatusPill(
  isOnline: Boolean,
  hasPendingSync: Boolean,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  val targetColor =
    when {
      !isOnline -> BlueprintCutWarning
      hasPendingSync -> BlueprintMarkerGold
      else -> BlueprintSafeGreen
    }
  val bgColor by animateColorAsState(targetValue = targetColor.copy(alpha = 0.16f), label = "syncBg")
  val contentColor by animateColorAsState(targetValue = targetColor, label = "syncFg")

  val (icon, label) =
    when {
      !isOnline -> Icons.Rounded.CloudOff to strings.statusOfflineSaved
      hasPendingSync -> Icons.Rounded.CloudUpload to strings.statusPendingSync
      else -> Icons.Rounded.CloudDone to strings.statusOnlineSynced
    }

  Surface(
    shape = RoundedCornerShape(20.dp),
    color = bgColor,
    border = BorderStroke(1.dp, contentColor.copy(alpha = 0.4f)),
    modifier = modifier,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = contentColor,
        modifier = Modifier.size(15.dp),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = contentColor,
      )
    }
  }
}

@Composable
fun StaggeredReveal(
  delayMillis: Int = 0,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  var visible by remember { mutableStateOf(false) }
  LaunchedEffect(Unit) { visible = true }

  AnimatedVisibility(
    visible = visible,
    enter =
      fadeIn(animationSpec = tween(durationMillis = 260, delayMillis = delayMillis)) +
        slideInVertically(
          animationSpec =
            spring(
              dampingRatio = Spring.DampingRatioLowBouncy,
              stiffness = Spring.StiffnessMediumLow,
            ),
          initialOffsetY = { it / 8 },
        ),
    modifier = modifier,
  ) {
    content()
  }
}

@Composable
fun AnimatedNumericDouble(
  targetValue: Double,
  formatter: (Double) -> String,
  style: androidx.compose.ui.text.TextStyle,
  color: Color,
  modifier: Modifier = Modifier,
) {
  val animated by
    animateFloatAsState(
      targetValue = targetValue.toFloat(),
      animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
      label = "numAnim",
    )
  Text(
    text = formatter(animated.toDouble()),
    style = style,
    color = color,
    modifier = modifier,
  )
}

fun Modifier.softElevationScale(pressed: Boolean): Modifier = this.graphicsLayer {
  val s = if (pressed) 0.98f else 1f
  scaleX = s
  scaleY = s
}
