package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.LocalPrintshop
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SupportAgent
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.KafinetOrder
import com.example.data.KafinetOrderStatus
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.i18n.formatMoney
import com.example.kafinet.KafinetCategory
import com.example.kafinet.KafinetServiceCatalog
import com.example.kafinet.KafinetServiceItem
import com.example.ui.theme.BlueprintCutWarning
import com.example.ui.theme.BlueprintMarkerGold
import com.example.ui.theme.BlueprintSafeGreen
import com.example.ui.theme.NumericLabelStyle
import com.example.viewmodel.KafinetUiState

@Composable
fun KafinetScreen(
  uiState: KafinetUiState,
  onSelectCategory: (KafinetCategory) -> Unit,
  onSearchChange: (String) -> Unit,
  onSubmitOrder: (KafinetServiceItem, String, String, String, String, String, String) -> Unit,
  onCancelOrder: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  val isTr = strings.language == AppLanguage.TURKISH
  val context = LocalContext.current

  var subTab by remember { mutableIntStateOf(0) }
  var selectedServiceForOrder by remember { mutableStateOf<KafinetServiceItem?>(null) }

  Column(modifier = modifier.fillMaxSize().testTag("kafinet_screen")) {
    SingleChoiceSegmentedButtonRow(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
      SegmentedButton(
        selected = subTab == 0,
        onClick = { subTab = 0 },
        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
        modifier = Modifier.testTag("kafinet_subtab_catalog"),
      ) {
        Text(strings.kafinetSubCatalog, style = MaterialTheme.typography.labelMedium)
      }
      SegmentedButton(
        selected = subTab == 1,
        onClick = { subTab = 1 },
        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
        modifier = Modifier.testTag("kafinet_subtab_orders"),
      ) {
        Text(
          "${strings.kafinetSubOrders} (${uiState.orders.size})",
          style = MaterialTheme.typography.labelMedium,
        )
      }
    }

    if (uiState.statusMessage != null) {
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = BlueprintSafeGreen.copy(alpha = 0.14f),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp),
      ) {
        Text(
          text = uiState.statusMessage,
          style = MaterialTheme.typography.bodySmall,
          color = BlueprintSafeGreen,
          modifier = Modifier.padding(10.dp),
        )
      }
    }

    if (subTab == 0) {
      val filteredServices =
        remember(uiState.selectedCategory, uiState.searchQuery, isTr) {
          val q = uiState.searchQuery.trim().lowercase()
          KafinetServiceCatalog.services.filter { item ->
            val catOk =
              uiState.selectedCategory == KafinetCategory.ALL ||
                item.category == uiState.selectedCategory
            val qOk =
              q.isEmpty() ||
                item.titleFa.lowercase().contains(q) ||
                item.titleTr.lowercase().contains(q) ||
                item.subtitleFa.lowercase().contains(q) ||
                item.subtitleTr.lowercase().contains(q)
            catOk && qOk
          }
        }

      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // Hero Banner linking conceptually to app.kafineteiran.com workflow
        item {
          Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = Icons.Outlined.LocalPrintshop,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(30.dp),
              )
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(strings.kafinetHeroTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(strings.kafinetHeroSubtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
              OutlinedButton(
                onClick = {
                  val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://app.kafineteiran.com/"))
                  context.startActivity(intent)
                },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.height(48.dp),
              ) {
                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = strings.kafinetOpenSiteBtn, modifier = Modifier.size(16.dp))
              }
            }
          }
        }

        item {
          OutlinedTextField(
            value = uiState.searchQuery,
            onValueChange = onSearchChange,
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            label = { Text(strings.kafinetSearchHint) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("kafinet_search_input"),
          )
        }

        item {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(KafinetCategory.entries, key = { it.code }) { cat ->
              FilterChip(
                selected = uiState.selectedCategory == cat,
                onClick = { onSelectCategory(cat) },
                label = { Text(if (isTr) cat.titleTr else cat.titleFa, style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier.testTag("kafinet_cat_${cat.code}"),
              )
            }
          }
        }

        items(filteredServices, key = { it.id }) { service ->
          Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth().testTag("kafinet_service_${service.id}"),
          ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Surface(
                  shape = RoundedCornerShape(8.dp),
                  color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                ) {
                  Text(
                    text = if (isTr) service.category.titleTr else service.category.titleFa,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                  )
                }
                Text(
                  text = "${formatMoney(service.feeToman)} ${strings.tomanUnit}",
                  style = NumericLabelStyle,
                  fontWeight = FontWeight.ExtraBold,
                  color = BlueprintSafeGreen,
                )
              }

              Text(
                text = if (isTr) service.titleTr else service.titleFa,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = if (isTr) service.subtitleTr else service.subtitleFa,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = "${strings.kafinetDocsNeededLabel}: ${if (isTr) service.requiredDocsTr else service.requiredDocsFa}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                  Icon(Icons.Outlined.Schedule, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                  Text(
                    text = "~${service.estimatedHours} ${strings.kafinetHoursUnit}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Button(
                  onClick = { selectedServiceForOrder = service },
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier.height(48.dp).testTag("kafinet_order_btn_${service.id}"),
                ) {
                  Text(strings.kafinetRequestServiceBtn, style = MaterialTheme.typography.labelMedium)
                }
              }
            }
          }
        }
      }
    } else {
      // Orders & Live Admin Sync Status
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        if (uiState.orders.isEmpty()) {
          item {
            Card(
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = strings.kafinetNoOrdersText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp),
              )
            }
          }
        }

        items(uiState.orders, key = { it.id }) { order ->
          KafinetOrderCard(
            order = order,
            onDelete = { onCancelOrder(order.id) },
          )
        }
      }
    }
  }

  selectedServiceForOrder?.let { svc ->
    KafinetOrderSubmitDialog(
      service = svc,
      isTr = isTr,
      onDismiss = { selectedServiceForOrder = null },
      onSubmit = { name, code, phone, desc, attName, attMime ->
        onSubmitOrder(svc, name, code, phone, desc, attName, attMime)
        selectedServiceForOrder = null
        subTab = 1
      },
    )
  }
}

