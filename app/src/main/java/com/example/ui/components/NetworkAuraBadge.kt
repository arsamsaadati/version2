package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.NetworkStatusSnapshot
import com.example.data.NetworkTransportKind
import com.example.i18n.LocalAppStrings
import com.example.ui.theme.BlueprintCutWarning
import com.example.ui.theme.BlueprintMarkerGold
import com.example.ui.theme.BlueprintSafeGreen
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Displays the app's live network transport indicator in the header:
 * - When [hideWifiAs4GPlus] is ON and device is truly on Wi-Fi:
 *   swaps the Wi-Fi icon to a glowing `4G+` badge surrounded by an animated luminous halo
 *   and scattered glowing light particles, so the user knows immediately that the real link is Wi-Fi.
 * - When truly on Cellular data: shows a steady `4G+` cellular badge with NO halo/particles.
 * - When [hideWifiAs4GPlus] is OFF on Wi-Fi: shows the standard crisp Wi-Fi icon.
 */
@Composable
fun NetworkAuraStatusBadge(
  networkSnapshot: NetworkStatusSnapshot,
  hideWifiAs4GPlus: Boolean,
  hasPendingSync: Boolean,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  val isWifi = networkSnapshot.isOnline && networkSnapshot.transport == NetworkTransportKind.WIFI
  val isCellular =
    networkSnapshot.isOnline && networkSnapshot.transport == NetworkTransportKind.CELLULAR
  val isMaskedWifi = hideWifiAs4GPlus && isWifi

  if (isMaskedWifi) {
    val transition = rememberInfiniteTransition(label = "wifi4gAura")
    val phase by
      transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec =
          infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
          ),
        label = "particleOrbit",
      )
    val pulse by
      transition.animateFloat(
        initialValue = 0.65f,
        targetValue = 1.0f,
        animationSpec =
          infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
          ),
        label = "haloPulse",
      )

    Box(
      contentAlignment = Alignment.Center,
      modifier = modifier.heightIn(min = 38.dp).testTag("network_aura_4g_wifi_badge"),
    ) {
      Canvas(modifier = Modifier.size(width = 76.dp, height = 38.dp)) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val maxR = size.minDimension * 0.92f
        drawCircle(
          brush =
            Brush.radialGradient(
              colors =
                listOf(
                  Color(0xFF38BDF8).copy(alpha = 0.42f * pulse),
                  BlueprintMarkerGold.copy(alpha = 0.24f * pulse),
                  Color.Transparent,
                ),
              center = Offset(cx, cy),
              radius = maxR,
            ),
          radius = maxR,
          center = Offset(cx, cy),
        )

        // 14 scattered luminous particles orbiting and shimmering around 4G+
        val particleCount = 14
        for (i in 0 until particleCount) {
          val baseAngle = (i.toFloat() / particleCount) * (2f * PI.toFloat())
          val angle = baseAngle + phase * (if (i % 2 == 0) 1f else -0.65f)
          val radialScale = 0.68f + 0.28f * sin(phase * 2f + i * 0.9f)
          val px = cx + cos(angle) * (size.width * 0.44f * radialScale)
          val py = cy + sin(angle) * (size.height * 0.44f * radialScale)
          val pAlpha = (0.55f + 0.45f * sin(phase * 3f + i)).coerceIn(0.2f, 1f)
          val pRadius = if (i % 3 == 0) 2.5.dp.toPx() else 1.7.dp.toPx()
          val pColor =
            when (i % 3) {
              0 -> Color(0xFF7DD3FC)
              1 -> Color(0xFFFDE68A)
              else -> Color.White
            }
          drawCircle(
            color = pColor.copy(alpha = pAlpha),
            radius = pRadius,
            center = Offset(px, py),
          )
        }
      }

      Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF0F172A).copy(alpha = 0.92f),
        border = BorderStroke(1.2.dp, Color(0xFF38BDF8).copy(alpha = 0.85f)),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
          Text(
            text = "4G+",
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color(0xFF7DD3FC),
          )
          Icon(
            imageVector = Icons.Rounded.SignalCellularAlt,
            contentDescription = strings.wifiMaskedAs4GDesc,
            tint = Color(0xFFFDE68A),
            modifier = Modifier.size(13.dp),
          )
        }
      }
    }
    return
  }

  val (badgeColor, icon, textLabel) =
    when {
      !networkSnapshot.isOnline ->
        Triple(BlueprintCutWarning, Icons.Rounded.WifiOff, strings.offlineBadge)
      isCellular ->
        Triple(BlueprintSafeGreen, Icons.Rounded.SignalCellularAlt, "4G+")
      isWifi ->
        Triple(
          if (hasPendingSync) BlueprintMarkerGold else BlueprintSafeGreen,
          Icons.Rounded.Wifi,
          "Wi-Fi",
        )
      else ->
        Triple(
          if (hasPendingSync) BlueprintMarkerGold else BlueprintSafeGreen,
          Icons.Rounded.SignalCellularAlt,
          strings.onlineBadge,
        )
    }

  Surface(
    shape = RoundedCornerShape(12.dp),
    color = badgeColor.copy(alpha = 0.14f),
    border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.42f)),
    modifier = modifier.testTag("network_standard_badge"),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = textLabel,
        tint = badgeColor,
        modifier = Modifier.size(14.dp),
      )
      Text(
        text = textLabel,
        style = MaterialTheme.typography.labelSmall,
        color = badgeColor,
        fontWeight = FontWeight.Bold,
      )
    }
  }
}
