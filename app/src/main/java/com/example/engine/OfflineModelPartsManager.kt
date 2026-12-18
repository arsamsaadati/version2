package com.example.engine

import android.content.Context
import com.example.data.AiConsultationMode
import com.example.data.AiMemoryNote
import com.example.data.AiTrainingSample
import com.example.data.CachedLiveRate
import com.example.viewmodel.AccountUiState
import com.example.viewmodel.PersonalFinanceUiState
import java.io.File
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

enum class ModelPartId(val id: String, val partNumber: Int) {
  CORE_BASE("part_1_core_base", 1),
  TILE_CONTRACTING("part_2_tile_contracting", 2),
  IRAN_LAW("part_3_iran_law", 3),
  FINANCE_ECONOMICS("part_4_finance_economics", 4),
  PERSONAL_WEIGHTS("part_5_personal_weights", 5);

  companion object {
    fun fromId(raw: String): ModelPartId? = entries.firstOrNull { it.id == raw }
  }
}

data class ModelPartState(
  val id: ModelPartId,
  val isDownloaded: Boolean = false,
  val isDownloading: Boolean = false,
  val progress: Float = 0f,
  val entryCount: Int = 0,
  val sizeBytes: Long = 0L,
  val updatedAtMs: Long = 0L,
)

data class ModelKnowledgeEntry(
  val id: String,
  val partId: ModelPartId,
  val titleFa: String,
  val titleTr: String,
  val keywords: List<String>,
  val answerFa: String,
  val answerTr: String,
  val weight: Int = 3,
)

/**
 * Part-by-part downloadable offline AI model & knowledge compiler.
 * Stores 5 modular JSON parts inside `filesDir/offline_ai_parts/`:
 * - Parts 1..4 hold the foundational bilingual core, tile engineering, Iranian law, and finance packs
 * - Part 5 compiles the user's own Q&A training examples, taught rules, and memory weights onto disk
 * Zero dynamic executable code loading (100% Google Play Policy compliant).
 */
object OfflineModelPartsManager {

  private const val DIR_NAME = "offline_ai_parts"
  private const val FORMAT_VERSION = 2

  private fun partsDir(context: Context): File {
    val dir = File(context.filesDir, DIR_NAME)
    if (!dir.exists()) dir.mkdirs()
    return dir
  }

  private fun partFile(context: Context, partId: ModelPartId): File =
    File(partsDir(context), "${partId.id}.json")

  suspend fun inspectPartStates(context: Context): List<ModelPartState> =
    withContext(Dispatchers.IO) {
      ModelPartId.entries.map { part ->
        val file = partFile(context, part)
        if (!file.exists() || file.length() == 0L) {
          ModelPartState(id = part)
        } else {
          val count =
            try {
              val root = JSONObject(file.readText())
              root.optJSONArray("entries")?.length() ?: 0
            } catch (_: Exception) {
              0
            }
          ModelPartState(
            id = part,
            isDownloaded = count > 0 || part == ModelPartId.PERSONAL_WEIGHTS,
            entryCount = count,
            sizeBytes = file.length(),
            updatedAtMs = file.lastModified(),
          )
        }
      }
    }

  suspend fun downloadPart(
    context: Context,
    partId: ModelPartId,
    memories: List<AiMemoryNote> = emptyList(),
    trainingPairs: List<AiTrainingSample> = emptyList(),
    customSystemRule: String = "",
    onProgress: (Float) -> Unit = {},
  ): ModelPartState =
    withContext(Dispatchers.IO) {
      onProgress(0.12f)
      delay(90L)
      val entries =
        if (partId == ModelPartId.PERSONAL_WEIGHTS) {
          compilePersonalEntries(memories, trainingPairs, customSystemRule)
        } else {
          buildBasePartEntries(partId)
        }
      onProgress(0.48f)
      delay(70L)

      val now = System.currentTimeMillis()
      val arr = JSONArray()
      entries.forEach { entry ->
        arr.put(
          JSONObject().apply {
            put("id", entry.id)
            put("titleFa", entry.titleFa)
            put("titleTr", entry.titleTr)
            put("keywords", JSONArray(entry.keywords))
            put("answerFa", entry.answerFa)
            put("answerTr", entry.answerTr)
            put("weight", entry.weight)
          }
        )
      }
      onProgress(0.82f)

      val root =
        JSONObject().apply {
          put("partId", partId.id)
          put("partNumber", partId.partNumber)
          put("formatVersion", FORMAT_VERSION)
          put("compiledAtMs", now)
          put("entries", arr)
        }

      val target = partFile(context, partId)
      target.writeText(root.toString())
      onProgress(1f)

      ModelPartState(
        id = partId,
        isDownloaded = true,
        isDownloading = false,
        progress = 1f,
        entryCount = entries.size,
        sizeBytes = target.length(),
        updatedAtMs = now,
      )
    }