@Composable
private fun KafinetOrderCard(
  order: KafinetOrder,
  onDelete: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val status = KafinetOrderStatus.fromCode(order.status)
  val (statusColor, statusLabel) =
    when (status) {
      KafinetOrderStatus.PENDING -> BlueprintMarkerGold to strings.kafinetStatusPending
      KafinetOrderStatus.IN_PROGRESS -> MaterialTheme.colorScheme.primary to strings.kafinetStatusInProgress
      KafinetOrderStatus.NEEDS_INFO -> BlueprintCutWarning to strings.kafinetStatusNeedsInfo
      KafinetOrderStatus.COMPLETED -> BlueprintSafeGreen to strings.kafinetStatusCompleted
      KafinetOrderStatus.REJECTED -> MaterialTheme.colorScheme.error to strings.kafinetStatusRejected
    }

  Card(
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.38f)),
    modifier = Modifier.fillMaxWidth().testTag("kafinet_order_card_${order.id}"),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = statusColor.copy(alpha = 0.14f),
        ) {
          Text(
            text = statusLabel,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = statusColor,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
          )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(order.jalaliDateStr, style = NumericLabelStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
          IconButton(onClick = onDelete) {
            Icon(Icons.Outlined.DeleteOutline, contentDescription = strings.deleteLabel, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
          }
        }
      }

      Text(order.serviceTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
      Text(
        text = "${order.applicantName} • ${order.phone} • ${formatMoney(order.feeToman)} ${strings.tomanUnit}",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      if (order.attachmentName.isNotBlank()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          Icon(Icons.Outlined.AttachFile, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
          Text(order.attachmentName, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
      }
      if (order.description.isNotBlank()) {
        Text(order.description, style = MaterialTheme.typography.bodySmall)
      }
      if (order.adminReply.isNotBlank()) {
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(Icons.Outlined.SupportAgent, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
            Column {
              Text(strings.kafinetAdminReplyLabel, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
              Text(order.adminReply, style = MaterialTheme.typography.bodySmall)
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun KafinetOrderSubmitDialog(
  service: KafinetServiceItem,
  isTr: Boolean,
  onDismiss: () -> Unit,
  onSubmit: (String, String, String, String, String, String) -> Unit,
) {
  val strings = LocalAppStrings.current
  val context = LocalContext.current

  var applicantName by remember { mutableStateOf("") }
  var nationalCode by remember { mutableStateOf("") }
  var phone by remember { mutableStateOf("") }
  var description by remember { mutableStateOf("") }
  var attachmentName by remember { mutableStateOf("") }
  var attachmentMime by remember { mutableStateOf("") }

  // Zero-permission Photo Picker & System Document Picker (Play Policy compliant)
  val photoPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        val (name, mime) = resolveDisplayNameAndMime(context, uri)
        attachmentName = name
        attachmentMime = mime
      }
    }
  val docPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) {
        val (name, mime) = resolveDisplayNameAndMime(context, uri)
        attachmentName = name
        attachmentMime = mime
      }
    }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (isTr) service.titleTr else service.titleFa) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
          value = applicantName,
          onValueChange = { applicantName = it },
          label = { Text(strings.kafinetApplicantHint) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("kafinet_order_name_input"),
        )
        OutlinedTextField(
          value = nationalCode,
          onValueChange = { nationalCode = it },
          label = { Text(strings.kafinetNationalIdHint) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = phone,
          onValueChange = { phone = it },
          label = { Text(strings.craftsmanPhoneLabel) },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = description,
          onValueChange = { description = it },
          label = { Text(strings.kafinetDescriptionHint) },
          minLines = 2,
          maxLines = 4,
          modifier = Modifier.fillMaxWidth(),
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedButton(
            onClick = {
              photoPicker.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
              )
            },
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.height(48.dp),
          ) {
            Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(strings.kafinetAttachPhotoBtn, style = MaterialTheme.typography.labelSmall)
          }
          OutlinedButton(
            onClick = { docPicker.launch(arrayOf("application/pdf", "image/*", "text/plain")) },
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.height(48.dp),
          ) {
            Icon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(strings.kafinetAttachDocBtn, style = MaterialTheme.typography.labelSmall)
          }
        }
        if (attachmentName.isNotBlank()) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = BlueprintSafeGreen, modifier = Modifier.size(15.dp))
            Text(attachmentName, style = MaterialTheme.typography.labelSmall, color = BlueprintSafeGreen, maxLines = 1)
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (applicantName.trim().isNotEmpty()) {
            onSubmit(
              applicantName,
              nationalCode,
              phone,
              description,
              attachmentName,
              attachmentMime,
            )
          }
        },
        modifier = Modifier.testTag("kafinet_order_submit_btn"),
      ) {
        Text(strings.kafinetSubmitOrderBtn)
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancelLabel) } },
  )
}

private fun resolveDisplayNameAndMime(context: Context, uri: Uri): Pair<String, String> {
  val mime = context.contentResolver.getType(uri) ?: "application/octet-stream"
  var name = uri.lastPathSegment ?: "document"
  context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
    if (cursor.moveToFirst()) {
      val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
      if (idx >= 0) {
        name = cursor.getString(idx) ?: name
      }
    }
  }
  return name to mime
}
