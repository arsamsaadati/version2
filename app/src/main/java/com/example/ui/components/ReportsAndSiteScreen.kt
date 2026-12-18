package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.data.SitePhotoEntry
import com.example.data.WorkLogEntry
import com.example.data.WorkShiftType
import com.example.i18n.AppLanguage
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
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.roundToLong

private data class UnifiedGalleryItem(
  val key: String,
  val title: String,
  val craftsmanName: String?,
  val dateIso: String,
  val jalaliDateStr: String,
  val localPath: String,
  val caption: String?,
  val sitePhotoId: String?,
  val isFromWorkLog: Boolean,
)

@Composable
fun ReportsAndSiteScreen(
  accountState: AccountUiState,
  onAddWorkLog: (WorkLogEntry) -> Unit,
  onAddSitePhoto: (SitePhotoEntry) -> Unit,
  onDeleteSitePhoto: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  var subTab by remember { mutableIntStateOf(0) } // 0=reports+goal simulator, 1=attendance calendar, 2=photos

  Column(modifier = modifier.fillMaxSize().testTag("reports_and_site_screen")) {
    SingleChoiceSegmentedButtonRow(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
      listOf(strings.reportsSubTab, strings.attendanceSubTab, strings.photosSubTab)
        .forEachIndexed { idx, title ->
          SegmentedButton(
            selected = subTab == idx,
            onClick = { subTab = idx },
            shape = SegmentedButtonDefaults.itemShape(index = idx, count = 3),
          ) {
            Text(title, style = MaterialTheme.typography.labelMedium, maxLines = 1)
          }
        }
    }

    when (subTab) {
      0 -> AdvancedReportsPane(accountState = accountState, modifier = Modifier.weight(1f))
      1 ->
        AttendanceCalendarPane(
          accountState = accountState,
          onAddWorkLog = onAddWorkLog,
          modifier = Modifier.weight(1f),
        )
      else ->
        SitePhotosPane(
          accountState = accountState,
          onAddSitePhoto = onAddSitePhoto,
          onDeleteSitePhoto = onDeleteSitePhoto,
          modifier = Modifier.weight(1f),
        )
    }
  }
}

