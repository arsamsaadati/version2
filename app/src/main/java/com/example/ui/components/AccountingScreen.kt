package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CurrencyLira
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AddTask
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.data.Craftsman
import com.example.data.GoalMetricMode
import com.example.data.PaymentEntry
import com.example.data.PaymentMethod
import com.example.data.WorkLogEntry
import com.example.data.WorkShiftType
import com.example.engine.PersonalFinanceAnalytics
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.i18n.formatLiraAmount
import com.example.i18n.formatMoney
import com.example.i18n.formatTomanFromLira
import com.example.ui.theme.BlueprintCutWarning
import com.example.ui.theme.BlueprintMarkerGold
import com.example.ui.theme.BlueprintSafeGreen
import com.example.ui.theme.NumericDisplayStyle
import com.example.ui.theme.NumericLabelStyle
import com.example.util.JalaliCalendar
import com.example.viewmodel.AccountUiState
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.roundToLong

private sealed interface LedgerRowItem {
  val sortDateIso: String
  val key: String

  data class Work(val entry: WorkLogEntry) : LedgerRowItem {
    override val sortDateIso: String = entry.dateIso
    override val key: String = "w_${entry.id}"
  }

  data class Payment(val entry: PaymentEntry) : LedgerRowItem {
    override val sortDateIso: String = entry.dateIso
    override val key: String = "p_${entry.id}"
  }
}

