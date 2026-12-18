package com.example.engine

import android.content.Context
import com.example.data.AiChatRecord
import com.example.data.AiConsultationMode
import com.example.data.AiMemoryCategory
import com.example.data.AiMemoryNote
import com.example.data.CachedLiveRate
import com.example.data.PersonalCategory
import com.example.i18n.formatLiraAmount
import com.example.i18n.formatMoney
import com.example.viewmodel.AccountUiState
import com.example.viewmodel.PersonalFinanceUiState
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

enum class ArchiveSectionId(val fileName: String) {
  WORK_LEDGER("work_ledger.json"),
  PERSONAL_FINANCE("personal_finance.json"),
  MARKET_RATES("market_rates.json"),
  AI_COMPANION("ai_companion.json"),
}

data class SectionArchiveStatus(
  val id: ArchiveSectionId,
  val itemCount: Int = 0,
  val sizeBytes: Long = 0L,
  val updatedAtMs: Long = 0L,
  val ready: Boolean = false,
)

data class ParsedMemoryExtraction(
  val cleanReply: String,
  val learnedNotes: List<AiMemoryNote>,
)

object OfflineBrainArchive {

  private const val ARCHIVE_DIR = "offline_archive"
  private val MEMORY_TAG_REGEX =
    Regex("""\[MEMORY\|([A-Z_]+)\|([^|\]]+)\|([^\]]+)\]""")

  /**
   * Extracts structured [MEMORY|CATEGORY|Title|Content] tags appended by Gemini
   * and returns the clean user-facing answer plus parsed [AiMemoryNote] items.
   */
  fun extractAndStripMemoryTags(rawReply: String): ParsedMemoryExtraction {
    val notes = mutableListOf<AiMemoryNote>()
    val now = System.currentTimeMillis()
    MEMORY_TAG_REGEX.findAll(rawReply).forEachIndexed { idx, match ->
      val cat = AiMemoryCategory.fromCode(match.groupValues[1].trim()).code
      val title = match.groupValues[2].trim().take(100)
      val content = match.groupValues[3].trim().take(600)
      if (title.isNotEmpty() && content.isNotEmpty()) {
        notes +=
          AiMemoryNote(
            category = cat,
            title = title,
            content = content,
            source = "AI_LEARNED",
            pinned = false,
            clientTimeMs = now + idx,
          )
      }
    }
    val cleaned =
      rawReply
        .replace(MEMORY_TAG_REGEX, "")
        .lines()
        .dropLastWhile { it.isBlank() }
        .joinToString("\n")
        .trim()
    return ParsedMemoryExtraction(cleanReply = cleaned, learnedNotes = notes)
  }

  private fun archiveDir(context: Context): File {
    val dir = File(context.filesDir, ARCHIVE_DIR)
    if (!dir.exists()) dir.mkdirs()
    return dir
  }

  suspend fun inspectStatuses(context: Context): List<SectionArchiveStatus> =
    withContext(Dispatchers.IO) {
      val dir = archiveDir(context)
      ArchiveSectionId.entries.map { section ->
        val file = File(dir, section.fileName)
        if (!file.exists()) {
          SectionArchiveStatus(id = section)
        } else {
          val count =
            try {
              JSONObject(file.readText()).optInt("itemCount", 0)
            } catch (_: Exception) {
              0
            }
          SectionArchiveStatus(
            id = section,
            itemCount = count,
            sizeBytes = file.length(),
            updatedAtMs = file.lastModified(),
            ready = file.length() > 0L,
          )
        }
      }
    }

