package com.example.ui.components

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.PersonalCategory
import com.example.data.PersonalEntryType
import com.example.data.PersonalFinanceEntry
import com.example.engine.CounterpartyLedgerSummary
import com.example.engine.InvoiceLineItem
import com.example.engine.PersonalFinanceAnalytics
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.i18n.formatLiraFromToman
import com.example.i18n.formatMoney
import com.example.ui.theme.BlueprintCutWarning
import com.example.ui.theme.BlueprintSafeGreen
import com.example.ui.theme.NumericLabelStyle
import com.example.util.JalaliCalendar
import kotlin.math.roundToLong

@Composable
fun CategoryBudgetsDialog(
  initialBudgets: Map<String, Long>,
  onDismiss: () -> Unit,
  onSave: (Map<String, Long>) -> Unit,
) {
  val strings = LocalAppStrings.current
  val budgetableCategories =
    remember {
      listOf(
        PersonalCategory.FOOD,
        PersonalCategory.HOUSING,
        PersonalCategory.RENT,
        PersonalCategory.TRANSPORT,
        PersonalCategory.BILLS,
        PersonalCategory.FAMILY,
        PersonalCategory.HEALTH,
        PersonalCategory.LEISURE,
        PersonalCategory.INVENTORY,
        PersonalCategory.EQUIPMENT,
        PersonalCategory.TAX_FEE,
        PersonalCategory.OTHER,
      )
    }
  val textMap = remember {
    mutableStateMapOf<String, String>().apply {
      budgetableCategories.forEach { cat ->
        val existing = initialBudgets[cat.code] ?: 0L
        put(cat.code, if (existing > 0L) existing.toString() else "")
      }
    }
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(strings.commBudgetsTitle, fontWeight = FontWeight.Bold) },
    text = {
      Column(
        modifier = Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = strings.commBudgetsEmptyHint,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        budgetableCategories.forEach { cat ->
          OutlinedTextField(
            value = textMap[cat.code].orEmpty(),
            onValueChange = { raw -> textMap[cat.code] = raw.filter { ch -> ch.isDigit() } },
            label = { Text("${cat.localizedLabel(strings)} — ${strings.commBudgetCapHint}", style = MaterialTheme.typography.labelSmall) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().testTag("budget_input_${cat.code}"),
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val out = linkedMapOf<String, Long>()
          textMap.forEach { (code, txt) ->
            val v = txt.toLongOrNull() ?: 0L
            if (v > 0L) out[code] = v
          }
          onSave(out)
        },
        modifier = Modifier.testTag("budgets_save_btn"),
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
fun CommercialInvoiceDialog(
  liraRate: Long,
  onDismiss: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val context = LocalContext.current
  val isTr = strings.language == AppLanguage.TURKISH

  var invoiceNo by remember { mutableStateOf("1001") }
  var customerName by remember { mutableStateOf("") }
  var taxPctText by remember { mutableStateOf("10") }
  var discountText by remember { mutableStateOf("0") }

  var draftTitle by remember { mutableStateOf("") }
  var draftQty by remember { mutableStateOf("1") }
  var draftPrice by remember { mutableStateOf("") }

  val items = remember { mutableStateListOf<InvoiceLineItem>() }

  val subtotal = items.sumOf { it.lineTotalToman }
  val taxPct = (taxPctText.filter { it.isDigit() }.toIntOrNull() ?: 0).coerceIn(0, 100)
  val taxAmt = ((subtotal * taxPct) / 100.0).roundToLong()
  val discountAmt = (discountText.filter { it.isDigit() }.toLongOrNull() ?: 0L).coerceIn(0L, subtotal + taxAmt)
  val netTotal = (subtotal + taxAmt - discountAmt).coerceAtLeast(0L)

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(strings.commInvoiceTitle, fontWeight = FontWeight.Bold) },
    text = {
      Column(
        modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = invoiceNo,
            onValueChange = { invoiceNo = it },
            label = { Text(strings.commInvoiceNoLabel, style = MaterialTheme.typography.labelSmall) },
            singleLine = true,
            modifier = Modifier.weight(0.42f).testTag("invoice_no_input"),
          )
          OutlinedTextField(
            value = customerName,
            onValueChange = { customerName = it },
            label = { Text(strings.commInvoiceCustomerHint, style = MaterialTheme.typography.labelSmall) },
            singleLine = true,
            modifier = Modifier.weight(0.58f).testTag("invoice_customer_input"),
          )
        }

        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedTextField(
              value = draftTitle,
              onValueChange = { draftTitle = it },
              label = { Text(strings.commInvoiceItemTitleHint, style = MaterialTheme.typography.labelSmall) },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("invoice_item_title_input"),
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              OutlinedTextField(
                value = draftQty,
                onValueChange = { raw -> draftQty = raw.filter { ch -> ch.isDigit() || ch == '.' } },
                label = { Text(strings.commInvoiceQtyHint, style = MaterialTheme.typography.labelSmall) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(0.38f).testTag("invoice_item_qty_input"),
              )
              OutlinedTextField(
                value = draftPrice,
                onValueChange = { raw -> draftPrice = raw.filter { ch -> ch.isDigit() } },
                label = { Text(strings.commInvoiceUnitPriceHint, style = MaterialTheme.typography.labelSmall) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(0.62f).testTag("invoice_item_price_input"),
              )
            }
            OutlinedButton(
              onClick = {
                val qty = draftQty.toDoubleOrNull() ?: 0.0
                val price = draftPrice.toLongOrNull() ?: 0L
                if (draftTitle.trim().isNotEmpty() && qty > 0.0 && price > 0L) {
                  items.add(InvoiceLineItem(title = draftTitle.trim(), qty = qty, unitPriceToman = price))
                  draftTitle = ""
                  draftQty = "1"
                  draftPrice = ""
                }
              },
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.fillMaxWidth().height(48.dp).testTag("invoice_add_item_btn"),
            ) {
              Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text(strings.commInvoiceAddItemBtn, style = MaterialTheme.typography.labelSmall)
            }
          }
        }

        if (items.isNotEmpty()) {
          items.forEachIndexed { idx, line ->
            Surface(
              shape = RoundedCornerShape(10.dp),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(line.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                  Text(
                    text = "${line.qty} × ${formatMoney(line.unitPriceToman)} = ${formatMoney(line.lineTotalToman)} ${strings.tomanUnit}",
                    style = NumericLabelStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                IconButton(onClick = { items.removeAt(idx) }) {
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

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = taxPctText,
            onValueChange = { taxPctText = it.filter { ch -> ch.isDigit() }.take(3) },
            label = { Text(strings.commInvoiceTaxPctHint, style = MaterialTheme.typography.labelSmall) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(0.45f),
          )
          OutlinedTextField(
            value = discountText,
            onValueChange = { discountText = it.filter { ch -> ch.isDigit() } },
            label = { Text(strings.commInvoiceDiscountHint, style = MaterialTheme.typography.labelSmall) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(0.55f),
          )
        }

        Surface(
          shape = RoundedCornerShape(12.dp),
          color = BlueprintSafeGreen.copy(alpha = 0.12f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(strings.commInvoiceNetTotalLabel, style = MaterialTheme.typography.labelSmall)
            Text(
              text = "${formatMoney(netTotal)} ${strings.tomanUnit}",
              style = NumericLabelStyle,
              fontWeight = FontWeight.ExtraBold,
              color = BlueprintSafeGreen,
            )
            if (liraRate > 0L) {
              Text(
                text = "≈ ${formatLiraFromToman(netTotal, liraRate)} ${strings.liraUnit}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    },
    confirmButton = {
      Button(
        enabled = items.isNotEmpty(),
        onClick = {
          val factorText =
            PersonalFinanceAnalytics.formatOfficialInvoice(
              invoiceNo = invoiceNo,
              customerName = customerName,
              items = items.toList(),
              taxPercent = taxPct,
              discountToman = discountAmt,
              liraRate = liraRate,
              todayDual = JalaliCalendar.today(),
              isTr = isTr,
            )
          val sendIntent =
            Intent(Intent.ACTION_SEND).apply {
              type = "text/plain"
              putExtra(Intent.EXTRA_SUBJECT, "${strings.commInvoiceTitle} #$invoiceNo")
              putExtra(Intent.EXTRA_TEXT, factorText)
            }
          try {
            context.startActivity(Intent.createChooser(sendIntent, strings.commShareInvoiceBtn))
          } catch (_: Exception) {}
        },
        modifier = Modifier.testTag("invoice_share_btn"),
      ) {
        Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text(strings.commShareInvoiceBtn)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(strings.cancelLabel) }
    },
  )
}

@Composable
fun CounterpartyStatementDialog(
  party: CounterpartyLedgerSummary,
  entries: List<PersonalFinanceEntry>,
  onAddVoucher: () -> Unit,
  onDismiss: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val context = LocalContext.current
  val isTr = strings.language == AppLanguage.TURKISH
  val partyEntries =
    remember(party.counterparty, entries) {
      entries
        .filter { it.counterparty?.trim().equals(party.counterparty.trim(), ignoreCase = true) }
        .sortedByDescending { it.dateIso }
    }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        text = "${strings.commPartyStatementTitle}: ${party.counterparty}",
        fontWeight = FontWeight.Bold,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
              text = "${strings.personalReceivablesLabel}: ${formatMoney(party.openReceivableToman)} ${strings.tomanUnit}",
              style = MaterialTheme.typography.labelSmall,
              color = BlueprintSafeGreen,
            )
            Text(
              text = "${strings.personalDebtsLabel}: ${formatMoney(party.openDebtToman)} ${strings.tomanUnit}",
              style = MaterialTheme.typography.labelSmall,
              color = BlueprintCutWarning,
            )
            Text(
              text = "${strings.personalNetWorthLabel}: ${formatMoney(party.netBalanceToman)} ${strings.tomanUnit}",
              style = NumericLabelStyle,
              fontWeight = FontWeight.Bold,
            )
          }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

        LazyColumn(
          modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          items(partyEntries, key = { it.id }) { e ->
            val type = PersonalEntryType.fromCode(e.entryType)
            Row(
              modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(e.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                Text(
                  text = "${e.jalaliDateStr} • ${type.localizedLabel(strings)}" + (if (e.settled) " • ✓" else ""),
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Text(
                text = "${formatMoney(e.amountToman)} ${strings.tomanUnit}",
                style = NumericLabelStyle,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }
      }
    },
    confirmButton = {
      Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedButton(onClick = onAddVoucher, modifier = Modifier.height(48.dp)) {
          Text(strings.commNewVoucherShort, style = MaterialTheme.typography.labelSmall)
        }
        Button(
          onClick = {
            val statement =
              PersonalFinanceAnalytics.formatCounterpartyStatement(
                party = party,
                entries = entries,
                todayDual = JalaliCalendar.today(),
                isTr = isTr,
              )
            val sendIntent =
              Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "${strings.commPartyStatementTitle}: ${party.counterparty}")
                putExtra(Intent.EXTRA_TEXT, statement)
              }
            try {
              context.startActivity(Intent.createChooser(sendIntent, strings.commShareStatementBtn))
            } catch (_: Exception) {}
          },
          modifier = Modifier.height(48.dp).testTag("party_statement_share_btn"),
        ) {
          Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text(strings.commShareStatementBtn, style = MaterialTheme.typography.labelSmall)
        }
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(strings.cancelLabel) }
    },
  )
}
