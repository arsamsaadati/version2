package com.example.ui.components

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CurrencyLira
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NetworkCheck
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import com.example.data.Craftsman
import com.example.data.GoalMetricMode
import com.example.data.NetworkStatusSnapshot
import com.example.data.NetworkTransportKind
import com.example.data.RateSourcePreference
import com.example.engine.SectionArchiveStatus
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.i18n.formatLiraAmount
import com.example.i18n.formatLiraFromToman
import com.example.i18n.formatMoney
import com.example.i18n.formatTomanFromLira
import com.example.ui.theme.AppThemePreset
import com.example.ui.theme.BlueprintSafeGreen
import com.example.ui.theme.NumericLabelStyle
import com.example.util.BiometricHelper
import com.example.util.JalaliCalendar
import com.example.viewmodel.AccountUiState
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
  accountState: AccountUiState,
  archiveStatuses: List<SectionArchiveStatus>,
  isArchivingOffline: Boolean,
  lastArchiveMillis: Long,
  activeThemeId: String,
  onSelectTheme: (String) -> Unit,
  onLanguageChange: (AppLanguage) -> Unit,
  onToggleAlwaysRun: (Boolean) -> Unit,
  onToggleHideWifiAs4GPlus: (Boolean) -> Unit,
  onToggleGlobalOverlay4GPlus: (Boolean) -> Unit,
  onUpdateCredentials: (String, String, String) -> Unit,
  onToggleAppLock: (Boolean) -> Unit,
  onToggleBiometric: (Boolean) -> Unit,
  onToggleAutoLiveRate: (Boolean) -> Unit,
  onSelectRateSource: (RateSourcePreference) -> Unit,
  onRefreshLiveRate: () -> Unit,
  onDownloadAllOffline: () -> Unit,
  onLockAppNow: () -> Unit,
  onSaveFinanceDefaults: (Double, Long, String) -> Unit,
  onSaveTargetFundGoal: (Double, Int, Boolean, String, GoalMetricMode, String) -> Unit,
  onRestartCycleToday: (String) -> Unit,
  onSaveCraftsman: (Craftsman) -> Unit,
  onDeleteCraftsman: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  val isTr = strings.language == AppLanguage.TURKISH
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }
  val biometricAvailable = remember(context) { BiometricHelper.isBiometricAvailable(context) }
  val lifecycleOwner = LocalLifecycleOwner.current
  var hasOverlayPermission by remember {
    mutableStateOf(
      Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(context)
    )
  }
  DisposableEffect(lifecycleOwner, context) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        val granted =
          Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(context)
        hasOverlayPermission = granted
        if (granted && accountState.alwaysRunInBackground) {
          com.example.service.KeepAliveService.refresh(context)
        }
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }
  val notificationPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { _ ->
      onToggleAlwaysRun(true)
    }
  val overlaySettingsLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
      val granted =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(context)
      hasOverlayPermission = granted
      if (granted) {
        onToggleGlobalOverlay4GPlus(true)
        if (!accountState.alwaysRunInBackground) onToggleAlwaysRun(true)
        com.example.service.KeepAliveService.refresh(context)
      }
    }
  val launchOverlayPermissionSettings = {
    val uri = Uri.parse("package:${context.packageName}")
    overlaySettingsLauncher.launch(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, uri))
  }
  val effectiveRate = accountState.effectiveLiraRateToman

  var newUsername by remember(accountState.settings.appUsername) {
    mutableStateOf(accountState.settings.appUsername)
  }
  var newPassword by remember { mutableStateOf("") }

  var wageLiraText by remember(accountState.effectiveDefaultDailyWageLira) {
    val w = accountState.effectiveDefaultDailyWageLira
    mutableStateOf(
      if (w % 1.0 == 0.0) w.toLong().toString()
      else String.format(Locale.US, "%.2f", w).trimEnd('0').trimEnd('.')
    )
  }
  var manualLiraRateText by remember(effectiveRate) {
    mutableStateOf(effectiveRate.toString())
  }

  // Target Fund & Stay Cycle State
  var goalInputInToman by remember { mutableStateOf(false) }
  var goalLiraText by remember(accountState.settings.savingsGoalLira) {
    val g = accountState.settings.savingsGoalLira
    mutableStateOf(
      if (g % 1.0 == 0.0) g.toLong().toString()
      else String.format(Locale.US, "%.2f", g).trimEnd('0').trimEnd('.')
    )
  }
  var goalTomanText by remember(accountState.settings.savingsGoalLira, effectiveRate) {
    val t = kotlin.math.round(accountState.settings.savingsGoalLira * effectiveRate).toLong()
    mutableStateOf(t.toString())
  }
  var autoCalcGoalDays by remember(accountState.settings.autoCalcGoalDays) {
    mutableStateOf(accountState.settings.autoCalcGoalDays)
  }
  var cycleDaysText by remember(accountState.settings.targetCycleDays) {
    mutableStateOf(accountState.settings.targetCycleDays.toString())
  }
  var cycleStartDual by remember(accountState.settings.cycleStartDateIso) {
    val iso = accountState.settings.cycleStartDateIso
    mutableStateOf(if (iso.length == 10) JalaliCalendar.fromIsoString(iso) else JalaliCalendar.today())
  }
  var goalMetricMode by remember(accountState.settings.goalMetricMode) {
    mutableStateOf(GoalMetricMode.fromCode(accountState.settings.goalMetricMode))
  }
  var showStartDatePicker by remember { mutableStateOf(false) }

  var editingCraftsman by remember { mutableStateOf<Craftsman?>(null) }
  var showCraftsmanDialog by remember { mutableStateOf(false) }

  LazyColumn(
    modifier = modifier.fillMaxSize().testTag("settings_screen"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    if (accountState.statusMessage != null) {
      item {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = BlueprintSafeGreen.copy(alpha = 0.14f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = accountState.statusMessage,
            style = MaterialTheme.typography.bodyMedium,
            color = BlueprintSafeGreen,
            modifier = Modifier.padding(12.dp),
          )
        }
      }
    }

    // 1. Visual Theme & UI Selector
    item {
      SettingsCard(title = strings.themeSectionTitle, icon = Icons.Outlined.Palette) {
        Text(
          text = strings.themeSectionSubtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(10.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          items(AppThemePreset.entries, key = { it.id }) { preset ->
            val selected = activeThemeId == preset.id
            val scale by animateFloatAsState(
              targetValue = if (selected) 1.03f else 1f,
              animationSpec = spring(),
              label = "themeScale",
            )
            val borderColor by animateColorAsState(
              targetValue =
                if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
              label = "themeBorder",
            )

            Surface(
              onClick = { onSelectTheme(preset.id) },
              shape = RoundedCornerShape(16.dp),
              color = preset.previewBackground,
              border = BorderStroke(if (selected) 2.2.dp else 1.dp, borderColor),
              shadowElevation = if (selected) 4.dp else 1.dp,
              modifier =
                Modifier.width(136.dp)
                  .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                  }
                  .testTag("theme_card_${preset.id}"),
            ) {
              Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(
                      modifier = Modifier.size(18.dp).clip(CircleShape).background(preset.previewPrimary)
                    )
                    Box(
                      modifier =
                        Modifier.size(18.dp).clip(CircleShape).background(preset.previewSecondary)
                    )
                  }
                  if (selected) {
                    Icon(
                      imageVector = Icons.Rounded.CheckCircle,
                      contentDescription = null,
                      tint = preset.previewPrimary,
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }
                Text(
                  text = if (isTr) preset.titleTr else preset.titleFa,
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                  color =
                    if (preset.isDark) androidx.compose.ui.graphics.Color(0xFFF3EFE6)
                    else androidx.compose.ui.graphics.Color(0xFF1F2426),
                  maxLines = 1,
                )
              }
            }
          }
        }
      }
    }

    // 2. Language Switcher (Persian / Turkish)
    item {
      SettingsCard(title = strings.languageSectionTitle, icon = Icons.Outlined.Language) {
        SingleChoiceSegmentedButtonRow(
          modifier = Modifier.fillMaxWidth().testTag("settings_language_toggle")
        ) {
          AppLanguage.entries.forEachIndexed { idx, lang ->
            SegmentedButton(
              selected = strings.language == lang,
              onClick = { onLanguageChange(lang) },
              shape =
                SegmentedButtonDefaults.itemShape(
                  index = idx,
                  count = AppLanguage.entries.size,
                ),
            ) {
              Text(lang.nativeLabel, style = MaterialTheme.typography.labelLarge)
            }
          }
        }
      }
    }

    // 2.5. Always-Running Background Execution & Wi-Fi -> 4G+ Luminous Halo Display
    item {
      SettingsCard(title = strings.alwaysRunningSectionTitle, icon = Icons.Outlined.NetworkCheck) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = strings.alwaysRunningSwitchLabel,
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.SemiBold,
            )
            Text(
              text = strings.alwaysRunningSwitchDesc,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Spacer(Modifier.width(8.dp))
          Switch(
            checked = accountState.alwaysRunInBackground,
            onCheckedChange = { enabled ->
              if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted =
                  ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS,
                  ) == PackageManager.PERMISSION_GRANTED
                if (!granted) {
                  notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                  onToggleAlwaysRun(true)
                }
              } else {
                onToggleAlwaysRun(enabled)
              }
            },
            modifier = Modifier.testTag("settings_always_run_switch"),
          )
        }

        Spacer(Modifier.height(10.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
        Spacer(Modifier.height(10.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = strings.hideWifiAs4GSwitchLabel,
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.SemiBold,
            )
            Text(
              text = strings.hideWifiAs4GSwitchDesc,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Spacer(Modifier.width(8.dp))
          Switch(
            checked = accountState.hideWifiAs4GPlus,
            onCheckedChange = onToggleHideWifiAs4GPlus,
            modifier = Modifier.testTag("settings_hide_wifi_4g_switch"),
          )
        }

        if (accountState.hideWifiAs4GPlus) {
          Spacer(Modifier.height(10.dp))
          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
          Spacer(Modifier.height(10.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text(
                text = strings.globalOverlaySwitchLabel,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                text = strings.globalOverlaySwitchDesc,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Spacer(Modifier.width(8.dp))
            Switch(
              checked = accountState.globalOverlay4GPlus && hasOverlayPermission,
              onCheckedChange = { enabled ->
                if (enabled && !hasOverlayPermission) {
                  launchOverlayPermissionSettings()
                } else {
                  onToggleGlobalOverlay4GPlus(enabled)
                }
              },
              modifier = Modifier.testTag("settings_global_overlay_4g_switch"),
            )
          }

          if (!hasOverlayPermission) {
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
              onClick = launchOverlayPermissionSettings,
              modifier = Modifier.fillMaxWidth().testTag("settings_grant_overlay_btn"),
            ) {
              Text(strings.globalOverlayPermBtn, style = MaterialTheme.typography.labelMedium)
            }
          } else if (accountState.globalOverlay4GPlus) {
            Spacer(Modifier.height(8.dp))
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = BlueprintSafeGreen.copy(alpha = 0.14f),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = strings.globalOverlayActiveBadge,
                style = MaterialTheme.typography.labelSmall,
                color = BlueprintSafeGreen,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              )
            }
          }
        }

        Spacer(Modifier.height(10.dp))
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text =
                if (accountState.hideWifiAs4GPlus) strings.wifiMaskedAs4GDesc
                else strings.onlineBadge,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            NetworkAuraStatusBadge(
              networkSnapshot =
                if (accountState.hideWifiAs4GPlus) {
                  NetworkStatusSnapshot(isOnline = true, transport = NetworkTransportKind.WIFI)
                } else {
                  accountState.networkSnapshot
                },
              hideWifiAs4GPlus = accountState.hideWifiAs4GPlus,
              hasPendingSync = false,
            )
          }
        }
      }
    }

    // 2.8. Granular Per-Section Offline Archive & Sync
    item {
      GranularOfflineArchiveCard(
        statuses = archiveStatuses,
        isArchiving = isArchivingOffline,
        lastArchiveMillis = lastArchiveMillis,
        onDownloadAllOffline = onDownloadAllOffline,
      )
    }

    // 3. Target Fund ("دخل هدف") Auto-Calculated from Default Daily Wage & Integrated with Work/Holiday Logs
    item {
      val parsedGoalLira =
        if (goalInputInToman) {
          val toman = goalTomanText.filter { it.isDigit() }.toLongOrNull() ?: 0L
          if (effectiveRate > 0L) toman.toDouble() / effectiveRate.toDouble() else 0.0
        } else {
          goalLiraText.replace(',', '.').toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
        }
      val parsedGoalToman =
        if (goalInputInToman) {
          goalTomanText.filter { it.isDigit() }.toLongOrNull() ?: 0L
        } else {
          kotlin.math.round(parsedGoalLira * effectiveRate).toLong()
        }
      val dailyWage = accountState.effectiveDefaultDailyWageLira
      val autoWorkDays =
        if (dailyWage > 0.0 && parsedGoalLira > 0.0) {
          kotlin.math.ceil(parsedGoalLira / dailyWage).toInt().coerceIn(1, 3650)
        } else {
          (cycleDaysText.toIntOrNull() ?: 90).coerceIn(1, 3650)
        }
      val parsedDays =
        if (autoCalcGoalDays) autoWorkDays
        else (cycleDaysText.toIntOrNull() ?: autoWorkDays).coerceIn(1, 3650)
      val todayIso = JalaliCalendar.today().dateIso
      val previewProgress =
        accountState.copy(
          settings =
            accountState.settings.copy(
              savingsGoalLira = parsedGoalLira,
              targetCycleDays = parsedDays,
              autoCalcGoalDays = autoCalcGoalDays,
              cycleStartDateIso = cycleStartDual.dateIso,
              goalMetricMode = goalMetricMode.code,
            )
        ).computeTargetFundProgress(todayIso)

      SettingsCard(title = strings.targetFundSectionTitle, icon = Icons.Rounded.TrackChanges) {
        SingleChoiceSegmentedButtonRow(
          modifier = Modifier.fillMaxWidth().testTag("settings_goal_currency_toggle")
        ) {
          SegmentedButton(
            selected = !goalInputInToman,
            onClick = {
              if (goalInputInToman) {
                goalLiraText =
                  if (parsedGoalLira % 1.0 == 0.0) parsedGoalLira.toLong().toString()
                  else String.format(Locale.US, "%.2f", parsedGoalLira).trimEnd('0').trimEnd('.')
                goalInputInToman = false
              }
            },
            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
          ) {
            Text(strings.inputInLiraLabel, style = MaterialTheme.typography.labelMedium)
          }
          SegmentedButton(
            selected = goalInputInToman,
            onClick = {
              if (!goalInputInToman) {
                goalTomanText = parsedGoalToman.toString()
                goalInputInToman = true
              }
            },
            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
          ) {
            Text(strings.inputInTomanLabel, style = MaterialTheme.typography.labelMedium)
          }
        }

        Spacer(Modifier.height(10.dp))

        if (goalInputInToman) {
          OutlinedTextField(
            value = goalTomanText,
            onValueChange = { goalTomanText = it.filter { ch -> ch.isDigit() } },
            label = { Text(strings.savingsGoalTomanLabel) },
            supportingText = {
              Text(
                text =
                  "${strings.liveLiraEquivalent}: ${formatLiraFromToman(parsedGoalToman, effectiveRate)} ${strings.liraUnit}",
                color = MaterialTheme.colorScheme.primary,
              )
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("settings_goal_toman_input"),
          )
        } else {
          OutlinedTextField(
            value = goalLiraText,
            onValueChange = { goalLiraText = it },
            label = { Text(strings.savingsGoalLiraLabel) },
            supportingText = {
              Text(
                text =
                  "${strings.liveTomanEquivalent}: ${formatTomanFromLira(parsedGoalLira, effectiveRate)} ${strings.tomanUnit}",
                color = MaterialTheme.colorScheme.primary,
              )
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("settings_goal_lira_input"),
          )
        }

        Spacer(Modifier.height(10.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = strings.autoCalcGoalDaysLabel,
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.Medium,
            )
            Text(
              text =
                "${strings.wageDivisionHintLabel} (${formatLiraAmount(dailyWage)} ${strings.liraUnit})",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Switch(
            checked = autoCalcGoalDays,
            onCheckedChange = { checked ->
              autoCalcGoalDays = checked
              if (checked) cycleDaysText = autoWorkDays.toString()
            },
            modifier = Modifier.testTag("settings_auto_calc_days_switch"),
          )
        }

        if (!autoCalcGoalDays) {
          Spacer(Modifier.height(10.dp))
          OutlinedTextField(
            value = cycleDaysText,
            onValueChange = { cycleDaysText = it.filter { ch -> ch.isDigit() } },
            label = { Text(strings.cycleDaysLabel) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("settings_cycle_days_input"),
          )

          Spacer(Modifier.height(8.dp))
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(30, 60, 90, 120, 180).forEach { daysPreset ->
              FilterChip(
                selected = parsedDays == daysPreset,
                onClick = { cycleDaysText = daysPreset.toString() },
                label = { Text("$daysPreset ${strings.dayUnit}") },
              )
            }
          }
        }

        Spacer(Modifier.height(10.dp))

        Surface(
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
          modifier =
            Modifier.fillMaxWidth()
              .clickable { showStartDatePicker = true }
              .testTag("settings_cycle_start_btn"),
        ) {
          Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column {
              Text(
                text = strings.cycleStartDateLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = "${cycleStartDual.jalaliStr}  (${cycleStartDual.gregorianDisplay})",
                style = NumericLabelStyle,
                fontWeight = FontWeight.Bold,
              )
            }
            Icon(Icons.Outlined.CalendarMonth, contentDescription = null)
          }
        }

        Spacer(Modifier.height(10.dp))

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
          val modes =
            listOf(
              GoalMetricMode.BALANCE to strings.goalMetricBalance,
              GoalMetricMode.EARNED to strings.goalMetricEarned,
              GoalMetricMode.RECEIVED to strings.goalMetricReceived,
            )
          modes.forEachIndexed { idx, (mode, label) ->
            SegmentedButton(
              selected = goalMetricMode == mode,
              onClick = { goalMetricMode = mode },
              shape = SegmentedButtonDefaults.itemShape(index = idx, count = modes.size),
            ) {
              Text(label, style = MaterialTheme.typography.labelSmall)
            }
          }
        }

        Spacer(Modifier.height(10.dp))

        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
              text =
                "${strings.totalRequiredWorkDaysLabel}: ${previewProgress.totalWorkDaysForGoal} ${strings.workedDaysUnit} (${formatLiraAmount(parsedGoalLira)} ÷ ${formatLiraAmount(dailyWage)} ${strings.liraUnit})",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
            )
            Text(
              text =
                "${strings.loggedWorkSummaryLabel}: ${previewProgress.workedDaysInCycle} ${strings.workedDaysUnit} • ${previewProgress.offDaysInCycle} ${strings.offDaysUnit}  |  ${strings.estimatedWorkDaysNeededLabel}: ${previewProgress.estimatedWorkDaysLeft} ${strings.workedDaysUnit}",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Medium,
            )
            Text(
              text = "${strings.projectedFinishDateLabel}: ${JalaliCalendar.fromIsoString(previewProgress.endDateIso).jalaliStr} (${previewProgress.endDateIso})",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        Spacer(Modifier.height(10.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedButton(
            onClick = {
              cycleStartDual = JalaliCalendar.today()
              onRestartCycleToday("✓")
            },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.weight(1f).height(48.dp).testTag("restart_cycle_today_btn"),
          ) {
            Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text(strings.restartCycleTodayBtn, style = MaterialTheme.typography.labelSmall, maxLines = 1)
          }
          Button(
            onClick = {
              onSaveTargetFundGoal(
                parsedGoalLira,
                parsedDays,
                autoCalcGoalDays,
                cycleStartDual.dateIso,
                goalMetricMode,
                "✓",
              )
            },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.weight(1f).height(48.dp).testTag("save_goal_settings_btn"),
          ) {
            Text(strings.saveGoalSettingsBtn, style = MaterialTheme.typography.labelSmall, maxLines = 1)
          }
        }
      }
    }

    // 4. Lira-First Wage Defaults & Live TRY Exchange Rate (TGJU + Alanchand)
    item {
      SettingsCard(title = strings.financeDefaultsSectionTitle, icon = Icons.Outlined.CurrencyLira) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = strings.liveRateAutoLabel,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
          )
          Switch(
            checked = accountState.settings.autoLiveRateEnabled,
            onCheckedChange = onToggleAutoLiveRate,
            modifier = Modifier.testTag("settings_auto_rate_switch"),
          )
        }

        Spacer(Modifier.height(8.dp))

        Text(
          text = strings.rateSourceSelectorTitle,
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(6.dp))
        val activeSourcePref = RateSourcePreference.fromCode(accountState.settings.rateSourceMode)
        SingleChoiceSegmentedButtonRow(
          modifier = Modifier.fillMaxWidth().testTag("settings_rate_source_selector")
        ) {
          val sourceOptions =
            listOf(
              RateSourcePreference.BOTH to strings.rateSourceBothLabel,
              RateSourcePreference.TGJU to strings.rateSourceTgjuLabel,
              RateSourcePreference.ALANCHAND to strings.rateSourceAlanchandLabel,
            )
          sourceOptions.forEachIndexed { idx, (mode, label) ->
            SegmentedButton(
              selected = activeSourcePref == mode,
              onClick = { onSelectRateSource(mode) },
              shape = SegmentedButtonDefaults.itemShape(index = idx, count = sourceOptions.size),
              modifier = Modifier.testTag("settings_rate_source_${mode.code}"),
            ) {
              Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
            }
          }
        }

        Spacer(Modifier.height(10.dp))

        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                LivePulseDot()
                Text(
                  text = "1 ${strings.liraUnit} = ${formatMoney(effectiveRate)} ${strings.tomanUnit}",
                  style = NumericLabelStyle,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
              if (accountState.cachedLiveRate.sourceLabel.isNotBlank()) {
                Text(
                  text = "${strings.rateSourceLabel}: ${accountState.cachedLiveRate.sourceLabel}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            OutlinedButton(
              onClick = onRefreshLiveRate,
              enabled = !accountState.isFetchingRate && accountState.isOnline,
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.height(48.dp),
            ) {
              if (accountState.isFetchingRate) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
              } else {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(strings.refreshRateBtn, style = MaterialTheme.typography.labelSmall)
              }
            }
          }
        }

        Spacer(Modifier.height(12.dp))

        val parsedWageLira = wageLiraText.replace(',', '.').toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
        OutlinedTextField(
          value = wageLiraText,
          onValueChange = { wageLiraText = it },
          label = { Text(strings.defaultWageLiraSettingLabel) },
          supportingText = {
            Text(
              text = "${strings.liveTomanEquivalent}: ${formatTomanFromLira(parsedWageLira, effectiveRate)} ${strings.tomanUnit}",
              color = MaterialTheme.colorScheme.primary,
            )
          },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().testTag("settings_default_wage_input"),
        )

        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
          value = manualLiraRateText,
          onValueChange = { manualLiraRateText = it.filter { ch -> ch.isDigit() } },
          enabled = !accountState.settings.autoLiveRateEnabled,
          label = { Text(strings.liraRateSettingLabel) },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().testTag("settings_lira_rate_input"),
        )

        Spacer(Modifier.height(12.dp))
        Button(
          onClick = {
            val w = parsedWageLira.coerceIn(0.0, 1_000_000.0)
            val l = (manualLiraRateText.toLongOrNull() ?: effectiveRate).coerceIn(1L, 10_000_000L)
            onSaveFinanceDefaults(w, l, "✓")
          },
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_finance_defaults_btn"),
        ) {
          Text(strings.saveFinanceDefaultsBtn)
        }
      }
    }

    // 5. Master Craftsmen List
    item {
      SettingsCard(title = strings.craftsmenSectionTitle, icon = Icons.Outlined.Badge) {
        Button(
          onClick = {
            editingCraftsman = Craftsman()
            showCraftsmanDialog = true
          },
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("add_craftsman_btn"),
        ) {
          Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(strings.addCraftsmanBtn)
        }
      }
    }

    items(accountState.craftsmen, key = { it.id }) { craftsman ->
      val wageLira =
        if (craftsman.dailyWageLira > 0.0) craftsman.dailyWageLira
        else if (craftsman.dailyWageToman > 0L) craftsman.dailyWageToman.toDouble() / effectiveRate
        else 0.0

      Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = craftsman.name,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
            val details =
              listOfNotNull(
                craftsman.specialty?.takeIf { it.isNotBlank() },
                if (wageLira > 0.0)
                  "${formatLiraAmount(wageLira)} ${strings.liraUnit} (≈ ${formatTomanFromLira(wageLira, effectiveRate)} ${strings.tomanUnit})"
                else null,
                craftsman.phone?.takeIf { it.isNotBlank() },
              ).joinToString(" • ")
            if (details.isNotBlank()) {
              Text(
                text = details,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          Row {
            IconButton(
              onClick = {
                editingCraftsman = craftsman
                showCraftsmanDialog = true
              }
            ) {
              Icon(Icons.Outlined.Edit, contentDescription = strings.editLabel)
            }
            IconButton(onClick = { onDeleteCraftsman(craftsman.id) }) {
              Icon(
                Icons.Outlined.DeleteOutline,
                contentDescription = strings.deleteLabel,
                tint = MaterialTheme.colorScheme.error,
              )
            }
          }
        }
      }
    }

    // 6. Security, Biometric & Credentials
    item {
      SettingsCard(title = strings.securitySectionTitle, icon = Icons.Outlined.Lock) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = strings.appLockSwitchLabel,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
          )
          Switch(
            checked = accountState.settings.appLockEnabled,
            onCheckedChange = onToggleAppLock,
          )
        }

        if (biometricAvailable) {
          Spacer(Modifier.height(6.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              modifier = Modifier.weight(1f),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Fingerprint,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(20.dp),
              )
              Text(
                text = strings.biometricSwitchLabel,
                style = MaterialTheme.typography.bodyMedium,
              )
            }
            Switch(
              checked = accountState.settings.biometricEnabled,
              onCheckedChange = onToggleBiometric,
              modifier = Modifier.testTag("settings_biometric_switch"),
            )
          }
        }

        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
          value = newUsername,
          onValueChange = { newUsername = it },
          label = { Text(strings.newUsernameLabel) },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().testTag("settings_username_input"),
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
          value = newPassword,
          onValueChange = { newPassword = it },
          label = { Text(strings.newPasswordLabel) },
          visualTransformation = PasswordVisualTransformation(),
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().testTag("settings_password_input"),
        )
        Spacer(Modifier.height(12.dp))
        Button(
          onClick = {
            onUpdateCredentials(newUsername, newPassword, strings.credentialsUpdatedMsg)
            newPassword = ""
          },
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("update_credentials_btn"),
        ) {
          Text(strings.updateCredentialsBtn)
        }
        if (accountState.settings.appLockEnabled) {
          Spacer(Modifier.height(8.dp))
          OutlinedButton(
            onClick = onLockAppNow,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp),
          ) {
            Text(strings.lockAppNowBtn)
          }
        }
      }
    }

    // 7. Cloud Account Sign Out
    item {
      SettingsCard(title = strings.cloudAccountSectionTitle, icon = Icons.Outlined.CloudDone) {
        val email = Firebase.auth.currentUser?.email ?: ""
        if (email.isNotBlank()) {
          Text(
            text = email,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(Modifier.height(10.dp))
        }
        OutlinedButton(
          onClick = { signOutFromGoogle(credentialManager, scope) },
          colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("google_sign_out_btn"),
        ) {
          Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(strings.signOutGoogleBtn)
        }
      }
    }

    item { Spacer(Modifier.height(16.dp)) }
  }

  if (showStartDatePicker) {
    DualDatePickerDialog(
      initialDate = cycleStartDual,
      onDismiss = { showStartDatePicker = false },
      onDateConfirmed = {
        cycleStartDual = it
        showStartDatePicker = false
      },
    )
  }

  if (showCraftsmanDialog && editingCraftsman != null) {
    CraftsmanEditDialog(
      initial = editingCraftsman!!,
      effectiveRate = effectiveRate,
      onDismiss = { showCraftsmanDialog = false },
      onSave = { saved ->
        onSaveCraftsman(saved)
        showCraftsmanDialog = false
      },
    )
  }
}