  suspend fun downloadAllSectionsOffline(
    context: Context,
    accountState: AccountUiState,
    personalState: PersonalFinanceUiState,
    memories: List<AiMemoryNote>,
    chatMessages: List<AiChatRecord>,
  ): List<SectionArchiveStatus> =
    withContext(Dispatchers.IO) {
      val dir = archiveDir(context)
      val now = System.currentTimeMillis()

      // 1. Work Ledger Section
      val workCount =
        accountState.craftsmen.size +
          accountState.workLogs.size +
          accountState.payments.size +
          accountState.sitePhotos.size
      val workJson =
        JSONObject().apply {
          put("savedAtMs", now)
          put("itemCount", workCount)
          put("defaultDailyWageLira", accountState.effectiveDefaultDailyWageLira)
          put("netBalanceLira", accountState.netBalanceLira)
          put("netBalanceToman", accountState.netBalanceToman)
          put("totalWorkedDays", accountState.totalWorkedDays)
          put("craftsmen", JSONArray().apply {
            accountState.craftsmen.forEach { c ->
              put(JSONObject().apply {
                put("id", c.id)
                put("name", c.name)
                put("dailyWageLira", c.dailyWageLira)
              })
            }
          })
          put("workLogs", JSONArray().apply {
            accountState.workLogs.forEach { w ->
              put(JSONObject().apply {
                put("id", w.id)
                put("dateIso", w.dateIso)
                put("jalaliDateStr", w.jalaliDateStr)
                put("worked", w.worked)
                put("craftsmanName", w.craftsmanName)
                put("wageLira", w.wageLira)
                put("bonusLira", w.bonusLira)
                put("note", w.note ?: "")
              })
            }
          })
          put("payments", JSONArray().apply {
            accountState.payments.forEach { p ->
              put(JSONObject().apply {
                put("id", p.id)
                put("dateIso", p.dateIso)
                put("craftsmanName", p.craftsmanName)
                put("amountLira", p.amountLira)
                put("amountToman", p.amountToman)
              })
            }
          })
        }
      File(dir, ArchiveSectionId.WORK_LEDGER.fileName).writeText(workJson.toString())

      // 2. Personal Finance Section
      val personalCount = personalState.entries.size + personalState.goals.size
      val personalJson =
        JSONObject().apply {
          put("savedAtMs", now)
          put("itemCount", personalCount)
          put("cashAvailableToman", personalState.summary.cashAvailableToman)
          put("netWorthToman", personalState.summary.netWorthToman)
          put("openDebtToman", personalState.summary.openDebtToman)
          put("openReceivableToman", personalState.summary.openReceivableToman)
          put("entries", JSONArray().apply {
            personalState.entries.forEach { e ->
              put(JSONObject().apply {
                put("id", e.id)
                put("entryType", e.entryType)
                put("title", e.title)
                put("category", e.category)
                put("amountToman", e.amountToman)
                put("dateIso", e.dateIso)
                put("settled", e.settled)
              })
            }
          })
          put("goals", JSONArray().apply {
            personalState.goals.forEach { g ->
              put(JSONObject().apply {
                put("id", g.id)
                put("title", g.title)
                put("targetToman", g.targetToman)
                put("savedToman", g.savedToman)
              })
            }
          })
        }
      File(dir, ArchiveSectionId.PERSONAL_FINANCE.fileName).writeText(personalJson.toString())

      // 3. Market Rates Section (TGJU & Alanchand ONLY)
      val marketJson =
        JSONObject().apply {
          put("savedAtMs", now)
          put("itemCount", 3)
          put("liraRateToman", accountState.cachedLiveRate.liraRateToman)
          put("tgjuTryToman", accountState.cachedLiveRate.tgjuTryToman)
          put("alanchandTryToman", accountState.cachedLiveRate.alanchandTryToman)
          put("usdRateToman", accountState.cachedLiveRate.usdRateToman)
          put("gold18Toman", accountState.cachedLiveRate.gold18Toman)
          put("sourceLabel", accountState.cachedLiveRate.sourceLabel)
        }
      File(dir, ArchiveSectionId.MARKET_RATES.fileName).writeText(marketJson.toString())

      // 4. AI Companion Memory + Chat + Offline Legal/Finance Knowledge Pack
      val aiCount = memories.size + chatMessages.size + LEGAL_TOPICS_PACK.size
      val aiJson =
        JSONObject().apply {
          put("savedAtMs", now)
          put("itemCount", aiCount)
          put("memories", JSONArray().apply {
            memories.forEach { m ->
              put(JSONObject().apply {
                put("id", m.id)
                put("category", m.category)
                put("title", m.title)
                put("content", m.content)
                put("source", m.source)
              })
            }
          })
          put("messages", JSONArray().apply {
            chatMessages.takeLast(80).forEach { msg ->
              put(JSONObject().apply {
                put("role", msg.role)
                put("mode", msg.mode)
                put("text", msg.text)
                put("status", msg.status)
              })
            }
          })
          put("iranianLegalKnowledgePack", JSONArray().apply {
            LEGAL_TOPICS_PACK.forEach { (k, v) ->
              put(JSONObject().apply {
                put("topic", k)
                put("guidance", v)
              })
            }
          })
        }
      File(dir, ArchiveSectionId.AI_COMPANION.fileName).writeText(aiJson.toString())

      inspectStatuses(context)
    }

