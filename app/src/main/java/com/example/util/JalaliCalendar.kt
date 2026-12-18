package com.example.util

import java.util.Calendar
import java.util.Locale

data class DualDate(
  val gYear: Int,
  val gMonth: Int,
  val gDay: Int,
  val jYear: Int,
  val jMonth: Int,
  val jDay: Int,
) {
  val dateIso: String
    get() = String.format(Locale.US, "%04d-%02d-%02d", gYear, gMonth, gDay)

  val jalaliStr: String
    get() = String.format(Locale.US, "%04d/%02d/%02d", jYear, jMonth, jDay)

  val gregorianDisplay: String
    get() = String.format(Locale.US, "%04d/%02d/%02d", gYear, gMonth, gDay)
}

object JalaliCalendar {

  val jalaliMonthsFa =
    listOf(
      "فروردین",
      "اردیبهشت",
      "خرداد",
      "تیر",
      "مرداد",
      "شهریور",
      "مهر",
      "آبان",
      "آذر",
      "دی",
      "بهمن",
      "اسفند",
    )

  val jalaliMonthsTr =
    listOf(
      "Ferverdin",
      "Ordibeheşt",
      "Hordad",
      "Tir",
      "Mordad",
      "Şehriver",
      "Mehr",
      "Aban",
      "Azer",
      "Dey",
      "Behmen",
      "İsfend",
    )

  val gregorianMonthsFa =
    listOf(
      "ژانویه",
      "فوریه",
      "مارس",
      "آوریل",
      "مه",
      "ژوئن",
      "ژوئیه",
      "اوت",
      "سپتامبر",
      "اکتبر",
      "نوامبر",
      "دسامبر",
    )

  val gregorianMonthsTr =
    listOf(
      "Ocak",
      "Şubat",
      "Mart",
      "Nisan",
      "Mayıs",
      "Haziran",
      "Temmuz",
      "Ağustos",
      "Eylül",
      "Ekim",
      "Kasım",
      "Aralık",
    )

  val jalaliWeekDaysShortFa = listOf("ش", "ی", "د", "س", "چ", "پ", "ج")
  val jalaliWeekDaysShortTr = listOf("Cmt", "Paz", "Pzt", "Sal", "Çar", "Per", "Cum")

  val gregorianWeekDaysShortFa = listOf("د", "س", "چ", "پ", "ج", "ش", "ی")
  val gregorianWeekDaysShortTr = listOf("Pzt", "Sal", "Çar", "Per", "Cum", "Cmt", "Paz")

  fun today(): DualDate {
    val cal = Calendar.getInstance()
    val gy = cal.get(Calendar.YEAR)
    val gm = cal.get(Calendar.MONTH) + 1
    val gd = cal.get(Calendar.DAY_OF_MONTH)
    return fromGregorian(gy, gm, gd)
  }

  fun fromGregorian(gYear: Int, gMonth: Int, gDay: Int): DualDate {
    val (jy, jm, jd) = gregorianToJalali(gYear, gMonth, gDay)
    return DualDate(gYear, gMonth, gDay, jy, jm, jd)
  }

  fun fromJalali(jYear: Int, jMonth: Int, jDay: Int): DualDate {
    val (gy, gm, gd) = jalaliToGregorian(jYear, jMonth, jDay)
    return DualDate(gy, gm, gd, jYear, jMonth, jDay)
  }

  fun fromIsoString(iso: String): DualDate {
    val parts = iso.split("-")
    if (parts.size != 3) return today()
    val gy = parts[0].toIntOrNull() ?: return today()
    val gm = parts[1].toIntOrNull() ?: return today()
    val gd = parts[2].toIntOrNull() ?: return today()
    return fromGregorian(gy, gm, gd)
  }

  fun gregorianToJalali(gy: Int, gm: Int, gd: Int): Triple<Int, Int, Int> {
    val gDaysInMonth = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
    val gy2 = if (gm > 2) gy + 1 else gy
    var days =
      355666 +
        (365 * gy) +
        ((gy2 + 3) / 4) -
        ((gy2 + 99) / 100) +
        ((gy2 + 399) / 400) +
        gd +
        gDaysInMonth[gm - 1]
    var jy = -1595 + (33 * (days / 12053))
    days %= 12053
    jy += 4 * (days / 1461)
    days %= 1461
    if (days > 365) {
      jy += (days - 1) / 365
      days = (days - 1) % 365
    }
    val jm: Int
    val jd: Int
    if (days < 186) {
      jm = 1 + (days / 31)
      jd = 1 + (days % 31)
    } else {
      jm = 7 + ((days - 186) / 30)
      jd = 1 + ((days - 186) % 30)
    }
    return Triple(jy, jm, jd)
  }

