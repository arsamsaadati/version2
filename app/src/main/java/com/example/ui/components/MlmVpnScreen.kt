package com.example.ui.components

import android.app.Activity
import android.content.Intent
import android.net.VpnService
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.SettingsEthernet
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VpnKey
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.MlmVpnProfile
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.mlmvpn.MlmConfigParser
import com.example.mlmvpn.MlmEngineType
import com.example.mlmvpn.MlmSplitMode
import com.example.ui.theme.BlueprintCutWarning
import com.example.ui.theme.BlueprintMarkerGold
import com.example.ui.theme.BlueprintSafeGreen
import com.example.ui.theme.NumericLabelStyle
import com.example.viewmodel.MlmVpnUiState
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MlmVpnScreen(
  uiState: MlmVpnUiState,
  onSelectEngine: (MlmEngineType) -> Unit,
  onSelectSplitMode: (MlmSplitMode) -> Unit,
  onSelectProfile: (String) -> Unit,
  onStartVpn: () -> Unit,
  onStopVpn: () -> Unit,
  onImportConfigsText: (String) -> Unit,
  onSaveManualProfile: (String, String, String, Int, String, MlmEngineType) -> Unit,
  onDeleteProfile: (String) -> Unit,
  onSyncSubscription: (String) -> Unit,
  onSyncStudio: (String, String) -> Unit,
  onScanNodes: () -> Unit,
  onSaveCustomBypass: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  val isTr = strings.language == AppLanguage.TURKISH
  val context = LocalContext.current
  val clipboard = LocalClipboardManager.current

  var subTab by remember { mutableIntStateOf(0) }
  var showAddNodeDialog by remember { mutableStateOf(false) }
  var showExportJsonDialog by remember { mutableStateOf(false) }

  val vpnConsentLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
      if (res.resultCode == Activity.RESULT_OK) {
        onStartVpn()
      }
    }

  val requestOrToggleVpn = {
    if (uiState.vpnStats.isRunning) {
      onStopVpn()
    } else {
      val prepIntent = VpnService.prepare(context)
      if (prepIntent != null) {
        vpnConsentLauncher.launch(prepIntent)
      } else {
        onStartVpn()
      }
    }
  }

  Column(modifier = modifier.fillMaxSize().testTag("mlm_vpn_screen")) {
    // 4 Sub-tabs modeled cleanly on MLM VPN Android
    SingleChoiceSegmentedButtonRow(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
      val tabs =
        listOf(
          strings.vpnTabConnectLabel,
          strings.vpnTabNodesLabel,
          strings.vpnTabConfigStudioLabel,
          strings.vpnTabServerStudioLabel,
        )
      tabs.forEachIndexed { idx, label ->
        SegmentedButton(
          selected = subTab == idx,
          onClick = { subTab = idx },
          shape = SegmentedButtonDefaults.itemShape(index = idx, count = tabs.size),
          modifier = Modifier.testTag("mlm_vpn_subtab_$idx"),
        ) {
          Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
        }
      }
    }

    if (uiState.statusMessage != null) {
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = BlueprintSafeGreen.copy(alpha = 0.14f),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp),
      ) {
        Text(
          text = uiState.statusMessage,
          style = MaterialTheme.typography.bodySmall,
          color = BlueprintSafeGreen,
          modifier = Modifier.padding(10.dp),
        )
      }
    }

    when (subTab) {
      0 ->
        MlmConnectTab(
          uiState = uiState,
          isTr = isTr,
          onToggleConnect = requestOrToggleVpn,
          onSelectEngine = onSelectEngine,
          onSelectSplitMode = onSelectSplitMode,
        )
      1 ->
        MlmNodesScannerTab(
          uiState = uiState,
          onSelectProfile = onSelectProfile,
          onScanNodes = onScanNodes,
          onDeleteProfile = onDeleteProfile,
          onAddNodeClick = { showAddNodeDialog = true },
        )
      2 ->
        MlmConfigStudioTab(
          uiState = uiState,
          onImportConfigsText = onImportConfigsText,
          onSyncSubscription = onSyncSubscription,
          onCopySelectedUri = {
            uiState.selectedProfile?.let { prof ->
              val uri = MlmConfigParser.buildShareableUri(prof, uiState.activeEngine)
              clipboard.setText(AnnotatedString(uri))
            }
          },
          onOpenJsonPreview = { showExportJsonDialog = true },
        )
      3 ->
        MlmServerStudioTab(
          uiState = uiState,
          onSyncStudio = onSyncStudio,
          onSaveCustomBypass = onSaveCustomBypass,
          onOpenAndroidVpnSettings = {
            context.startActivity(
              Intent(Settings.ACTION_VPN_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
          },
        )
    }
  }

  if (showAddNodeDialog) {
    AddMlmNodeDialog(
      defaultEngine = uiState.activeEngine,
      onDismiss = { showAddNodeDialog = false },
      onSave = { name, proto, host, port, sni, engine ->
        onSaveManualProfile(name, proto, host, port, sni, engine)
        showAddNodeDialog = false
      },
    )
  }

  if (showExportJsonDialog) {
    val selected = uiState.selectedProfile ?: MlmVpnProfile(name = "MLM Edge", host = "edge.example.com", port = 443)
    val customDomains = uiState.customBypassDomainsCsv.split(',').map { it.trim() }.filter { it.isNotEmpty() }
    val jsonPreview =
      remember(selected, uiState.activeEngine, uiState.splitMode, uiState.customBypassDomainsCsv) {
        MlmConfigParser.buildCustomJsonConfig(selected, uiState.activeEngine, uiState.splitMode, customDomains)
      }
    AlertDialog(
      onDismissRequest = { showExportJsonDialog = false },
      title = { Text(strings.vpnExportJsonTitle) },
      text = {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = jsonPreview,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(12.dp),
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            clipboard.setText(AnnotatedString(jsonPreview))
            showExportJsonDialog = false
          }
        ) {
          Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text(strings.vpnCopyBtn)
        }
      },
      dismissButton = {
        TextButton(onClick = { showExportJsonDialog = false }) { Text(strings.cancelLabel) }
      },
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MlmConnectTab(
  uiState: MlmVpnUiState,
  isTr: Boolean,
  onToggleConnect: () -> Unit,
  onSelectEngine: (MlmEngineType) -> Unit,
  onSelectSplitMode: (MlmSplitMode) -> Unit,
) {
  val strings = LocalAppStrings.current
  val stats = uiState.vpnStats
  val isConnected = stats.isRunning
  val orbColor by animateColorAsState(
    targetValue = if (isConnected) BlueprintSafeGreen else MaterialTheme.colorScheme.primary,
    label = "mlmOrbColor",
  )

  val infinite = rememberInfiniteTransition(label = "mlmOrbAnim")
  val ringPulse by
    infinite.animateFloat(
      initialValue = 0.85f,
      targetValue = 1.15f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(1600, easing = LinearEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "ringScale",
    )

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // 1. Hero MLM Connect Orb
    item {
      Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.2.dp, orbColor.copy(alpha = 0.38f)),
        modifier = Modifier.fillMaxWidth().testTag("mlm_vpn_connect_hero"),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(20.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Box(contentAlignment = Alignment.Center, modifier = Modifier.size(144.dp)) {
            Canvas(modifier = Modifier.fillMaxSize()) {
              val r = (size.minDimension / 2f) * (if (isConnected) ringPulse * 0.88f else 0.82f)
              drawCircle(
                brush =
                  Brush.radialGradient(
                    colors = listOf(orbColor.copy(alpha = 0.25f), Color.Transparent),
                  ),
                radius = r,
              )
              drawCircle(
                color = orbColor.copy(alpha = if (isConnected) 0.7f else 0.32f),
                radius = size.minDimension * 0.42f,
                style = Stroke(width = 3.dp.toPx()),
              )
            }
            Surface(
              onClick = onToggleConnect,
              shape = CircleShape,
              color = orbColor,
              shadowElevation = 6.dp,
              modifier = Modifier.size(98.dp).testTag("mlm_vpn_power_orb"),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Rounded.PowerSettingsNew,
                  contentDescription = if (isConnected) strings.vpnDisconnectBtn else strings.vpnConnectBtn,
                  tint = Color.White,
                  modifier = Modifier.size(44.dp),
                )
              }
            }
          }

          Text(
            text =
              if (isConnected) "${strings.vpnConnectedTitle} • ${uiState.activeEngine.displayName}"
              else "${strings.vpnDisconnectedTitle} • ${uiState.activeEngine.displayName}",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = if (isConnected) BlueprintSafeGreen else MaterialTheme.colorScheme.onSurface,
          )

          Text(
            text =
              uiState.selectedProfile?.let { "${it.name} (${it.host}:${it.port})" }
                ?: strings.vpnDefaultProfileHint,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MlmStatChip(
              label = strings.vpnIrDirectCountLabel,
              value = "${stats.iranDirectCount}",
              accent = BlueprintSafeGreen,
              modifier = Modifier.weight(1f),
            )
            MlmStatChip(
              label = strings.vpnGlobalRoutedCountLabel,
              value = "${stats.globalProxiedCount}",
              accent = MaterialTheme.colorScheme.primary,
              modifier = Modifier.weight(1f),
            )
            MlmStatChip(
              label = strings.vpnTrafficLabel,
              value = formatBytesCompact(stats.txBytes + stats.rxBytes),
              accent = BlueprintMarkerGold,
              modifier = Modifier.weight(1f),
            )
          }

          if (stats.lastRoutedHost.isNotBlank()) {
            Text(
              text = "${strings.vpnLastDecisionLabel}: ${stats.lastRoutedHost} (${stats.lastDecisionLabel})",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          if (!stats.lastError.isNullOrBlank()) {
            Text(
              text = stats.lastError,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.error,
            )
          }
        }
      }
    }

    // 2. Routing Mode Selector
    item {
      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.24f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(Icons.Outlined.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(strings.vpnSplitModeTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
          }
          SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            val splitOpts =
              listOf(
                MlmSplitMode.AUTO_GEO to strings.vpnSplitAutoGeoLabel,
                MlmSplitMode.GLOBAL_ALL to strings.vpnSplitGlobalLabel,
                MlmSplitMode.IRAN_BYPASS to strings.vpnSplitIranBypassLabel,
              )
            splitOpts.forEachIndexed { idx, (mode, label) ->
              SegmentedButton(
                selected = uiState.splitMode == mode,
                onClick = { onSelectSplitMode(mode) },
                shape = SegmentedButtonDefaults.itemShape(index = idx, count = splitOpts.size),
                modifier = Modifier.testTag("mlm_split_${mode.code}"),
              ) {
                Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
              }
            }
          }
        }
      }
    }

    // 3. MLM Engines Matrix (MAE, FLUX, Aether MASQUE, Xray Reality, WireGuard, Psiphon)
    item {
      Text(
        text = strings.vpnEnginesTitle,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
      )
    }

    items(MlmEngineType.entries, key = { it.code }) { engine ->
      val selected = uiState.activeEngine == engine
      Surface(
        onClick = { onSelectEngine(engine) },
        shape = RoundedCornerShape(16.dp),
        color =
          if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
          else MaterialTheme.colorScheme.surface,
        border =
          BorderStroke(
            width = if (selected) 1.6.dp else 1.dp,
            color =
              if (selected) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
          ),
        modifier = Modifier.fillMaxWidth().testTag("mlm_engine_${engine.code}"),
      ) {
        Row(
          modifier = Modifier.padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Outlined.Speed,
            contentDescription = engine.displayName,
            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
              Text(engine.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
              Surface(
                shape = RoundedCornerShape(6.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
              ) {
                Text(
                  text = "${engine.defaultProtocol}:${engine.defaultPort}",
                  style = MaterialTheme.typography.labelSmall,
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
              }
            }
            Text(
              text = if (isTr) engine.subtitleTr else engine.subtitleFa,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun MlmNodesScannerTab(
  uiState: MlmVpnUiState,
  onSelectProfile: (String) -> Unit,
  onScanNodes: () -> Unit,
  onDeleteProfile: (String) -> Unit,
  onAddNodeClick: () -> Unit,
) {
  val strings = LocalAppStrings.current
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
          onClick = onScanNodes,
          enabled = !uiState.isScanningNodes && uiState.profiles.isNotEmpty(),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.weight(1f).height(48.dp).testTag("mlm_scan_nodes_btn"),
        ) {
          if (uiState.isScanningNodes) {
            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
            Spacer(Modifier.width(6.dp))
            Text("${uiState.lastScannedCount}/${uiState.profiles.size}", style = MaterialTheme.typography.labelSmall)
          } else {
            Icon(Icons.Rounded.Radar, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(strings.vpnScanPingBtn, style = MaterialTheme.typography.labelSmall)
          }
        }
        OutlinedButton(
          onClick = onAddNodeClick,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.weight(1f).height(48.dp).testTag("mlm_add_node_btn"),
        ) {
          Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(4.dp))
          Text(strings.vpnAddCustomNodeBtn, style = MaterialTheme.typography.labelSmall)
        }
      }
    }

    if (uiState.profiles.isEmpty()) {
      item {
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = strings.vpnNoNodesText,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp),
          )
        }
      }
    }

    items(uiState.profiles, key = { it.id }) { prof ->
      val selected = uiState.selectedProfile?.id == prof.id
      val pingColor =
        when {
          !prof.isHealthy && prof.latencyMs < 0 -> MaterialTheme.colorScheme.onSurfaceVariant
          prof.isHealthy && prof.latencyMs <= 180L -> BlueprintSafeGreen
          prof.isHealthy -> BlueprintMarkerGold
          else -> BlueprintCutWarning
        }

      Surface(
        onClick = { onSelectProfile(prof.id) },
        shape = RoundedCornerShape(14.dp),
        color =
          if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
          else MaterialTheme.colorScheme.surface,
        border =
          BorderStroke(
            if (selected) 1.6.dp else 1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
          ),
        modifier = Modifier.fillMaxWidth().testTag("mlm_node_${prof.id}"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Outlined.Dns,
            contentDescription = prof.name,
            tint = if (selected) MaterialTheme.colorScheme.primary else pingColor,
          )
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = prof.name,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "${prof.protocol} • ${prof.host}:${prof.port} • ${prof.country}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = pingColor.copy(alpha = 0.14f),
          ) {
            Text(
              text =
                if (prof.latencyMs > 0L) "${prof.latencyMs}ms"
                else if (prof.isHealthy) "OK"
                else "—",
              style = NumericLabelStyle,
              color = pingColor,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
          }
          IconButton(onClick = { onDeleteProfile(prof.id) }) {
            Icon(
              Icons.Outlined.DeleteOutline,
              contentDescription = strings.deleteLabel,
              tint = MaterialTheme.colorScheme.error,
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun MlmConfigStudioTab(
  uiState: MlmVpnUiState,
  onImportConfigsText: (String) -> Unit,
  onSyncSubscription: (String) -> Unit,
  onCopySelectedUri: () -> Unit,
  onOpenJsonPreview: () -> Unit,
) {
  val strings = LocalAppStrings.current
  var subUrl by remember(uiState.subscriptionUrl) { mutableStateOf(uiState.subscriptionUrl) }
  var rawUriInput by remember { mutableStateOf("") }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // 1. Subscription Sync + Usage Bar
    item {
      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Outlined.CloudSync, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(strings.vpnSubscriptionTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
          }
          OutlinedTextField(
            value = subUrl,
            onValueChange = { subUrl = it },
            label = { Text(strings.vpnSubUrlHint) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().testTag("mlm_sub_url_input"),
          )
          uiState.subscriptionUsage?.let { usage ->
            if (usage.totalBytes > 0L) {
              LinearProgressIndicator(
                progress = { usage.usageFraction },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
              )
              Text(
                text = "${formatBytesCompact(usage.usedBytes)} / ${formatBytesCompact(usage.totalBytes)}",
                style = NumericLabelStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          Button(
            onClick = { onSyncSubscription(subUrl) },
            enabled = subUrl.isNotBlank() && !uiState.isSyncingSubOrStudio,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("mlm_sub_sync_btn"),
          ) {
            if (uiState.isSyncingSubOrStudio) {
              CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
            } else {
              Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text(strings.vpnSyncSubBtn)
            }
          }
        }
      }
    }

    // 2. Import Multi-Protocol URI / Base64 / WireGuard INI
    item {
      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Outlined.VpnKey, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(strings.vpnImportUriTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
          }
          OutlinedTextField(
            value = rawUriInput,
            onValueChange = { rawUriInput = it },
            label = { Text(strings.vpnImportUriHint) },
            minLines = 3,
            maxLines = 6,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().testTag("mlm_raw_uri_input"),
          )
          Button(
            onClick = {
              onImportConfigsText(rawUriInput)
              rawUriInput = ""
            },
            enabled = rawUriInput.isNotBlank(),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("mlm_import_uri_btn"),
          ) {
            Text(strings.vpnImportBtn)
          }
        }
      }
    }

    // 3. Export Customized Profile (URI / Fragment JSON)
    item {
      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(strings.vpnExportProfileTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
              onClick = onCopySelectedUri,
              enabled = uiState.selectedProfile != null,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.weight(1f).height(48.dp),
            ) {
              Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text(strings.vpnCopyUriBtn, style = MaterialTheme.typography.labelSmall)
            }
            Button(
              onClick = onOpenJsonPreview,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.weight(1f).height(48.dp),
            ) {
              Icon(Icons.Outlined.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text(strings.vpnExportJsonBtn, style = MaterialTheme.typography.labelSmall)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun MlmServerStudioTab(
  uiState: MlmVpnUiState,
  onSyncStudio: (String, String) -> Unit,
  onSaveCustomBypass: (String) -> Unit,
  onOpenAndroidVpnSettings: () -> Unit,
) {
  val strings = LocalAppStrings.current
  var studioUrl by remember(uiState.studioEndpoint) { mutableStateOf(uiState.studioEndpoint) }
  var studioToken by remember(uiState.studioToken) { mutableStateOf(uiState.studioToken) }
  var bypassCsv by remember(uiState.customBypassDomainsCsv) { mutableStateOf(uiState.customBypassDomainsCsv) }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // 1. MLM Server Studio API Control Plane
    item {
      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Outlined.SettingsEthernet, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(strings.vpnStudioControlTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
          }
          Text(
            text = strings.vpnStudioControlSubtitle,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          OutlinedTextField(
            value = studioUrl,
            onValueChange = { studioUrl = it },
            label = { Text(strings.vpnStudioUrlHint) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().testTag("mlm_studio_url_input"),
          )
          OutlinedTextField(
            value = studioToken,
            onValueChange = { studioToken = it },
            label = { Text(strings.vpnStudioTokenHint) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().testTag("mlm_studio_token_input"),
          )
          uiState.studioHealth?.let { health ->
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = BlueprintSafeGreen.copy(alpha = 0.12f),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = "Studio OK • ${health.version} • ${health.nodeCount} nodes • ${health.message}",
                style = MaterialTheme.typography.labelSmall,
                color = BlueprintSafeGreen,
                modifier = Modifier.padding(10.dp),
              )
            }
          }
          Button(
            onClick = { onSyncStudio(studioUrl, studioToken) },
            enabled = studioUrl.isNotBlank() && !uiState.isSyncingSubOrStudio,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("mlm_studio_sync_btn"),
          ) {
            Text(strings.vpnConnectStudioBtn)
          }
        }
      }
    }

    // 2. Custom Iran Bypass Domains & Android VPN Settings
    item {
      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(strings.vpnBypassDomainsTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
          OutlinedTextField(
            value = bypassCsv,
            onValueChange = { bypassCsv = it },
            label = { Text(strings.vpnBypassDomainsHint) },
            minLines = 2,
            maxLines = 4,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().testTag("mlm_bypass_domains_input"),
          )
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
              onClick = { onSaveCustomBypass(bypassCsv) },
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.weight(1f).height(48.dp),
            ) {
              Text(strings.saveLabel, style = MaterialTheme.typography.labelSmall)
            }
            OutlinedButton(
              onClick = onOpenAndroidVpnSettings,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.weight(1f).height(48.dp),
            ) {
              Text(strings.ipOpenDeviceVpnBtn, style = MaterialTheme.typography.labelSmall)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun MlmStatChip(
  label: String,
  value: String,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = accent.copy(alpha = 0.1f),
    border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(8.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
      Text(value, style = NumericLabelStyle, fontWeight = FontWeight.ExtraBold, color = accent, maxLines = 1)
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddMlmNodeDialog(
  defaultEngine: MlmEngineType,
  onDismiss: () -> Unit,
  onSave: (String, String, String, Int, String, MlmEngineType) -> Unit,
) {
  val strings = LocalAppStrings.current
  var name by remember { mutableStateOf("") }
  var protocol by remember { mutableStateOf(defaultEngine.defaultProtocol) }
  var host by remember { mutableStateOf("") }
  var portText by remember { mutableStateOf(defaultEngine.defaultPort.toString()) }
  var sni by remember { mutableStateOf("") }
  var engine by remember { mutableStateOf(defaultEngine) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(strings.vpnAddCustomNodeBtn) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text(strings.vpnNodeNameHint) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          listOf("VLESS", "VMESS", "TROJAN", "SHADOWSOCKS", "WIREGUARD", "MASQUE").forEach { proto ->
            FilterChip(
              selected = protocol == proto,
              onClick = { protocol = proto },
              label = { Text(proto, style = MaterialTheme.typography.labelSmall) },
            )
          }
        }
        OutlinedTextField(
          value = host,
          onValueChange = { host = it },
          label = { Text(strings.ipCustomHostHint) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = portText,
          onValueChange = { portText = it.filter { ch -> ch.isDigit() } },
          label = { Text(strings.ipCustomPortHint) },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = sni,
          onValueChange = { sni = it },
          label = { Text("SNI / Host (اختیاری)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val p = portText.toIntOrNull()?.coerceIn(1, 65535) ?: 443
          if (host.trim().isNotEmpty()) {
            onSave(name.trim(), protocol, host.trim(), p, sni.trim(), engine)
          }
        }
      ) {
        Text(strings.saveLabel)
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancelLabel) } },
  )
}

private fun formatBytesCompact(bytes: Long): String {
  if (bytes < 1024L) return "${bytes}B"
  val kb = bytes / 1024.0
  if (kb < 1024.0) return String.format(Locale.US, "%.1fKB", kb)
  val mb = kb / 1024.0
  if (mb < 1024.0) return String.format(Locale.US, "%.1fMB", mb)
  return String.format(Locale.US, "%.2fGB", mb / 1024.0)
}
