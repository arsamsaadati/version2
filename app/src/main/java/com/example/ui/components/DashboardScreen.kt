package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.LocalPrintshop
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.RateSourcePreference
import com.example.i18n.LocalAppStrings
import com.example.i18n.formatLiraAmount
import com.example.i18n.formatMoney
import com.example.i18n.formatTomanFromLira
import com.example.ui.theme.BlueprintCutWarning
import com.example.ui.theme.BlueprintMarkerGold
import com.example.ui.theme.BlueprintSafeGreen
import com.example.ui.theme.NumericLabelStyle
import com.example.util.JalaliCalendar
import com.example.viewmodel.AccountUiState
import com.example.viewmodel.AiStudioUiState
import com.example.viewmodel.KafinetUiState
import com.example.viewmodel.MlmVpnUiState
import com.example.viewmodel.PersonalFinanceUiState
import kotlin.math.roundToInt

/**
 * Clean, uncluttered Executive Dashboard uniting:
 * - Live TRY Purchase Rate strictly from TGJU & Alanchand
 * - Workshop Ledger & Personal Net Worth side-by-side
 * - Target Fund & Top Purchase Goal progress
 * - Crisp 2x2 Action Hub (AI Studio, MLM VPN, Kafinet Man, Tools/Reports/Layout/Settings)
 * - Compact Offline Archive card
 */
