package com.example.ui.components

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CachedLiveRate
import com.example.data.PersonalAccount
import com.example.data.PersonalAccountType
import com.example.data.PersonalFinanceEntry
import com.example.engine.CounterpartyLedgerSummary
import com.example.engine.DueMaturityStatus
import com.example.engine.PersonalFinanceAnalytics
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.i18n.formatLiraFromToman
import com.example.i18n.formatMoney
import com.example.ui.theme.BlueprintCutWarning
import com.example.ui.theme.BlueprintMarkerGold
import com.example.ui.theme.BlueprintSafeGreen
import com.example.ui.theme.NumericLabelStyle
import com.example.util.JalaliCalendar
import com.example.viewmodel.PersonalFinanceUiState
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PersonalAccountsAndPartiesTab(
  uiState: PersonalFinanceUiState,
  onAddAccountClick: () -> Unit,
  onEditAccount: (PersonalAccount) -> Unit,
  onDeleteAccount: (String) -> Unit,
  onTransferClick: () -> Unit,
  onAddEntryForParty: (String) -> Unit,
  onToggleEntrySettled: (PersonalFinanceEntry) -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  val summary = uiState.summary
  var dueFilter by remember { mutableStateOf<DueMaturityStatus?>(null) }
  var selectedParty by remember { mutableStateOf<CounterpartyLedgerSummary?>(null) }

  val filteredDueAlerts =
    remember(summary.dueAlerts, dueFilter) {
      if (dueFilter == null) summary.dueAlerts
      else summary.dueAlerts.filter { it.status == dueFilter }
    }

  LazyColumn(
    modifier = modifier.fillMaxSize().testTag("personal_accounts_parties_tab"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // 1. Multi-Account Cashboxes, Bank Cards & Vaults Header + Actions
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Button(
          onClick = onAddAccountClick,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.weight(1f).height(48.dp).testTag("personal_add_account_btn"),
        ) {
          Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(4.dp))
          Text(strings.commAddAccountBtn, style = MaterialTheme.typography.labelSmall, maxLines = 1)
        }
        if (uiState.accounts.size >= 2) {
          OutlinedButton(
            onClick = onTransferClick,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.weight(1f).height(48.dp).testTag("personal_transfer_btn"),
          ) {
            Icon(Icons.Outlined.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text(strings.commTransferActionBtn, style = MaterialTheme.typography.labelSmall, maxLines = 1)
          }
        }
      }
    }

    if (summary.accountsBreakdown.isEmpty()) {
      item {
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = strings.commNoAccountsText,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp),
          )
        }
      }
    } else {
      items(summary.accountsBreakdown, key = { it.account.id }) { item ->
        val acc = item.account
        val type = PersonalAccountType.fromCode(acc.accountType)
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border =
            BorderStroke(
              width = if (acc.isDefault) 1.5.dp else 1.dp,
              color =
                if (acc.isDefault) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
            ),
          modifier = Modifier.fillMaxWidth().testTag("personal_account_card_${acc.id}"),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                  imageVector =
                    if (type == PersonalAccountType.BANK) Icons.Outlined.AccountBalance
                    else Icons.Outlined.AccountBalanceWallet,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                )
                Column {
                  Text(
                    text = acc.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                  )
                  val meta =
                    listOfNotNull(
                      type.localizedLabel(strings),
                      acc.bankName?.takeIf { it.isNotBlank() },
                      acc.cardLast4?.takeIf { it.isNotBlank() }?.let { "••••$it" },
                    ).joinToString(" • ")
                  Text(
                    text = meta,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
              Text(
                text = "${formatMoney(item.computedBalanceToman)} ${strings.tomanUnit}",
                style = NumericLabelStyle,
                fontWeight = FontWeight.ExtraBold,
                color =
                  if (item.computedBalanceToman >= 0L) BlueprintSafeGreen else BlueprintCutWarning,
              )
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text =
                  "+${formatMoney(item.inflowToman)} / -${formatMoney(item.outflowToman)} • ${item.entryCount}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Row {
                IconButton(onClick = { onEditAccount(acc) }) {
                  Icon(Icons.Outlined.Edit, contentDescription = strings.editLabel, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = { onDeleteAccount(acc.id) }) {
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
    }

    // 2. Cheques & Installments Due-Date Alerts with Aging Filter
    item {
      Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 4.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(Icons.Rounded.Alarm, contentDescription = null, tint = BlueprintCutWarning)
          Text(
            text = strings.commDueAlertsTitle,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
        }
        if (summary.dueAlerts.isNotEmpty()) {
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(
              selected = dueFilter == null,
              onClick = { dueFilter = null },
              label = { Text("${strings.filterAll} (${summary.dueAlerts.size})", style = MaterialTheme.typography.labelSmall) },
            )
            FilterChip(
              selected = dueFilter == DueMaturityStatus.OVERDUE,
              onClick = { dueFilter = if (dueFilter == DueMaturityStatus.OVERDUE) null else DueMaturityStatus.OVERDUE },
              label = { Text("${strings.commOverdueBadge} (${summary.overdueCount})", style = MaterialTheme.typography.labelSmall) },
            )
            FilterChip(
              selected = dueFilter == DueMaturityStatus.DUE_SOON,
              onClick = { dueFilter = if (dueFilter == DueMaturityStatus.DUE_SOON) null else DueMaturityStatus.DUE_SOON },
              label = { Text("${strings.commDueSoonBadge} (${summary.dueSoonCount})", style = MaterialTheme.typography.labelSmall) },
            )
          }
        }
      }
    }

    if (filteredDueAlerts.isEmpty()) {
      item {
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = strings.commNoDueAlertsText,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(14.dp),
          )
        }
      }
    } else {
      items(filteredDueAlerts, key = { "due_${it.entry.id}" }) { alert ->
        val badgeColor =
          when (alert.status) {
            DueMaturityStatus.OVERDUE -> BlueprintCutWarning
            DueMaturityStatus.DUE_SOON -> BlueprintMarkerGold
            DueMaturityStatus.UPCOMING -> MaterialTheme.colorScheme.primary
          }
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = badgeColor.copy(alpha = 0.08f)),
          border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.4f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text(
                text = alert.entry.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
              )
              val dueLabel =
                when (alert.status) {
                  DueMaturityStatus.OVERDUE -> strings.commOverdueBadge
                  DueMaturityStatus.DUE_SOON -> strings.commDueSoonBadge
                  DueMaturityStatus.UPCOMING -> strings.commUpcomingBadge
                }
              Text(
                text =
                  "$dueLabel • ${alert.entry.jalaliDueDateStr ?: alert.entry.dueDateIso.orEmpty()} (${alert.daysUntilDue}d)" +
                    (alert.entry.counterparty?.let { " • $it" } ?: ""),
                style = MaterialTheme.typography.labelSmall,
                color = badgeColor,
                fontWeight = FontWeight.Bold,
              )
            }
            Column(horizontalAlignment = Alignment.End) {
              Text(
                text = "${formatMoney(alert.entry.amountToman)} ${strings.tomanUnit}",
                style = NumericLabelStyle,
                fontWeight = FontWeight.Bold,
              )
              IconButton(onClick = { onToggleEntrySettled(alert.entry) }) {
                Icon(
                  imageVector = Icons.Rounded.CheckCircle,
                  contentDescription = strings.personalMarkSettledLabel,
                  tint = BlueprintSafeGreen,
                )
              }
            }
          }
        }
      }
    }

    // 3. Counterparties Sub-Ledger ("دفتر معین اشخاص")
    item {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(top = 4.dp),
      ) {
        Icon(Icons.Outlined.PeopleOutline, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text(
          text = strings.commPartyLedgerTitle,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
      }
    }

    if (summary.partyLedger.isEmpty()) {
      item {
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = strings.commNoPartiesText,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(14.dp),
          )
        }
      }
    } else {
      items(summary.partyLedger, key = { it.counterparty }) { party ->
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
          modifier =
            Modifier.fillMaxWidth()
              .clickable { selectedParty = party }
              .testTag("party_ledger_card_${party.counterparty}"),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = party.counterparty,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = "${formatMoney(party.netBalanceToman)} ${strings.tomanUnit}",
                style = NumericLabelStyle,
                fontWeight = FontWeight.ExtraBold,
                color =
                  if (party.netBalanceToman >= 0L) BlueprintSafeGreen else BlueprintCutWarning,
              )
            }
            Text(
              text =
                "${strings.personalReceivablesLabel}: ${formatMoney(party.openReceivableToman)} • ${strings.personalDebtsLabel}: ${formatMoney(party.openDebtToman)}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              OutlinedButton(
                onClick = { selectedParty = party },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f).height(48.dp).testTag("party_statement_btn_${party.counterparty}"),
              ) {
                Icon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(strings.commPartyStatementBtn, style = MaterialTheme.typography.labelSmall, maxLines = 1)
              }
              OutlinedButton(
                onClick = { onAddEntryForParty(party.counterparty) },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f).height(48.dp),
              ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(strings.commNewVoucherShort, style = MaterialTheme.typography.labelSmall, maxLines = 1)
              }
            }
          }
        }
      }
    }
  }

  selectedParty?.let { party ->
    CounterpartyStatementDialog(
      party = party,
      entries = uiState.entries,
      onAddVoucher = {
        val partyName = party.counterparty
        selectedParty = null
        onAddEntryForParty(partyName)
      },
      onDismiss = { selectedParty = null },
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CommercialBalanceSheetCard(
  uiState: PersonalFinanceUiState,
  liveMarket: CachedLiveRate = CachedLiveRate(),
  onOpenInvoiceBuilder: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  val context = LocalContext.current
  val isTr = strings.language == AppLanguage.TURKISH
  val summary = uiState.summary

  Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
    modifier = modifier.fillMaxWidth().testTag("commercial_balance_sheet_card"),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
          Icon(
            imageVector = Icons.Rounded.Assessment,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = strings.commBalanceSheetTitle,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
        }
      }

      // Action Strip: Share Statement + Export CSV + Official Invoice
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        OutlinedButton(
          onClick = {
            val report =
              PersonalFinanceAnalytics.formatCommercialStatement(
                summary = summary,
                todayDual = JalaliCalendar.today(),
                isTr = isTr,
              )
            val sendIntent =
              Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, strings.commBalanceSheetTitle)
                putExtra(Intent.EXTRA_TEXT, report)
              }
            try {
              context.startActivity(Intent.createChooser(sendIntent, strings.commShareStatementBtn))
            } catch (_: Exception) {}
          },
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.height(48.dp).testTag("share_commercial_statement_btn"),
        ) {
          Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text(strings.commShareStatementBtn, style = MaterialTheme.typography.labelSmall)
        }

        OutlinedButton(
          onClick = {
            val csv = PersonalFinanceAnalytics.exportEntriesToCsv(uiState.entries, uiState.accounts)
            val sendIntent =
              Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_SUBJECT, "personal_ledger_${JalaliCalendar.today().dateIso}.csv")
                putExtra(Intent.EXTRA_TEXT, csv)
              }
            try {
              context.startActivity(Intent.createChooser(sendIntent, strings.commExportCsvBtn))
            } catch (_: Exception) {}
          },
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.height(48.dp).testTag("share_personal_csv_btn"),
        ) {
          Icon(Icons.Outlined.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text(strings.commExportCsvBtn, style = MaterialTheme.typography.labelSmall)
        }

        if (onOpenInvoiceBuilder != null) {
          Button(
            onClick = onOpenInvoiceBuilder,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.height(48.dp).testTag("open_invoice_builder_btn"),
          ) {
            Icon(Icons.AutoMirrored.Outlined.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(strings.commOfficialInvoiceBtn, style = MaterialTheme.typography.labelSmall)
          }
        }
      }

      // Multi-Currency Net Worth Strip (Toman / TRY / USD / 18K Gold Grams)
      if (liveMarket.liraRateToman > 0L) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
              text = strings.commMultiCurrencyWorthTitle,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
            )
            val tryStr = "${formatLiraFromToman(summary.netWorthToman, liveMarket.liraRateToman)} ${strings.liraUnit}"
            val usdStr =
              if (liveMarket.usdRateToman > 0L) {
                "$${String.format(Locale.US, "%.1f", summary.netWorthToman.toDouble() / liveMarket.usdRateToman.toDouble())}"
              } else null
            val goldStr =
              if (liveMarket.gold18Toman > 0L) {
                "${String.format(Locale.US, "%.2f", summary.netWorthToman.toDouble() / liveMarket.gold18Toman.toDouble())} ${strings.commGold18GramUnit}"
              } else null
            Text(
              text = listOfNotNull(tryStr, usdStr, goldStr).joinToString("  •  "),
              style = NumericLabelStyle,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }
      }

      // Ratios row: Savings Rate & Liquidity Ratio
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = BlueprintSafeGreen.copy(alpha = 0.10f),
          modifier = Modifier.weight(1f),
        ) {
          Column(modifier = Modifier.padding(10.dp)) {
            Text(strings.commSavingsRateLabel, style = MaterialTheme.typography.labelSmall)
            Text(
              text = "${summary.savingsRatePercent}%",
              style = NumericLabelStyle,
              fontWeight = FontWeight.ExtraBold,
              color = if (summary.savingsRatePercent >= 0) BlueprintSafeGreen else BlueprintCutWarning,
            )
          }
        }
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
          modifier = Modifier.weight(1f),
        ) {
          Column(modifier = Modifier.padding(10.dp)) {
            Text(strings.commLiquidityRatioLabel, style = MaterialTheme.typography.labelSmall)
            Text(
              text = String.format(Locale.US, "%.2fx", summary.liquidityRatio),
              style = NumericLabelStyle,
              fontWeight = FontWeight.ExtraBold,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(strings.personalInflowLabel, style = MaterialTheme.typography.bodySmall)
        Text(
          text = "+${formatMoney(summary.totalInflowToman + summary.settledReceivableToman)} ${strings.tomanUnit}",
          style = NumericLabelStyle,
          color = BlueprintSafeGreen,
          fontWeight = FontWeight.Bold,
        )
      }
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(strings.personalExpensesLabel, style = MaterialTheme.typography.bodySmall)
        Text(
          text = "-${formatMoney(summary.totalExpenseToman)} ${strings.tomanUnit}",
          style = NumericLabelStyle,
          color = BlueprintCutWarning,
          fontWeight = FontWeight.Bold,
        )
      }

      if (summary.monthlyCashflows.isNotEmpty()) {
        Text(
          text = strings.commMonthlyTrendTitle,
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.Bold,
        )
        val peak =
          summary.monthlyCashflows
            .maxOfOrNull { maxOf(it.inflowToman, it.expenseToman) }
            ?.coerceAtLeast(1L) ?: 1L
        summary.monthlyCashflows.forEach { pt ->
          Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Text(pt.monthKey, style = NumericLabelStyle)
              Text(
                text =
                  "${formatMoney(pt.netToman)} ${strings.tomanUnit}",
                style = NumericLabelStyle,
                color = if (pt.netToman >= 0L) BlueprintSafeGreen else BlueprintCutWarning,
              )
            }
            LinearProgressIndicator(
              progress = { (pt.inflowToman.toFloat() / peak.toFloat()).coerceIn(0f, 1f) },
              modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
            )
          }
        }
      }
    }
  }
}
