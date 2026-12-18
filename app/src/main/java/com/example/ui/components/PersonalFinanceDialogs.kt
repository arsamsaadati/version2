package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.GoalPriority
import com.example.data.PaymentInstrument
import com.example.data.PersonalAccount
import com.example.data.PersonalAccountType
import com.example.data.PersonalCategory
import com.example.data.PersonalEntryType
import com.example.data.PersonalFinanceEntry
import com.example.data.PersonalPurchaseGoal
import com.example.i18n.AppStrings
import com.example.i18n.LocalAppStrings
import com.example.i18n.formatLiraFromToman
import com.example.i18n.formatMoney
import com.example.ui.theme.NumericLabelStyle
import com.example.util.JalaliCalendar
import kotlin.math.roundToLong

fun PersonalCategory.localizedLabel(strings: AppStrings): String =
  when (this) {
    PersonalCategory.FOOD -> strings.catFood
    PersonalCategory.HOUSING -> strings.catHousing
    PersonalCategory.TRANSPORT -> strings.catTransport
    PersonalCategory.BILLS -> strings.catBills
    PersonalCategory.FAMILY -> strings.catFamily
    PersonalCategory.HEALTH -> strings.catHealth
    PersonalCategory.LEISURE -> strings.catLeisure
    PersonalCategory.SAVINGS -> strings.catSavings
    PersonalCategory.SALARY -> strings.catSalary
    PersonalCategory.BUSINESS_SALE -> strings.catBusinessSale
    PersonalCategory.INVENTORY -> strings.catInventory
    PersonalCategory.EQUIPMENT -> strings.catEquipment
    PersonalCategory.RENT -> strings.catRent
    PersonalCategory.TAX_FEE -> strings.catTaxFee
    PersonalCategory.OTHER -> strings.catOther
  }

fun PersonalEntryType.localizedLabel(strings: AppStrings): String =
  when (this) {
    PersonalEntryType.BALANCE_IN -> strings.personalTypeBalanceIn
    PersonalEntryType.EXPENSE -> strings.personalTypeExpense
    PersonalEntryType.DEBT -> strings.personalTypeDebt
    PersonalEntryType.RECEIVABLE -> strings.personalTypeReceivable
    PersonalEntryType.TRANSFER -> strings.personalTypeTransfer
  }

fun PersonalAccountType.localizedLabel(strings: AppStrings): String =
  when (this) {
    PersonalAccountType.CASH -> strings.accTypeCash
    PersonalAccountType.BANK -> strings.accTypeBank
    PersonalAccountType.VAULT -> strings.accTypeVault
    PersonalAccountType.GOLD_FUND -> strings.accTypeGoldFund
  }

