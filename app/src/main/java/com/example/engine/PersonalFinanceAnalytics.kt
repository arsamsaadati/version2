package com.example.engine

import com.example.data.PaymentEntry
import com.example.data.PersonalAccount
import com.example.data.PersonalAccountType
import com.example.data.PersonalCategory
import com.example.data.PersonalEntryType
import com.example.data.PersonalFinanceEntry
import com.example.data.PersonalPurchaseGoal
import com.example.data.WorkLogEntry
import com.example.i18n.formatLiraAmount
import com.example.i18n.formatMoney
import com.example.util.DualDate
import com.example.util.JalaliCalendar
import com.example.viewmodel.AccountUiState
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.roundToLong

enum class DueMaturityStatus {
  OVERDUE,
  DUE_SOON,
  UPCOMING,
}

data class AccountBalanceSummary(
  val account: PersonalAccount,
  val computedBalanceToman: Long,
  val inflowToman: Long,
  val outflowToman: Long,
  val entryCount: Int,
)

data class CounterpartyLedgerSummary(
  val counterparty: String,
  val openReceivableToman: Long,
  val openDebtToman: Long,
  val settledReceivableToman: Long,
  val settledDebtToman: Long,
  val netBalanceToman: Long,
  val openItemCount: Int,
)

data class DueItemAlert(
  val entry: PersonalFinanceEntry,
  val isDebt: Boolean,
  val daysUntilDue: Int,
  val status: DueMaturityStatus,
)

data class MonthlyCashflowPoint(
  val monthKey: String,
  val inflowToman: Long,
  val expenseToman: Long,
  val netToman: Long,
)

data class CategoryExpenseBreakdown(
  val category: PersonalCategory,
  val totalToman: Long,
  val entryCount: Int,
  val shareFraction: Float,
  val suggestedCutPercent: Int,
  val potentialSavingsToman: Long,
)

data class GoalMastermindProjection(
  val goal: PersonalPurchaseGoal,
  val remainingToman: Long,
  val progressFraction: Float,
  val canBuyNowFromCash: Boolean,
  val estimatedMonthsAtCurrentPace: Double?,
  val estimatedMonthsWithOptimization: Double?,
  val topTrimCategories: List<CategoryExpenseBreakdown>,
)

data class CategoryBudgetStatus(
  val category: PersonalCategory,
  val budgetCapToman: Long,
  val spentThisMonthToman: Long,
  val remainingToman: Long,
  val usageFraction: Float,
  val isOverBudget: Boolean,
)

data class InvoiceLineItem(
  val title: String,
  val qty: Double,
  val unitPriceToman: Long,
) {
  val lineTotalToman: Long
    get() = (qty.coerceAtLeast(0.0) * unitPriceToman.coerceAtLeast(0L)).roundToLong()
}

data class WorkProjectSummary(
  val projectTitle: String,
  val workedDays: Int,
  val totalAreaSqM: Double,
  val totalEarnedLira: Double,
  val totalEarnedToman: Long,
  val liraPerSqm: Double,
)

data class PersonalMastermindSummary(
  val totalInflowToman: Long = 0L,
  val totalExpenseToman: Long = 0L,
  val settledDebtToman: Long = 0L,
  val settledReceivableToman: Long = 0L,
  val openingAccountsToman: Long = 0L,
  val cashAvailableToman: Long = 0L,
  val openDebtToman: Long = 0L,
  val openReceivableToman: Long = 0L,
  val openDebtCount: Int = 0,
  val openReceivableCount: Int = 0,
  val netWorthToman: Long = 0L,
  val netMonthlyFlowToman: Long = 0L,
  val expenseRatioPercent: Int = 0,
  val savingsRatePercent: Int = 0,
  val transferVolumeToman: Long = 0L,
  val liquidityRatio: Double = 0.0,
  val accountsBreakdown: List<AccountBalanceSummary> = emptyList(),
  val partyLedger: List<CounterpartyLedgerSummary> = emptyList(),
  val dueAlerts: List<DueItemAlert> = emptyList(),
  val overdueCount: Int = 0,
  val dueSoonCount: Int = 0,
  val monthlyCashflows: List<MonthlyCashflowPoint> = emptyList(),
  val categoryBreakdown: List<CategoryExpenseBreakdown> = emptyList(),
  val budgetStatuses: List<CategoryBudgetStatus> = emptyList(),
  val exceededBudgetCount: Int = 0,
  val reducibleSavingsPotentialToman: Long = 0L,
  val goalProjections: List<GoalMastermindProjection> = emptyList(),
)

/**
 * Commercial-grade Personal Accounting & Double-Entry Analytics Engine.
 * Supports multi-account cashboxes/banks, internal transfers, counterparty sub-ledgers,
 * cheque/debt maturity aging, Balance Sheet / P&L ratios, monthly budgets, invoice generation,
 * and goal simulations.
 */
object PersonalFinanceAnalytics {

