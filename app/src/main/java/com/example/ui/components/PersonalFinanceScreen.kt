package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkAdded
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TipsAndUpdates
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.CachedLiveRate
import com.example.data.PaymentInstrument
import com.example.data.PersonalAccount
import com.example.data.PersonalEntryType
import com.example.data.PersonalFinanceEntry
import com.example.data.PersonalPurchaseGoal
import com.example.engine.PersonalFinanceAnalytics
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.i18n.formatMoney
import com.example.ui.theme.BlueprintCutWarning
import com.example.ui.theme.BlueprintMarkerGold
import com.example.ui.theme.BlueprintSafeGreen
import com.example.ui.theme.NumericLabelStyle
import com.example.viewmodel.PersonalFinanceUiState

@Composable
fun PersonalFinanceScreen(
  uiState: PersonalFinanceUiState,
  liveMarket: CachedLiveRate,
  effectiveLiraRate: Long,
  initialSubTab: Int = 0,
  onSaveAccount: (PersonalAccount) -> Unit = {},
  onDeleteAccount: (String) -> Unit = {},
  onSaveEntry: (PersonalFinanceEntry) -> Unit,
  onToggleEntrySettled: (PersonalFinanceEntry) -> Unit,
  onDeleteEntry: (String) -> Unit,
  onSaveGoal: (PersonalPurchaseGoal) -> Unit,
  onAddSavingsToGoal: (PersonalPurchaseGoal, Long) -> Unit,
  onDeleteGoal: (String) -> Unit,
  onSaveCategoryBudgets: (Map<String, Long>) -> Unit = {},
  onOpenAiStudioForGoalPlan: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  var subTab by remember(initialSubTab) { mutableIntStateOf(initialSubTab.coerceIn(0, 2)) }
  var editingEntry by remember { mutableStateOf<PersonalFinanceEntry?>(null) }
  var editingAccount by remember { mutableStateOf<PersonalAccount?>(null) }
  var editingGoal by remember { mutableStateOf<PersonalPurchaseGoal?>(null) }
  var addSavingsGoal by remember { mutableStateOf<PersonalPurchaseGoal?>(null) }
  var showBudgetsDialog by remember { mutableStateOf(false) }
  var showInvoiceDialog by remember { mutableStateOf(false) }

  Column(modifier = modifier.fillMaxSize().testTag("personal_finance_screen")) {
    SingleChoiceSegmentedButtonRow(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
      val tabs =
        listOf(
          strings.personalSubOverview,
          strings.personalSubAccounts,
          strings.personalSubBrain,
        )
      tabs.forEachIndexed { idx, label ->
        SegmentedButton(
          selected = subTab == idx,
          onClick = { subTab = idx },
          shape = SegmentedButtonDefaults.itemShape(index = idx, count = tabs.size),
          modifier = Modifier.testTag("personal_subtab_$idx"),
        ) {
          Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }

    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

    when (subTab) {
      0 ->
        PersonalLedgerOverview(
          uiState = uiState,
          onAddEntryClick = { editingEntry = PersonalFinanceEntry() },
          onEditEntry = { editingEntry = it },
          onToggleSettled = onToggleEntrySettled,
          onDeleteEntry = onDeleteEntry,
          modifier = Modifier.weight(1f),
        )
      1 ->
        PersonalAccountsAndPartiesTab(
          uiState = uiState,
          onAddAccountClick = { editingAccount = PersonalAccount() },
          onEditAccount = { editingAccount = it },
          onDeleteAccount = onDeleteAccount,
          onTransferClick = {
            editingEntry =
              PersonalFinanceEntry(entryType = PersonalEntryType.TRANSFER.code)
          },
          onAddEntryForParty = { partyName ->
            editingEntry =
              PersonalFinanceEntry(
                entryType = PersonalEntryType.RECEIVABLE.code,
                counterparty = partyName,
              )
          },
          onToggleEntrySettled = onToggleEntrySettled,
          modifier = Modifier.weight(1f),
        )
      2 ->
        PersonalMastermindGoalsTab(
          uiState = uiState,
          liveMarket = liveMarket,
          onAddGoalClick = { editingGoal = PersonalPurchaseGoal() },
          onEditGoal = { editingGoal = it },
          onAddSavingsClick = { addSavingsGoal = it },
          onDeleteGoal = onDeleteGoal,
          onManageBudgets = { showBudgetsDialog = true },
          onOpenInvoiceBuilder = { showInvoiceDialog = true },
          onAskAiForGoalPlan = onOpenAiStudioForGoalPlan,
          modifier = Modifier.weight(1f),
        )
    }
  }

  editingEntry?.let { entry ->
    PersonalEntryEditorDialog(
      initial = entry,
      effectiveLiraRate = effectiveLiraRate,
      accounts = uiState.accounts,
      onDismiss = { editingEntry = null },
      onSave = {
        onSaveEntry(it)
        editingEntry = null
      },
    )
  }

  editingAccount?.let { acc ->
    PersonalAccountEditorDialog(
      initial = acc,
      effectiveLiraRate = effectiveLiraRate,
      onDismiss = { editingAccount = null },
      onSave = {
        onSaveAccount(it)
        editingAccount = null
      },
    )
  }

  editingGoal?.let { goal ->
    PersonalGoalEditorDialog(
      initial = goal,
      effectiveLiraRate = effectiveLiraRate,
      onDismiss = { editingGoal = null },
      onSave = {
        onSaveGoal(it)
        editingGoal = null
      },
    )
  }

  addSavingsGoal?.let { goal ->
    AddGoalSavingsDialog(
      goal = goal,
      onDismiss = { addSavingsGoal = null },
      onConfirmAdd = { delta ->
        onAddSavingsToGoal(goal, delta)
        addSavingsGoal = null
      },
    )
  }

  if (showBudgetsDialog) {
    val initialMap =
      remember(uiState.summary.budgetStatuses) {
        uiState.summary.budgetStatuses.associate { it.category.code to it.budgetCapToman }
      }
    CategoryBudgetsDialog(
      initialBudgets = initialMap,
      onDismiss = { showBudgetsDialog = false },
      onSave = { updated ->
        onSaveCategoryBudgets(updated)
        showBudgetsDialog = false
      },
    )
  }

  if (showInvoiceDialog) {
    CommercialInvoiceDialog(
      liraRate = effectiveLiraRate,
      onDismiss = { showInvoiceDialog = false },
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PersonalLedgerOverview(
  uiState: PersonalFinanceUiState,
  onAddEntryClick: () -> Unit,
  onEditEntry: (PersonalFinanceEntry) -> Unit,
  onToggleSettled: (PersonalFinanceEntry) -> Unit,
  onDeleteEntry: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  val summary = uiState.summary
  var filterType by remember { mutableStateOf<PersonalEntryType?>(null) }
  var searchQuery by remember { mutableStateOf("") }

  val accountsById = remember(uiState.accounts) { uiState.accounts.associateBy { it.id } }

  val filteredEntries =
    remember(uiState.entries, filterType, searchQuery) {
      val q = searchQuery.trim()
      uiState.entries.filter { e ->
        val typeOk = filterType == null || PersonalEntryType.fromCode(e.entryType) == filterType
        val queryOk =
          q.isEmpty() ||
            e.title.contains(q, ignoreCase = true) ||
            (e.counterparty?.contains(q, ignoreCase = true) == true) ||
            (e.referenceNo?.contains(q, ignoreCase = true) == true) ||
            (e.note?.contains(q, ignoreCase = true) == true)
        typeOk && queryOk
      }
    }

  LazyColumn(
    modifier = modifier.fillMaxSize().testTag("personal_ledger_list"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(12.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Outlined.Psychology,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
          )
          Column {
            Text(
              text = strings.personalHeaderTitle,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = strings.personalIndependentNote,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }

    item {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          PersonalKpiCard(
            title = strings.personalCashLabel,
            amountToman = summary.cashAvailableToman,
            accent =
              if (summary.cashAvailableToman >= 0L) BlueprintSafeGreen else BlueprintCutWarning,
            modifier = Modifier.weight(1f),
          )
          PersonalKpiCard(
            title = strings.personalNetWorthLabel,
            amountToman = summary.netWorthToman,
            accent = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f),
          )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          PersonalKpiCard(
            title = "${strings.personalDebtsLabel} (${summary.openDebtCount})",
            amountToman = summary.openDebtToman,
            accent = BlueprintCutWarning,
            modifier = Modifier.weight(1f),
          )
          PersonalKpiCard(
            title = "${strings.personalReceivablesLabel} (${summary.openReceivableCount})",
            amountToman = summary.openReceivableToman,
            accent = BlueprintMarkerGold,
            modifier = Modifier.weight(1f),
          )
        }
      }
    }

    item {
      Button(
        onClick = onAddEntryClick,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("personal_add_entry_btn"),
      ) {
        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(strings.personalAddEntryBtn, fontWeight = FontWeight.Bold)
      }
    }

    item {
      OutlinedTextField(
        value = searchQuery,
        onValueChange = { searchQuery = it },
        placeholder = { Text(strings.personalSearchHint) },
        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().testTag("personal_search_input"),
      )
    }

    item {
      FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        FilterChip(
          selected = filterType == null,
          onClick = { filterType = null },
          label = { Text(strings.filterAll, style = MaterialTheme.typography.labelSmall) },
        )
        PersonalEntryType.entries.forEach { t ->
          if (t != PersonalEntryType.TRANSFER || uiState.entries.any { it.entryType == PersonalEntryType.TRANSFER.code } || uiState.accounts.size >= 2) {
            FilterChip(
              selected = filterType == t,
              onClick = { filterType = if (filterType == t) null else t },
              label = { Text(t.localizedLabel(strings), style = MaterialTheme.typography.labelSmall) },
            )
          }
        }
      }
    }

    if (filteredEntries.isEmpty()) {
      item {
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = strings.personalNoEntriesText,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(18.dp),
          )
        }
      }
    } else {
      items(filteredEntries, key = { it.id }) { entry ->
        PersonalEntryCard(
          entry = entry,
          accountName = entry.accountId?.let { accountsById[it]?.name },
          toAccountName = entry.toAccountId?.let { accountsById[it]?.name },
          onEdit = { onEditEntry(entry) },
          onToggleSettled = { onToggleSettled(entry) },
          onDelete = { onDeleteEntry(entry.id) },
        )
      }
    }
  }
}

@Composable
private fun PersonalKpiCard(
  title: String,
  amountToman: Long,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  Card(
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, accent.copy(alpha = 0.32f)),
    modifier = modifier,
  ) {
    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = "${formatMoney(amountToman)} ${strings.tomanUnit}",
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
private fun PersonalEntryCard(
  entry: PersonalFinanceEntry,
  accountName: String? = null,
  toAccountName: String? = null,
  onEdit: () -> Unit,
  onToggleSettled: () -> Unit,
  onDelete: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val type = PersonalEntryType.fromCode(entry.entryType)
  val cat = com.example.data.PersonalCategory.fromCode(entry.category)
  val inst = PaymentInstrument.fromCode(entry.paymentInstrument)
  val accent =
    when (type) {
      PersonalEntryType.BALANCE_IN -> BlueprintSafeGreen
      PersonalEntryType.EXPENSE -> MaterialTheme.colorScheme.secondary
      PersonalEntryType.DEBT -> BlueprintCutWarning
      PersonalEntryType.RECEIVABLE -> BlueprintMarkerGold
      PersonalEntryType.TRANSFER -> MaterialTheme.colorScheme.primary
    }

  Card(
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
    modifier = Modifier.fillMaxWidth().testTag("personal_entry_card_${entry.id}"),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = entry.title.ifBlank { type.localizedLabel(strings) },
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
          val metaParts =
            buildList {
              add(type.localizedLabel(strings))
              if (type == PersonalEntryType.EXPENSE || type == PersonalEntryType.BALANCE_IN) {
                add(cat.localizedLabel(strings))
              }
              if (type == PersonalEntryType.TRANSFER && !accountName.isNullOrBlank() && !toAccountName.isNullOrBlank()) {
                add("$accountName → $toAccountName")
              } else {
                if (!accountName.isNullOrBlank()) add(accountName)
                if (!entry.paymentInstrument.isNullOrBlank()) add(inst.localizedLabel(strings))
              }
              if (!entry.counterparty.isNullOrBlank()) add(entry.counterparty)
              if (!entry.referenceNo.isNullOrBlank()) add("#${entry.referenceNo}")
              if (entry.jalaliDateStr.isNotBlank()) add(entry.jalaliDateStr)
              if (!entry.jalaliDueDateStr.isNullOrBlank()) add("⏰ ${entry.jalaliDueDateStr}")
            }
          Text(
            text = metaParts.joinToString(" • "),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Column(horizontalAlignment = Alignment.End) {
          Text(
            text = "${formatMoney(entry.amountToman)} ${strings.tomanUnit}",
            style = NumericLabelStyle,
            fontWeight = FontWeight.ExtraBold,
            color = accent,
          )
          if (type == PersonalEntryType.DEBT || type == PersonalEntryType.RECEIVABLE) {
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = (if (entry.settled) BlueprintSafeGreen else accent).copy(alpha = 0.14f),
            ) {
              Text(
                text = if (entry.settled) strings.personalSettledBadge else strings.personalOpenBadge,
                style = MaterialTheme.typography.labelSmall,
                color = if (entry.settled) BlueprintSafeGreen else accent,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
              )
            }
          }
        }
      }

      if (!entry.note.isNullOrBlank()) {
        Text(
          text = entry.note,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        if (type == PersonalEntryType.DEBT || type == PersonalEntryType.RECEIVABLE) {
          IconButton(onClick = onToggleSettled) {
            Icon(
              imageVector =
                if (entry.settled) Icons.Outlined.CheckCircle
                else Icons.Outlined.RadioButtonUnchecked,
              contentDescription = strings.personalMarkSettledLabel,
              tint = if (entry.settled) BlueprintSafeGreen else accent,
            )
          }
        }
        IconButton(onClick = onEdit) {
          Icon(Icons.Outlined.Edit, contentDescription = strings.editLabel)
        }
        IconButton(onClick = onDelete) {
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

@Composable
private fun PersonalMastermindGoalsTab(
  uiState: PersonalFinanceUiState,
  liveMarket: CachedLiveRate,
  onAddGoalClick: () -> Unit,
  onEditGoal: (PersonalPurchaseGoal) -> Unit,
  onAddSavingsClick: (PersonalPurchaseGoal) -> Unit,
  onDeleteGoal: (String) -> Unit,
  onManageBudgets: () -> Unit,
  onOpenInvoiceBuilder: () -> Unit,
  onAskAiForGoalPlan: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  val isTr = strings.language == AppLanguage.TURKISH
  val summary = uiState.summary

  LazyColumn(
    modifier = modifier.fillMaxSize().testTag("personal_mastermind_tab"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      CommercialBalanceSheetCard(
        uiState = uiState,
        liveMarket = liveMarket,
        onOpenInvoiceBuilder = onOpenInvoiceBuilder,
      )
    }

    // Monthly Category Budgets & Overspend Alerts Card
    item {
      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.32f)),
        modifier = Modifier.fillMaxWidth().testTag("category_budgets_card"),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = strings.commBudgetsTitle,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.weight(1f),
            )
            OutlinedButton(
              onClick = onManageBudgets,
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.height(48.dp).testTag("manage_budgets_btn"),
            ) {
              Text(strings.commBudgetsManageBtn, style = MaterialTheme.typography.labelSmall)
            }
          }

          if (summary.budgetStatuses.isEmpty()) {
            Text(
              text = strings.commBudgetsEmptyHint,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          } else {
            summary.budgetStatuses.forEach { b ->
              val barColor =
                when {
                  b.isOverBudget -> BlueprintCutWarning
                  b.usageFraction >= 0.8f -> BlueprintMarkerGold
                  else -> BlueprintSafeGreen
                }
              Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = b.category.localizedLabel(strings),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                  )
                  Text(
                    text =
                      "${formatMoney(b.spentThisMonthToman)} / ${formatMoney(b.budgetCapToman)} ${strings.tomanUnit}",
                    style = NumericLabelStyle,
                    color = barColor,
                    fontWeight = FontWeight.Bold,
                  )
                }
                LinearProgressIndicator(
                  progress = { b.usageFraction.coerceIn(0f, 1f) },
                  color = barColor,
                  modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                  Text(
                    text =
                      if (b.isOverBudget) strings.commBudgetOverBadge
                      else "${strings.commBudgetRemainingLabel}: ${formatMoney(b.remainingToman)} ${strings.tomanUnit}",
                    style = MaterialTheme.typography.labelSmall,
                    color = barColor,
                    fontWeight = if (b.isOverBudget) FontWeight.Bold else FontWeight.Normal,
                  )
                  Text(
                    text = "${(b.usageFraction * 100f).toInt()}%",
                    style = NumericLabelStyle,
                    color = barColor,
                  )
                }
              }
            }
          }
        }
      }
    }

    item {
      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.TipsAndUpdates,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Text(
              text = strings.personalMastermindTitle,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
          }

          Text(
            text =
              "${strings.personalMastermindPotentialLabel} ${formatMoney(summary.reducibleSavingsPotentialToman)} ${strings.tomanUnit}",
            style = NumericLabelStyle,
            color = BlueprintSafeGreen,
            fontWeight = FontWeight.Bold,
          )

          if (summary.categoryBreakdown.isNotEmpty()) {
            summary.categoryBreakdown.take(5).forEach { catItem ->
              Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(
                    text = catItem.category.localizedLabel(strings),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                  )
                  Text(
                    text =
                      "${formatMoney(catItem.totalToman)} ${strings.tomanUnit} (${(catItem.shareFraction * 100f).toInt()}%)",
                    style = NumericLabelStyle,
                  )
                }
                LinearProgressIndicator(
                  progress = { catItem.shareFraction.coerceIn(0f, 1f) },
                  modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                )
                if (catItem.suggestedCutPercent > 0 && catItem.potentialSavingsToman > 0L) {
                  Text(
                    text =
                      "• ${strings.personalTrimSuggestionPrefix} -${catItem.suggestedCutPercent}% = +${formatMoney(catItem.potentialSavingsToman)} ${strings.tomanUnit}",
                    style = MaterialTheme.typography.labelSmall,
                    color = BlueprintSafeGreen,
                  )
                }
              }
            }
          }

          OutlinedButton(
            onClick = onAskAiForGoalPlan,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("mastermind_ask_ai_btn"),
          ) {
            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(strings.aiQuickAnalyzeGoal)
          }
        }
      }
    }

    item {
      Button(
        onClick = onAddGoalClick,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("personal_add_goal_btn"),
      ) {
        Icon(Icons.Rounded.ShoppingBag, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(strings.personalAddGoalBtn, fontWeight = FontWeight.Bold)
      }
    }

    if (summary.goalProjections.isEmpty()) {
      item {
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = strings.personalNoGoalsText,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(18.dp),
          )
        }
      }
    } else {
      items(summary.goalProjections, key = { it.goal.id }) { proj ->
        val goal = proj.goal
        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
          modifier = Modifier.fillMaxWidth().testTag("personal_goal_card_${goal.id}"),
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = goal.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
              )
              if (proj.canBuyNowFromCash) {
                Surface(
                  shape = RoundedCornerShape(8.dp),
                  color = BlueprintSafeGreen.copy(alpha = 0.14f),
                ) {
                  Text(
                    text = strings.personalReadyToBuyBadge,
                    style = MaterialTheme.typography.labelSmall,
                    color = BlueprintSafeGreen,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                  )
                }
              }
            }

            LinearProgressIndicator(
              progress = { proj.progressFraction },
              modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Text(
                text = "${formatMoney(goal.savedToman)} / ${formatMoney(goal.targetToman)} ${strings.tomanUnit}",
                style = NumericLabelStyle,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "${(proj.progressFraction * 100f).toInt()}%",
                style = NumericLabelStyle,
                fontWeight = FontWeight.Bold,
              )
            }

            Surface(
              shape = RoundedCornerShape(10.dp),
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                  text =
                    "${strings.personalPaceCurrentLabel}: ${PersonalFinanceAnalytics.formatMonthsHuman(proj.estimatedMonthsAtCurrentPace, isTr)}",
                  style = MaterialTheme.typography.labelSmall,
                )
                Text(
                  text =
                    "${strings.personalPaceOptimizedLabel}: ${PersonalFinanceAnalytics.formatMonthsHuman(proj.estimatedMonthsWithOptimization, isTr)}",
                  style = MaterialTheme.typography.labelSmall,
                  color = BlueprintSafeGreen,
                  fontWeight = FontWeight.Bold,
                )
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              OutlinedButton(
                onClick = { onAddSavingsClick(goal) },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.height(48.dp).testTag("goal_add_savings_btn_${goal.id}"),
              ) {
                Icon(Icons.Rounded.Savings, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(strings.personalAddSavingsBtn, style = MaterialTheme.typography.labelSmall)
              }
              Row {
                IconButton(onClick = { onEditGoal(goal) }) {
                  Icon(Icons.Outlined.Edit, contentDescription = strings.editLabel)
                }
                IconButton(onClick = { onDeleteGoal(goal.id) }) {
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
      }
    }
  }
}
