package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.ui.theme.NumericLabelStyle
import com.example.util.DualDate
import com.example.util.JalaliCalendar

@Composable
fun DualDatePickerDialog(
  initialDate: DualDate,
  onDismiss: () -> Unit,
  onDateConfirmed: (DualDate) -> Unit,
) {
  val strings = LocalAppStrings.current
  val isFa = strings.language == AppLanguage.PERSIAN
  val today = remember { JalaliCalendar.today() }

  var isJalaliMode by remember { mutableStateOf(true) }
  var selectedDate by remember { mutableStateOf(initialDate) }

  var viewJYear by remember { mutableIntStateOf(initialDate.jYear) }
  var viewJMonth by remember { mutableIntStateOf(initialDate.jMonth) }
  var viewGYear by remember { mutableIntStateOf(initialDate.gYear) }
  var viewGMonth by remember { mutableIntStateOf(initialDate.gMonth) }

  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 6.dp,
      modifier = Modifier.fillMaxWidth().testTag("dual_date_picker_dialog"),
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text = strings.datePickerTitle,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )

        // Calendar Type Switcher (Jalali vs Gregorian)
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
          SegmentedButton(
            selected = isJalaliMode,
            onClick = { isJalaliMode = true },
            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
          ) {
            Text(strings.jalaliTab)
          }
          SegmentedButton(
            selected = !isJalaliMode,
            onClick = { isJalaliMode = false },
            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
          ) {
            Text(strings.gregorianTab)
          }
        }

        // Dual Live Preview Card
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.primaryContainer,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column {
              Text(
                text = strings.jalaliTab,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
              )
              Text(
                text = selectedDate.jalaliStr,
                style = NumericLabelStyle,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
              )
            }
            Column(horizontalAlignment = Alignment.End) {
              Text(
                text = strings.gregorianTab,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
              )
              Text(
                text = selectedDate.gregorianDisplay,
                style = NumericLabelStyle,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
              )
            }
          }
        }

        // Month & Year Stepper
        val monthTitle =
          if (isJalaliMode) {
            val names =
              if (isFa) JalaliCalendar.jalaliMonthsFa else JalaliCalendar.jalaliMonthsTr
            "${names[viewJMonth - 1]} $viewJYear"
          } else {
            val names =
              if (isFa) JalaliCalendar.gregorianMonthsFa else JalaliCalendar.gregorianMonthsTr
            "${names[viewGMonth - 1]} $viewGYear"
          }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(
            onClick = {
              if (isJalaliMode) {
                if (viewJMonth == 1) {
                  viewJMonth = 12
                  viewJYear--
                } else viewJMonth--
              } else {
                if (viewGMonth == 1) {
                  viewGMonth = 12
                  viewGYear--
                } else viewGMonth--
              }
            }
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
              contentDescription = "ماه قبل",
            )
          }

          Text(
            text = monthTitle,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )

          IconButton(
            onClick = {
              if (isJalaliMode) {
                if (viewJMonth == 12) {
                  viewJMonth = 1
                  viewJYear++
                } else viewJMonth++
              } else {
                if (viewGMonth == 12) {
                  viewGMonth = 1
                  viewGYear++
                } else viewGMonth++
              }
            }
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
              contentDescription = "ماه بعد",
            )
          }
        }

        // Weekday Labels
        val weekLabels =
          if (isJalaliMode) {
            if (isFa) JalaliCalendar.jalaliWeekDaysShortFa else JalaliCalendar.jalaliWeekDaysShortTr
          } else {
            if (isFa) JalaliCalendar.gregorianWeekDaysShortFa
            else JalaliCalendar.gregorianWeekDaysShortTr
          }

        Row(modifier = Modifier.fillMaxWidth()) {
          weekLabels.forEach { wd ->
            Text(
              text = wd,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center,
              modifier = Modifier.weight(1f),
            )
          }
        }

        // Calendar Day Grid
        val daysInMonth =
          if (isJalaliMode) JalaliCalendar.jalaliMonthLength(viewJYear, viewJMonth)
          else JalaliCalendar.gregorianMonthLength(viewGYear, viewGMonth)

        val firstOffset =
          if (isJalaliMode) {
            val (gy, gm, gd) = JalaliCalendar.jalaliToGregorian(viewJYear, viewJMonth, 1)
            JalaliCalendar.jalaliDayOfWeekIndex(gy, gm, gd)
          } else {
            JalaliCalendar.gregorianDayOfWeekIndex(viewGYear, viewGMonth, 1)
          }

        val totalCells = firstOffset + daysInMonth
        val rows = (totalCells + 6) / 7

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          for (r in 0 until rows) {
            Row(modifier = Modifier.fillMaxWidth()) {
              for (c in 0 until 7) {
                val cellIndex = r * 7 + c
                val dayNum = cellIndex - firstOffset + 1
                if (dayNum < 1 || dayNum > daysInMonth) {
                  Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                } else {
                  val isSelected =
                    if (isJalaliMode) {
                      selectedDate.jYear == viewJYear &&
                        selectedDate.jMonth == viewJMonth &&
                        selectedDate.jDay == dayNum
                    } else {
                      selectedDate.gYear == viewGYear &&
                        selectedDate.gMonth == viewGMonth &&
                        selectedDate.gDay == dayNum
                    }
                  val isToday =
                    if (isJalaliMode) {
                      today.jYear == viewJYear &&
                        today.jMonth == viewJMonth &&
                        today.jDay == dayNum
                    } else {
                      today.gYear == viewGYear &&
                        today.gMonth == viewGMonth &&
                        today.gDay == dayNum
                    }

                  Box(
                    modifier =
                      Modifier.weight(1f)
                        .aspectRatio(1f)
                        .padding(2.dp)
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .background(
                          when {
                            isSelected -> MaterialTheme.colorScheme.primary
                            isToday -> MaterialTheme.colorScheme.secondaryContainer
                            else -> androidx.compose.ui.graphics.Color.Transparent
                          }
                        )
                        .clickable {
                          val nextDate =
                            if (isJalaliMode) {
                              JalaliCalendar.fromJalali(viewJYear, viewJMonth, dayNum)
                            } else {
                              JalaliCalendar.fromGregorian(viewGYear, viewGMonth, dayNum)
                            }
                          selectedDate = nextDate
                          viewJYear = nextDate.jYear
                          viewJMonth = nextDate.jMonth
                          viewGYear = nextDate.gYear
                          viewGMonth = nextDate.gMonth
                        },
                    contentAlignment = Alignment.Center,
                  ) {
                    Text(
                      text = dayNum.toString(),
                      style = NumericLabelStyle,
                      color =
                        when {
                          isSelected -> MaterialTheme.colorScheme.onPrimary
                          isToday -> MaterialTheme.colorScheme.onSecondaryContainer
                          else -> MaterialTheme.colorScheme.onSurface
                        },
                    )
                  }
                }
              }
            }
          }
        }

        // Bottom Actions
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          TextButton(
            onClick = {
              selectedDate = today
              viewJYear = today.jYear
              viewJMonth = today.jMonth
              viewGYear = today.gYear
              viewGMonth = today.gMonth
            }
          ) {
            Text(strings.todayBtn)
          }

          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = onDismiss) { Text(strings.cancelLabel) }
            Button(
              onClick = { onDateConfirmed(selectedDate) },
              modifier = Modifier.testTag("confirm_dual_date_btn"),
            ) {
              Text(strings.confirmDateBtn)
            }
          }
        }
      }
    }
  }
}