  suspend fun removePart(context: Context, partId: ModelPartId): ModelPartState =
    withContext(Dispatchers.IO) {
      val f = partFile(context, partId)
      if (f.exists()) f.delete()
      ModelPartState(id = partId)
    }

  fun catalogEntryCount(partId: ModelPartId): Int =
    if (partId == ModelPartId.PERSONAL_WEIGHTS) 1 else buildBasePartEntries(partId).size

  fun loadDownloadedEntries(
    context: Context,
    partIds: List<ModelPartId> = ModelPartId.entries,
  ): List<ModelKnowledgeEntry> {
    val result = mutableListOf<ModelKnowledgeEntry>()
    for (id in partIds) {
      val f = partFile(context, id)
      if (!f.exists() || f.length() == 0L) continue
      try {
        val root = JSONObject(f.readText())
        val arr = root.optJSONArray("entries") ?: continue
        for (i in 0 until arr.length()) {
          val obj = arr.optJSONObject(i) ?: continue
          val kwArr = obj.optJSONArray("keywords") ?: JSONArray()
          val kws = (0 until kwArr.length()).mapNotNull { idx -> kwArr.optString(idx).takeIf { it.isNotBlank() } }
          result +=
            ModelKnowledgeEntry(
              id = obj.optString("id"),
              partId = id,
              titleFa = obj.optString("titleFa"),
              titleTr = obj.optString("titleTr"),
              keywords = kws,
              answerFa = obj.optString("answerFa"),
              answerTr = obj.optString("answerTr"),
              weight = obj.optInt("weight", 3),
            )
        }
      } catch (_: Exception) {}
    }
    return result
  }

  fun answerOfflineWithTrainedModel(
    context: Context,
    query: String,
    mode: AiConsultationMode,
    isTr: Boolean,
    memories: List<AiMemoryNote>,
    trainingPairs: List<AiTrainingSample>,
    customSystemRule: String,
    accountState: AccountUiState,
    personalState: PersonalFinanceUiState,
    liveMarket: CachedLiveRate,
  ): String {
    val normalizedQ = normalize(query)
    val qTokens = tokenize(normalizedQ)

    // 1. Highest priority: active user-trained Q&A examples (exact / weighted token match)
    val activePairs = trainingPairs.filter { it.active && it.userPrompt.isNotBlank() && it.idealResponse.isNotBlank() }
    val bestPair =
      activePairs
        .map { sample ->
          val np = normalize(sample.userPrompt)
          val pTokens = tokenize(np)
          var score = 0
          if (normalizedQ == np || normalizedQ.contains(np) || np.contains(normalizedQ)) score += 30
          val overlap = qTokens.count { tok -> pTokens.any { it.contains(tok) || tok.contains(it) } }
          score += overlap * 6
          score += sample.weight * 2 + (sample.feedbackScore * 4)
          sample to score
        }
        .filter { it.second >= 14 }
        .maxByOrNull { it.second }

    if (bestPair != null) {
      val header =
        if (isTr) "Eğitilmiş Kişisel Model Yanıtı (Çevrimdışı Ağırlık):"
        else "پاسخ مدل شخصی آموزش‌دیده (اجرای آفلاین روی گوشی):"
      val ruleNote = bestPair.first.ruleNote.takeIf { it.isNotBlank() }?.let { "\n\n📌 $it" }.orEmpty()
      return "$header\n\n${bestPair.first.idealResponse}$ruleNote"
    }

    // 2. Next priority: downloaded model parts stored on phone
    val downloadedEntries = loadDownloadedEntries(context)
    val rankedParts =
      downloadedEntries
        .map { entry ->
          var score = entry.weight
          val hay =
            normalize(
              "${entry.titleFa} ${entry.titleTr} ${entry.keywords.joinToString(" ")} ${entry.answerFa} ${entry.answerTr}"
            )
          entry.keywords.forEach { kw ->
            val nkw = normalize(kw)
            if (nkw.isNotEmpty() && normalizedQ.contains(nkw)) score += 10
          }
          qTokens.forEach { tok ->
            if (hay.contains(tok)) score += 4
          }
          entry to score
        }
        .filter { it.second >= 8 }
        .sortedByDescending { it.second }
        .take(2)

    val baseOffline =
      OfflineBrainArchive.generateOfflineReply(
        question = query,
        mode = mode,
        accountState = accountState,
        personalState = personalState,
        memories = memories,
        liveMarket = liveMarket,
        isTr = isTr,
        context = context,
      )

    return buildString {
      if (downloadedEntries.isEmpty()) {
        appendLine(
          if (isTr) "⚠ Henüz çevrimdışı model parçaları indirilmedi. 'Parça İndir' sekmesinden model parçalarını cihaza indirin."
          else "⚠ هنوز پارت‌های مدل روی گوشی دانلود نشده‌اند؛ برای پاسخ‌دهی عمیق‌تر بدون اینترنت، پارت‌های ۱ تا ۵ را از تب «دانلود پارت‌به‌پارت» روی گوشی ذخیره کنید."
        )
        appendLine()
      }
      if (customSystemRule.isNotBlank()) {
        appendLine(
          if (isTr) "🎯 Aktif Sistem Kuralın: ${customSystemRule.take(160)}"
          else "🎯 قانون پایه مدل شما: ${customSystemRule.take(160)}"
        )
        appendLine()
      }
      if (rankedParts.isNotEmpty()) {
        appendLine(
          if (isTr) "🧠 İndirilen Model Parçalarından Bulunan Bilgi:"
          else "🧠 دانش استخراج‌شده از پارت‌های دانلودشده روی گوشی:"
        )
        rankedParts.forEach { (entry, _) ->
          val title = if (isTr) entry.titleTr else entry.titleFa
          val body = if (isTr) entry.answerTr else entry.answerFa
          appendLine("• $title: $body")
        }
        appendLine()
      }
      append(baseOffline)
    }.trim()
  }