@Composable
fun AccountingScreen(
  accountState: AccountUiState,
  onAddWorkLog: (WorkLogEntry) -> Unit,
  onUpdateWorkLog: (WorkLogEntry) -> Unit,
  onQuickLogToday: (Boolean) -> Unit,
  onRepeatLastDay: () -> Unit,
  onDeleteWorkLog: (String) -> Unit,
  onAddPayment: (PaymentEntry) -> Unit,
  onUpdatePayment: (PaymentEntry) -> Unit,
  onDeletePayment: (String) -> Unit,
  onRefreshLiveRate: () -> Unit,
  onSelectGoalMetricMode: (GoalMetricMode) -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  val context = LocalContext.current
  val liraRate = accountState.effectiveLiraRateToman

  var showWorkDialog by remember { mutableStateOf(false) }
  var editingWorkLog by remember { mutableStateOf<WorkLogEntry?>(null) }

  var showPaymentDialog by remember { mutableStateOf(false) }
  var editingPayment by remember { mutableStateOf<PaymentEntry?>(null) }
  var prefillCraftsmanName by remember { mutableStateOf<String?>(null) }
  var prefillAmountLira by remember { mutableStateOf<Double?>(null) }

  var previewPhotoPath by remember { mutableStateOf<String?>(null) }
  var periodFilter by remember { mutableIntStateOf(0) } // 0=all, 1=this_month, 2=last_30_days
  var ledgerFilter by remember { mutableIntStateOf(0) } // 0=all, 1=worked, 2=holiday, 3=payments
  var searchQuery by remember { mutableStateOf("") }

  val isTr = strings.language == AppLanguage.TURKISH
  val todayDual = remember { JalaliCalendar.today() }
  val todayEpochDays = remember(todayDual.dateIso) { PersonalFinanceAnalytics.isoToEpochDays(todayDual.dateIso) ?: 0L }
  val thisMonthPrefix = remember(todayDual.dateIso) { todayDual.dateIso.take(7) }

  val periodWorkLogs =
    remember(accountState.workLogs, periodFilter, thisMonthPrefix, todayEpochDays) {
      when (periodFilter) {
        1 -> accountState.workLogs.filter { it.dateIso.startsWith(thisMonthPrefix) }
        2 ->
          accountState.workLogs.filter { w ->
            val d = PersonalFinanceAnalytics.isoToEpochDays(w.dateIso) ?: return@filter false
            todayEpochDays - d in 0L..30L
          }
        else -> accountState.workLogs
      }
    }

  val periodPayments =
    remember(accountState.payments, periodFilter, thisMonthPrefix, todayEpochDays) {
      when (periodFilter) {
        1 -> accountState.payments.filter { it.dateIso.startsWith(thisMonthPrefix) }
        2 ->
          accountState.payments.filter { p ->
            val d = PersonalFinanceAnalytics.isoToEpochDays(p.dateIso) ?: return@filter false
            todayEpochDays - d in 0L..30L
          }
        else -> accountState.payments
      }
    }

  val projectSummaries =
    remember(periodWorkLogs, liraRate) {
      PersonalFinanceAnalytics.analyzeWorkProjects(periodWorkLogs, liraRate)
    }

  val netLira = accountState.netBalanceLira
  val netToman = accountState.netBalanceToman
  val statusLabel =
    when {
      netLira > 0.01 -> strings.statusCreditor
      netLira < -0.01 -> strings.statusDebtor
      else -> strings.statusSettled
    }
  val statusColor =
    when {
      netLira > 0.01 -> BlueprintMarkerGold
      netLira < -0.01 -> BlueprintCutWarning
      else -> BlueprintSafeGreen
    }

  val ledgerItems =
    remember(periodWorkLogs, periodPayments, ledgerFilter, searchQuery) {
      val q = searchQuery.trim().lowercase(Locale.getDefault())
      val list = mutableListOf<LedgerRowItem>()
      if (ledgerFilter == 0 || ledgerFilter == 1 || ledgerFilter == 2) {
        periodWorkLogs
          .filter {
            when (ledgerFilter) {
              1 -> it.worked
              2 -> !it.worked
              else -> true
            }
          }
          .filter { w ->
            q.isEmpty() ||
              w.craftsmanName.lowercase(Locale.getDefault()).contains(q) ||
              (w.projectTitle?.lowercase(Locale.getDefault())?.contains(q) == true) ||
              (w.note?.lowercase(Locale.getDefault())?.contains(q) == true) ||
              w.jalaliDateStr.contains(q)
          }
          .forEach { list.add(LedgerRowItem.Work(it)) }
      }
      if (ledgerFilter == 0 || ledgerFilter == 3) {
        periodPayments
          .filter { p ->
            q.isEmpty() ||
              p.craftsmanName.lowercase(Locale.getDefault()).contains(q) ||
              (p.note?.lowercase(Locale.getDefault())?.contains(q) == true) ||
              p.jalaliDateStr.contains(q)
          }
          .forEach { list.add(LedgerRowItem.Payment(it)) }
      }
      list.sortedByDescending { it.sortDateIso }
    }

  LazyColumn(
    modifier = modifier.fillMaxSize().testTag("accounting_screen"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // 1. Live Exchange Rate Card (TGJU + Alanchand)
    item {
      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth().testTag("live_rate_card"),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f),
          ) {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.primaryContainer,
              modifier = Modifier.size(38.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Outlined.CurrencyLira,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(20.dp),
                )
              }
            }
            Column {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                LivePulseDot()
                Text(
                  text = strings.liveLiraRateTitle,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Text(
                text = "1 ${strings.liraUnit} = ${formatMoney(liraRate)} ${strings.tomanUnit}",
                style = NumericLabelStyle,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
              )
              if (accountState.cachedLiveRate.sourceLabel.isNotBlank()) {
                Text(
                  text = "${strings.rateSourceLabel}: ${accountState.cachedLiveRate.sourceLabel}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }

          IconButton(
            onClick = onRefreshLiveRate,
            enabled = !accountState.isFetchingRate && accountState.isOnline,
            modifier = Modifier.testTag("refresh_live_rate_btn"),
          ) {
            if (accountState.isFetchingRate) {
              CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            } else {
              Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = strings.refreshRateBtn,
                tint =
                  if (accountState.isOnline) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
              )
            }
          }
        }
      }
    }

    // 2. Hero Dual-Currency Balance Card
    item {
      StaggeredReveal {
        ArchitecturalHeroCard(modifier = Modifier.testTag("accounting_balance_card")) {
          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.AccountBalanceWallet,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onPrimary,
                )
                Text(
                  text = strings.netBalanceLabel,
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onPrimary,
                )
              }

              Surface(
                shape = RoundedCornerShape(10.dp),
                color = statusColor.copy(alpha = 0.25f),
              ) {
                Text(
                  text = statusLabel,
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onPrimary,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
              }
            }

            Column {
              AnimatedNumericDouble(
                targetValue = abs(netLira),
                formatter = { "${formatLiraAmount(it)} ${strings.liraUnit}" },
                style = NumericDisplayStyle,
                color = MaterialTheme.colorScheme.onPrimary,
              )
              Text(
                text = "≈ ${formatMoney(abs(netToman))} ${strings.tomanUnit}",
                style = NumericLabelStyle,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f),
              )
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              HeroStatPill(
                label = strings.totalEarnedLabel,
                primary = "${formatLiraAmount(accountState.totalEarnedLira)} ${strings.liraUnit}",
                secondary = "${formatMoney(accountState.totalEarnedToman)} ${strings.tomanUnit}",
                modifier = Modifier.weight(1f),
              )
              HeroStatPill(
                label = strings.totalReceivedLabel,
                primary = "${formatLiraAmount(accountState.totalReceivedLira)} ${strings.liraUnit}",
                secondary = "${formatMoney(accountState.totalReceivedToman)} ${strings.tomanUnit}",
                modifier = Modifier.weight(1f),
              )
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text =
                  "${accountState.totalWorkedDays} ${strings.workedDaysUnit} • ${accountState.totalOffDays} ${strings.offDaysUnit}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
              )
              if (accountState.totalAreaSqM > 0.0) {
                Text(
                  text =
                    "${strings.totalAreaWorkedLabel}: ${String.format(Locale.US, "%.1f", accountState.totalAreaSqM)} ${strings.sqmUnit}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f),
                )
              }
            }
          }
        }
      }
    }

    // 3. Target Fund ("دخل هدف") & Stay Countdown Card
    item {
      StaggeredReveal(delayMillis = 55) {
        TargetFundGoalCard(
          progress = accountState.targetFundProgress,
          liraRate = liraRate,
          onSelectMetricMode = onSelectGoalMetricMode,
        )
      }
    }

    // 4. Quick-Today Banner (when today isn't logged yet)
    item {
      AnimatedVisibility(
        visible = !accountState.hasLoggedToday,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
      ) {
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
          modifier = Modifier.fillMaxWidth().testTag("quick_today_banner"),
        ) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.FlashOn,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = "${strings.quickTodayUnloggedTitle} (${JalaliCalendar.today().jalaliStr})",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
              )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Button(
                onClick = { onQuickLogToday(true) },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f).height(48.dp).testTag("quick_today_work_btn"),
              ) {
                Text(strings.quickLogTodayWorkBtn, style = MaterialTheme.typography.labelSmall, maxLines = 1)
              }
              OutlinedButton(
                onClick = { onQuickLogToday(false) },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f).height(48.dp).testTag("quick_today_holiday_btn"),
              ) {
                Text(strings.quickLogTodayHolidayBtn, style = MaterialTheme.typography.labelSmall, maxLines = 1)
              }
            }
          }
        }
      }
    }

    // 5. Action Buttons: Log Work Day, Log Payment, Repeat Last Day
    item {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Button(
            onClick = {
              editingWorkLog = null
              showWorkDialog = true
            },
            shape = RoundedCornerShape(14.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary,
              ),
            modifier = Modifier.weight(1f).height(52.dp).testTag("log_work_day_btn"),
          ) {
            Icon(Icons.Rounded.AddTask, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(6.dp))
            Text(strings.logWorkDayBtn, style = MaterialTheme.typography.labelLarge)
          }

          OutlinedButton(
            onClick = {
              editingPayment = null
              prefillCraftsmanName = null
              prefillAmountLira = null
              showPaymentDialog = true
            },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.weight(1f).height(52.dp).testTag("log_payment_btn"),
          ) {
            Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(6.dp))
            Text(strings.logPaymentBtn, style = MaterialTheme.typography.labelLarge)
          }
        }

        if (accountState.workLogs.any { it.worked }) {
          OutlinedButton(
            onClick = onRepeatLastDay,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("repeat_last_day_btn"),
          ) {
            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(strings.repeatLastDayBtn, style = MaterialTheme.typography.labelLarge)
          }
        }
      }
    }

    // 6. Per-Craftsman Balance Cards with 1-Tap Quick Settle & Share Statement
    if (accountState.craftsmanBalances.isNotEmpty()) {
      item {
        Text(
          text = strings.craftsmenBalancesTitle,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
      }
      item {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          items(accountState.craftsmanBalances, key = { it.craftsmanId }) { cb ->
            Card(
              shape = RoundedCornerShape(18.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
              modifier = Modifier.width(250.dp),
            ) {
              Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Text(
                  text = cb.craftsmanName,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text =
                    "${cb.workedDays} ${strings.workedDaysUnit} • ${cb.offDays} ${strings.offDaysUnit}" +
                      if (cb.areaSqM > 0.0) " • ${String.format(Locale.US, "%.0f", cb.areaSqM)} m²" else "",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  text = "${formatLiraAmount(cb.netBalanceLira)} ${strings.liraUnit}",
                  style = NumericLabelStyle,
                  fontWeight = FontWeight.Bold,
                  color =
                    when {
                      cb.netBalanceLira > 0.01 -> BlueprintSafeGreen
                      cb.netBalanceLira < -0.01 -> BlueprintCutWarning
                      else -> MaterialTheme.colorScheme.onSurface
                    },
                )
                Text(
                  text = "≈ ${formatMoney(cb.netBalanceToman)} ${strings.tomanUnit}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  if (cb.netBalanceLira > 1.0) {
                    OutlinedButton(
                      onClick = {
                        editingPayment = null
                        prefillCraftsmanName = cb.craftsmanName
                        prefillAmountLira = cb.netBalanceLira
                        showPaymentDialog = true
                      },
                      shape = RoundedCornerShape(10.dp),
                      contentPadding = PaddingValues(horizontal = 8.dp),
                      modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                      Icon(Icons.Rounded.DoneAll, contentDescription = null, modifier = Modifier.size(15.dp))
                      Spacer(Modifier.width(4.dp))
                      Text(strings.quickSettleBtn, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    }
                  }
                  OutlinedButton(
                    onClick = {
                      val statement = buildString {
                        appendLine("${strings.appName} - ${strings.shareStatementBtn}")
                        appendLine("${strings.craftsmanNameLabel}: ${cb.craftsmanName}")
                        appendLine("${strings.workedVsOffTitle}: ${cb.workedDays} / ${cb.offDays}")
                        appendLine("${strings.totalEarnedLabel}: ${formatLiraAmount(cb.earnedLira)} ${strings.liraUnit} (≈ ${formatMoney(cb.earnedToman)} ${strings.tomanUnit})")
                        appendLine("${strings.totalReceivedLabel}: ${formatLiraAmount(cb.receivedLira)} ${strings.liraUnit} (≈ ${formatMoney(cb.receivedToman)} ${strings.tomanUnit})")
                        appendLine("${strings.netBalanceLabel}: ${formatLiraAmount(cb.netBalanceLira)} ${strings.liraUnit} (≈ ${formatMoney(cb.netBalanceToman)} ${strings.tomanUnit})")
                      }
                      shareStatementText(context, statement)
                    },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier.weight(1f).height(48.dp),
                  ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.shareStatementBtn, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                  }
                }
              }
            }
          }
        }
      }
    }

    // 6.5. Work Payroll Export & Period Filter + Project Profitability
    item {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val periodLabels =
          listOf(strings.filterAll, strings.workPeriodThisMonth, strings.workPeriodLast30Days)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedButton(
            onClick = {
              val statement =
                PersonalFinanceAnalytics.formatWorkPayrollStatement(
                  workLogs = periodWorkLogs,
                  payments = periodPayments,
                  liraRate = liraRate,
                  periodLabel = periodLabels[periodFilter],
                  todayDual = todayDual,
                  isTr = isTr,
                )
              shareStatementText(context, statement)
            },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.weight(1f).height(48.dp).testTag("work_share_payroll_btn"),
          ) {
            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(strings.workSharePayrollBtn, style = MaterialTheme.typography.labelSmall, maxLines = 1)
          }
          OutlinedButton(
            onClick = {
              val csv =
                PersonalFinanceAnalytics.exportWorkLedgerToCsv(
                  workLogs = periodWorkLogs,
                  payments = periodPayments,
                  liraRate = liraRate,
                )
              val sendIntent =
                Intent(Intent.ACTION_SEND).apply {
                  type = "text/csv"
                  putExtra(Intent.EXTRA_SUBJECT, "work_ledger_${todayDual.dateIso}.csv")
                  putExtra(Intent.EXTRA_TEXT, csv)
                }
              try {
                context.startActivity(Intent.createChooser(sendIntent, strings.workExportCsvBtn))
              } catch (_: Exception) {}
            },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.weight(1f).height(48.dp).testTag("work_export_csv_btn"),
          ) {
            Icon(Icons.Outlined.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(strings.workExportCsvBtn, style = MaterialTheme.typography.labelSmall, maxLines = 1)
          }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          periodLabels.forEachIndexed { idx, label ->
            item {
              FilterChip(
                selected = periodFilter == idx,
                onClick = { periodFilter = idx },
                label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier.testTag("work_period_chip_$idx"),
              )
            }
          }
        }
      }
    }

    if (projectSummaries.isNotEmpty()) {
      item {
        Text(
          text = strings.workProjectProfitTitle,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
      }
      item {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          items(projectSummaries, key = { it.projectTitle }) { pr ->
            Card(
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
              modifier = Modifier.width(220.dp),
            ) {
              Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Text(
                  text = pr.projectTitle,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                )
                Text(
                  text =
                    "${pr.workedDays} ${strings.workedDaysUnit}" +
                      if (pr.totalAreaSqM > 0.0) " • ${String.format(Locale.US, "%.1f", pr.totalAreaSqM)} ${strings.sqmUnit}" else "",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  text = "${formatLiraAmount(pr.totalEarnedLira)} ${strings.liraUnit}",
                  style = NumericLabelStyle,
                  fontWeight = FontWeight.ExtraBold,
                  color = BlueprintSafeGreen,
                )
                if (pr.liraPerSqm > 0.0) {
                  Text(
                    text = "${formatLiraAmount(pr.liraPerSqm)} ${strings.liraUnit}/${strings.sqmUnit}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                  )
                }
              }
            }
          }
        }
      }
    }

    // 7. Search & Filter Chips
    item {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
          value = searchQuery,
          onValueChange = { searchQuery = it },
          placeholder = { Text(strings.searchLedgerHint, style = MaterialTheme.typography.bodySmall) },
          leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
          trailingIcon =
            if (searchQuery.isNotEmpty()) {
              {
                IconButton(onClick = { searchQuery = "" }) {
                  Icon(Icons.Rounded.Clear, contentDescription = strings.cancelLabel)
                }
              }
            } else null,
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().testTag("ledger_search_input"),
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          val filters =
            listOf(strings.filterAll, strings.filterWorked, strings.filterHoliday, strings.filterPayments)
          filters.forEachIndexed { idx, label ->
            item {
              FilterChip(
                selected = ledgerFilter == idx,
                onClick = { ledgerFilter = idx },
                label = { Text(label) },
              )
            }
          }
        }
      }
    }

    // 8. Ledger Cards (Work & Payment with Edit + Delete + Optional Photo Preview)
    if (ledgerItems.isEmpty()) {
      item {
        Card(
          shape = RoundedCornerShape(16.dp),
          colors =
            CardDefaults.cardColors(
              containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            ),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = strings.emptyLedgerText,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(20.dp),
          )
        }
      }
    } else {
      items(ledgerItems, key = { it.key }) { item ->
        when (item) {
          is LedgerRowItem.Work -> {
            val w = item.entry
            val workLira = AccountUiState.effectiveWorkLira(w)
            val liveToman = (workLira * liraRate).roundToLong()
            val shift = WorkShiftType.fromCode(w.shiftType)
            Card(
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border =
                BorderStroke(
                  1.dp,
                  if (w.worked) MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                  else BlueprintCutWarning.copy(alpha = 0.35f),
                ),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Surface(
                      shape = RoundedCornerShape(10.dp),
                      color =
                        if (w.worked) BlueprintSafeGreen.copy(alpha = 0.14f)
                        else BlueprintCutWarning.copy(alpha = 0.14f),
                      modifier = Modifier.size(40.dp),
                    ) {
                      Box(contentAlignment = Alignment.Center) {
                        Icon(
                          imageVector = if (w.worked) Icons.Rounded.Work else Icons.Rounded.EventBusy,
                          contentDescription = null,
                          tint = if (w.worked) BlueprintSafeGreen else BlueprintCutWarning,
                          modifier = Modifier.size(20.dp),
                        )
                      }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                      ) {
                        Text(
                          text =
                            if (w.worked) {
                              if (w.craftsmanName.isNotBlank()) w.craftsmanName else strings.workedYes
                            } else {
                              strings.workedNoHoliday
                            },
                          style = MaterialTheme.typography.titleSmall,
                          fontWeight = FontWeight.Bold,
                        )
                        if (w.worked && shift != WorkShiftType.FULL) {
                          val shiftText =
                            when (shift) {
                              WorkShiftType.HALF -> strings.shiftHalfDay
                              WorkShiftType.OVERTIME -> strings.shiftOvertime
                              else -> ""
                            }
                          if (shiftText.isNotEmpty()) {
                            Surface(
                              shape = RoundedCornerShape(6.dp),
                              color = BlueprintMarkerGold.copy(alpha = 0.16f),
                            ) {
                              Text(
                                text = shiftText,
                                style = MaterialTheme.typography.labelSmall,
                                color = BlueprintMarkerGold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                              )
                            }
                          }
                        }
                      }
                      Text(
                        text = "${w.jalaliDateStr}  •  ${w.dateIso}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                      val meta =
                        listOfNotNull(
                          w.projectTitle?.takeIf { it.isNotBlank() },
                          if (w.areaSqM > 0.0) "${String.format(Locale.US, "%.1f", w.areaSqM)} ${strings.sqmUnit}" else null,
                          w.note?.takeIf { it.isNotBlank() },
                        ).joinToString(" • ")
                      if (meta.isNotBlank()) {
                        Text(
                          text = meta,
                          style = MaterialTheme.typography.bodySmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                      }
                    }
                  }

                  Column(horizontalAlignment = Alignment.End) {
                    if (w.worked) {
                      Text(
                        text = "+${formatLiraAmount(workLira)} ${strings.liraUnit}",
                        style = NumericLabelStyle,
                        fontWeight = FontWeight.Bold,
                        color = BlueprintSafeGreen,
                      )
                      Text(
                        text = "≈ ${formatMoney(liveToman)} ${strings.tomanUnit}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                    Row {
                      IconButton(
                        onClick = {
                          editingWorkLog = w
                          showWorkDialog = true
                        }
                      ) {
                        Icon(
                          imageVector = Icons.Outlined.Edit,
                          contentDescription = strings.editLabel,
                          modifier = Modifier.size(18.dp),
                        )
                      }
                      IconButton(onClick = { onDeleteWorkLog(w.id) }) {
                        Icon(
                          imageVector = Icons.Outlined.DeleteOutline,
                          contentDescription = strings.deleteLabel,
                          tint = MaterialTheme.colorScheme.error,
                          modifier = Modifier.size(18.dp),
                        )
                      }
                    }
                  }
                }

                if (!w.photoPath.isNullOrBlank() && File(w.photoPath).exists()) {
                  AsyncImage(
                    model = File(w.photoPath),
                    contentDescription = w.projectTitle ?: w.jalaliDateStr,
                    contentScale = ContentScale.Crop,
                    modifier =
                      Modifier.fillMaxWidth()
                        .height(130.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { previewPhotoPath = w.photoPath },
                  )
                }
              }
            }
          }

          is LedgerRowItem.Payment -> {
            val p = item.entry
            val payLira = AccountUiState.effectivePaymentLira(p)
            val liveToman = (payLira * liraRate).roundToLong()
            Card(
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  modifier = Modifier.weight(1f),
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(40.dp),
                  ) {
                    Box(contentAlignment = Alignment.Center) {
                      Icon(
                        imageVector = Icons.Rounded.Payments,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                      )
                    }
                  }
                  Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                      text = "${strings.logPaymentBtn}: ${p.craftsmanName}",
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                    )
                    Text(
                      text = "${p.jalaliDateStr}  •  ${p.dateIso}",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (!p.note.isNullOrBlank()) {
                      Text(
                        text = p.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                  }
                }

                Column(horizontalAlignment = Alignment.End) {
                  Text(
                    text = "${formatLiraAmount(payLira)} ${strings.liraUnit}",
                    style = NumericLabelStyle,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                  )
                  Text(
                    text = "≈ ${formatMoney(liveToman)} ${strings.tomanUnit}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Row {
                    IconButton(
                      onClick = {
                        editingPayment = p
                        prefillCraftsmanName = null
                        prefillAmountLira = null
                        showPaymentDialog = true
                      }
                    ) {
                      Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = strings.editLabel,
                        modifier = Modifier.size(18.dp),
                      )
                    }
                    IconButton(onClick = { onDeletePayment(p.id) }) {
                      Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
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
        }
      }
    }

    item { Spacer(Modifier.height(16.dp)) }
  }

  if (showWorkDialog) {
    WorkLogDialog(
      craftsmen = accountState.craftsmen,
      defaultWageLira = accountState.effectiveDefaultDailyWageLira,
      liraRateToman = liraRate,
      editingEntry = editingWorkLog,
      onDismiss = {
        showWorkDialog = false
        editingWorkLog = null
      },
      onSave = { entry ->
        if (editingWorkLog != null) {
          onUpdateWorkLog(entry)
        } else {
          onAddWorkLog(entry)
        }
        showWorkDialog = false
        editingWorkLog = null
      },
    )
  }

  if (showPaymentDialog) {
    PaymentDialog(
      craftsmen = accountState.craftsmen,
      liraRateToman = liraRate,
      editingPayment = editingPayment,
      initialCraftsmanName = prefillCraftsmanName,
      initialAmountLira = prefillAmountLira,
      onDismiss = {
        showPaymentDialog = false
        editingPayment = null
      },
      onSave = { payment ->
        if (editingPayment != null) {
          onUpdatePayment(payment)
        } else {
          onAddPayment(payment)
        }
        showPaymentDialog = false
        editingPayment = null
      },
    )
  }

  if (previewPhotoPath != null) {
    Dialog(onDismissRequest = { previewPhotoPath = null }) {
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Box(modifier = Modifier.fillMaxWidth()) {
          AsyncImage(
            model = File(previewPhotoPath!!),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxWidth().aspectRatio(1f),
          )
          IconButton(
            onClick = { previewPhotoPath = null },
            modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
          ) {
            Icon(Icons.Rounded.Close, contentDescription = null)
          }
        }
      }
    }
  }
}