  fun analyze(
    entries: List<PersonalFinanceEntry>,
    goals: List<PersonalPurchaseGoal>,
    accounts: List<PersonalAccount> = emptyList(),
    todayIso: String = JalaliCalendar.today().dateIso,
    categoryBudgets: Map<String, Long> = emptyMap(),
  ): PersonalMastermindSummary {
    val balanceIns =
      entries.filter { PersonalEntryType.fromCode(it.entryType) == PersonalEntryType.BALANCE_IN }
    val expenses =
      entries.filter { PersonalEntryType.fromCode(it.entryType) == PersonalEntryType.EXPENSE }
    val debts =
      entries.filter { PersonalEntryType.fromCode(it.entryType) == PersonalEntryType.DEBT }
    val receivables =
      entries.filter { PersonalEntryType.fromCode(it.entryType) == PersonalEntryType.RECEIVABLE }
    val transfers =
      entries.filter { PersonalEntryType.fromCode(it.entryType) == PersonalEntryType.TRANSFER }

    val openingTotal = accounts.sumOf { it.openingBalanceToman }
    val totalInflow = balanceIns.sumOf { it.amountToman.coerceAtLeast(0L) }
    val totalExpense = expenses.sumOf { it.amountToman.coerceAtLeast(0L) }
    val settledDebt = debts.filter { it.settled }.sumOf { it.amountToman.coerceAtLeast(0L) }
    val settledReceivable =
      receivables.filter { it.settled }.sumOf { it.amountToman.coerceAtLeast(0L) }
    val transferVolume = transfers.sumOf { it.amountToman.coerceAtLeast(0L) }

    val cashAvailable =
      openingTotal + totalInflow + settledReceivable - totalExpense - settledDebt
    val openDebts = debts.filter { !it.settled }
    val openReceivables = receivables.filter { !it.settled }
    val openDebtToman = openDebts.sumOf { it.amountToman.coerceAtLeast(0L) }
    val openReceivableToman = openReceivables.sumOf { it.amountToman.coerceAtLeast(0L) }
    val netWorth = cashAvailable + openReceivableToman - openDebtToman

    // Multi-Account Cashboxes & Bank Ledgers
    val accountSummaries = buildAccountSummaries(accounts, entries)

    // Counterparties Sub-Ledger (Parties Receivable/Payable)
    val partyLedger = buildPartyLedger(entries)

    // Cheques & Installment Due Alerts
    val dueAlerts = buildDueAlerts(entries, todayIso)
    val overdueCount = dueAlerts.count { it.status == DueMaturityStatus.OVERDUE }
    val dueSoonCount = dueAlerts.count { it.status == DueMaturityStatus.DUE_SOON }

    // Monthly P&L Cashflow Trend (up to last 6 active months)
    val monthlyCashflows = buildMonthlyCashflows(entries)

    // Expense Breakdown
    val groupedExpenses = expenses.groupBy { PersonalCategory.fromCode(it.category) }
    val breakdown =
      groupedExpenses.entries
        .map { (cat, list) ->
          val sum = list.sumOf { it.amountToman.coerceAtLeast(0L) }
          val share =
            if (totalExpense > 0L) (sum.toFloat() / totalExpense.toFloat()).coerceIn(0f, 1f)
            else 0f
          val cutPct =
            when {
              !cat.reducibleByUser -> 0
              cat == PersonalCategory.LEISURE -> 30
              cat == PersonalCategory.FOOD -> 15
              cat == PersonalCategory.TRANSPORT -> 20
              else -> 15
            }
          val savePot = ((sum * cutPct) / 100.0).roundToLong()
          CategoryExpenseBreakdown(
            category = cat,
            totalToman = sum,
            entryCount = list.size,
            shareFraction = share,
            suggestedCutPercent = cutPct,
            potentialSavingsToman = savePot,
          )
        }
        .sortedByDescending { it.totalToman }

    val reduciblePotential = breakdown.sumOf { it.potentialSavingsToman }

    val activeDates = entries.mapNotNull { it.dateIso.takeIf { d -> d.length == 10 } }.distinct()
    val distinctMonths =
      activeDates.map { it.substring(0, 7) }.distinct().size.coerceAtLeast(1)

    val avgMonthlyInflow = (totalInflow + settledReceivable) / distinctMonths.toDouble()
    val avgMonthlyExpense = totalExpense / distinctMonths.toDouble()
    val currentMonthlyNet = (avgMonthlyInflow - avgMonthlyExpense).roundToLong()
    val monthlyReducibleGain = (reduciblePotential / distinctMonths.toDouble()).roundToLong()
    val optimizedMonthlyNet = currentMonthlyNet + monthlyReducibleGain

    val topReducible =
      breakdown.filter { it.suggestedCutPercent > 0 && it.potentialSavingsToman > 0L }.take(3)

    val projections =
      goals.map { goal ->
        val effectiveTarget = goal.targetToman.coerceAtLeast(1L)
        val effectiveSaved = goal.savedToman.coerceIn(0L, effectiveTarget)
        val remaining = (effectiveTarget - effectiveSaved).coerceAtLeast(0L)
        val progress = (effectiveSaved.toFloat() / effectiveTarget.toFloat()).coerceIn(0f, 1f)
        val canBuyCash = cashAvailable >= remaining && remaining > 0L

        val monthsCurrent =
          when {
            remaining == 0L -> 0.0
            currentMonthlyNet > 0L -> remaining.toDouble() / currentMonthlyNet.toDouble()
            else -> null
          }

        val monthsOptimized =
          when {
            remaining == 0L -> 0.0
            optimizedMonthlyNet > 0L -> remaining.toDouble() / optimizedMonthlyNet.toDouble()
            else -> null
          }

        GoalMastermindProjection(
          goal = goal,
          remainingToman = remaining,
          progressFraction = progress,
          canBuyNowFromCash = canBuyCash,
          estimatedMonthsAtCurrentPace = monthsCurrent,
          estimatedMonthsWithOptimization = monthsOptimized,
          topTrimCategories = topReducible,
        )
      }

    val effectiveInflow = totalInflow + settledReceivable
    val ratioPct =
      if (effectiveInflow > 0L) ((totalExpense * 100.0) / effectiveInflow.toDouble()).roundToLong().toInt().coerceIn(0, 999)
      else if (totalExpense > 0L) 100
      else 0

    val savingsRatePct =
      if (effectiveInflow > 0L) {
        (((effectiveInflow - totalExpense).toDouble() / effectiveInflow.toDouble()) * 100.0)
          .roundToLong()
          .toInt()
          .coerceIn(-999, 100)
      } else 0

    val liquidityRatio =
      if (openDebtToman > 0L) {
        (cashAvailable.coerceAtLeast(0L).toDouble() / openDebtToman.toDouble())
      } else if (cashAvailable > 0L) {
        9.9
      } else {
        1.0
      }

    // Monthly Category Budgets (current month YYYY-MM)
    val monthPrefix = todayIso.take(7)
    val thisMonthExpensesByCat =
      expenses
        .filter { monthPrefix.length == 7 && it.dateIso.startsWith(monthPrefix) }
        .groupBy { PersonalCategory.fromCode(it.category) }
        .mapValues { (_, list) -> list.sumOf { it.amountToman.coerceAtLeast(0L) } }
    val budgetStatuses =
      categoryBudgets.entries
        .mapNotNull { (code, cap) ->
          if (cap <= 0L) return@mapNotNull null
          val cat = PersonalCategory.fromCode(code)
          val spent = thisMonthExpensesByCat[cat] ?: 0L
          val fraction = (spent.toFloat() / cap.toFloat()).coerceAtLeast(0f)
          CategoryBudgetStatus(
            category = cat,
            budgetCapToman = cap,
            spentThisMonthToman = spent,
            remainingToman = cap - spent,
            usageFraction = fraction,
            isOverBudget = spent > cap,
          )
        }
        .sortedByDescending { it.usageFraction }
    val exceededBudgetCount = budgetStatuses.count { it.isOverBudget }

    return PersonalMastermindSummary(
      totalInflowToman = totalInflow,
      totalExpenseToman = totalExpense,
      settledDebtToman = settledDebt,
      settledReceivableToman = settledReceivable,
      openingAccountsToman = openingTotal,
      cashAvailableToman = cashAvailable,
      openDebtToman = openDebtToman,
      openReceivableToman = openReceivableToman,
      openDebtCount = openDebts.size,
      openReceivableCount = openReceivables.size,
      netWorthToman = netWorth,
      netMonthlyFlowToman = currentMonthlyNet,
      expenseRatioPercent = ratioPct,
      savingsRatePercent = savingsRatePct,
      transferVolumeToman = transferVolume,
      liquidityRatio = liquidityRatio,
      accountsBreakdown = accountSummaries,
      partyLedger = partyLedger,
      dueAlerts = dueAlerts,
      overdueCount = overdueCount,
      dueSoonCount = dueSoonCount,
      monthlyCashflows = monthlyCashflows,
      categoryBreakdown = breakdown,
      budgetStatuses = budgetStatuses,
      exceededBudgetCount = exceededBudgetCount,
      reducibleSavingsPotentialToman = reduciblePotential,
      goalProjections = projections,
    )
  }