  private fun compilePersonalEntries(
    memories: List<AiMemoryNote>,
    trainingPairs: List<AiTrainingSample>,
    customSystemRule: String,
  ): List<ModelKnowledgeEntry> {
    val out = mutableListOf<ModelKnowledgeEntry>()
    if (customSystemRule.isNotBlank()) {
      out +=
        ModelKnowledgeEntry(
          id = "personal_system_rule",
          partId = ModelPartId.PERSONAL_WEIGHTS,
          titleFa = "قانون پایه و شخصیت مدل",
          titleTr = "Model Ana Kuralı",
          keywords = listOf("قانون", "شخصیت", "سبک", "مدل", "kural"),
          answerFa = customSystemRule,
          answerTr = customSystemRule,
          weight = 5,
        )
    }
    trainingPairs.filter { it.active }.forEach { pair ->
      val kw = tokenize(normalize(pair.userPrompt)).take(8)
      out +=
        ModelKnowledgeEntry(
          id = "pair_${pair.id.ifBlank { pair.clientTimeMs.toString() }}",
          partId = ModelPartId.PERSONAL_WEIGHTS,
          titleFa = pair.userPrompt.take(80),
          titleTr = pair.userPrompt.take(80),
          keywords = kw,
          answerFa = pair.idealResponse,
          answerTr = pair.idealResponse,
          weight = pair.weight.coerceIn(1, 5),
        )
    }
    memories.forEach { mem ->
      val kw = tokenize(normalize("${mem.title} ${mem.content}")).take(6)
      out +=
        ModelKnowledgeEntry(
          id = "mem_${mem.id.ifBlank { mem.clientTimeMs.toString() }}",
          partId = ModelPartId.PERSONAL_WEIGHTS,
          titleFa = mem.title,
          titleTr = mem.title,
          keywords = kw,
          answerFa = mem.content,
          answerTr = mem.content,
          weight = if (mem.pinned) 5 else 3,
        )
    }
    if (out.isEmpty()) {
      out +=
        ModelKnowledgeEntry(
          id = "personal_seed",
          partId = ModelPartId.PERSONAL_WEIGHTS,
          titleFa = "پارت وزن‌های شخصی آماده آموزش",
          titleTr = "Kişisel Ağırlıklar Hazır",
          keywords = listOf("آموزش", "تربیت", "شخصی"),
          answerFa = "با افزودن نمونه‌های سوال و جواب در بخش «آموزش و تربیت»، وزن‌های اختصاصی شما اینجا کامپایل می‌شوند.",
          answerTr = "Soru-cevap örnekleri ekledikçe kişisel ağırlıklarınız burada derlenir.",
          weight = 3,
        )
    }
    return out
  }

