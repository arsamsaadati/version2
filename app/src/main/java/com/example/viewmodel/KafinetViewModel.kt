package com.example.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.KafinetOrder
import com.example.data.KafinetOrderStatus
import com.example.data.NetworkMonitor
import com.example.data.SyncedCollection
import com.example.kafinet.KafinetCategory
import com.example.kafinet.KafinetRepository
import com.example.kafinet.KafinetServiceItem
import com.example.util.JalaliCalendar
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class KafinetUiState(
  val isLoading: Boolean = true,
  val isOnline: Boolean = true,
  val hasPendingSync: Boolean = false,
  val selectedCategory: KafinetCategory = KafinetCategory.ALL,
  val searchQuery: String = "",
  val orders: List<KafinetOrder> = emptyList(),
  val isSubmitting: Boolean = false,
  val statusMessage: String? = null,
  val errorMessage: String? = null,
) {
  val activeOrdersCount: Int
    get() =
      orders.count {
        val st = KafinetOrderStatus.fromCode(it.status)
        st == KafinetOrderStatus.PENDING ||
          st == KafinetOrderStatus.IN_PROGRESS ||
          st == KafinetOrderStatus.NEEDS_INFO
      }
}

class KafinetViewModel(
  private val repository: KafinetRepository,
  appContext: Context,
  private val currentUserId: String,
) : ViewModel() {

  private val onlineFlow = NetworkMonitor.observeIsOnline(appContext.applicationContext)
  private val categoryFlow = MutableStateFlow(KafinetCategory.ALL)
  private val searchFlow = MutableStateFlow("")
  private val submittingFlow = MutableStateFlow(false)
  private val feedbackFlow = MutableStateFlow<Pair<String?, String?>>(null to null)

  private val ordersFlow =
    repository.observeOrders(currentUserId).catch { error ->
      if (error is CancellationException) throw error
      if (error !is FirebaseFirestoreException) {
        feedbackFlow.value = null to (error.localizedMessage ?: "Failed to load orders")
      }
      emit(SyncedCollection(emptyList(), hasPendingWrites = false, isFromCache = true))
    }

  private val filterFlow =
    combine(onlineFlow, categoryFlow, searchFlow, submittingFlow) { online, cat, q, sub ->
      FilterBundle(online, cat, q, sub)
    }

  val uiState: StateFlow<KafinetUiState> =
    combine(ordersFlow, filterFlow, feedbackFlow) { ordersCol, filter, fb ->
      KafinetUiState(
        isLoading = false,
        isOnline = filter.online,
        hasPendingSync = ordersCol.hasPendingWrites,
        selectedCategory = filter.cat,
        searchQuery = filter.query,
        orders = ordersCol.items,
        isSubmitting = filter.submitting,
        statusMessage = fb.first,
        errorMessage = fb.second,
      )
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000L),
      initialValue = KafinetUiState(),
    )

  fun setCategory(category: KafinetCategory) {
    categoryFlow.value = category
  }

  fun setSearchQuery(query: String) {
    searchFlow.value = query
  }

  fun clearMessages() {
    feedbackFlow.value = null to null
  }

  fun submitOrder(
    service: KafinetServiceItem,
    isTr: Boolean,
    applicantName: String,
    nationalCodeOrRef: String,
    phone: String,
    description: String,
    attachmentName: String,
    attachmentMime: String,
  ) {
    if (submittingFlow.value) return
    viewModelScope.launch {
      submittingFlow.value = true
      val today = JalaliCalendar.today().jalaliStr
      val order =
        KafinetOrder(
          serviceId = service.id,
          serviceTitle = if (isTr) service.titleTr else service.titleFa,
          category = service.category.code,
          applicantName = applicantName.trim(),
          nationalCodeOrRef = nationalCodeOrRef.trim(),
          phone = phone.trim(),
          description = description.trim(),
          attachmentName = attachmentName.trim(),
          attachmentMime = attachmentMime.trim(),
          feeToman = service.feeToman,
          status = KafinetOrderStatus.PENDING.code,
          jalaliDateStr = today,
          clientTimeMs = System.currentTimeMillis(),
        )
      repository
        .submitOrder(currentUserId, order)
        .onSuccess {
          feedbackFlow.value = "سفارش در کافی‌نت من ثبت و در پنل مدیریت همگام شد" to null
        }
        .onFailure { e ->
          feedbackFlow.value = null to (e.localizedMessage ?: "خطا در ثبت سفارش")
        }
      submittingFlow.value = false
    }
  }

  fun cancelOrder(orderId: String) {
    viewModelScope.launch {
      repository
        .deleteOrder(currentUserId, orderId)
        .onSuccess { feedbackFlow.value = "سفارش حذف شد" to null }
        .onFailure { e -> feedbackFlow.value = null to (e.localizedMessage ?: "خطا در حذف") }
    }
  }

  private data class FilterBundle(
    val online: Boolean,
    val cat: KafinetCategory,
    val query: String,
    val submitting: Boolean,
  )
}