@Composable
fun DashboardScreen(
  accountState: AccountUiState,
  personalState: PersonalFinanceUiState,
  aiState: AiStudioUiState,
  vpnState: MlmVpnUiState,
  kafinetState: KafinetUiState,
  onRefreshLiveMarket: () -> Unit,
  onDownloadAllOffline: () -> Unit,
  onOpenAccounting: () -> Unit,
  onOpenPersonalOverview: () -> Unit,
  onOpenPersonalGoals: () -> Unit,
  onOpenAiStudio: () -> Unit,
  onOpenVpn: () -> Unit,
  onOpenKafinet: () -> Unit,
  onOpenLayout: () -> Unit,
  onOpenReports: () -> Unit,
  onOpenSettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  val today = remember { JalaliCalendar.today() }
  val rate = accountState.effectiveLiraRateToman
  val live = accountState.cachedLiveRate
  val activePref = RateSourcePreference.fromCode(accountState.settings.rateSourceMode)
  val sourceChipText =
    live.sourceLabel.ifBlank {
      when (activePref) {
        RateSourcePreference.TGJU -> strings.rateSourceTgjuLabel
        RateSourcePreference.ALANCHAND -> strings.rateSourceAlanchandLabel
        RateSourcePreference.BOTH -> strings.rateSourceBothLabel
      }
    }

  LazyColumn(
    modifier = modifier.fillMaxSize().testTag("executive_dashboard_screen"),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // 1. Clean Executive Header + Jalali / Gregorian Date
    item {
      StaggeredReveal(delayMillis = 0) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
            ) {
              Text(
                text = strings.dashExecutiveBadge,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              )
            }
            Text(
              text = strings.dashSubtitle,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Spacer(Modifier.width(10.dp))
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.24f)),
          ) {
            Column(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
              horizontalAlignment = Alignment.End,
            ) {
              Text(
                text = today.jalaliStr,
                style = NumericLabelStyle,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = today.gregorianDisplay,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }

    // 2. Live Purchase Price Card (Strictly TGJU & Alanchand ONLY)
    item {
      StaggeredReveal(delayMillis = 40) {
        Card(
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.24f)),
          modifier = Modifier.fillMaxWidth().testTag("dashboard_market_ticker_card"),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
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
                LivePulseDot()
                Text(
                  text = strings.liveMarketPulseTitle,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                )
              }
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
              ) {
                Text(
                  text = sourceChipText,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
              }
              IconButton(
                onClick = onRefreshLiveMarket,
                enabled = !accountState.isFetchingRate && accountState.isOnline,
                modifier = Modifier.testTag("dashboard_refresh_market_btn"),
              ) {
                if (accountState.isFetchingRate) {
                  CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                  Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = strings.refreshRateBtn,
                    tint = MaterialTheme.colorScheme.primary,
                  )
                }
              }
            }

            // Main TRY + USD + Gold18K
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              MarketQuoteTile(
                label = strings.liveTryLabel,
                value = "${formatMoney(rate)} ${strings.tomanUnit}",
                accent = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
              )
              MarketQuoteTile(
                label = strings.liveUsdLabel,
                value =
                  if (live.usdRateToman > 0L) "${formatMoney(live.usdRateToman)} ${strings.tomanUnit}"
                  else "—",
                accent = BlueprintSafeGreen,
                modifier = Modifier.weight(1f),
              )
              MarketQuoteTile(
                label = strings.liveGold18Label,
                value =
                  if (live.gold18Toman > 0L) "${formatMoney(live.gold18Toman)} ${strings.tomanUnit}"
                  else "—",
                accent = BlueprintMarkerGold,
                modifier = Modifier.weight(1f),
              )
            }

            // Explicit TGJU vs Alanchand TRY Purchase Price Chips
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              PortalBuyRateChip(
                label = strings.tgjuBuyPriceLabel,
                priceToman = live.tgjuTryToman,
                tomanUnit = strings.tomanUnit,
                accent = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f).testTag("dashboard_tgju_buy_chip"),
              )
              PortalBuyRateChip(
                label = strings.alanchandBuyPriceLabel,
                priceToman = live.alanchandTryToman,
                tomanUnit = strings.tomanUnit,
                accent = BlueprintSafeGreen,
                modifier = Modifier.weight(1f).testTag("dashboard_alanchand_buy_chip"),
              )
            }
          }
        }
      }
    }

    // 3. Twin Financial Summary Cards (Workshop vs Personal)
    item {
      StaggeredReveal(delayMillis = 80) {
        val personalSummary = personalState.summary
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          ExecutiveMetricCard(
            title = strings.dashWorkLedgerTitle,
            primaryMetric = "${formatLiraAmount(accountState.netBalanceLira)} ${strings.liraUnit}",
            secondaryMetric = "${formatMoney(accountState.netBalanceToman)} ${strings.tomanUnit}",
            footer = "${accountState.totalWorkedDays} ${strings.workedDaysUnit}",
            icon = Icons.Outlined.AccountBalanceWallet,
            accent = MaterialTheme.colorScheme.primary,
            onClick = onOpenAccounting,
            testTag = "dashboard_craftsman_ledger_card",
            modifier = Modifier.weight(1f),
          )
          val personalFooter =
            buildString {
              append("${strings.personalDebtsLabel}: ${personalSummary.openDebtCount}")
              append(" • ${strings.personalReceivablesLabel}: ${personalSummary.openReceivableCount}")
              if (personalSummary.overdueCount + personalSummary.dueSoonCount > 0) {
                append(" • ${personalSummary.overdueCount + personalSummary.dueSoonCount}")
              }
            }
          ExecutiveMetricCard(
            title = strings.dashPersonalNetTitle,
            primaryMetric = "${formatMoney(personalSummary.netWorthToman)} ${strings.tomanUnit}",
            secondaryMetric =
              "${strings.personalCashLabel}: ${formatMoney(personalSummary.cashAvailableToman)}",
            footer = personalFooter,
            icon = Icons.Outlined.Psychology,
            accent =
              if (personalSummary.netWorthToman >= 0L) BlueprintSafeGreen else BlueprintCutWarning,
            onClick = onOpenPersonalOverview,
            testTag = "dashboard_personal_net_card",
            modifier = Modifier.weight(1f),
          )
        }
      }
    }

    // 4. Target Fund + Top Purchase Goal Card
    item {
      StaggeredReveal(delayMillis = 120) {
        val tf = accountState.targetFundProgress
        val topPurchaseGoal = personalState.summary.goalProjections.firstOrNull()

        Card(
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.24f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(
              onClick = onOpenReports,
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
              modifier = Modifier.fillMaxWidth().testTag("dashboard_target_fund_card"),
            ) {
              Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.TrackChanges,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(18.dp),
                    )
                    Text(
                      text = strings.targetFundTitle,
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                    )
                  }
                  Text(
                    text = "${(tf.moneyProgress * 100f).roundToInt()}%",
                    style = NumericLabelStyle,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.ExtraBold,
                  )
                }
                LinearProgressIndicator(
                  progress = { tf.moneyProgress },
                  modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
                )
                Text(
                  text =
                    "${formatLiraAmount(tf.currentLira)} / ${formatLiraAmount(tf.goalLira)} ${strings.liraUnit} (≈ ${formatTomanFromLira(tf.goalLira, rate)} ${strings.tomanUnit}) • ${tf.estimatedWorkDaysLeft} ${strings.workedDaysUnit}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }

            Surface(
              onClick = onOpenPersonalGoals,
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
              modifier = Modifier.fillMaxWidth().testTag("dashboard_personal_goal_card"),
            ) {
              Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.ShoppingBag,
                      contentDescription = null,
                      tint = BlueprintMarkerGold,
                      modifier = Modifier.size(18.dp),
                    )
                    Text(
                      text = topPurchaseGoal?.goal?.title ?: strings.personalGoalsTitle,
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                    )
                  }
                  Text(
                    text =
                      if (topPurchaseGoal != null) "${(topPurchaseGoal.progressFraction * 100f).roundToInt()}%"
                      else strings.dashOpenModuleBtn,
                    style = NumericLabelStyle,
                    color = BlueprintMarkerGold,
                    fontWeight = FontWeight.Bold,
                  )
                }
                if (topPurchaseGoal != null) {
                  LinearProgressIndicator(
                    progress = { topPurchaseGoal.progressFraction },
                    modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
                  )
                  Text(
                    text =
                      "${formatMoney(topPurchaseGoal.goal.savedToman)} / ${formatMoney(topPurchaseGoal.goal.targetToman)} ${strings.tomanUnit}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                } else {
                  Text(
                    text = strings.personalNoGoalsText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }
        }
      }
    }

    // 5. Clean 2x2 Action Hub (AI Studio, MLM VPN, Kafinet Man, Workshop Tools)
    item {
      StaggeredReveal(delayMillis = 160) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = strings.dashQuickHubTitle,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            HubGridTile(
              title = strings.navAiStudio,
              badgeText = "${aiState.trainingReadinessPercent}%",
              subtitle = "${aiState.downloadedPartsCount}/5 ${strings.aiPartsShortLabel} • ${aiState.trainingSamples.size} ${strings.aiTrainingExamplesUnit}",
              icon = Icons.Outlined.AutoAwesome,
              accent = MaterialTheme.colorScheme.primary,
              onClick = onOpenAiStudio,
              testTag = "dashboard_hub_ai",
              modifier = Modifier.weight(1f),
            )
            val vpnAccent =
              if (vpnState.vpnStats.isRunning) BlueprintSafeGreen else BlueprintMarkerGold
            HubGridTile(
              title = strings.dashVpnShortcutTitle,
              badgeText =
                if (vpnState.vpnStats.isRunning) strings.vpnConnectedTitle
                else strings.vpnDisconnectedTitle,
              subtitle = "${vpnState.activeEngine.displayName} • ${vpnState.profiles.size} سرور",
              icon = Icons.Outlined.Shield,
              accent = vpnAccent,
              onClick = onOpenVpn,
              testTag = "dashboard_hub_vpn",
              modifier = Modifier.weight(1f),
            )
          }

          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            HubGridTile(
              title = strings.dashKafinetShortcutTitle,
              badgeText = "${kafinetState.activeOrdersCount}",
              subtitle = strings.kafinetSubCatalog,
              icon = Icons.Outlined.LocalPrintshop,
              accent = Color(0xFF0EA5E9),
              onClick = onOpenKafinet,
              testTag = "dashboard_hub_kafinet",
              modifier = Modifier.weight(1f),
            )
            HubGridTile(
              title = strings.dashLayoutShortcutTitle,
              badgeText = "${accountState.totalWorkedDays} ${strings.daysUnit}",
              subtitle = strings.navReportsAndSite,
              icon = Icons.Outlined.GridView,
              accent = MaterialTheme.colorScheme.secondary,
              onClick = onOpenLayout,
              testTag = "dashboard_hub_layout",
              modifier = Modifier.weight(1f),
            )
          }

          // Compact utility strip for Reports & Settings
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CompactActionPill(
              title = strings.dashReportsShortcutTitle,
              icon = Icons.Outlined.Assessment,
              onClick = onOpenReports,
              testTag = "dashboard_reports_shortcut",
              modifier = Modifier.weight(1f),
            )
            CompactActionPill(
              title = strings.navSettings,
              icon = Icons.Outlined.Settings,
              onClick = onOpenSettings,
              testTag = "dashboard_settings_shortcut",
              modifier = Modifier.weight(1f),
            )
          }
        }
      }
    }

    // 6. Offline Archive Card
    item {
      StaggeredReveal(delayMillis = 200) {
        GranularOfflineArchiveCard(
          statuses = personalState.archiveStatuses,
          isArchiving = personalState.isArchivingOffline,
          lastArchiveMillis = personalState.lastArchiveMillis,
          onDownloadAllOffline = onDownloadAllOffline,
        )
      }
    }

    item { Spacer(Modifier.height(12.dp)) }
  }
}