  /**
   * High-intelligence local offline companion, Iranian lawyer & financial analyst.
   * Used automatically whenever offline or when global AI endpoint is unreachable;
   * prompts remain queued as PENDING_OFFLINE for automatic live Gemini upgrade on reconnect.
   */
  fun generateOfflineReply(
    question: String,
    mode: AiConsultationMode,
    accountState: AccountUiState,
    personalState: PersonalFinanceUiState,
    memories: List<AiMemoryNote>,
    liveMarket: CachedLiveRate,
    isTr: Boolean,
    context: Context? = null,
  ): String {
    val q = question.lowercase()
    val summary = personalState.summary
    val ragSnippet =
      if (context != null) {
        OfflineAiSpecialtyEngine.buildRagSnippet(context, question, mode, isTr)
      } else ""
    val memoriesPreview =
      if (memories.isEmpty()) ""
      else {
        memories.take(4).joinToString(" | ") { "${it.title}: ${it.content}" }
      }

    // Check if the prompt touches Iranian legal issues regardless of active tab
    val isLegalQuestion =
      mode == AiConsultationMode.IRANIAN_LAWYER ||
        listOf(
          "وکیل", "حقوق", "قانون", "چک", "سفته", "قرارداد", "پیمانکار", "شورا", "اداره کار",
          "بیمه", "شکایت", "دادگاه", "ثنا", "اظهارنامه", "اجاره", "ودیعه", "طلب", "تأخیر",
          "تاخیر", "دیرکرد", "صیاد", "avukat", "hukuk", "sözleşme", "çek", "senet",
        ).any { q.contains(it) }

    if (isLegalQuestion && !isTr) {
      return buildOfflineIranianLawyerReply(q, memoriesPreview, ragSnippet)
    }

    val isMarketOrInflation =
      listOf("طلا", "دلار", "لیر", "ارز", "تورم", "حفظ", "سرمایه", "altın", "dolar", "kur", "enflasyon")
        .any { q.contains(it) }
    val isBudgetOrGoal =
      listOf("بودجه", "سقف", "هدف", "خرید", "صرفه", "قسط", "چک", "بدهی", "طلب", "bütçe", "hedef", "borç")
        .any { q.contains(it) }
    val isWorkOrCareer =
      mode == AiConsultationMode.CAREER_GROWTH ||
        listOf("کار", "متراژ", "پروژه", "شغل", "دستمزد", "یومیه", "شانتیه", "کارگاه", "iş", "metraj", "yevmiye")
          .any { q.contains(it) }

    val overBudgets = summary.budgetStatuses.filter { it.isOverBudget || it.usageFraction >= 0.8f }
    val projects = PersonalFinanceAnalytics.analyzeWorkProjects(accountState.workLogs, liveMarket.liraRateToman.coerceAtLeast(1L))

    if (isTr) {
      return buildString {
        appendLine("Çevrimdışı Akıllı Analiz (İnternet gelince otomatik olarak canlı Gemini yanıtına yükseltilecektir):")
        appendLine()
        if (memoriesPreview.isNotBlank()) {
          appendLine("• Öğrendiğim Kişisel Notlar: $memoriesPreview")
        }
        appendLine(
          "• Kişisel Finans Özeti: Nakit ${formatMoney(summary.cashAvailableToman)} Toman | Net Varlık ${formatMoney(summary.netWorthToman)} Toman | Açık Borç ${formatMoney(summary.openDebtToman)} Toman | Alacak ${formatMoney(summary.openReceivableToman)} Toman."
        )
        if (overBudgets.isNotEmpty()) {
          val alerts = overBudgets.take(3).joinToString("; ") { b ->
            "${b.category.code} (%${(b.usageFraction * 100).toInt()})"
          }
          appendLine("• Aylık Bütçe Uyarısı: $alerts kategorileri sınıra yaklaştı veya aştı.")
        }
        if (summary.goalProjections.isNotEmpty() && (isBudgetOrGoal || mode == AiConsultationMode.FINANCE_MASTERMIND)) {
          val g = summary.goalProjections.first()
          appendLine(
            "• Öncelikli Hedef (${g.goal.title}): Kalan ${formatMoney(g.remainingToman)} Toman • İsteğe bağlı harcamalardan tasarrufla hedefe ulaşım hızlanır."
          )
        }
        if (isMarketOrInflation) {
          val usdPart = if (liveMarket.usdRateToman > 0L) " | Dolar: ${formatMoney(liveMarket.usdRateToman)}" else ""
          val goldPart = if (liveMarket.gold18Toman > 0L) " | 18K Altın: ${formatMoney(liveMarket.gold18Toman)}" else ""
          val goldEquiv =
            if (liveMarket.gold18Toman > 0L && summary.netWorthToman > 0L) {
              String.format(java.util.Locale.US, " (≈ %.2f gr 18K altın)", summary.netWorthToman.toDouble() / liveMarket.gold18Toman.toDouble())
            } else ""
          appendLine("• Canlı Piyasa & Koruma: 1 TL = ${formatMoney(liveMarket.liraRateToman)}$usdPart$goldPart Toman$goldEquiv.")
        }
        if (isWorkOrCareer) {
          val bestProj = projects.firstOrNull()
          val projText =
            if (bestProj != null && bestProj.liraPerSqm > 0.0) {
              " En verimli şantiye: ${bestProj.projectTitle} (${formatLiraAmount(bestProj.liraPerSqm)} TL/m²)."
            } else ""
          appendLine(
            "• İş & Şantiye Analizi: ${accountState.totalWorkedDays} gün • Bakiye ${formatLiraAmount(accountState.netBalanceLira)} TL (${formatMoney(accountState.netBalanceToman)} Toman).$projText"
          )
        }
        if (ragSnippet.isNotBlank()) {
          appendLine("• İndirilen Uzmanlık Paketinden Bilgiler:\n$ragSnippet")
        }
        if (mode == AiConsultationMode.IRANIAN_LAWYER) {
          appendLine("• Hukuki Hatırlatma: İş sözleşmelerinde metraj, birim fiyat, ara hak ediş tarihleri ve yazılı teslim tutanağını mutlaka imzalatın; Sayyad çekleri sistemde kayıtlı olmalıdır.")
        }
      }.trim()
    }

    return buildString {
      val header =
        when (mode) {
          AiConsultationMode.FRIEND_COACH ->
            "رفیق، الان ارتباط آنلاین برقرار نشد یا در حال صف هست؛ اما بر اساس حافظه‌ام از تو، وضعیت بازار و دفترهای مالی گوشیت این تحلیل دقیق را آماده کردم:"
          AiConsultationMode.FINANCE_MASTERMIND ->
            "تحلیلگر آفلاین مغز متفکر مالی (در صف تکمیل آنلاین):"
          AiConsultationMode.CAREER_GROWTH ->
            "مشاور شغلی آفلاین ویژه استادکار موزائیک‌کاری (در صف همگام‌سازی):"
          AiConsultationMode.IRANIAN_LAWYER -> ""
        }
      appendLine(header)
      appendLine()

      if (memoriesPreview.isNotBlank()) {
        appendLine("• چیزهایی که از اخلاق، شرایط و آموزش‌های خودت یادم هست: $memoriesPreview")
      }

      appendLine(
        "• تصویر واقعی جیب شخصی تو: نقد ${formatMoney(summary.cashAvailableToman)} تومان | خالص واقعی ${formatMoney(summary.netWorthToman)} تومان | بدهی باز ${formatMoney(summary.openDebtToman)} تومان | طلب باز ${formatMoney(summary.openReceivableToman)} تومان."
      )

      if (isMarketOrInflation || liveMarket.gold18Toman > 0L || liveMarket.usdRateToman > 0L) {
        val usdStr = if (liveMarket.usdRateToman > 0L) " | دلار: ${formatMoney(liveMarket.usdRateToman)}" else ""
        val goldStr = if (liveMarket.gold18Toman > 0L) " | طلا ۱۸: ${formatMoney(liveMarket.gold18Toman)}" else ""
        val goldPower =
          if (liveMarket.gold18Toman > 0L && summary.netWorthToman > 0L) {
            String.format(java.util.Locale.US, " (قدرت خرید خالص ≈ %.2f گرم طلا ۱۸ عیار)", summary.netWorthToman.toDouble() / liveMarket.gold18Toman.toDouble())
          } else ""
        appendLine("• نبض بازار و ارزش دارایی: لیر ${formatMoney(liveMarket.liraRateToman)}$usdStr$goldStr تومان$goldPower.")
      }

      if (overBudgets.isNotEmpty()) {
        val warnList = overBudgets.take(3).joinToString("، ") { b ->
          val pct = (b.usageFraction * 100f).toInt()
          if (b.isOverBudget) "${b.category.code} ($pct٪ — عبور از سقف!)" else "${b.category.code} ($pct٪)"
        }
        appendLine("• هشدار بودجه ماه جاری: مراقب مخارج $warnList باش.")
      }

      val topCut =
        summary.categoryBreakdown
          .filter { it.category.reducibleByUser && it.potentialSavingsToman > 0L }
          .maxByOrNull { it.potentialSavingsToman }
      if (topCut != null && (isBudgetOrGoal || mode != AiConsultationMode.CAREER_GROWTH)) {
        val catName =
          when (topCut.category) {
            PersonalCategory.FOOD -> "خوراک و خرید روزانه"
            PersonalCategory.TRANSPORT -> "رفت‌وآمد"
            PersonalCategory.LEISURE -> "تفریح و متفرقه"
            PersonalCategory.FAMILY -> "مخارج متفرقه خانواده"
            PersonalCategory.OTHER -> "سایر هزینه‌ها"
            else -> topCut.category.code
          }
        appendLine(
          "• الگوی خرج قابل کنترل: بیشترین جای صرفه‌جویی در «$catName» است؛ با ${topCut.suggestedCutPercent}٪ کاهش حدود ${formatMoney(topCut.potentialSavingsToman)} تومان آزاد می‌شود."
        )
      }

      if (summary.goalProjections.isNotEmpty()) {
        val g = summary.goalProjections.first()
        appendLine(
          "• برنامه هدف «${g.goal.title}»: مانده ${formatMoney(g.remainingToman)} تومان از ${formatMoney(g.goal.targetToman)} تومان. اول طلب‌های بازت را وصول کن و نقدینگی مازاد را به این هدف تزریق کن."
        )
      }

      if (summary.dueAlerts.isNotEmpty()) {
        val urgent = summary.dueAlerts.first()
        appendLine(
          "• نزدیک‌ترین سررسید: «${urgent.entry.title}» به مبلغ ${formatMoney(urgent.entry.amountToman)} تومان (${urgent.daysUntilDue} روز)."
        )
      }

      if (isWorkOrCareer) {
        val bestProject = projects.firstOrNull()
        val projectLine =
          if (bestProject != null) {
            val eff = if (bestProject.liraPerSqm > 0.0) " • راندمان ${formatLiraAmount(bestProject.liraPerSqm)} لیر/متر" else ""
            " پربازده‌ترین کارگاه: «${bestProject.projectTitle}» (${formatLiraAmount(bestProject.totalEarnedLira)} لیر$eff)."
          } else ""
        appendLine(
          "• توصیه شغلی استادکاری: ${accountState.totalWorkedDays} روز کاری با طلب کارگاهی ${formatLiraAmount(accountState.netBalanceLira)} لیر.$projectLine روی پروژه‌های متراژ بالا با قرارداد مکتوب و صورت‌وضعیت هفتگی تمرکز کن."
        )
      }

      if (ragSnippet.isNotBlank()) {
        appendLine()
        appendLine("📚 دانش استخراج‌شده از بسته‌های تخصصی آفلاین شما:")
        appendLine(ragSnippet)
      }
    }.trim()
  }