@Composable
private fun AdvancedReportsPane(
  accountState: AccountUiState,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  val context = LocalContext.current
  val liraRate = accountState.effectiveLiraRateToman

  var selectedCraftsmanFilter by remember { mutableStateOf<String?>(null) }
  var weeklyWorkDaysSim by remember { mutableIntStateOf(5) }

  val filteredWorkLogs =
    remember(accountState.workLogs, selectedCraftsmanFilter) {
      if (selectedCraftsmanFilter == null) accountState.workLogs
      else accountState.workLogs.filter { it.craftsmanName == selectedCraftsmanFilter }
    }
  val filteredPayments =
    remember(accountState.payments, selectedCraftsmanFilter) {
      if (selectedCraftsmanFilter == null) accountState.payments
      else accountState.payments.filter { it.craftsmanName == selectedCraftsmanFilter }
    }

  val workedDays = filteredWorkLogs.count { it.worked }
  val offDays = filteredWorkLogs.count { !it.worked }
  val totalAreaSqM = filteredWorkLogs.filter { it.worked }.sumOf { it.areaSqM }
  val totalEarnedLira =
    filteredWorkLogs.filter { it.worked }.sumOf { AccountUiState.effectiveWorkLira(it) }
  val totalReceivedLira = filteredPayments.sumOf { AccountUiState.effectivePaymentLira(it) }
  val balanceLira = totalEarnedLira - totalReceivedLira
  val balanceToman = (balanceLira * liraRate).roundToLong()

  val distinctNames =
    remember(accountState.craftsmanBalances) {
      accountState.craftsmanBalances.map { it.craftsmanName }
    }

  val goalProgress = accountState.targetFundProgress
  val avgWage =
    if (workedDays > 0) totalEarnedLira / workedDays.toDouble()
    else accountState.effectiveDefaultDailyWageLira
  val simulatedAdditionalDays =
    ((goalProgress.daysRemaining / 7.0) * weeklyWorkDaysSim).roundToInt()
  val projectedEndLira = goalProgress.currentLira + (simulatedAdditionalDays * avgWage)
  val meetsGoalInSim = projectedEndLira >= goalProgress.goalLira && goalProgress.goalLira > 0.0

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    if (distinctNames.isNotEmpty()) {
      item {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          item {
            FilterChip(
              selected = selectedCraftsmanFilter == null,
              onClick = { selectedCraftsmanFilter = null },
              label = { Text(strings.allCraftsmenOption) },
            )
          }
          items(distinctNames) { name ->
            FilterChip(
              selected = selectedCraftsmanFilter == name,
              onClick = { selectedCraftsmanFilter = name },
              label = { Text(name) },
            )
          }
        }
      }
    }

    // KPI Row 1
    item {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        ReportStatCard(
          label = strings.totalEarnedLabel,
          primaryValue = "${formatLiraAmount(totalEarnedLira)} ${strings.liraUnit}",
          secondaryValue = "≈ ${formatTomanFromLira(totalEarnedLira, liraRate)} ${strings.tomanUnit}",
          modifier = Modifier.weight(1f),
        )
        ReportStatCard(
          label = strings.totalReceivedLabel,
          primaryValue = "${formatLiraAmount(totalReceivedLira)} ${strings.liraUnit}",
          secondaryValue = "≈ ${formatTomanFromLira(totalReceivedLira, liraRate)} ${strings.tomanUnit}",
          modifier = Modifier.weight(1f),
        )
      }
    }

    // KPI Row 2
    item {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        ReportStatCard(
          label = strings.netBalanceLabel,
          primaryValue = "${formatLiraAmount(balanceLira)} ${strings.liraUnit}",
          secondaryValue =
            "${formatMoney(balanceToman)} ${strings.tomanUnit} • " +
              when {
                balanceLira > 0.01 -> strings.statusCreditor
                balanceLira < -0.01 -> strings.statusDebtor
                else -> strings.statusSettled
              },
          modifier = Modifier.weight(1f),
        )
        ReportStatCard(
          label = strings.workedVsOffTitle,
          primaryValue = "$workedDays ${strings.workedDaysUnit}",
          secondaryValue =
            "$offDays ${strings.offDaysUnit}" +
              if (totalAreaSqM > 0.0) " • ${String.format(Locale.US, "%.1f", totalAreaSqM)} ${strings.sqmUnit}" else "",
          modifier = Modifier.weight(1f),
        )
      }
    }

    // Target Fund Pacing Simulator Card ("شبیه‌ساز هوشمند رسیدن به هدف")
    item {
      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border =
          BorderStroke(
            1.2.dp,
            if (meetsGoalInSim) BlueprintSafeGreen.copy(alpha = 0.55f)
            else BlueprintMarkerGold.copy(alpha = 0.55f),
          ),
        modifier = Modifier.fillMaxWidth().testTag("goal_simulator_card"),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.AutoGraph,
              contentDescription = null,
              tint = if (meetsGoalInSim) BlueprintSafeGreen else BlueprintMarkerGold,
            )
            Text(
              text = strings.goalSimulatorTitle,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = strings.goalSimulatorWeeklyDaysLabel,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = "$weeklyWorkDaysSim ${strings.workedDaysUnit}",
              style = NumericLabelStyle,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
            )
          }

          Slider(
            value = weeklyWorkDaysSim.toFloat(),
            onValueChange = { weeklyWorkDaysSim = it.roundToInt().coerceIn(1, 7) },
            valueRange = 1f..7f,
            steps = 5,
            modifier = Modifier.fillMaxWidth().testTag("goal_simulator_slider"),
          )

          Surface(
            shape = RoundedCornerShape(12.dp),
            color =
              if (meetsGoalInSim) BlueprintSafeGreen.copy(alpha = 0.14f)
              else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
              Text(
                text = strings.projectedEndAmountLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text =
                  "${formatLiraAmount(projectedEndLira)} ${strings.liraUnit}  (≈ ${formatTomanFromLira(projectedEndLira, liraRate)} ${strings.tomanUnit})",
                style = NumericLabelStyle,
                fontWeight = FontWeight.Bold,
                color = if (meetsGoalInSim) BlueprintSafeGreen else MaterialTheme.colorScheme.primary,
              )
              val simCalendarDaysNeeded =
                if (weeklyWorkDaysSim > 0 && goalProgress.estimatedWorkDaysLeft > 0) {
                  kotlin.math.ceil(goalProgress.estimatedWorkDaysLeft * (7.0 / weeklyWorkDaysSim.toDouble())).toInt()
                } else {
                  0
                }
              Text(
                text =
                  "${strings.estimatedWorkDaysNeededLabel}: ${goalProgress.estimatedWorkDaysLeft} ${strings.workedDaysUnit}  •  ${goalProgress.daysRemaining} ${strings.daysRemainingLabel} (≈ $simulatedAdditionalDays ${strings.workedDaysUnit})  •  $simCalendarDaysNeeded ${strings.dayUnit}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }

    // Custom Canvas Chart comparing Craftsmen Earnings vs Payments in TRY
    if (accountState.craftsmanBalances.isNotEmpty()) {
      item {
        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Text(
              text = strings.earningsVsPaymentsChartTitle,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )

            val bars = accountState.craftsmanBalances.take(6)
            val maxVal =
              bars.maxOfOrNull { max(it.earnedLira, it.receivedLira) }?.coerceAtLeast(1.0) ?: 1.0
            val earnedColor = BlueprintSafeGreen
            val receivedColor = MaterialTheme.colorScheme.primary

            Canvas(modifier = Modifier.fillMaxWidth().height(140.dp)) {
              val groupW = size.width / bars.size.coerceAtLeast(1)
              val barW = (groupW * 0.28f).coerceAtLeast(10f)
              bars.forEachIndexed { idx, item ->
                val centerX = groupW * idx + groupW / 2f
                val earnedH = (item.earnedLira.toFloat() / maxVal.toFloat()) * (size.height - 16f)
                val recH = (item.receivedLira.toFloat() / maxVal.toFloat()) * (size.height - 16f)

                drawRect(
                  color = earnedColor,
                  topLeft = Offset(centerX - barW - 3f, size.height - earnedH),
                  size = Size(barW, earnedH),
                )
                drawRect(
                  color = receivedColor,
                  topLeft = Offset(centerX + 3f, size.height - recH),
                  size = Size(barW, recH),
                )
              }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              bars.forEach { b ->
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(b.craftsmanName, style = MaterialTheme.typography.bodySmall)
                  Text(
                    text =
                      "${formatLiraAmount(b.earnedLira)} / ${formatLiraAmount(b.receivedLira)} ${strings.liraUnit}",
                    style = NumericLabelStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }
        }
      }
    }

    // Share Full Report Button
    item {
      Button(
        onClick = {
          val reportText = buildString {
            appendLine("${strings.appName} (${strings.versionBadge}) - ${strings.reportsSubTab}")
            appendLine("1 ${strings.liraUnit} = ${formatMoney(liraRate)} ${strings.tomanUnit}")
            appendLine(
              "${strings.totalEarnedLabel}: ${formatLiraAmount(totalEarnedLira)} ${strings.liraUnit} (${formatTomanFromLira(totalEarnedLira, liraRate)} ${strings.tomanUnit})"
            )
            appendLine(
              "${strings.totalReceivedLabel}: ${formatLiraAmount(totalReceivedLira)} ${strings.liraUnit} (${formatTomanFromLira(totalReceivedLira, liraRate)} ${strings.tomanUnit})"
            )
            appendLine(
              "${strings.netBalanceLabel}: ${formatLiraAmount(balanceLira)} ${strings.liraUnit} (${formatMoney(balanceToman)} ${strings.tomanUnit})"
            )
            appendLine(
              "${strings.targetFundTitle}: ${formatLiraAmount(goalProgress.currentLira)} / ${formatLiraAmount(goalProgress.goalLira)} ${strings.liraUnit} (${goalProgress.daysRemaining} ${strings.daysRemainingLabel})"
            )
            appendLine("${strings.workedVsOffTitle}: $workedDays ${strings.workedDaysUnit} / $offDays ${strings.offDaysUnit}")
            if (totalAreaSqM > 0.0) {
              appendLine("${strings.totalAreaWorkedLabel}: ${String.format(Locale.US, "%.1f", totalAreaSqM)} ${strings.sqmUnit}")
            }
          }
          sharePlainText(context, reportText)
        },
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("share_report_btn"),
      ) {
        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(strings.shareReportBtn)
      }
    }
  }
}

@Composable
private fun AttendanceCalendarPane(
  accountState: AccountUiState,
  onAddWorkLog: (WorkLogEntry) -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  val isTr = strings.language == AppLanguage.TURKISH
  val liraRate = accountState.effectiveLiraRateToman
  val today = remember { JalaliCalendar.today() }

  var isJalali by remember { mutableStateOf(!isTr) }
  var curJYear by remember { mutableIntStateOf(today.jYear) }
  var curJMonth by remember { mutableIntStateOf(today.jMonth) }
  var curGYear by remember { mutableIntStateOf(today.gYear) }
  var curGMonth by remember { mutableIntStateOf(today.gMonth) }
  var selectedDateIso by remember { mutableStateOf(today.dateIso) }
  var showAddForSelectedDate by remember { mutableStateOf(false) }

  val logsByDate = remember(accountState.workLogs) { accountState.workLogs.groupBy { it.dateIso } }
  val paysByDate = remember(accountState.payments) { accountState.payments.groupBy { it.dateIso } }

  val monthDaysCount =
    if (isJalali) JalaliCalendar.jalaliMonthLength(curJYear, curJMonth)
    else JalaliCalendar.gregorianMonthLength(curGYear, curGMonth)

  val firstDual =
    if (isJalali) JalaliCalendar.fromJalali(curJYear, curJMonth, 1)
    else JalaliCalendar.fromGregorian(curGYear, curGMonth, 1)

  val firstWeekdayIdx =
    if (isJalali) JalaliCalendar.jalaliDayOfWeekIndex(firstDual.gYear, firstDual.gMonth, firstDual.gDay)
    else JalaliCalendar.gregorianDayOfWeekIndex(firstDual.gYear, firstDual.gMonth, firstDual.gDay)

  val monthHeaderTitle =
    if (isJalali) {
      val list = if (isTr) JalaliCalendar.jalaliMonthsTr else JalaliCalendar.jalaliMonthsFa
      "${list[curJMonth - 1]} $curJYear"
    } else {
      val list = if (isTr) JalaliCalendar.gregorianMonthsTr else JalaliCalendar.gregorianMonthsFa
      "${list[curGMonth - 1]} $curGYear"
    }

  val monthDayDuals =
    remember(isJalali, curJYear, curJMonth, curGYear, curGMonth) {
      (1..monthDaysCount).map { d ->
        if (isJalali) JalaliCalendar.fromJalali(curJYear, curJMonth, d)
        else JalaliCalendar.fromGregorian(curGYear, curGMonth, d)
      }
    }

  val monthWorkLogs =
    remember(monthDayDuals, logsByDate) {
      monthDayDuals.flatMap { logsByDate[it.dateIso].orEmpty() }
    }
  val monthWorkedCount = monthWorkLogs.count { it.worked }
  val monthOffCount = monthWorkLogs.count { !it.worked }
  val monthAttendancePct =
    if (monthWorkedCount + monthOffCount > 0) {
      ((monthWorkedCount.toDouble() / (monthWorkedCount + monthOffCount)) * 100.0).roundToInt()
    } else {
      0
    }

  LazyColumn(
    modifier = modifier.fillMaxSize().testTag("attendance_calendar_pane"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // Monthly summary header & Jalali/Gregorian switch
    item {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        ReportStatCard(
          label = strings.monthlySummaryTitle,
          primaryValue = "$monthWorkedCount ${strings.workedDaysUnit}",
          secondaryValue = "$monthOffCount ${strings.offDaysUnit}",
          modifier = Modifier.weight(1f),
        )
        ReportStatCard(
          label = strings.attendanceRateLabel,
          primaryValue = "$monthAttendancePct%",
          secondaryValue = monthHeaderTitle,
          modifier = Modifier.weight(1f),
        )
      }
    }

    item {
      SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        SegmentedButton(
          selected = isJalali,
          onClick = { isJalali = true },
          shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
        ) {
          Text(strings.jalaliTab)
        }
        SegmentedButton(
          selected = !isJalali,
          onClick = { isJalali = false },
          shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
        ) {
          Text(strings.gregorianTab)
        }
      }
    }

    // Calendar grid card
    item {
      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            IconButton(
              onClick = {
                if (isJalali) {
                  if (curJMonth == 1) {
                    curJMonth = 12
                    curJYear -= 1
                  } else curJMonth -= 1
                } else {
                  if (curGMonth == 1) {
                    curGMonth = 12
                    curGYear -= 1
                  } else curGMonth -= 1
                }
              }
            ) {
              Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = null)
            }
            Text(
              text = monthHeaderTitle,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            IconButton(
              onClick = {
                if (isJalali) {
                  if (curJMonth == 12) {
                    curJMonth = 1
                    curJYear += 1
                  } else curJMonth += 1
                } else {
                  if (curGMonth == 12) {
                    curGMonth = 1
                    curGYear += 1
                  } else curGMonth += 1
                }
              }
            ) {
              Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
            }
          }

          val headers =
            when {
              isJalali && isTr -> JalaliCalendar.jalaliWeekDaysShortTr
              isJalali -> JalaliCalendar.jalaliWeekDaysShortFa
              isTr -> JalaliCalendar.gregorianWeekDaysShortTr
              else -> JalaliCalendar.gregorianWeekDaysShortFa
            }
          Row(modifier = Modifier.fillMaxWidth()) {
            headers.forEach { w ->
              Text(
                text = w,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
              )
            }
          }

          val totalCells = firstWeekdayIdx + monthDaysCount
          val rowsCount = (totalCells + 6) / 7
          for (r in 0 until rowsCount) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              for (c in 0 until 7) {
                val cellIndex = r * 7 + c
                val dayNum = cellIndex - firstWeekdayIdx + 1
                if (dayNum in 1..monthDaysCount) {
                  val dual = monthDayDuals[dayNum - 1]
                  val dayLogs = logsByDate[dual.dateIso].orEmpty()
                  val dayPays = paysByDate[dual.dateIso].orEmpty()
                  val hasWorked = dayLogs.any { it.worked }
                  val hasOvertime =
                    dayLogs.any { it.worked && WorkShiftType.fromCode(it.shiftType) == WorkShiftType.OVERTIME }
                  val hasOff = dayLogs.any { !it.worked }
                  val isSelected = selectedDateIso == dual.dateIso

                  val bg =
                    when {
                      hasWorked -> BlueprintSafeGreen.copy(alpha = 0.22f)
                      hasOff -> BlueprintCutWarning.copy(alpha = 0.20f)
                      else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                    }
                  val border =
                    when {
                      isSelected -> BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                      hasOvertime -> BorderStroke(1.2.dp, BlueprintMarkerGold)
                      else -> null
                    }

                  Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = bg,
                    border = border,
                    modifier =
                      Modifier.weight(1f)
                        .height(48.dp)
                        .clickable { selectedDateIso = dual.dateIso },
                  ) {
                    Box(contentAlignment = Alignment.Center) {
                      Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                          text = dayNum.toString(),
                          style = MaterialTheme.typography.labelMedium,
                          fontWeight = if (isSelected || hasWorked) FontWeight.Bold else FontWeight.Normal,
                          color =
                            when {
                              hasWorked -> BlueprintSafeGreen
                              hasOff -> BlueprintCutWarning
                              else -> MaterialTheme.colorScheme.onSurface
                            },
                        )
                        if (dayPays.isNotEmpty()) {
                          Box(
                            modifier =
                              Modifier.size(5.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                          )
                        }
                      }
                    }
                  }
                } else {
                  Spacer(Modifier.weight(1f))
                }
              }
            }
          }

          Text(
            text = strings.tapDayToLogHint,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    // Selected Day Details & Quick Add Worklog Button
    item {
      val selectedDual = JalaliCalendar.fromIsoString(selectedDateIso)
      val dayLogs = logsByDate[selectedDateIso].orEmpty()
      val dayPays = paysByDate[selectedDateIso].orEmpty()

      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "${selectedDual.jalaliStr}  •  ${selectedDual.gregorianDisplay}",
              style = NumericLabelStyle,
              fontWeight = FontWeight.Bold,
            )
            OutlinedButton(
              onClick = { showAddForSelectedDate = true },
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.height(48.dp),
            ) {
              Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text(strings.logWorkDayBtn, style = MaterialTheme.typography.labelSmall)
            }
          }

          if (dayLogs.isEmpty() && dayPays.isEmpty()) {
            Text(
              text = strings.emptyLedgerText,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          } else {
            dayLogs.forEach { w ->
              val wLira = AccountUiState.effectiveWorkLira(w)
              Text(
                text =
                  if (w.worked) {
                    "✓ ${w.craftsmanName.ifBlank { strings.workedYes }} • +${formatLiraAmount(wLira)} ${strings.liraUnit}"
                  } else {
                    "✕ ${strings.workedNoHoliday}"
                  },
                style = MaterialTheme.typography.bodySmall,
                color = if (w.worked) BlueprintSafeGreen else BlueprintCutWarning,
              )
            }
            dayPays.forEach { p ->
              val pLira = AccountUiState.effectivePaymentLira(p)
              Text(
                text = "₺ ${p.craftsmanName}: ${formatLiraAmount(pLira)} ${strings.liraUnit} (≈ ${formatTomanFromLira(pLira, liraRate)} ${strings.tomanUnit})",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
              )
            }
          }
        }
      }
    }
  }

  if (showAddForSelectedDate) {
    WorkLogDialog(
      craftsmen = accountState.craftsmen,
      defaultWageLira = accountState.effectiveDefaultDailyWageLira,
      liraRateToman = liraRate,
      initialDateIso = selectedDateIso,
      onDismiss = { showAddForSelectedDate = false },
      onSave = { entry ->
        onAddWorkLog(entry)
        showAddForSelectedDate = false
      },
    )
  }
}