@Composable
private fun MarketQuoteTile(
  label: String,
  value: String,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
    modifier = modifier,
  ) {
    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = value,
        style = NumericLabelStyle,
        fontWeight = FontWeight.ExtraBold,
        color = accent,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun PortalBuyRateChip(
  label: String,
  priceToman: Long,
  tomanUnit: String,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(10.dp),
    color = accent.copy(alpha = 0.08f),
    border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
    modifier = modifier,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
      )
      Spacer(Modifier.width(4.dp))
      Text(
        text = if (priceToman > 0L) "${formatMoney(priceToman)} $tomanUnit" else "—",
        style = NumericLabelStyle,
        fontWeight = FontWeight.Bold,
        color = accent,
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun ExecutiveMetricCard(
  title: String,
  primaryMetric: String,
  secondaryMetric: String,
  footer: String,
  icon: ImageVector,
  accent: Color,
  onClick: () -> Unit,
  testTag: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, accent.copy(alpha = 0.3f)),
    modifier = modifier.testTag(testTag),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
        Text(
          text = title,
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Text(
        text = primaryMetric,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.ExtraBold,
        color = accent,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = secondaryMetric,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))
      Text(
        text = footer,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun HubGridTile(
  title: String,
  badgeText: String,
  subtitle: String,
  icon: ImageVector,
  accent: Color,
  onClick: () -> Unit,
  testTag: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, accent.copy(alpha = 0.32f)),
    modifier = modifier.heightIn(min = 104.dp).testTag(testTag),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = accent.copy(alpha = 0.14f),
          modifier = Modifier.size(34.dp),
        ) {
          Icon(
            imageVector = icon,
            contentDescription = title,
            tint = accent,
            modifier = Modifier.padding(7.dp),
          )
        }
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = accent.copy(alpha = 0.12f),
        ) {
          Text(
            text = badgeText,
            style = NumericLabelStyle,
            fontWeight = FontWeight.Bold,
            color = accent,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
          )
        }
      }
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun CompactActionPill(
  title: String,
  icon: ImageVector,
  onClick: () -> Unit,
  testTag: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)),
    modifier = modifier.heightIn(min = 48.dp).testTag(testTag),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = title,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(18.dp),
      )
      Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}
