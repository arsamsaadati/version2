package com.example.data

import androidx.annotation.Keep
import com.example.util.PasswordHasher
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class PaymentMethod(val code: String) {
  LIRA("LIRA"),
  CASH("CASH"),
  CARD("CARD"),
  TRANSFER("TRANSFER");

  companion object {
    fun fromCode(raw: String?): PaymentMethod =
      entries.firstOrNull { it.code == raw } ?: LIRA
  }
}

enum class WorkShiftType(val code: String, val multiplier: Double) {
  FULL("FULL", 1.0),
  HALF("HALF", 0.5),
  OVERTIME("OVERTIME", 1.5),
  OFF("OFF", 0.0);

  companion object {
    fun fromCode(raw: String?): WorkShiftType =
      entries.firstOrNull { it.code == raw } ?: FULL
  }
}

enum class GoalMetricMode(val code: String) {
  BALANCE("BALANCE"),
  EARNED("EARNED"),
  RECEIVED("RECEIVED");

  companion object {
    fun fromCode(raw: String?): GoalMetricMode =
      entries.firstOrNull { it.code == raw } ?: BALANCE
  }
}

enum class PersonalEntryType(val code: String) {
  BALANCE_IN("BALANCE_IN"),
  EXPENSE("EXPENSE"),
  DEBT("DEBT"),
  RECEIVABLE("RECEIVABLE"),
  TRANSFER("TRANSFER");

  companion object {
    fun fromCode(raw: String?): PersonalEntryType =
      entries.firstOrNull { it.code == raw } ?: EXPENSE
  }
}

enum class PersonalAccountType(val code: String) {
  CASH("CASH"),
  BANK("BANK"),
  VAULT("VAULT"),
  GOLD_FUND("GOLD_FUND");

  companion object {
    fun fromCode(raw: String?): PersonalAccountType =
      entries.firstOrNull { it.code == raw } ?: CASH
  }
}

enum class PaymentInstrument(val code: String) {
  CASH("CASH"),
  CARD("CARD"),
  TRANSFER("TRANSFER"),
  CHEQUE("CHEQUE"),
  PROMISSORY("PROMISSORY");

  companion object {
    fun fromCode(raw: String?): PaymentInstrument =
      entries.firstOrNull { it.code == raw } ?: CASH
  }
}

enum class PersonalCategory(val code: String, val reducibleByUser: Boolean) {
  FOOD("FOOD", true),
  HOUSING("HOUSING", false),
  TRANSPORT("TRANSPORT", true),
  BILLS("BILLS", false),
  FAMILY("FAMILY", true),
  HEALTH("HEALTH", false),
  LEISURE("LEISURE", true),
  SAVINGS("SAVINGS", false),
  SALARY("SALARY", false),
  BUSINESS_SALE("BUSINESS_SALE", false),
  INVENTORY("INVENTORY", false),
  EQUIPMENT("EQUIPMENT", false),
  RENT("RENT", false),
  TAX_FEE("TAX_FEE", false),
  OTHER("OTHER", true);

  companion object {
    fun fromCode(raw: String?): PersonalCategory =
      entries.firstOrNull { it.code == raw } ?: OTHER
  }
}

enum class GoalPriority(val code: String) {
  HIGH("HIGH"),
  MEDIUM("MEDIUM"),
  LOW("LOW");

  companion object {
    fun fromCode(raw: String?): GoalPriority =
      entries.firstOrNull { it.code == raw } ?: HIGH
  }
}