@Composable
private fun ReportStatCard(
  label: String,
  primaryValue: String,
  secondaryValue: String,
  modifier: Modifier = Modifier,
) {
  Card(
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
    modifier = modifier,
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = primaryValue,
        style = NumericLabelStyle,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = secondaryValue,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.primary,
      )
    }
  }
}

@Composable
private fun SitePhotosPane(
  accountState: AccountUiState,
  onAddSitePhoto: (SitePhotoEntry) -> Unit,
  onDeleteSitePhoto: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  val context = LocalContext.current

  var showAddDialog by remember { mutableStateOf(false) }
  var previewPhoto by remember { mutableStateOf<UnifiedGalleryItem?>(null) }

  val galleryItems =
    remember(accountState.sitePhotos, accountState.workLogs) {
      val standalone =
        accountState.sitePhotos.map { p ->
          UnifiedGalleryItem(
            key = "site_${p.id}",
            title = p.title,
            craftsmanName = p.craftsmanName,
            dateIso = p.dateIso,
            jalaliDateStr = p.jalaliDateStr,
            localPath = p.localPath,
            caption = p.caption,
            sitePhotoId = p.id,
            isFromWorkLog = false,
          )
        }
      val fromWorkLogs =
        accountState.workLogs
          .filter { !it.photoPath.isNullOrBlank() && File(it.photoPath).exists() }
          .map { w ->
            UnifiedGalleryItem(
              key = "work_${w.id}",
              title = w.projectTitle?.takeIf { it.isNotBlank() } ?: strings.logWorkDayBtn,
              craftsmanName = w.craftsmanName.takeIf { it.isNotBlank() },
              dateIso = w.dateIso,
              jalaliDateStr = w.jalaliDateStr,
              localPath = w.photoPath!!,
              caption = w.note,
              sitePhotoId = null,
              isFromWorkLog = true,
            )
          }
      (standalone + fromWorkLogs).sortedByDescending { it.dateIso }
    }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Button(
        onClick = { showAddDialog = true },
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("add_site_photo_btn"),
      ) {
        Icon(Icons.Outlined.AddAPhoto, contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(strings.addSitePhotoBtn)
      }
    }

    if (galleryItems.isEmpty()) {
      item {
        Card(
          shape = RoundedCornerShape(16.dp),
          colors =
            CardDefaults.cardColors(
              containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            ),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Outlined.PhotoLibrary,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(36.dp),
            )
            Text(
              text = strings.noPhotosYet,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    } else {
      items(galleryItems, key = { it.key }) { photo ->
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
          modifier = Modifier.fillMaxWidth().clickable { previewPhoto = photo },
        ) {
          Column {
            AsyncImage(
              model = File(photo.localPath),
              contentDescription = photo.title,
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxWidth().height(190.dp),
            )
            Row(
              modifier = Modifier.fillMaxWidth().padding(12.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Text(
                    text = photo.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                  )
                  if (photo.isFromWorkLog) {
                    Surface(
                      shape = RoundedCornerShape(6.dp),
                      color = BlueprintSafeGreen.copy(alpha = 0.14f),
                    ) {
                      Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                      ) {
                        Icon(
                          imageVector = Icons.Rounded.Work,
                          contentDescription = null,
                          tint = BlueprintSafeGreen,
                          modifier = Modifier.size(12.dp),
                        )
                        Text(
                          text = strings.workedYes,
                          style = MaterialTheme.typography.labelSmall,
                          color = BlueprintSafeGreen,
                        )
                      }
                    }
                  }
                }
                Text(
                  text =
                    listOfNotNull(
                      photo.jalaliDateStr,
                      photo.craftsmanName?.takeIf { it.isNotBlank() },
                    ).joinToString(" • "),
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (!photo.caption.isNullOrBlank()) {
                  Text(
                    text = photo.caption,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
              if (photo.sitePhotoId != null) {
                IconButton(onClick = { onDeleteSitePhoto(photo.sitePhotoId) }) {
                  Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = strings.deleteLabel,
                    tint = MaterialTheme.colorScheme.error,
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  if (showAddDialog) {
    AddSitePhotoDialog(
      craftsmenNames = accountState.craftsmen.map { it.name },
      onDismiss = { showAddDialog = false },
      onSave = { title, craftsmanName, dateIso, jalaliStr, caption, uri ->
        val savedPath = copyAndCompressImageToInternal(context, uri)
        if (savedPath != null) {
          onAddSitePhoto(
            SitePhotoEntry(
              title = title,
              craftsmanName = craftsmanName.takeIf { it.isNotBlank() },
              dateIso = dateIso,
              jalaliDateStr = jalaliStr,
              localPath = savedPath,
              caption = caption.takeIf { it.isNotBlank() },
            )
          )
        }
        showAddDialog = false
      },
    )
  }

  if (previewPhoto != null) {
    Dialog(onDismissRequest = { previewPhoto = null }) {
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column {
          Box(modifier = Modifier.fillMaxWidth()) {
            AsyncImage(
              model = File(previewPhoto!!.localPath),
              contentDescription = previewPhoto!!.title,
              contentScale = ContentScale.Fit,
              modifier = Modifier.fillMaxWidth().aspectRatio(1f),
            )
            IconButton(
              onClick = { previewPhoto = null },
              modifier =
                Modifier.align(Alignment.TopEnd)
                  .padding(8.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.8f)),
            ) {
              Icon(Icons.Rounded.Close, contentDescription = null)
            }
          }
          Column(modifier = Modifier.padding(14.dp)) {
            Text(previewPhoto!!.title, style = MaterialTheme.typography.titleMedium)
            Text(
              text = "${previewPhoto!!.jalaliDateStr} (${previewPhoto!!.dateIso})",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!previewPhoto!!.caption.isNullOrBlank()) {
              Spacer(Modifier.height(4.dp))
              Text(previewPhoto!!.caption!!, style = MaterialTheme.typography.bodySmall)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun AddSitePhotoDialog(
  craftsmenNames: List<String>,
  onDismiss: () -> Unit,
  onSave: (String, String, String, String, String, Uri) -> Unit,
) {
  val strings = LocalAppStrings.current
  var title by remember { mutableStateOf("") }
  var craftsmanName by remember { mutableStateOf(craftsmenNames.firstOrNull() ?: "") }
  var caption by remember { mutableStateOf("") }
  var selectedDate by remember { mutableStateOf(JalaliCalendar.today()) }
  var showDatePicker by remember { mutableStateOf(false) }
  var pickedUri by remember { mutableStateOf<Uri?>(null) }

  val photoPickerLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.PickVisualMedia(),
      onResult = { uri -> if (uri != null) pickedUri = uri },
    )

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(strings.addSitePhotoBtn) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedButton(
          onClick = {
            photoPickerLauncher.launch(
              PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
          },
          modifier = Modifier.fillMaxWidth().height(48.dp),
        ) {
          Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(if (pickedUri == null) strings.pickPhotoFromGallery else "✓ ${strings.pickPhotoFromGallery}")
        }

        if (pickedUri != null) {
          AsyncImage(
            model = pickedUri,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().height(110.dp).clip(RoundedCornerShape(12.dp)),
          )
        }

        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text(strings.photoTitleLabel) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
          value = craftsmanName,
          onValueChange = { craftsmanName = it },
          label = { Text(strings.craftsmanNameLabel) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )

        Surface(
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          modifier = Modifier.fillMaxWidth().clickable { showDatePicker = true },
        ) {
          Row(
            modifier = Modifier.padding(10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "${selectedDate.jalaliStr} (${selectedDate.gregorianDisplay})",
              style = NumericLabelStyle,
            )
            Icon(Icons.Outlined.CalendarMonth, contentDescription = null)
          }
        }

        OutlinedTextField(
          value = caption,
          onValueChange = { caption = it },
          label = { Text(strings.photoCaptionLabel) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        enabled = pickedUri != null && title.trim().isNotEmpty(),
        onClick = {
          pickedUri?.let { uri ->
            onSave(
              title.trim(),
              craftsmanName.trim(),
              selectedDate.dateIso,
              selectedDate.jalaliStr,
              caption.trim(),
              uri,
            )
          }
        },
      ) {
        Text(strings.saveLabel)
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancelLabel) } },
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

private fun copyAndCompressImageToInternal(context: Context, uri: Uri): String? {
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

private fun sharePlainText(context: Context, content: String) {
  val sendIntent =
    Intent().apply {
      action = Intent.ACTION_SEND
      putExtra(Intent.EXTRA_TEXT, content)
      type = "text/plain"
    }
  val shareIntent = Intent.createChooser(sendIntent, null)
  context.startActivity(shareIntent)
}