fun PaymentInstrument.localizedLabel(strings: AppStrings): String =
  when (this) {
    PaymentInstrument.CASH -> strings.instCash
    PaymentInstrument.CARD -> strings.instCard
    PaymentInstrument.TRANSFER -> strings.instTransfer
    PaymentInstrument.CHEQUE -> strings.instCheque
    PaymentInstrument.PROMISSORY -> strings.instPromissory
  }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PersonalEntryEditorDialog(
  initial: PersonalFinanceEntry,
  effectiveLiraRate: Long,
  accounts: List<PersonalAccount> = emptyList(),
  onDismiss: () -> Unit,
  onSave: (PersonalFinanceEntry) -> Unit,
) {
  val strings = LocalAppStrings.current
  val isEdit = initial.id.isNotBlank()
  var selectedType by remember { mutableStateOf(PersonalEntryType.fromCode(initial.entryType)) }
  var selectedCategory by remember { mutableStateOf(PersonalCategory.fromCode(initial.category)) }
  var selectedInstrument by remember {
    mutableStateOf(PaymentInstrument.fromCode(initial.paymentInstrument))
  }
  val defaultAccId = remember(accounts) { accounts.firstOrNull { it.isDefault }?.id ?: accounts.firstOrNull()?.id }
  var selectedAccountId by remember { mutableStateOf(initial.accountId ?: defaultAccId) }
  var selectedToAccountId by remember {
    mutableStateOf(
      initial.toAccountId ?: accounts.firstOrNull { it.id != selectedAccountId }?.id
    )
  }
  var title by remember { mutableStateOf(initial.title) }
  var amountText by remember {
    mutableStateOf(if (initial.amountToman > 0L) initial.amountToman.toString() else "")
  }
  var counterparty by remember { mutableStateOf(initial.counterparty ?: "") }
  var referenceNo by remember { mutableStateOf(initial.referenceNo ?: "") }
  var note by remember { mutableStateOf(initial.note ?: "") }
  var selectedDate by remember {
    mutableStateOf(
      if (initial.dateIso.length == 10) JalaliCalendar.fromIsoString(initial.dateIso)
      else JalaliCalendar.today()
    )
  }
  var dueDate by remember {
    mutableStateOf(
      if (!initial.dueDateIso.isNullOrBlank() && initial.dueDateIso.length == 10) {
        JalaliCalendar.fromIsoString(initial.dueDateIso)
      } else null
    )
  }
  var showDatePicker by remember { mutableStateOf(false) }
  var showDueDatePicker by remember { mutableStateOf(false) }

  val parsedAmount = amountText.filter { it.isDigit() }.toLongOrNull() ?: 0L
  val showDueSection =
    selectedType == PersonalEntryType.DEBT ||
      selectedType == PersonalEntryType.RECEIVABLE ||
      selectedInstrument == PaymentInstrument.CHEQUE ||
      selectedInstrument == PaymentInstrument.PROMISSORY

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        text = if (isEdit) strings.personalEditEntryTitle else strings.personalAddEntryBtn,
        fontWeight = FontWeight.Bold,
      )
    },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          PersonalEntryType.entries.forEach { t ->
            if (t != PersonalEntryType.TRANSFER || accounts.size >= 2) {
              FilterChip(
                selected = selectedType == t,
                onClick = { selectedType = t },
                label = { Text(t.localizedLabel(strings), style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier.testTag("personal_type_chip_${t.code}"),
              )
            }
          }
        }

        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text(strings.personalEntryTitleHint) },
          singleLine = true,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().testTag("personal_entry_title_input"),
        )

        OutlinedTextField(
          value = amountText,
          onValueChange = { amountText = it.filter { ch -> ch.isDigit() } },
          label = { Text(strings.personalAmountTomanHint) },
          supportingText =
            if (parsedAmount > 0L) {
              {
                Text(
                  text =
                    "≈ ${formatLiraFromToman(parsedAmount, effectiveLiraRate)} ${strings.liraUnit}",
                  color = MaterialTheme.colorScheme.primary,
                )
              }
            } else null,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().testTag("personal_entry_amount_input"),
        )

        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          val quickDeltas =
            listOf(
              "+500K" to 500_000L,
              "+1M" to 1_000_000L,
              "+5M" to 5_000_000L,
            )
          quickDeltas.forEach { (label, delta) ->
            FilterChip(
              selected = false,
              onClick = { amountText = (parsedAmount + delta).toString() },
              label = { Text(label, style = MaterialTheme.typography.labelSmall) },
            )
          }
          if (parsedAmount > 0L) {
            FilterChip(
              selected = false,
              onClick = { amountText = ((parsedAmount * 1.10).roundToLong()).toString() },
              label = { Text("+10% VAT", style = MaterialTheme.typography.labelSmall) },
            )
            FilterChip(
              selected = false,
              onClick = { amountText = ((parsedAmount * 0.90).roundToLong()).coerceAtLeast(1L).toString() },
              label = { Text("−10%", style = MaterialTheme.typography.labelSmall) },
            )
            FilterChip(
              selected = false,
              onClick = { amountText = (parsedAmount * 2L).toString() },
              label = { Text("×2", style = MaterialTheme.typography.labelSmall) },
            )
          }
        }

        if (accounts.isNotEmpty()) {
          Text(
            text =
              if (selectedType == PersonalEntryType.TRANSFER) strings.commFromAccountLabel
              else strings.commAccountLabel,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            accounts.forEach { acc ->
              FilterChip(
                selected = selectedAccountId == acc.id,
                onClick = { selectedAccountId = acc.id },
                label = { Text(acc.name, style = MaterialTheme.typography.labelSmall) },
              )
            }
          }
          if (selectedType == PersonalEntryType.TRANSFER && accounts.size >= 2) {
            Text(
              text = strings.commToAccountLabel,
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              accounts.filter { it.id != selectedAccountId }.forEach { acc ->
                FilterChip(
                  selected = selectedToAccountId == acc.id,
                  onClick = { selectedToAccountId = acc.id },
                  label = { Text(acc.name, style = MaterialTheme.typography.labelSmall) },
                )
              }
            }
          }
        }

        if (selectedType != PersonalEntryType.TRANSFER) {
          Text(
            text = strings.personalCategoryLabel,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val visibleCats =
              if (selectedType == PersonalEntryType.BALANCE_IN) {
                listOf(
                  PersonalCategory.BUSINESS_SALE,
                  PersonalCategory.SALARY,
                  PersonalCategory.SAVINGS,
                  PersonalCategory.RENT,
                  PersonalCategory.OTHER,
                )
              } else {
                PersonalCategory.entries
              }
            visibleCats.forEach { cat ->
              FilterChip(
                selected = selectedCategory == cat,
                onClick = { selectedCategory = cat },
                label = { Text(cat.localizedLabel(strings), style = MaterialTheme.typography.labelSmall) },
              )
            }
          }
        }

        Text(
          text = strings.commInstrumentLabel,
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          PaymentInstrument.entries.forEach { inst ->
            FilterChip(
              selected = selectedInstrument == inst,
              onClick = { selectedInstrument = inst },
              label = { Text(inst.localizedLabel(strings), style = MaterialTheme.typography.labelSmall) },
            )
          }
        }

        if (selectedInstrument != PaymentInstrument.CASH) {
          OutlinedTextField(
            value = referenceNo,
            onValueChange = { referenceNo = it },
            label = { Text(strings.commReferenceNoHint) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
          )
        }

        if (selectedType != PersonalEntryType.TRANSFER) {
          OutlinedTextField(
            value = counterparty,
            onValueChange = { counterparty = it },
            label = { Text(strings.personalCounterpartyHint) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().testTag("personal_entry_counterparty_input"),
          )
        }

        Surface(
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
          modifier =
            Modifier.fillMaxWidth()
              .clickable { showDatePicker = true }
              .testTag("personal_entry_date_btn"),
        ) {
          Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column {
              Text(
                text = strings.selectDateLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = "${selectedDate.jalaliStr} (${selectedDate.gregorianDisplay})",
                style = NumericLabelStyle,
                fontWeight = FontWeight.Bold,
              )
            }
            Icon(Icons.Outlined.CalendarMonth, contentDescription = strings.selectDateLabel)
          }
        }

        if (showDueSection) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
            modifier =
              Modifier.fillMaxWidth()
                .clickable { showDueDatePicker = true }
                .testTag("personal_entry_due_date_btn"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = strings.commDueDateLabel,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  text =
                    dueDate?.let { "${it.jalaliStr} (${it.gregorianDisplay})" }
                      ?: strings.commDueDateOptionalHint,
                  style = NumericLabelStyle,
                  fontWeight = FontWeight.Medium,
                )
              }
              if (dueDate != null) {
                IconButton(onClick = { dueDate = null }) {
                  Icon(Icons.Rounded.Close, contentDescription = strings.cancelLabel)
                }
              } else {
                Icon(Icons.Outlined.CalendarMonth, contentDescription = strings.commDueDateLabel)
              }
            }
          }
        }

        OutlinedTextField(
          value = note,
          onValueChange = { note = it },
          label = { Text(strings.noteLabel) },
          singleLine = true,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (parsedAmount > 0L) {
            val rate = effectiveLiraRate.coerceAtLeast(1L)
            onSave(
              initial.copy(
                entryType = selectedType.code,
                title = title.trim().ifBlank { selectedType.localizedLabel(strings) },
                category =
                  if (selectedType == PersonalEntryType.TRANSFER) PersonalCategory.SAVINGS.code
                  else selectedCategory.code,
                amountToman = parsedAmount,
                amountLira = (parsedAmount.toDouble() / rate.toDouble() * 100.0).roundToLong() / 100.0,
                dateIso = selectedDate.dateIso,
                jalaliDateStr = selectedDate.jalaliStr,
                accountId = selectedAccountId,
                toAccountId =
                  if (selectedType == PersonalEntryType.TRANSFER) selectedToAccountId else null,
                paymentInstrument = selectedInstrument.code,
                referenceNo = referenceNo.trim().takeIf { it.isNotEmpty() },
                dueDateIso = if (showDueSection) dueDate?.dateIso else null,
                jalaliDueDateStr = if (showDueSection) dueDate?.jalaliStr else null,
                counterparty =
                  if (selectedType == PersonalEntryType.TRANSFER) null
                  else counterparty.trim().takeIf { it.isNotEmpty() },
                note = note.trim().takeIf { it.isNotEmpty() },
              )
            )
          }
        },
        enabled = parsedAmount > 0L,
        modifier = Modifier.testTag("personal_entry_save_btn"),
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

  if (showDueDatePicker) {
    DualDatePickerDialog(
      initialDate = dueDate ?: selectedDate,
      onDismiss = { showDueDatePicker = false },
      onDateConfirmed = {
        dueDate = it
        showDueDatePicker = false
      },
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PersonalAccountEditorDialog(
  initial: PersonalAccount,
  effectiveLiraRate: Long,
  onDismiss: () -> Unit,
  onSave: (PersonalAccount) -> Unit,
) {
  val strings = LocalAppStrings.current
  var name by remember { mutableStateOf(initial.name) }
  var type by remember { mutableStateOf(PersonalAccountType.fromCode(initial.accountType)) }
  var openingText by remember {
    mutableStateOf(
      if (initial.openingBalanceToman != 0L) initial.openingBalanceToman.toString() else "0"
    )
  }
  var bankName by remember { mutableStateOf(initial.bankName ?: "") }
  var cardLast4 by remember { mutableStateOf(initial.cardLast4 ?: "") }
  var isDefault by remember { mutableStateOf(initial.isDefault) }

  val parsedOpening = openingText.filter { it.isDigit() || it == '-' }.toLongOrNull() ?: 0L

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(strings.commAddAccountBtn, fontWeight = FontWeight.Bold) },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          PersonalAccountType.entries.forEach { t ->
            FilterChip(
              selected = type == t,
              onClick = { type = t },
              label = { Text(t.localizedLabel(strings), style = MaterialTheme.typography.labelSmall) },
            )
          }
        }
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text(strings.commAccountNameHint) },
          singleLine = true,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().testTag("personal_account_name_input"),
        )
        OutlinedTextField(
          value = openingText,
          onValueChange = { openingText = it.filter { ch -> ch.isDigit() } },
          label = { Text(strings.commOpeningBalanceHint) },
          supportingText =
            if (parsedOpening > 0L) {
              {
                Text(
                  text = "≈ ${formatLiraFromToman(parsedOpening, effectiveLiraRate)} ${strings.liraUnit}",
                  color = MaterialTheme.colorScheme.primary,
                )
              }
            } else null,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().testTag("personal_account_opening_input"),
        )
        if (type == PersonalAccountType.BANK) {
          OutlinedTextField(
            value = bankName,
            onValueChange = { bankName = it },
            label = { Text(strings.commBankNameHint) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = cardLast4,
            onValueChange = { cardLast4 = it.filter { ch -> ch.isDigit() }.take(4) },
            label = { Text(strings.commCardLast4Hint) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(strings.commDefaultAccountLabel, style = MaterialTheme.typography.bodySmall)
          Switch(checked = isDefault, onCheckedChange = { isDefault = it })
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (name.trim().isNotEmpty()) {
            onSave(
              initial.copy(
                name = name.trim(),
                accountType = type.code,
                openingBalanceToman = parsedOpening,
                bankName = bankName.trim().takeIf { it.isNotEmpty() },
                cardLast4 = cardLast4.trim().takeIf { it.isNotEmpty() },
                isDefault = isDefault,
              )
            )
          }
        },
        enabled = name.trim().isNotEmpty(),
        modifier = Modifier.testTag("personal_account_save_btn"),
      ) {
        Text(strings.saveLabel)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(strings.cancelLabel) }
    },
  )
}