  private fun buildAccountSummaries(
    accounts: List<PersonalAccount>,
    entries: List<PersonalFinanceEntry>,
  ): List<AccountBalanceSummary> {
    if (accounts.isEmpty()) return emptyList()
    val defaultAccountId = accounts.firstOrNull { it.isDefault }?.id ?: accounts.first().id
    val accountIds = accounts.map { it.id }.toSet()

    val inflows = mutableMapOf<String, Long>()
    val outflows = mutableMapOf<String, Long>()
    val counts = mutableMapOf<String, Int>()

    fun resolveAcc(raw: String?): String =
      if (!raw.isNullOrBlank() && accountIds.contains(raw)) raw else defaultAccountId

    for (e in entries) {
      val amount = e.amountToman.coerceAtLeast(0L)
      val type = PersonalEntryType.fromCode(e.entryType)
      val srcId = resolveAcc(e.accountId)
      counts[srcId] = (counts[srcId] ?: 0) + 1

      when (type) {
        PersonalEntryType.BALANCE_IN -> {
          inflows[srcId] = (inflows[srcId] ?: 0L) + amount
        }
        PersonalEntryType.EXPENSE -> {
          outflows[srcId] = (outflows[srcId] ?: 0L) + amount
        }
        PersonalEntryType.DEBT -> {
          if (e.settled) outflows[srcId] = (outflows[srcId] ?: 0L) + amount
        }
        PersonalEntryType.RECEIVABLE -> {
          if (e.settled) inflows[srcId] = (inflows[srcId] ?: 0L) + amount
        }
        PersonalEntryType.TRANSFER -> {
          val dstId = resolveAcc(e.toAccountId)
          if (srcId != dstId) {
            outflows[srcId] = (outflows[srcId] ?: 0L) + amount
            inflows[dstId] = (inflows[dstId] ?: 0L) + amount
            counts[dstId] = (counts[dstId] ?: 0) + 1
          }
        }
      }
    }

    return accounts.map { acc ->
      val inc = inflows[acc.id] ?: 0L
      val out = outflows[acc.id] ?: 0L
      AccountBalanceSummary(
        account = acc,
        computedBalanceToman = acc.openingBalanceToman + inc - out,
        inflowToman = inc,
        outflowToman = out,
        entryCount = counts[acc.id] ?: 0,
      )
    }
  }