@Composable
private fun HeroStatPill(
  label: String,
  primary: String,
  secondary: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f),
    modifier = modifier,
  ) {
    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.82f),
      )
      Text(
        text = primary,
        style = NumericLabelStyle,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onPrimary,
      )
      Text(
        text = secondary,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.80f),
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkLogDialog(
  craftsmen: List<Craftsman>,
  defaultWageLira: Double,
  liraRateToman: Long,
  editingEntry: WorkLogEntry? = null,
  initialDateIso: String? = null,
  onDismiss: () -> Unit,
  onSave: (WorkLogEntry) -> Unit,
) {
  val strings = LocalAppStrings.current
  val context = LocalContext.current

  var worked by remember { mutableStateOf(editingEntry?.worked ?: true) }
  var shiftType by remember {
    mutableStateOf(
      if (editingEntry != null) WorkShiftType.fromCode(editingEntry.shiftType)
      else WorkShiftType.FULL
    )
  }
  var selectedDate by remember {
    val iso = editingEntry?.dateIso ?: initialDateIso
    mutableStateOf(if (!iso.isNullOrBlank()) JalaliCalendar.fromIsoString(iso) else JalaliCalendar.today())
  }
  var showDatePicker by remember { mutableStateOf(false) }

  var selectedCraftsman by remember {
    mutableStateOf(
      if (editingEntry != null) {
        craftsmen.firstOrNull {
          (editingEntry.craftsmanId.isNotBlank() && it.id == editingEntry.craftsmanId) ||
            it.name == editingEntry.craftsmanName
        }
      } else {
        craftsmen.firstOrNull()
      }
    )
  }
  var manualCraftsmanName by remember {
    mutableStateOf(editingEntry?.craftsmanName ?: craftsmen.firstOrNull()?.name ?: "")
  }

  fun baseWageFor(c: Craftsman?): Double {
    if (c != null && c.dailyWageLira > 0.0) return c.dailyWageLira
    if (c != null && c.dailyWageToman > 0L) {
      return c.dailyWageToman.toDouble() / liraRateToman.coerceAtLeast(1L)
    }
    return defaultWageLira
  }

  var wageLiraText by remember {
    val initialWage =
      if (editingEntry != null) editingEntry.wageLira
      else baseWageFor(craftsmen.firstOrNull())
    mutableStateOf(formatPlainDecimal(initialWage))
  }
  var bonusLiraText by remember {
    mutableStateOf(
      if (editingEntry != null && editingEntry.bonusLira != 0.0) formatPlainDecimal(editingEntry.bonusLira)
      else ""
    )
  }
  var areaSqmText by remember {
    mutableStateOf(
      if (editingEntry != null && editingEntry.areaSqM > 0.0) formatPlainDecimal(editingEntry.areaSqM)
      else ""
    )
  }
  var projectTitle by remember { mutableStateOf(editingEntry?.projectTitle ?: "") }
  var note by remember { mutableStateOf(editingEntry?.note ?: "") }
  var existingPhotoPath by remember { mutableStateOf(editingEntry?.photoPath) }
  var pickedPhotoUri by remember { mutableStateOf<Uri?>(null) }

  val photoLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.PickVisualMedia(),
      onResult = { uri ->
        if (uri != null) {
          pickedPhotoUri = uri
          existingPhotoPath = null
        }
      },
    )

  val wageLiraVal = (wageLiraText.replace(',', '.').toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
  val bonusLiraVal = bonusLiraText.replace(',', '.').toDoubleOrNull() ?: 0.0
  val totalLira = (wageLiraVal + bonusLiraVal).coerceAtLeast(0.0)

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(if (editingEntry != null) strings.editWorkDayTitle else strings.logWorkDayBtn)
    },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(text = strings.workedTodayQuestion, style = MaterialTheme.typography.labelLarge)
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
          SegmentedButton(
            selected = worked,
            onClick = { worked = true },
            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
          ) {
            Text(strings.workedYes)
          }
          SegmentedButton(
            selected = !worked,
            onClick = { worked = false },
            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
          ) {
            Text(strings.workedNoHoliday)
          }
        }

        Surface(
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          modifier =
            Modifier.fillMaxWidth()
              .clickable { showDatePicker = true }
              .testTag("worklog_date_selector"),
        ) {
          Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column {
              Text(
                text = strings.selectDateLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = "${selectedDate.jalaliStr}  (${selectedDate.gregorianDisplay})",
                style = NumericLabelStyle,
                fontWeight = FontWeight.Bold,
              )
            }
            Icon(Icons.Outlined.CalendarMonth, contentDescription = null)
          }
        }

        AnimatedVisibility(
          visible = worked,
          enter = fadeIn() + expandVertically(),
          exit = fadeOut() + shrinkVertically(),
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              listOf(
                WorkShiftType.FULL to strings.shiftFullDay,
                WorkShiftType.HALF to strings.shiftHalfDay,
                WorkShiftType.OVERTIME to strings.shiftOvertime,
              ).forEach { (type, label) ->
                FilterChip(
                  selected = shiftType == type,
                  onClick = {
                    shiftType = type
                    val base = baseWageFor(selectedCraftsman)
                    wageLiraText = formatPlainDecimal(base * type.multiplier)
                  },
                  label = { Text(label) },
                )
              }
            }

            Text(text = strings.selectCraftsmanLabel, style = MaterialTheme.typography.labelLarge)
            if (craftsmen.isNotEmpty()) {
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                craftsmen.forEach { c ->
                  FilterChip(
                    selected = selectedCraftsman?.id == c.id,
                    onClick = {
                      selectedCraftsman = c
                      manualCraftsmanName = c.name
                      wageLiraText = formatPlainDecimal(baseWageFor(c) * shiftType.multiplier)
                    },
                    label = { Text(c.name) },
                  )
                }
              }
            } else {
              Text(
                text = strings.noCraftsmenHint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }

            OutlinedTextField(
              value = manualCraftsmanName,
              onValueChange = {
                manualCraftsmanName = it
                if (selectedCraftsman?.name != it) selectedCraftsman = null
              },
              label = { Text(strings.craftsmanNameLabel) },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("worklog_craftsman_input"),
            )

            OutlinedTextField(
              value = wageLiraText,
              onValueChange = { wageLiraText = it },
              label = { Text(strings.dailyWageLiraLabel) },
              supportingText = {
                Text(
                  text = "${strings.liveTomanEquivalent}: ${formatTomanFromLira(totalLira, liraRateToman)} ${strings.tomanUnit}",
                  color = MaterialTheme.colorScheme.primary,
                )
              },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("worklog_wage_input"),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              OutlinedTextField(
                value = bonusLiraText,
                onValueChange = { bonusLiraText = it },
                label = { Text(strings.bonusOrDeductionLiraLabel) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f),
              )
              OutlinedTextField(
                value = areaSqmText,
                onValueChange = { areaSqmText = it },
                label = { Text(strings.dailyAreaSqmLabel) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f),
              )
            }

            OutlinedTextField(
              value = projectTitle,
              onValueChange = { projectTitle = it },
              label = { Text(strings.projectSiteLabel) },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )

            val hasPhoto = pickedPhotoUri != null || (!existingPhotoPath.isNullOrBlank() && File(existingPhotoPath!!).exists())
            OutlinedButton(
              onClick = {
                photoLauncher.launch(
                  PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
              },
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.fillMaxWidth().height(48.dp).testTag("worklog_pick_photo_btn"),
            ) {
              Icon(Icons.Outlined.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text(if (!hasPhoto) strings.optionalWorkPhotoBtn else strings.changeWorkPhotoBtn)
            }

            if (hasPhoto) {
              Box(modifier = Modifier.fillMaxWidth()) {
                AsyncImage(
                  model = pickedPhotoUri ?: File(existingPhotoPath!!),
                  contentDescription = null,
                  contentScale = ContentScale.Crop,
                  modifier = Modifier.fillMaxWidth().height(110.dp).clip(RoundedCornerShape(12.dp)),
                )
                TextButton(
                  onClick = {
                    pickedPhotoUri = null
                    existingPhotoPath = null
                  },
                  modifier = Modifier.align(Alignment.TopEnd),
                ) {
                  Text(strings.removePhotoBtn, color = MaterialTheme.colorScheme.error)
                }
              }
            }
          }
        }

        OutlinedTextField(
          value = note,
          onValueChange = { note = it },
          label = { Text(strings.noteLabel) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val savedPhotoPath =
            when {
              !worked -> null
              pickedPhotoUri != null -> copyWorkPhotoToInternal(context, pickedPhotoUri!!)
              else -> existingPhotoPath
            }
          val finalWageLira = if (worked) wageLiraVal else 0.0
          val finalBonusLira = if (worked) bonusLiraVal else 0.0
          val netLira = if (worked) (finalWageLira + finalBonusLira).coerceAtLeast(0.0) else 0.0
          val computedToman = (netLira * liraRateToman).roundToLong()

          val base = editingEntry ?: WorkLogEntry()
          onSave(
            base.copy(
              dateIso = selectedDate.dateIso,
              jalaliDateStr = selectedDate.jalaliStr,
              worked = worked,
              shiftType = if (worked) shiftType.code else WorkShiftType.OFF.code,
              craftsmanId = selectedCraftsman?.id ?: "",
              craftsmanName = manualCraftsmanName.trim(),
              projectTitle = projectTitle.trim().takeIf { it.isNotEmpty() },
              areaSqM = areaSqmText.replace(',', '.').toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
              wageLira = finalWageLira,
              bonusLira = finalBonusLira,
              wageToman = computedToman,
              liraRateAtDate = liraRateToman,
              photoPath = savedPhotoPath,
              note = note.trim().takeIf { it.isNotEmpty() },
            )
          )
        },
        modifier = Modifier.testTag("worklog_save_btn"),
      ) {
        Text(strings.saveLabel)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(strings.cancelLabel) }
    },
  )

  if (showDatePicker) {
    DualDatePickerDialog(
      initialDate = selectedDate,
      onDismiss = { showDatePicker = false },
      onDateConfirmed = {
        selectedDate = it
        showDatePicker = false
      },
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PaymentDialog(
  craftsmen: List<Craftsman>,
  liraRateToman: Long,
  editingPayment: PaymentEntry? = null,
  initialCraftsmanName: String?,
  initialAmountLira: Double?,
  onDismiss: () -> Unit,
  onSave: (PaymentEntry) -> Unit,
) {
  val strings = LocalAppStrings.current
  var selectedDate by remember {
    mutableStateOf(
      if (editingPayment != null && editingPayment.dateIso.length == 10) {
        JalaliCalendar.fromIsoString(editingPayment.dateIso)
      } else {
        JalaliCalendar.today()
      }
    )
  }
  var showDatePicker by remember { mutableStateOf(false) }

  val startingName = editingPayment?.craftsmanName ?: initialCraftsmanName
  var selectedCraftsman by remember {
    mutableStateOf(
      if (startingName != null) craftsmen.firstOrNull { it.name == startingName }
      else craftsmen.firstOrNull()
    )
  }
  var manualName by remember {
    mutableStateOf(startingName ?: craftsmen.firstOrNull()?.name ?: "")
  }
  var enterInLira by remember { mutableStateOf(true) }
  var amountText by remember {
    val startAmount = editingPayment?.let { AccountUiState.effectivePaymentLira(it) } ?: initialAmountLira
    mutableStateOf(if (startAmount != null) formatPlainDecimal(startAmount) else "")
  }
  var method by remember {
    mutableStateOf(
      if (editingPayment != null) PaymentMethod.fromCode(editingPayment.paymentMethod)
      else PaymentMethod.LIRA
    )
  }
  var note by remember { mutableStateOf(editingPayment?.note ?: "") }

  val parsedVal = amountText.replace(',', '.').toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
  val liraVal = if (enterInLira) parsedVal else parsedVal / liraRateToman.coerceAtLeast(1L)
  val tomanVal =
    if (enterInLira) (parsedVal * liraRateToman).roundToLong() else parsedVal.roundToLong()

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(if (editingPayment != null) strings.editPaymentTitle else strings.logPaymentBtn)
    },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          modifier = Modifier.fillMaxWidth().clickable { showDatePicker = true },
        ) {
          Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column {
              Text(
                text = strings.selectDateLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = "${selectedDate.jalaliStr}  (${selectedDate.gregorianDisplay})",
                style = NumericLabelStyle,
                fontWeight = FontWeight.Bold,
              )
            }
            Icon(Icons.Outlined.CalendarMonth, contentDescription = null)
          }
        }

        if (craftsmen.isNotEmpty()) {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            craftsmen.forEach { c ->
              FilterChip(
                selected = selectedCraftsman?.id == c.id,
                onClick = {
                  selectedCraftsman = c
                  manualName = c.name
                },
                label = { Text(c.name) },
              )
            }
          }
        }

        OutlinedTextField(
          value = manualName,
          onValueChange = {
            manualName = it
            if (selectedCraftsman?.name != it) selectedCraftsman = null
          },
          label = { Text(strings.craftsmanNameLabel) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
          SegmentedButton(
            selected = enterInLira,
            onClick = { enterInLira = true },
            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
          ) {
            Text(strings.inputInLiraLabel)
          }
          SegmentedButton(
            selected = !enterInLira,
            onClick = { enterInLira = false },
            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
          ) {
            Text(strings.inputInTomanLabel)
          }
        }

        OutlinedTextField(
          value = amountText,
          onValueChange = { amountText = it },
          label = {
            Text(if (enterInLira) strings.paymentAmountLiraLabel else strings.paymentAmountTomanLabel)
          },
          supportingText = {
            if (parsedVal > 0.0) {
              Text(
                text =
                  if (enterInLira) "≈ ${formatMoney(tomanVal)} ${strings.tomanUnit}"
                  else "≈ ${formatLiraAmount(liraVal)} ${strings.liraUnit}",
                color = MaterialTheme.colorScheme.primary,
              )
            }
          },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("payment_amount_input"),
        )

        Text(text = strings.paymentMethodLabel, style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          val methods =
            listOf(
              PaymentMethod.LIRA to strings.methodLira,
              PaymentMethod.CASH to strings.methodCash,
              PaymentMethod.CARD to strings.methodCard,
              PaymentMethod.TRANSFER to strings.methodTransfer,
            )
          methods.forEach { (pm, label) ->
            FilterChip(
              selected = method == pm,
              onClick = { method = pm },
              label = { Text(label) },
            )
          }
        }

        OutlinedTextField(
          value = note,
          onValueChange = { note = it },
          label = { Text(strings.noteLabel) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (tomanVal > 0L && manualName.trim().isNotEmpty()) {
            val base = editingPayment ?: PaymentEntry()
            onSave(
              base.copy(
                dateIso = selectedDate.dateIso,
                jalaliDateStr = selectedDate.jalaliStr,
                craftsmanId = selectedCraftsman?.id ?: "",
                craftsmanName = manualName.trim(),
                amountLira = liraVal,
                amountToman = tomanVal,
                liraRateAtDate = liraRateToman,
                paymentMethod = method.code,
                note = note.trim().takeIf { it.isNotEmpty() },
              )
            )
          }
        },
        modifier = Modifier.testTag("payment_save_btn"),
      ) {
        Text(strings.saveLabel)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(strings.cancelLabel) }
    },
  )

  if (showDatePicker) {
    DualDatePickerDialog(
      initialDate = selectedDate,
      onDismiss = { showDatePicker = false },
      onDateConfirmed = {
        selectedDate = it
        showDatePicker = false
      },
    )
  }
}