  private fun buildOfflineIranianLawyerReply(
    q: String,
    memoriesPreview: String,
    ragSnippet: String,
  ): String {
    return buildString {
      appendLine("⚖️ مشاوره وکیل زرنگ و باتجربه ایرانی (نسخه آفلاین سریع • در صف بررسی تکمیلی آنلاین):")
      appendLine()
      if (memoriesPreview.isNotBlank()) {
        appendLine("• نکات شخصی و حقوقی ذخیره‌شده شما: $memoriesPreview")
      }
      if (ragSnippet.isNotBlank()) {
        appendLine("📚 از بسته تخصصی دانلودشده روی گوشی:")
        appendLine(ragSnippet)
        appendLine()
      }
      when {
        "چک" in q || "صیاد" in q -> {
          appendLine("۱. در قانون جدید چک (صیادی)، چک بدون ثبت در سامانه صیاد به نام شما عملاً قابل انتقال و بهره‌مندی از مزایای اجراییه فوری نیست؛ قبل از تحویل کار یا مصالح، استعلام سفید/قرمز و ثبت صیادی را چک کنید.")
          appendLine("۲. اگر چک برگشت خورد: بلافاصله «گواهی عدم پرداخت دارای کد رهگیری» از بانک بگیرید. سپس بدون نیاز به دادخواست طولانی، از طریق دفتر خدمات الکترونیک قضایی «درخواست صدور اجراییه مستقیم» طبق ماده ۲۳ قانون صدور چک بدهید تا ظرف چند روز حساب‌های صادرکننده مسدود شود.")
          appendLine("۳. ترفند مهم: اگر احتمال فرار یا جابه‌جایی مال از سوی کارفرما هست، همزمان با دادخواست حقوقی ظرف ۱۰ روز از گواهی عدم پرداخت اقدام کنید تا «تأمین خواسته» بدون تودیع خسارت احتمالی صادر شود.")
        }
        "سفته" in q -> {
          appendLine("۱. روی سفته حتماً عبارت «بابت ضمانت حسن انجام کار» یا «بابت بدهی» را دقیق بنویسید؛ در متن و پشت سفته تاریخ، نام گیرنده و علت صدور قید شود تا بعداً ادعای امانت یا سوءاستفاده نشود.")
          appendLine("۲. اگر سفته سررسید شد و پرداخت نشد و ضامن یا پشت‌نویس دارد، ظرف ۱۰ روز از سررسید حتماً از طریق دادگستری «واخواست» بدهید؛ وگرنه حق رجوع به ضامنین از بین می‌رود و فقط صادرکننده مسئول می‌ماند.")
          appendLine("۳. در مطالبه وجه سفته، حتماً علاوه بر اصل مبلغ، «خسارت تأخیر تأدیه» طبق ماده ۵۲۲ (از تاریخ واخواست یا تقدیم دادخواست) و توقیف اموال درخواست کنید.")
        }
        "قرارداد" in q || "پیمان" in q || "موزائیک" in q || "کارفرما" in q || "دستمزد" in q || "کارگر" in q || "بیمه" in q -> {
          appendLine("۱. برای پیمانکاری یا روزمزد موزائیک‌کاری، یک برگ ساده ولی محکم بنویسید: مشخصات طرفین، متراژ تقریبی، نرخ هر مترمربع یا دستمزد روزانه (به لیر/تومان)، زمان‌بندی پرداخت پیش‌پرداخت و صورت‌وضعیت هفتگی.")
          appendLine("۲. عکس‌های کارگاهی داخل همین برنامه با تاریخ، رسید واریزها و پیام‌های واتساپ/تلگرام درباره تأیید متراژ و شیب، دلیل معتبر در شورا و دادگاه محسوب می‌شوند — هرگز گفتگوها را پاک نکنید.")
          appendLine("۳. ماده ۳۷۷ قانون مدنی (حق حبس) و بیمه حوادث: کارگر/پیمانکار نباید بدون تعیین تکلیف بیمه مسئولیت مدنی کارگاه وارد پروژه‌های پرخطر شود؛ در صورت امتناع کارفرما از پرداخت دستمزد کارگر، شکایت در سامانه جامع روابط کار (اداره کار) طبق ماده ۱۴۸ کارفرما را حتی بدون قرارداد کتبی ملزم به پرداخت مزد و حق بیمه می‌کند.")
        }
        "اجاره" in q || "ودیعه" in q || "رهن" in q -> {
          appendLine("۱. هیچ قرارداد اجاره‌ای را بدون کد رهگیری معتبر و امضای دو شاهد عینی منعقد نکنید. زمان تحویل کلید حتماً صورتمجلس تخلیه با امضای مالک یا دو شاهد و رسید ارسال کلید در دفتر اسناد یا کلانتری/شورا داشته باشید.")
          appendLine("۲. اگر مالک ودیعه را پس نداد، ابتدا اظهارنامه رسمی از سامانه ثنا (دفتر خدمات قضایی) بفرستید و کلید را رسمی تحویل دهید؛ از آن تاریخ به بعد می‌توانید بابت هر روز تأخیر، خسارت تأخیر تأدیه (ماده ۵۲۲) هم بگیرید.")
        }
        else -> {
          appendLine("۱. اصل طلایی پیش از هر دعوای مالی: هیچ مدرک، فیش واریزی، عکس کارگاه یا پیام توافق قیمت را پاک نکنید و هر مطالبه جدی را ابتدا با «اظهارنامه رسمی قضایی» (از طریق سامانه ثنا) ثبت کنید؛ تاریخ اظهارنامه مبدأ محاسبه خسارت تأخیر تأدیه ماده ۵۲۲ به نرخ تورم بانک مرکزی می‌شود.")
          appendLine("۲. در قراردادهای ساختمانی و مالی، پرداخت به صورت چک صیادی ثبت‌شده یا واریز به شبا با درج «بابت دستمزد / پیش‌پرداخت قرارداد ...» همیشه دست بالا را به شما می‌دهد.")
          appendLine("۳. اگر کارفرما طلب شما را نمی‌دهد، نوع رابطه (روزمزد مشمول قانون کار در اداره کار، یا پیمانکار متراژی در دادگاه/شورای حل اختلاف) را دقیق تفکیک کنید تا پرونده رد صلاحیت نشود.")
        }
      }
    }.trim()
  }

  private val LEGAL_TOPICS_PACK =
    listOf(
      "چک صیادی و اجراییه مستقیم (ماده ۲۳)" to "دریافت گواهی عدم پرداخت دارای کد رهگیری و ثبت درخواست اجراییه فوری بدون دادرسی طولانی",
      "سفته و واخواست ۱۰ روزه" to "درج دقیق علت صدور، واخواست ظرف ۱۰ روز برای حفظ مسئولیت ضامن و مطالبه ماده ۵۲۲",
      "قرارداد پیمانکاری و کار موزائیک‌کاری" to "تعیین نرخ متراژ/یومیه، صورت‌وضعیت مرحله‌ای، عکس کارگاه تاریخ‌دار و بیمه مسئولیت مدنی",
      "ماده ۱۴۸ قانون کار و اداره کار" to "اثبات رابطه کارگری با واریزی‌ها، عکس کارگاه و استشهادیه جهت دریافت دستمزد و بیمه",
      "اظهارنامه رسمی ثنا و ماده ۵۲۲" to "ارسال اظهارنامه برای مطالبه وجه و محاسبه خسارت تأخیر تأدیه به نرخ تورم بانک مرکزی",
    )
}