  private fun buildPartyLedger(entries: List<PersonalFinanceEntry>): List<CounterpartyLedgerSummary> {
    val byParty = linkedMapOf<String, MutableList<PersonalFinanceEntry>>()
    for (e in entries) {
      val party = e.counterparty?.trim().orEmpty()
      if (party.isEmpty()) continue
      byParty.getOrPut(party) { mutableListOf() }.add(e)
    }
    return byParty.entries
      .map { (party, list) ->
        var openRec = 0L
        var openDebt = 0L
        var settledRec = 0L
        var settledDebt = 0L
        var openCount = 0
        for (e in list) {
          val amt = e.amountToman.coerceAtLeast(0L)
          when (PersonalEntryType.fromCode(e.entryType)) {
            PersonalEntryType.RECEIVABLE ->
              if (e.settled) settledRec += amt
              else {
                openRec += amt
                openCount++
              }
            PersonalEntryType.DEBT ->
              if (e.settled) settledDebt += amt
              else {
                openDebt += amt
                openCount++
              }
            PersonalEntryType.BALANCE_IN -> settledRec += amt
            PersonalEntryType.EXPENSE -> settledDebt += amt
            PersonalEntryType.TRANSFER -> Unit
          }
        }
        CounterpartyLedgerSummary(
          counterparty = party,
          openReceivableToman = openRec,
          openDebtToman = openDebt,
          settledReceivableToman = settledRec,
          settledDebtToman = settledDebt,
          netBalanceToman = openRec - openDebt,
          openItemCount = openCount,
        )
      }
      .sortedWith(
        compareByDescending<CounterpartyLedgerSummary> {
          it.openReceivableToman + it.openDebtToman
        }.thenBy { it.counterparty }
      )
  }

  private fun buildDueAlerts(
    entries: List<PersonalFinanceEntry>,
    todayIso: String,
  ): List<DueItemAlert> {
    val todayDay = isoToEpochDays(todayIso) ?: return emptyList()
    return entries
      .mapNotNull { entry ->
        if (entry.settled) return@mapNotNull null
        val type = PersonalEntryType.fromCode(entry.entryType)
        if (type != PersonalEntryType.DEBT && type != PersonalEntryType.RECEIVABLE) {
          return@mapNotNull null
        }
        val dueIso = entry.dueDateIso?.takeIf { it.length == 10 } ?: return@mapNotNull null
        val dueDay = isoToEpochDays(dueIso) ?: return@mapNotNull null
        val delta = (dueDay - todayDay).toInt()
        val status =
          when {
            delta < 0 -> DueMaturityStatus.OVERDUE
            delta <= 7 -> DueMaturityStatus.DUE_SOON
            else -> DueMaturityStatus.UPCOMING
          }
        DueItemAlert(
          entry = entry,
          isDebt = type == PersonalEntryType.DEBT,
          daysUntilDue = delta,
          status = status,
        )
      }
      .sortedBy { it.daysUntilDue }
  }

  private fun buildMonthlyCashflows(entries: List<PersonalFinanceEntry>): List<MonthlyCashflowPoint> {
    val grouped = sortedMapOf<String, Pair<Long, Long>>()
    for (e in entries) {
      val iso = e.dateIso
      if (iso.length < 7) continue
      val ym = iso.substring(0, 7)
      val cur = grouped[ym] ?: (0L to 0L)
      val amt = e.amountToman.coerceAtLeast(0L)
      val updated =
        when (PersonalEntryType.fromCode(e.entryType)) {
          PersonalEntryType.BALANCE_IN -> (cur.first + amt) to cur.second
          PersonalEntryType.EXPENSE -> cur.first to (cur.second + amt)
          PersonalEntryType.RECEIVABLE -> if (e.settled) (cur.first + amt) to cur.second else cur
          PersonalEntryType.DEBT -> if (e.settled) cur.first to (cur.second + amt) else cur
          PersonalEntryType.TRANSFER -> cur
        }
      grouped[ym] = updated
    }
    return grouped.entries
      .toList()
      .takeLast(6)
      .map { (monthKey, pair) ->
        MonthlyCashflowPoint(
          monthKey = monthKey,
          inflowToman = pair.first,
          expenseToman = pair.second,
          netToman = pair.first - pair.second,
        )
      }
  }