private fun formatPlainDecimal(value: Double): String {
  return if (value % 1.0 == 0.0) value.toLong().toString()
  else String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
}

internal fun copyWorkPhotoToInternal(context: Context, uri: Uri): String? {
  return try {
    val dir = File(context.filesDir, "site_photos")
    if (!dir.exists()) dir.mkdirs()
    val outFile = File(dir, "site_${UUID.randomUUID()}.jpg")
    val inputStream = context.contentResolver.openInputStream(uri) ?: return null
    val original = inputStream.use { BitmapFactory.decodeStream(it) } ?: return null
    val maxDim = 1280
    val ratio = minOf(maxDim.toFloat() / original.width, maxDim.toFloat() / original.height, 1f)
    val scaled =
      if (ratio < 1f) {
        Bitmap.createScaledBitmap(
          original,
          (original.width * ratio).toInt().coerceAtLeast(1),
          (original.height * ratio).toInt().coerceAtLeast(1),
          true,
        )
      } else {
        original
      }
    FileOutputStream(outFile).use { fos ->
      scaled.compress(Bitmap.CompressFormat.JPEG, 84, fos)
    }
    if (scaled !== original) scaled.recycle()
    original.recycle()
    outFile.absolutePath
  } catch (_: Exception) {
    null
  }
}

private fun shareStatementText(context: Context, content: String) {
  val sendIntent =
    Intent().apply {
      action = Intent.ACTION_SEND
      putExtra(Intent.EXTRA_TEXT, content)
      type = "text/plain"
    }
  context.startActivity(Intent.createChooser(sendIntent, null))
}