@Composable
private fun SettingsCard(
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
        Icon(imageVector = icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
      }
      Spacer(Modifier.height(12.dp))
      content()
    }
  }
}

@Composable
private fun CraftsmanEditDialog(
  initial: Craftsman,
  effectiveRate: Long,
  onDismiss: () -> Unit,
  onSave: (Craftsman) -> Unit,
) {
  val strings = LocalAppStrings.current
  var name by remember { mutableStateOf(initial.name) }
  var specialty by remember { mutableStateOf(initial.specialty ?: "") }
  var phone by remember { mutableStateOf(initial.phone ?: "") }
  val initialLira =
    if (initial.dailyWageLira > 0.0) initial.dailyWageLira
    else if (initial.dailyWageToman > 0L) initial.dailyWageToman.toDouble() / effectiveRate.coerceAtLeast(1L)
    else 0.0
  var wageLiraText by remember {
    mutableStateOf(
      if (initialLira > 0.0) {
        if (initialLira % 1.0 == 0.0) initialLira.toLong().toString()
        else String.format(Locale.US, "%.2f", initialLira).trimEnd('0').trimEnd('.')
      } else ""
    )
  }

  val wageLiraVal = wageLiraText.replace(',', '.').toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(strings.addCraftsmanBtn) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text(strings.craftsmanNameLabel) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("craftsman_dialog_name"),
        )
        OutlinedTextField(
          value = specialty,
          onValueChange = { specialty = it },
          label = { Text(strings.craftsmanSpecialtyLabel) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = phone,
          onValueChange = { phone = it },
          label = { Text(strings.craftsmanPhoneLabel) },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = wageLiraText,
          onValueChange = { wageLiraText = it },
          label = { Text(strings.craftsmanWageLiraHint) },
          supportingText =
            if (wageLiraVal > 0.0) {
              {
                Text(
                  text = "≈ ${formatTomanFromLira(wageLiraVal, effectiveRate)} ${strings.tomanUnit}",
                  color = MaterialTheme.colorScheme.primary,
                )
              }
            } else null,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (name.trim().isNotEmpty()) {
            onSave(
              initial.copy(
                name = name.trim(),
                specialty = specialty.trim().takeIf { it.isNotEmpty() },
                phone = phone.trim().takeIf { it.isNotEmpty() },
                dailyWageLira = wageLiraVal.coerceIn(0.0, 1_000_000.0),
              )
            )
          }
        },
        modifier = Modifier.testTag("craftsman_dialog_save"),
      ) {
        Text(strings.saveLabel)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(strings.cancelLabel) }
    },
  )
}