  private fun buildBasePartEntries(partId: ModelPartId): List<ModelKnowledgeEntry> =
    when (partId) {
      ModelPartId.CORE_BASE ->
        listOf(
          ModelKnowledgeEntry(
            id = "core_identity",
            partId = partId,
            titleFa = "هسته استدلال دوزبانه فارسی و ترکی",
            titleTr = "Farsça-Türkçe Temel Akıl Yürütme Çekirdeği",
            keywords = listOf("سلام", "راهنما", "چطور", "کمک", "مدل", "merhaba", "yardım"),
            answerFa = "من دستیار هوشمند اختصاصی شما هستم که بر پایه مدل قوی ابری و پارت‌های آفلاین آموزش‌دیده توسط خودتان کار می‌کنم. هر قانون یا پاسخ ایده‌آلی که ثبت کنید مستقیماً در تصمیم‌گیری بعدی اعمال می‌شود.",
            answerTr = "Güçlü bulut temel modeli ve kendi eğittiğiniz çevrimdışı parçalarla çalışan kişisel yapay zeka asistanınızım.",
            weight = 4,
          ),
          ModelKnowledgeEntry(
            id = "core_bilingual_terms",
            partId = partId,
            titleFa = "واژه‌نامه فنی کارگاهی فارسی به ترکی",
            titleTr = "Şantiye Teknik Sözlüğü",
            keywords = listOf("ترکی", "ترجمه", "یومیه", "مساعده", "کلمه", "turkce", "yevmiye"),
            answerFa = "اصطلاحات پرکاربرد: Yevmiye = مزد روزانه • Avans = مساعده • Hak ediş = صورت‌وضعیت • Terazi = تراز • Derz = بندکشی • Cari hesap = دفتر اشخاص • Kasa = صندوق.",
            answerTr = "Yevmiye (دستمزد روزانه) • Avans (مساعده) • Hak ediş (صورت وضعیت) • Derz (بندکشی) • Cari (اشخاص).",
            weight = 4,
          ),
          ModelKnowledgeEntry(
            id = "core_problem_solving",
            partId = partId,
            titleFa = "چارچوب تصمیم‌گیری منطقی و حل مسئله",
            titleTr = "Mantıksal Karar Çerçevesi",
            keywords = listOf("تصمیم", "مشکل", "برنامه", "اولویت", "تحلیل"),
            answerFa = "برای هر تصمیم مهم ۳ مرحله را بسنجید: ۱) هزینه فرصت و اثر بر نقدینگی ۲) ریسک حقوقی یا زمانی ۳) گام قابل اجرا در ۲۴ ساعت آینده.",
            answerTr = "Her kritik kararda nakit etkisi, hukuki risk ve 24 saatlik somut adımı değerlendirin.",
            weight = 3,
          ),
        )

      ModelPartId.TILE_CONTRACTING ->
        listOf(
          ModelKnowledgeEntry(
            id = "tile_mortar_slope",
            partId = partId,
            titleFa = "نسبت ملات، شیب‌بندی و بندکشی موزائیک",
            titleTr = "Şap Harcı, Eğim ve Derz Oranları",
            keywords = listOf("ملات", "سیمان", "ماسه", "شیب", "بندکشی", "دوغاب", "موزائیک"),
            answerFa = "ملات کف استاندارد ۱ به ۴ (سیمان به ماسه شسته) با رطوبت نم‌دار است. شیب استاندارد تراس و سرویس ۱.۵ تا ۲ درصد و زمان شروع دوغاب‌پس از ۲۴ ساعت گیرش اولیه است.",
            answerTr = "Zemin şapında 1:4 nemli harç, ıslak hacimde %1.5-2 eğim ve 24 saat sonra derz uygulayın.",
            weight = 5,
          ),
          ModelKnowledgeEntry(
            id = "tile_expansion_contract",
            partId = partId,
            titleFa = "درز انبساط و قرارداد متراژی/یومیه",
            titleTr = "Genleşme Derzi ve Metraj Fiyatlaması",
            keywords = listOf("درز", "انبساط", "متراژ", "قیمت", "پیمانکاری", "کنترات"),
            answerFa = "در محوطه روباز هر ۵ متر طول یا ۲۵ مترمربع درز انبساط بگذارید. کارهای تکه و پرپیچ را یومیه و سطوح صاف بالای ۸۰ متر را متراژی با قید کسر یا عدم کسر بازشوها ببندید.",
            answerTr = "Açık alanda her 5 metrede genleşme derzi bırakın; 80 m² üstü düz zeminde net metraj anlaşması yapın.",
            weight = 4,
          ),
        )

      ModelPartId.IRAN_LAW ->
        listOf(
          ModelKnowledgeEntry(
            id = "law_check_sayyad",
            partId = partId,
            titleFa = "قانون چک صیادی و اجراییه فوری ماده ۲۳",
            titleTr = "Sayyad Çeki ve Madde 23 İcra",
            keywords = listOf("چک", "صیاد", "برگشت", "اجراییه", "بانک", "ماده 23"),
            answerFa = "پیش از تحویل کار، ثبت صیادی چک را استعلام کنید. در صورت برگشت، گواهی عدم پرداخت با کد رهگیری گرفته و از خدمات قضایی اجراییه مستقیم ماده ۲۳ (مسدودی حساب بدون دادرسی طولانی) بخواهید.",
            answerTr = "Sayyad kaydını kontrol edin; karşılıksızda takip kodlu belge ile doğrudan icra talebi açın.",
            weight = 5,
          ),
          ModelKnowledgeEntry(
            id = "law_softe_labor",
            partId = partId,
            titleFa = "سفته، واخواست ۱۰ روزه و ماده ۱۴۸ قانون کار",
            titleTr = "Senet Protesto ve İş Kanunu Md. 148",
            keywords = listOf("سفته", "واخواست", "ضامن", "اداره کار", "بیمه", "حقوق", "ثنا", "تاخیر"),
            answerFa = "سفته ضامن‌دار را ظرف ۱۰ روز از سررسید واخواست کنید. در روابط کارگری بدون قرارداد کتبی، رسید بانکی و عکس کارگاه برای شکایت در اداره کار (ماده ۱۴۸) و دریافت مزد و بیمه معتبر است.",
            answerTr = "Kefilli senedi 10 gün içinde protesto edin; banka dekontu ve şantiye fotoğrafı iş ilişkisini kanıtlar.",
            weight = 5,
          ),
        )

      ModelPartId.FINANCE_ECONOMICS ->
        listOf(
          ModelKnowledgeEntry(
            id = "fin_currency_inflation",
            partId = partId,
            titleFa = "مدیریت تورم، لیر، دلار و طلا ۱۸ عیار",
            titleTr = "Enflasyon, TRY, Dolar ve Altın Koruması",
            keywords = listOf("لیر", "دلار", "طلا", "تورم", "خرید", "پس انداز", "tgju", "alanchand"),
            answerFa = "نرخ خرید لیر را از مرجع TGJU و الانچند پایش کنید. نقدینگی بلااستفاده تومانی در تورم کاهش می‌یابد؛ تخصیص منظم به اهداف خرید کالا یا دارایی نقدشونده قدرت خرید را حفظ می‌کند.",
            answerTr = "TRY alış kurunu TGJU ve Alanchand üzerinden takip edin; boşta kalan nakdi enflasyona karşı hedef/altında koruyun.",
            weight = 5,
          ),
          ModelKnowledgeEntry(
            id = "fin_budget_debt",
            partId = partId,
            titleFa = "بدهی‌ها، بودجه‌بندی و نسبت نقدینگی",
            titleTr = "Borç Sıralaması ve Likidite Oranı",
            keywords = listOf("بدهی", "قسط", "بودجه", "صندوق", "طلب", "وام", "هدف"),
            answerFa = "نسبت نقدینگی سالم حداقل ۱.۵ است. اول طلب‌های قدیمی را وصول کنید، سپس بدهی‌های دارای چک/جریمه دیرکرد را ببندید و بودجه مخارج قابل کنترل را ۱۵ تا ۳۰ درصد بهینه کنید.",
            answerTr = "Sağlıklı likidite en az 1.5x olmalıdır; önce alacakları tahsil edip çek/vade baskısı yüksek borçları kapatın.",
            weight = 4,
          ),
        )

      ModelPartId.PERSONAL_WEIGHTS -> emptyList()
    }

  private fun normalize(raw: String): String =
    raw
      .lowercase(Locale.US)
      .replace("ي", "ی")
      .replace("ك", "ک")
      .replace("آ", "ا")
      .replace("ة", "ه")

  private fun tokenize(normalized: String): List<String> =
    normalized
      .split(Regex("""[\s،؛,.!?؟/\\()\-:]+"""))
      .filter { it.length >= 2 }
      .distinct()
}