  /** Pure integer Howard Hinnant days-from-civil algorithm (works on all Android API levels & JVM). */
  internal fun isoToEpochDays(iso: String): Long? {
    val parts = iso.trim().split("-")
    if (parts.size != 3) return null
    val yRaw = parts[0].toIntOrNull() ?: return null
    val m = parts[1].toIntOrNull() ?: return null
    val d = parts[2].toIntOrNull() ?: return null
    if (m !in 1..12 || d !in 1..31) return null
    val y = yRaw - if (m <= 2) 1 else 0
    val era = (if (y >= 0) y else y - 399) / 400
    val yoe = y - era * 400
    val doy = (153 * (m + if (m > 2) -3 else 9) + 2) / 5 + d - 1
    val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
    return (era * 146097L + doe - 719468L)
  }

  fun formatCommercialStatement(
    summary: PersonalMastermindSummary,
    todayDual: DualDate = JalaliCalendar.today(),
    isTr: Boolean,
  ): String =
    if (isTr) {
      buildString {
        appendLine("📊 Kişisel Ticari Muhasebe Özeti — ${todayDual.jalaliStr} (${todayDual.gregorianDisplay})")
        appendLine("• Toplam Nakit & Banka Bakiyesi: ${formatMoney(summary.cashAvailableToman)} Toman")
        appendLine("• Açık Alacaklar (${summary.openReceivableCount}): ${formatMoney(summary.openReceivableToman)} Toman")
        appendLine("• Açık Borçlar (${summary.openDebtCount}): ${formatMoney(summary.openDebtToman)} Toman")
        appendLine("• Net Öz Sermaye / Net Varlık: ${formatMoney(summary.netWorthToman)} Toman")
        appendLine("• Toplam Giriş: ${formatMoney(summary.totalInflowToman)} | Toplam Gider: ${formatMoney(summary.totalExpenseToman)} Toman")
        appendLine("• Tasarruf Oranı: %${summary.savingsRatePercent} | Likidite Oranı: ${String.format(Locale.US, "%.2fx", summary.liquidityRatio)}")
        if (summary.accountsBreakdown.isNotEmpty()) {
          appendLine("\n🏦 Hesap ve Kasalar:")
          summary.accountsBreakdown.forEach { acc ->
            appendLine("- ${acc.account.name} (${PersonalAccountType.fromCode(acc.account.accountType).code}): ${formatMoney(acc.computedBalanceToman)} Toman")
          }
        }
        if (summary.dueAlerts.isNotEmpty()) {
          appendLine("\n⏰ Vadesi Gelen Çek/Senet/Borçlar:")
          summary.dueAlerts.take(5).forEach { alert ->
            appendLine("- ${alert.entry.title}: ${formatMoney(alert.entry.amountToman)} Toman (${alert.entry.jalaliDueDateStr ?: alert.entry.dueDateIso})")
          }
        }
      }.trim()
    } else {
      buildString {
        appendLine("📊 ترازنامه و صورت مالی تجاری شخصی — ${todayDual.jalaliStr} (${todayDual.gregorianDisplay})")
        appendLine("• موجودی کل نقد و بانک‌ها: ${formatMoney(summary.cashAvailableToman)} تومان")
        appendLine("• جمع مطالبات باز (${summary.openReceivableCount} فقره): ${formatMoney(summary.openReceivableToman)} تومان")
        appendLine("• جمع بدهی‌های باز (${summary.openDebtCount} فقره): ${formatMoney(summary.openDebtToman)} تومان")
        appendLine("• خالص دارایی / سرمایه واقعی: ${formatMoney(summary.netWorthToman)} تومان")
        appendLine("• درآمد/ورودی دوره: ${formatMoney(summary.totalInflowToman)} | هزینه دوره: ${formatMoney(summary.totalExpenseToman)} تومان")
        appendLine("• نرخ پس‌انداز: ${summary.savingsRatePercent}٪ | نسبت نقدینگی: ${String.format(Locale.US, "%.2fx", summary.liquidityRatio)}")
        if (summary.accountsBreakdown.isNotEmpty()) {
          appendLine("\n🏦 مانده حساب‌ها و صندوق‌ها:")
          summary.accountsBreakdown.forEach { acc ->
            appendLine("- ${acc.account.name}: ${formatMoney(acc.computedBalanceToman)} تومان")
          }
        }
        if (summary.dueAlerts.isNotEmpty()) {
          appendLine("\n⏰ هشدار سررسید چک/سفته/اقساط:")
          summary.dueAlerts.take(5).forEach { alert ->
            appendLine("- ${alert.entry.title}: ${formatMoney(alert.entry.amountToman)} تومان (سررسید: ${alert.entry.jalaliDueDateStr ?: alert.entry.dueDateIso})")
          }
        }
      }.trim()
    }