  fun jalaliToGregorian(jy: Int, jm: Int, jd: Int): Triple<Int, Int, Int> {
    val jyAdj = jy + 1595
    var days =
      -355668 +
        (365 * jyAdj) +
        ((jyAdj / 33) * 8) +
        (((jyAdj % 33) + 3) / 4) +
        jd +
        (if (jm < 7) (jm - 1) * 31 else ((jm - 7) * 30) + 186)
    var gy = 400 * (days / 146097)
    days %= 146097
    if (days > 36524) {
      gy += 100 * (--days / 36524)
      days %= 36524
      if (days >= 365) days++
    }
    gy += 4 * (days / 1461)
    days %= 1461
    if (days > 365) {
      gy += (days - 1) / 365
      days = (days - 1) % 365
    }
    var gd = days + 1
    val salA =
      intArrayOf(
        0,
        31,
        if ((gy % 4 == 0 && gy % 100 != 0) || (gy % 400 == 0)) 29 else 28,
        31,
        30,
        31,
        30,
        31,
        31,
        30,
        31,
        30,
        31,
      )
    var gm = 0
    while (gm < 13 && gd > salA[gm]) {
      gd -= salA[gm]
      gm++
    }
    return Triple(gy, gm, gd)
  }

  fun isJalaliLeapYear(jy: Int): Boolean {
    val (_, _, _) = jalaliToGregorian(jy, 12, 30)
    // A 30th Esfand round-trips back to (jy, 12, 30) only if jy is leap
    val (gy, gm, gd) = jalaliToGregorian(jy, 12, 30)
    val (backY, backM, backD) = gregorianToJalali(gy, gm, gd)
    return backY == jy && backM == 12 && backD == 30
  }

  fun jalaliMonthLength(jy: Int, jm: Int): Int =
    when {
      jm in 1..6 -> 31
      jm in 7..11 -> 30
      isJalaliLeapYear(jy) -> 30
      else -> 29
    }

  fun gregorianMonthLength(gy: Int, gm: Int): Int =
    when (gm) {
      1, 3, 5, 7, 8, 10, 12 -> 31
      4, 6, 9, 11 -> 30
      2 -> if ((gy % 4 == 0 && gy % 100 != 0) || (gy % 400 == 0)) 29 else 28
      else -> 30
    }

  /** Returns 0 = Saturday .. 6 = Friday (for Jalali calendar grid) */
  fun jalaliDayOfWeekIndex(gy: Int, gm: Int, gd: Int): Int {
    val cal = Calendar.getInstance()
    cal.set(gy, gm - 1, gd)
    return when (cal.get(Calendar.DAY_OF_WEEK)) {
      Calendar.SATURDAY -> 0
      Calendar.SUNDAY -> 1
      Calendar.MONDAY -> 2
      Calendar.TUESDAY -> 3
      Calendar.WEDNESDAY -> 4
      Calendar.THURSDAY -> 5
      Calendar.FRIDAY -> 6
      else -> 0
    }
  }

  /** Returns 0 = Monday .. 6 = Sunday (for Gregorian calendar grid) */
  fun gregorianDayOfWeekIndex(gy: Int, gm: Int, gd: Int): Int {
    val cal = Calendar.getInstance()
    cal.set(gy, gm - 1, gd)
    return when (cal.get(Calendar.DAY_OF_WEEK)) {
      Calendar.MONDAY -> 0
      Calendar.TUESDAY -> 1
      Calendar.WEDNESDAY -> 2
      Calendar.THURSDAY -> 3
      Calendar.FRIDAY -> 4
      Calendar.SATURDAY -> 5
      Calendar.SUNDAY -> 6
      else -> 0
    }
  }

  fun daysBetweenIso(startIso: String, endIso: String): Int {
    val startCal = isoToCalendar(startIso) ?: return 0
    val endCal = isoToCalendar(endIso) ?: return 0
    val diffMs = endCal.timeInMillis - startCal.timeInMillis
    return (diffMs / 86_400_000L).toInt()
  }

  fun addDaysIso(startIso: String, days: Int): String {
    val cal = isoToCalendar(startIso) ?: Calendar.getInstance()
    cal.add(Calendar.DAY_OF_MONTH, days)
    return String.format(
      Locale.US,
      "%04d-%02d-%02d",
      cal.get(Calendar.YEAR),
      cal.get(Calendar.MONTH) + 1,
      cal.get(Calendar.DAY_OF_MONTH),
    )
  }

  private fun isoToCalendar(iso: String): Calendar? {
    val parts = iso.split("-")
    if (parts.size != 3) return null
    val y = parts[0].toIntOrNull() ?: return null
    val m = parts[1].toIntOrNull() ?: return null
    val d = parts[2].toIntOrNull() ?: return null
    return Calendar.getInstance().apply {
      set(y, m - 1, d, 12, 0, 0)
      set(Calendar.MILLISECOND, 0)
    }
  }
}