@Keep
@IgnoreExtraProperties
data class CraftsmanSettings(
  val languageCode: String = "fa",
  val selectedThemeId: String = "slate_terracotta",
  val appLockEnabled: Boolean = true,
  val biometricEnabled: Boolean = true,
  val autoLiveRateEnabled: Boolean = true,
  val rateSourceMode: String = RateSourcePreference.BOTH.code,
  val appUsername: String = "admin",
  val appPasswordHash: String = PasswordHasher.defaultAdminHash(),
  val defaultDailyWageLira: Double = 1_000.0,
  val defaultDailyWageToman: Long = 2_400_000L,
  val liraRateToman: Long = 2_400L,
  val savingsGoalLira: Double = 90_000.0,
  val targetCycleDays: Int = 90,
  val autoCalcGoalDays: Boolean = true,
  val cycleStartDateIso: String = "",
  val goalMetricMode: String = GoalMetricMode.BALANCE.code,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Craftsman(
  @DocumentId val id: String = "",
  val name: String = "",
  val phone: String? = null,
  val specialty: String? = null,
  val dailyWageLira: Double = 0.0,
  val dailyWageToman: Long = 0L,
  val active: Boolean = true,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class WorkLogEntry(
  @DocumentId val id: String = "",
  val dateIso: String = "",
  val jalaliDateStr: String = "",
  val worked: Boolean = true,
  val shiftType: String = WorkShiftType.FULL.code,
  val craftsmanId: String = "",
  val craftsmanName: String = "",
  val projectTitle: String? = null,
  val areaSqM: Double = 0.0,
  val wageLira: Double = 0.0,
  val bonusLira: Double = 0.0,
  val wageToman: Long = 0L,
  val liraRateAtDate: Long = 2_400L,
  val photoPath: String? = null,
  val note: String? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val totalLira: Double
    get() = if (!worked) 0.0 else (wageLira + bonusLira).coerceAtLeast(0.0)
}

@Keep
@IgnoreExtraProperties
data class PaymentEntry(
  @DocumentId val id: String = "",
  val dateIso: String = "",
  val jalaliDateStr: String = "",
  val craftsmanId: String = "",
  val craftsmanName: String = "",
  val amountLira: Double = 0.0,
  val amountToman: Long = 0L,
  val liraRateAtDate: Long = 2_400L,
  val paymentMethod: String = PaymentMethod.LIRA.code,
  val note: String? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SitePhotoEntry(
  @DocumentId val id: String = "",
  val title: String = "",
  val craftsmanName: String? = null,
  val dateIso: String = "",
  val jalaliDateStr: String = "",
  val localPath: String = "",
  val caption: String? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PersonalAccount(
  @DocumentId val id: String = "",
  val name: String = "",
  val accountType: String = PersonalAccountType.CASH.code,
  val openingBalanceToman: Long = 0L,
  val bankName: String? = null,
  val cardLast4: String? = null,
  val isDefault: Boolean = false,
  val note: String? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PersonalFinanceEntry(
  @DocumentId val id: String = "",
  val entryType: String = PersonalEntryType.EXPENSE.code,
  val title: String = "",
  val category: String = PersonalCategory.OTHER.code,
  val amountToman: Long = 0L,
  val amountLira: Double = 0.0,
  val dateIso: String = "",
  val jalaliDateStr: String = "",
  val settled: Boolean = false,
  val counterparty: String? = null,
  val accountId: String? = null,
  val toAccountId: String? = null,
  val paymentInstrument: String? = null,
  val referenceNo: String? = null,
  val dueDateIso: String? = null,
  val jalaliDueDateStr: String? = null,
  val note: String? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PersonalPurchaseGoal(
  @DocumentId val id: String = "",
  val title: String = "",
  val targetToman: Long = 0L,
  val savedToman: Long = 0L,
  val priority: String = GoalPriority.HIGH.code,
  val note: String? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

enum class AiConsultationMode(val code: String) {
  FRIEND_COACH("FRIEND_COACH"),
  FINANCE_MASTERMIND("FINANCE_MASTERMIND"),
  IRANIAN_LAWYER("IRANIAN_LAWYER"),
  CAREER_GROWTH("CAREER_GROWTH");

  companion object {
    fun fromCode(raw: String?): AiConsultationMode =
      entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: FRIEND_COACH
  }
}

enum class AiMemoryCategory(val code: String) {
  TRAIT("TRAIT"),
  BEHAVIOR("BEHAVIOR"),
  TAUGHT_RULE("TAUGHT_RULE"),
  LEGAL_MATTER("LEGAL_MATTER"),
  PERSONAL_FACT("PERSONAL_FACT");

  companion object {
    fun fromCode(raw: String?): AiMemoryCategory =
      entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: PERSONAL_FACT
  }
}

@Keep
@IgnoreExtraProperties
data class AiMemoryNote(
  @DocumentId val id: String = "",
  val category: String = AiMemoryCategory.TAUGHT_RULE.code,
  val title: String = "",
  val content: String = "",
  val source: String = "USER_TAUGHT", // USER_TAUGHT | AI_LEARNED
  val pinned: Boolean = false,
  val clientTimeMs: Long = 0L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AiChatRecord(
  @DocumentId val id: String = "",
  val role: String = "USER", // USER | MODEL
  val mode: String = AiConsultationMode.FRIEND_COACH.code,
  val text: String = "",
  val status: String = "SYNCED", // SYNCED | PENDING_OFFLINE | OFFLINE_DRAFT
  val clientTimeMs: Long = 0L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AiTrainingSample(
  @DocumentId val id: String = "",
  val category: String = AiMemoryCategory.TAUGHT_RULE.code,
  val userPrompt: String = "",
  val idealResponse: String = "",
  val ruleNote: String = "",
  val weight: Int = 3, // 1..5 priority
  val feedbackScore: Int = 0, // -1, 0, +1
  val active: Boolean = true,
  val clientTimeMs: Long = 0L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class MlmVpnProfile(
  @DocumentId val id: String = "",
  val name: String = "",
  val protocol: String = "VLESS", // VLESS | VMESS | TROJAN | SHADOWSOCKS | WIREGUARD | MASQUE
  val host: String = "",
  val port: Int = 443,
  val rawUri: String = "",
  val engineType: String = "MAE_ADAPTIVE",
  val sni: String = "",
  val country: String = "GLOBAL",
  val latencyMs: Long = -1L,
  val isHealthy: Boolean = false,
  val source: String = "CUSTOM", // CUSTOM | SUBSCRIPTION | STUDIO
  val clientTimeMs: Long = 0L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

enum class KafinetOrderStatus(val code: String) {
  PENDING("PENDING"),
  IN_PROGRESS("IN_PROGRESS"),
  NEEDS_INFO("NEEDS_INFO"),
  COMPLETED("COMPLETED"),
  REJECTED("REJECTED");

  companion object {
    fun fromCode(raw: String?): KafinetOrderStatus =
      entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: PENDING
  }
}

@Keep
@IgnoreExtraProperties
data class KafinetOrder(
  @DocumentId val id: String = "",
  val serviceId: String = "",
  val serviceTitle: String = "",
  val category: String = "",
  val applicantName: String = "",
  val nationalCodeOrRef: String = "",
  val phone: String = "",
  val description: String = "",
  val attachmentName: String = "",
  val attachmentMime: String = "",
  val feeToman: Long = 0L,
  val status: String = KafinetOrderStatus.PENDING.code,
  val adminReply: String = "",
  val jalaliDateStr: String = "",
  val clientTimeMs: Long = 0L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