  fun formatCounterpartyStatement(
    party: CounterpartyLedgerSummary,
    entries: List<PersonalFinanceEntry>,
    todayDual: DualDate = JalaliCalendar.today(),
    isTr: Boolean,
  ): String {
    val partyEntries =
      entries
        .filter { it.counterparty?.trim().equals(party.counterparty.trim(), ignoreCase = true) }
        .sortedByDescending { it.dateIso }
    return if (isTr) {
      buildString {
        appendLine("📒 Cari Hesap Ekstresi: ${party.counterparty} — ${todayDual.jalaliStr}")
        appendLine("• Açık Alacak: ${formatMoney(party.openReceivableToman)} Toman")
        appendLine("• Açık Borç: ${formatMoney(party.openDebtToman)} Toman")
        appendLine("• Net Cari Bakiye: ${formatMoney(party.netBalanceToman)} Toman")
        appendLine("\nHareketler (${partyEntries.size}):")
        partyEntries.forEach { e ->
          val status = if (e.settled) "Kapalı" else "Açık"
          val due = e.jalaliDueDateStr?.let { " | Vade: $it" } ?: ""
          appendLine("- ${e.jalaliDateStr} | ${e.title} | ${formatMoney(e.amountToman)} Toman [$status]$due")
        }
      }.trim()
    } else {
      buildString {
        appendLine("📒 صورت‌حساب معین طرف‌حساب: ${party.counterparty} — ${todayDual.jalaliStr}")
        appendLine("• جمع طلب باز: ${formatMoney(party.openReceivableToman)} تومان")
        appendLine("• جمع بدهی باز: ${formatMoney(party.openDebtToman)} تومان")
        appendLine("• مانده خالص معین: ${formatMoney(party.netBalanceToman)} تومان")
        appendLine("\nگردش اسناد (${partyEntries.size} ردیف):")
        partyEntries.forEach { e ->
          val status = if (e.settled) "تسویه" else "باز"
          val due = e.jalaliDueDateStr?.let { " | سررسید: $it" } ?: ""
          appendLine("- ${e.jalaliDateStr} | ${e.title} | ${formatMoney(e.amountToman)} تومان [$status]$due")
        }
      }.trim()
    }
  }

  fun formatOfficialInvoice(
    invoiceNo: String,
    customerName: String,
    items: List<InvoiceLineItem>,
    taxPercent: Int,
    discountToman: Long,
    liraRate: Long,
    todayDual: DualDate = JalaliCalendar.today(),
    isTr: Boolean,
  ): String {
    val validItems = items.filter { it.title.isNotBlank() && it.lineTotalToman > 0L }
    val subtotal = validItems.sumOf { it.lineTotalToman }
    val safeTax = taxPercent.coerceIn(0, 100)
    val taxAmount = ((subtotal * safeTax) / 100.0).roundToLong()
    val safeDiscount = discountToman.coerceAtLeast(0L).coerceAtMost(subtotal + taxAmount)
    val netPayable = (subtotal + taxAmount - safeDiscount).coerceAtLeast(0L)
    val netLira =
      if (liraRate > 0L) String.format(Locale.US, "%.1f", netPayable.toDouble() / liraRate.toDouble())
      else "0"

    return if (isTr) {
      buildString {
        appendLine("🧾 RESMİ SATIŞ / HAK EDİŞ FATURASI")
        appendLine("Fatura No: ${invoiceNo.ifBlank { "1001" }} • Tarih: ${todayDual.jalaliStr} (${todayDual.gregorianDisplay})")
        appendLine("Müşteri / İşveren: ${customerName.ifBlank { "-" }}")
        appendLine("----------------------------------------")
        validItems.forEachIndexed { idx, item ->
          appendLine("${idx + 1}. ${item.title} | ${item.qty} × ${formatMoney(item.unitPriceToman)} = ${formatMoney(item.lineTotalToman)} Toman")
        }
        appendLine("----------------------------------------")
        appendLine("Ara Toplam: ${formatMoney(subtotal)} Toman")
        if (safeTax > 0) appendLine("KDV / Vergi (%$safeTax): +${formatMoney(taxAmount)} Toman")
        if (safeDiscount > 0L) appendLine("İndirim: -${formatMoney(safeDiscount)} Toman")
        appendLine("NET ÖDENECEK TUTAR: ${formatMoney(netPayable)} Toman (≈ $netLira TL)")
      }.trim()
    } else {
      buildString {
        appendLine("🧾 فاکتور رسمی فروش و صورت‌وضعیت پیمانکاری")
        appendLine("شماره فاکتور: ${invoiceNo.ifBlank { "۱۰۰۱" }} • تاریخ: ${todayDual.jalaliStr} (${todayDual.gregorianDisplay})")
        appendLine("خریدار / کارفرما: ${customerName.ifBlank { "-" }}")
        appendLine("----------------------------------------")
        validItems.forEachIndexed { idx, item ->
          appendLine("${idx + 1}. ${item.title} | مقدار ${item.qty} × فی ${formatMoney(item.unitPriceToman)} = ${formatMoney(item.lineTotalToman)} تومان")
        }
        appendLine("----------------------------------------")
        appendLine("جمع کل ناخالص: ${formatMoney(subtotal)} تومان")
        if (safeTax > 0) appendLine("مالیات / ارزش افزوده ($safeTax٪): +${formatMoney(taxAmount)} تومان")
        if (safeDiscount > 0L) appendLine("تخفیف تجاری: -${formatMoney(safeDiscount)} تومان")
        appendLine("مبلغ نهایی قابل پرداخت: ${formatMoney(netPayable)} تومان (معادل $netLira لیر)")
      }.trim()
    }
  }