@Composable
fun PersonalGoalEditorDialog(
  initial: PersonalPurchaseGoal,
  effectiveLiraRate: Long,
  onDismiss: () -> Unit,
  onSave: (PersonalPurchaseGoal) -> Unit,
) {
  val strings = LocalAppStrings.current
  var title by remember { mutableStateOf(initial.title) }
  var targetText by remember {
    mutableStateOf(if (initial.targetToman > 0L) initial.targetToman.toString() else "")
  }
  var savedText by remember {
    mutableStateOf(if (initial.savedToman > 0L) initial.savedToman.toString() else "0")
  }
  var priority by remember { mutableStateOf(GoalPriority.fromCode(initial.priority)) }
  var note by remember { mutableStateOf(initial.note ?: "") }

  val targetVal = targetText.filter { it.isDigit() }.toLongOrNull() ?: 0L
  val savedVal = (savedText.filter { it.isDigit() }.toLongOrNull() ?: 0L).coerceAtMost(targetVal.coerceAtLeast(0L))

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(strings.personalAddGoalBtn, fontWeight = FontWeight.Bold) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text(strings.personalGoalTitleHint) },
          singleLine = true,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().testTag("personal_goal_title_input"),
        )
        OutlinedTextField(
          value = targetText,
          onValueChange = { targetText = it.filter { ch -> ch.isDigit() } },
          label = { Text(strings.personalGoalTargetHint) },
          supportingText =
            if (targetVal > 0L) {
              {
                Text(
                  text =
                    "≈ ${formatLiraFromToman(targetVal, effectiveLiraRate)} ${strings.liraUnit}",
                  color = MaterialTheme.colorScheme.primary,
                )
              }
            } else null,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().testTag("personal_goal_target_input"),
        )
        OutlinedTextField(
          value = savedText,
          onValueChange = { savedText = it.filter { ch -> ch.isDigit() } },
          label = { Text(strings.personalGoalSavedHint) },
          supportingText =
            if (savedVal > 0L) {
              {
                Text(
                  text = "${formatMoney(savedVal)} ${strings.tomanUnit}",
                  color = MaterialTheme.colorScheme.secondary,
                )
              }
            } else null,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().testTag("personal_goal_saved_input"),
        )
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
          val priorities =
            listOf(
              GoalPriority.HIGH to "High",
              GoalPriority.MEDIUM to "Medium",
              GoalPriority.LOW to "Low",
            )
          priorities.forEachIndexed { idx, (p, label) ->
            SegmentedButton(
              selected = priority == p,
              onClick = { priority = p },
              shape = SegmentedButtonDefaults.itemShape(index = idx, count = priorities.size),
            ) {
              Text(label, style = MaterialTheme.typography.labelSmall)
            }
          }
        }
        OutlinedTextField(
          value = note,
          onValueChange = { note = it },
          label = { Text(strings.noteLabel) },
          singleLine = true,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (title.trim().isNotEmpty() && targetVal > 0L) {
            onSave(
              initial.copy(
                title = title.trim(),
                targetToman = targetVal,
                savedToman = savedVal,
                priority = priority.code,
                note = note.trim().takeIf { it.isNotEmpty() },
              )
            )
          }
        },
        enabled = title.trim().isNotEmpty() && targetVal > 0L,
        modifier = Modifier.testTag("personal_goal_save_btn"),
      ) {
        Text(strings.saveLabel)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(strings.cancelLabel) }
    },
  )
}

@Composable
fun AddGoalSavingsDialog(
  goal: PersonalPurchaseGoal,
  onDismiss: () -> Unit,
  onConfirmAdd: (Long) -> Unit,
) {
  val strings = LocalAppStrings.current
  var amountText by remember { mutableStateOf("") }
  val delta = amountText.filter { it.isDigit() }.toLongOrNull() ?: 0L

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("${strings.personalAddSavingsBtn}: ${goal.title}") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text =
            "${formatMoney(goal.savedToman)} / ${formatMoney(goal.targetToman)} ${strings.tomanUnit}",
          style = NumericLabelStyle,
          color = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(2.dp))
        OutlinedTextField(
          value = amountText,
          onValueChange = { amountText = it.filter { ch -> ch.isDigit() } },
          label = { Text(strings.personalAmountTomanHint) },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().testTag("goal_add_savings_input"),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { if (delta > 0L) onConfirmAdd(delta) },
        enabled = delta > 0L,
        modifier = Modifier.testTag("goal_add_savings_confirm"),
      ) {
        Text(strings.saveLabel)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(strings.cancelLabel) }
    },
  )
}