  private fun csvCell(raw: String?): String {
    val clean = (raw ?: "").replace("\"", "\"\"").replace("\n", " ").replace("\r", " ")
    return "\"$clean\""
  }

  fun exportEntriesToCsv(
    entries: List<PersonalFinanceEntry>,
    accounts: List<PersonalAccount> = emptyList(),
  ): String {
    val accMap = accounts.associate { it.id to it.name }
    return buildString {
      appendLine("DateISO,JalaliDate,Type,Category,Title,AmountToman,Account,ToAccount,Counterparty,Instrument,ReferenceNo,DueDateJalali,Settled,Note")
      entries.sortedByDescending { it.dateIso }.forEach { e ->
        append(csvCell(e.dateIso)).append(',')
        append(csvCell(e.jalaliDateStr)).append(',')
        append(csvCell(e.entryType)).append(',')
        append(csvCell(e.category)).append(',')
        append(csvCell(e.title)).append(',')
        append(e.amountToman).append(',')
        append(csvCell(e.accountId?.let { accMap[it] } ?: "")).append(',')
        append(csvCell(e.toAccountId?.let { accMap[it] } ?: "")).append(',')
        append(csvCell(e.counterparty)).append(',')
        append(csvCell(e.paymentInstrument)).append(',')
        append(csvCell(e.referenceNo)).append(',')
        append(csvCell(e.jalaliDueDateStr)).append(',')
        append(if (e.settled) "TRUE" else "FALSE").append(',')
        appendLine(csvCell(e.note))
      }
    }.trim()
  }

  fun analyzeWorkProjects(
    workLogs: List<WorkLogEntry>,
    liraRate: Long,
  ): List<WorkProjectSummary> {
    val safeRate = liraRate.coerceAtLeast(1L)
    return workLogs
      .filter { it.worked && (!it.projectTitle.isNullOrBlank() || it.areaSqM > 0.0) }
      .groupBy { it.projectTitle?.trim()?.takeIf { t -> t.isNotEmpty() } ?: "General / عمومی" }
      .map { (title, list) ->
        val totalLira = list.sumOf { AccountUiState.effectiveWorkLira(it) }
        val totalSqm = list.sumOf { it.areaSqM.coerceAtLeast(0.0) }
        WorkProjectSummary(
          projectTitle = title,
          workedDays = list.size,
          totalAreaSqM = totalSqm,
          totalEarnedLira = totalLira,
          totalEarnedToman = (totalLira * safeRate).roundToLong(),
          liraPerSqm = if (totalSqm > 0.1) totalLira / totalSqm else 0.0,
        )
      }
      .sortedByDescending { it.totalEarnedLira }
  }

  fun exportWorkLedgerToCsv(
    workLogs: List<WorkLogEntry>,
    payments: List<PaymentEntry>,
    liraRate: Long,
  ): String {
    val safeRate = liraRate.coerceAtLeast(1L)
    return buildString {
      appendLine("Kind,DateISO,JalaliDate,Craftsman,Worked,Shift,Project,AreaSqM,AmountLira,LiveToman,Method,Note")
      workLogs.sortedByDescending { it.dateIso }.forEach { w ->
        val lira = AccountUiState.effectiveWorkLira(w)
        val toman = (lira * safeRate).roundToLong()
        append("WORK,")
        append(csvCell(w.dateIso)).append(',')
        append(csvCell(w.jalaliDateStr)).append(',')
        append(csvCell(w.craftsmanName)).append(',')
        append(if (w.worked) "YES" else "HOLIDAY").append(',')
        append(csvCell(w.shiftType)).append(',')
        append(csvCell(w.projectTitle)).append(',')
        append(String.format(Locale.US, "%.2f", w.areaSqM)).append(',')
        append(String.format(Locale.US, "%.2f", lira)).append(',')
        append(toman).append(',')
        append(csvCell("")).append(',')
        appendLine(csvCell(w.note))
      }
      payments.sortedByDescending { it.dateIso }.forEach { p ->
        val lira = AccountUiState.effectivePaymentLira(p)
        val toman = (lira * safeRate).roundToLong()
        append("PAYMENT,")
        append(csvCell(p.dateIso)).append(',')
        append(csvCell(p.jalaliDateStr)).append(',')
        append(csvCell(p.craftsmanName)).append(',')
        append("PAID,")
        append(csvCell("")).append(',')
        append(csvCell("")).append(',')
        append("0,")
        append(String.format(Locale.US, "%.2f", lira)).append(',')
        append(toman).append(',')
        append(csvCell(p.paymentMethod)).append(',')
        appendLine(csvCell(p.note))
      }
    }.trim()
  }

  fun formatWorkPayrollStatement(
    workLogs: List<WorkLogEntry>,
    payments: List<PaymentEntry>,
    liraRate: Long,
    periodLabel: String,
    todayDual: DualDate = JalaliCalendar.today(),
    isTr: Boolean,
  ): String {
    val safeRate = liraRate.coerceAtLeast(1L)
    val workedDays = workLogs.count { it.worked }
    val offDays = workLogs.count { !it.worked }
    val earnedLira = workLogs.sumOf { AccountUiState.effectiveWorkLira(it) }
    val receivedLira = payments.sumOf { AccountUiState.effectivePaymentLira(it) }
    val netLira = earnedLira - receivedLira
    val totalSqm = workLogs.sumOf { it.areaSqM.coerceAtLeast(0.0) }
    val projects = analyzeWorkProjects(workLogs, safeRate)
    return if (isTr) {
      buildString {
        appendLine("🏗️ Şantiye İş & Puantaj Ekstresi ($periodLabel) — ${todayDual.jalaliStr}")
        appendLine("• Çalışılan: $workedDays gün | Tatil: $offDays gün | Toplam Metraj: ${String.format(Locale.US, "%.1f", totalSqm)} m²")
        appendLine("• Toplam Hakediş: ${formatLiraAmount(earnedLira)} TL (${formatMoney((earnedLira * safeRate).roundToLong())} Toman)")
        appendLine("• Toplam Tahsilat: ${formatLiraAmount(receivedLira)} TL (${formatMoney((receivedLira * safeRate).roundToLong())} Toman)")
        appendLine("• Kalan Net Bakiye: ${formatLiraAmount(netLira)} TL (${formatMoney((netLira * safeRate).roundToLong())} Toman)")
        if (projects.isNotEmpty()) {
          appendLine("\n📌 Projeler:")
          projects.take(6).forEach { pr ->
            val rateStr = if (pr.liraPerSqm > 0.0) " | ${formatLiraAmount(pr.liraPerSqm)} TL/m²" else ""
            appendLine("- ${pr.projectTitle}: ${pr.workedDays} gün • ${formatLiraAmount(pr.totalEarnedLira)} TL$rateStr")
          }
        }
      }.trim()
    } else {
      buildString {
        appendLine("🏗️ صورت‌وضعیت جامع کارکرد و حسابداری کارگاهی ($periodLabel) — ${todayDual.jalaliStr}")
        appendLine("• روزکاری: $workedDays روز | تعطیل/مرخصی: $offDays روز | متراژ کل: ${String.format(Locale.US, "%.1f", totalSqm)} مترمربع")
        appendLine("• جمع کل کارکرد: ${formatLiraAmount(earnedLira)} لیر (${formatMoney((earnedLira * safeRate).roundToLong())} تومان)")
        appendLine("• جمع دریافتی‌ها: ${formatLiraAmount(receivedLira)} لیر (${formatMoney((receivedLira * safeRate).roundToLong())} تومان)")
        appendLine("• مانده طلب/بدهی خالص: ${formatLiraAmount(netLira)} لیر (${formatMoney((netLira * safeRate).roundToLong())} تومان)")
        if (projects.isNotEmpty()) {
          appendLine("\n📌 تفکیک کارگاه‌ها و راندمان:")
          projects.take(6).forEach { pr ->
            val rateStr = if (pr.liraPerSqm > 0.0) " | راندمان ${formatLiraAmount(pr.liraPerSqm)} لیر/متر" else ""
            appendLine("- ${pr.projectTitle}: ${pr.workedDays} روز • ${formatLiraAmount(pr.totalEarnedLira)} لیر$rateStr")
          }
        }
      }.trim()
    }
  }

  fun formatMonthsHuman(months: Double?, isTr: Boolean): String {
    if (months == null) return if (isTr) "Gelir/tasarruf artışı gerekli" else "نیاز به افزایش ورودی یا کاهش خرج"
    if (months <= 0.05) return if (isTr) "Hedef tamam" else "آماده خرید"
    val days = ceil(months * 30.0).toInt().coerceAtLeast(1)
    return if (days < 45) {
      if (isTr) "Yaklaşık $days gün" else "حدود $days روز"
    } else {
      val roundedMonths = String.format(Locale.US, "%.1f", months)
      if (isTr) "Yaklaşık $roundedMonths ay" else "حدود $roundedMonths ماه"
    }
  }
}
