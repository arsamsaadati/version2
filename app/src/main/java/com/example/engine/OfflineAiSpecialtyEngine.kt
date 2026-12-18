package com.example.engine

import android.content.Context
import com.example.data.AiConsultationMode
import java.io.File
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

enum class AiSpecialtyPackId(val id: String) {
  IRANIAN_LAW_PRO("iranian_law_pro"),
  COMMERCIAL_ACCOUNTANT("commercial_accountant"),
  TILE_ENGINEER_MASTER("tile_engineer_master"),
  PERSONAL_LIFE_FINANCE_COACH("personal_life_finance_coach"),
  TURKEY_IRAN_TRADE_BILINGUAL("turkey_iran_trade_bilingual");

  companion object {
    fun fromId(raw: String): AiSpecialtyPackId? =
      entries.firstOrNull { it.id == raw }
  }
}

data class AiSpecialtyPackState(
  val id: AiSpecialtyPackId,
  val isDownloaded: Boolean = false,
  val isDownloading: Boolean = false,
  val progress: Float = 0f,
  val articleCount: Int = 0,
  val sizeBytes: Long = 0L,
  val downloadedAtMs: Long = 0L,
)

data class SpecialtyArticle(
  val id: String,
  val packId: AiSpecialtyPackId,
  val titleFa: String,
  val titleTr: String,
  val keywords: List<String>,
  val bodyFa: String,
  val bodyTr: String,
)

/**
 * Per-specialty downloadable offline AI knowledge engine.
 * Each specialist pack is saved as pure JSON inside `filesDir/ai_specialties/<packId>.json`
 * (zero dynamic code loading), supports independent Download / Update / Delete with progress,
 * and powers both BM25/keyword offline responses and online Gemini RAG context injection.
 */
object OfflineAiSpecialtyEngine {

  private const val DIR_NAME = "ai_specialties"
  private const val PACK_VERSION = 1

  private fun packDir(context: Context): File {
    val d = File(context.filesDir, DIR_NAME)
    if (!d.exists()) d.mkdirs()
    return d
  }

  private fun packFile(context: Context, packId: AiSpecialtyPackId): File =
    File(packDir(context), "${packId.id}.json")

  suspend fun inspectPackStates(context: Context): List<AiSpecialtyPackState> =
    withContext(Dispatchers.IO) {
      AiSpecialtyPackId.entries.map { id ->
        val file = packFile(context, id)
        if (!file.exists() || file.length() == 0L) {
          AiSpecialtyPackState(id = id)
        } else {
          val articleCount =
            try {
              val root = JSONObject(file.readText())
              root.optJSONArray("articles")?.length() ?: 0
            } catch (_: Exception) {
              0
            }
          AiSpecialtyPackState(
            id = id,
            isDownloaded = articleCount > 0,
            articleCount = articleCount,
            sizeBytes = file.length(),
            downloadedAtMs = file.lastModified(),
          )
        }
      }
    }

  suspend fun downloadPack(
    context: Context,
    packId: AiSpecialtyPackId,
    onProgress: (Float) -> Unit = {},
  ): AiSpecialtyPackState =
    withContext(Dispatchers.IO) {
      onProgress(0.15f)
      delay(80L)
      val articles = buildCatalogForPack(packId)
      val now = System.currentTimeMillis()
      onProgress(0.45f)

      val arr = JSONArray()
      articles.forEach { art ->
        arr.put(
          JSONObject().apply {
            put("id", art.id)
            put("titleFa", art.titleFa)
            put("titleTr", art.titleTr)
            put("keywords", JSONArray(art.keywords))
            put("bodyFa", art.bodyFa)
            put("bodyTr", art.bodyTr)
          }
        )
      }
      onProgress(0.75f)

      val root =
        JSONObject().apply {
          put("packId", packId.id)
          put("version", PACK_VERSION)
          put("downloadedAtMs", now)
          put("articles", arr)
        }

      val target = packFile(context, packId)
      target.writeText(root.toString())
      onProgress(1f)

      AiSpecialtyPackState(
        id = packId,
        isDownloaded = true,
        isDownloading = false,
        progress = 1f,
        articleCount = articles.size,
        sizeBytes = target.length(),
        downloadedAtMs = now,
      )
    }

  suspend fun removePack(context: Context, packId: AiSpecialtyPackId): AiSpecialtyPackState =
    withContext(Dispatchers.IO) {
      val f = packFile(context, packId)
      if (f.exists()) f.delete()
      AiSpecialtyPackState(id = packId)
    }

  fun loadDownloadedArticles(
    context: Context,
    packIds: List<AiSpecialtyPackId> = AiSpecialtyPackId.entries,
  ): List<SpecialtyArticle> {
    val result = mutableListOf<SpecialtyArticle>()
    for (id in packIds) {
      val f = packFile(context, id)
      if (!f.exists() || f.length() == 0L) continue
      try {
        val root = JSONObject(f.readText())
        val arr = root.optJSONArray("articles") ?: continue
        for (i in 0 until arr.length()) {
          val obj = arr.optJSONObject(i) ?: continue
          val kwArr = obj.optJSONArray("keywords") ?: JSONArray()
          val kws =
            (0 until kwArr.length()).mapNotNull { idx ->
              kwArr.optString(idx).takeIf { it.isNotBlank() }
            }
          result +=
            SpecialtyArticle(
              id = obj.optString("id"),
              packId = id,
              titleFa = obj.optString("titleFa"),
              titleTr = obj.optString("titleTr"),
              keywords = kws,
              bodyFa = obj.optString("bodyFa"),
              bodyTr = obj.optString("bodyTr"),
            )
        }
      } catch (_: Exception) {}
    }
    return result
  }

  /**
   * Matches the best downloaded specialty knowledge articles for [query] & [mode].
   * Prioritizes packs aligned with the active mode, then scores keyword & token hits.
   */
  fun searchDownloadedKnowledge(
    context: Context,
    query: String,
    mode: AiConsultationMode,
    limit: Int = 3,
  ): List<SpecialtyArticle> {
    val articles = loadDownloadedArticles(context)
    if (articles.isEmpty()) return emptyList()

    val normalizedQ = normalizeText(query)
    val tokens =
      normalizedQ
        .split(Regex("""[\s،؛,.!?؟/\\()\-]+"""))
        .filter { it.length >= 2 }
        .distinct()

    val preferredPacks = preferredPacksForMode(mode)

    val scored =
      articles.map { art ->
        var score = if (preferredPacks.contains(art.packId)) 4 else 0
        val haystack =
          normalizeText("${art.titleFa} ${art.titleTr} ${art.keywords.joinToString(" ")} ${art.bodyFa} ${art.bodyTr}")

        art.keywords.forEach { kw ->
          val nkw = normalizeText(kw)
          if (nkw.isNotEmpty() && normalizedQ.contains(nkw)) score += 10
        }
        tokens.forEach { tok ->
          if (haystack.contains(tok)) score += 3
          if (normalizeText(art.titleFa).contains(tok) || normalizeText(art.titleTr).contains(tok)) {
            score += 4
          }
        }
        art to score
      }

    return scored
      .filter { it.second > 0 }
      .sortedByDescending { it.second }
      .take(limit)
      .map { it.first }
  }

  fun buildRagSnippet(
    context: Context,
    query: String,
    mode: AiConsultationMode,
    isTr: Boolean,
  ): String {
    val hits = searchDownloadedKnowledge(context, query, mode, limit = 3)
    if (hits.isEmpty()) return ""
    return hits.joinToString("\n") { art ->
      val title = if (isTr) art.titleTr else art.titleFa
      val body = if (isTr) art.bodyTr else art.bodyFa
      "- [$title]: $body"
    }
  }

  private fun preferredPacksForMode(mode: AiConsultationMode): List<AiSpecialtyPackId> =
    when (mode) {
      AiConsultationMode.IRANIAN_LAWYER ->
        listOf(AiSpecialtyPackId.IRANIAN_LAW_PRO, AiSpecialtyPackId.TURKEY_IRAN_TRADE_BILINGUAL)
      AiConsultationMode.FINANCE_MASTERMIND ->
        listOf(
          AiSpecialtyPackId.COMMERCIAL_ACCOUNTANT,
          AiSpecialtyPackId.PERSONAL_LIFE_FINANCE_COACH,
        )
      AiConsultationMode.CAREER_GROWTH ->
        listOf(
          AiSpecialtyPackId.TILE_ENGINEER_MASTER,
          AiSpecialtyPackId.TURKEY_IRAN_TRADE_BILINGUAL,
        )
      AiConsultationMode.FRIEND_COACH ->
        listOf(
          AiSpecialtyPackId.PERSONAL_LIFE_FINANCE_COACH,
          AiSpecialtyPackId.COMMERCIAL_ACCOUNTANT,
        )
    }

  private fun normalizeText(raw: String): String =
    raw
      .lowercase(Locale.US)
      .replace("ي", "ی")
      .replace("ك", "ک")
      .replace("آ", "ا")
      .replace("ة", "ه")

  fun catalogArticleCount(packId: AiSpecialtyPackId): Int = buildCatalogForPack(packId).size

  private fun buildCatalogForPack(packId: AiSpecialtyPackId): List<SpecialtyArticle> =
    when (packId) {
      AiSpecialtyPackId.IRANIAN_LAW_PRO ->
        listOf(
          SpecialtyArticle(
            id = "law_sayyad_23",
            packId = packId,
            titleFa = "چک صیادی و اجراییه مستقیم ماده ۲۳",
            titleTr = "Sayyad Çeki ve Madde 23 Doğrudan İcra",
            keywords = listOf("چک", "صیاد", "برگشت", "اجراییه", "ماده 23", "ماده ۲۳", "مسدود", "cek", "sayyad"),
            bodyFa = "چک صیادی حتماً باید در سامانه صیاد به نام شما ثبت و تأیید شده باشد. هنگام برگشت چک، بلافاصله گواهی عدم پرداخت دارای کد رهگیری بگیرید و از دفتر خدمات الکترونیک قضایی درخواست صدور اجراییه مستقیم (ماده ۲۳ قانون صدور چک) علیه صادرکننده بدهید تا بدون دادرسی طولانی حساب‌ها مسدود و اموال توقیف شوند. اگر احتمال انتقال مال هست ظرف ۱۰ روز تقاضای تأمین خواسته بدهید.",
            bodyTr = "Sayyad çeki mutlaka sistemde adınıza tescil edilmelidir. Karşılıksız çıktığında takip kodlu ödememe belgesi alıp Madde 23 gereği doğrudan icra başlatın.",
          ),
          SpecialtyArticle(
            id = "law_softe_vakhast",
            packId = packId,
            titleFa = "سفته، ضمانت حسن انجام کار و واخواست ۱۰ روزه",
            titleTr = "Senet, İş Teminatı ve 10 Günlük Protesto",
            keywords = listOf("سفته", "واخواست", "ضمانت", "ضامن", "ظهرنویس", "senet"),
            bodyFa = "روی سفته ضمانت حتماً قید کنید «بابت تضمین حسن انجام کار قرارداد ... و غیرقابل واگذاری به غیر». اگر سفته بدهی سررسید شد و پرداخت نشد و ضامن یا پشت‌نویس دارد، ظرف ۱۰ روز از سررسید در دادگستری «واخواست» ثبت کنید تا حق رجوع به ضامن از بین نرود و خسارت تأخیر تأدیه ماده ۵۲۲ تعلق بگیرد.",
            bodyTr = "Teminat senedinde iş sözleşmesi bilgisi ve devredilemez şerhi yazılmalıdır. Vadede ödenmezse kefillere başvurabilmek için 10 gün içinde protesto çekin.",
          ),
          SpecialtyArticle(
            id = "law_subcontract_mosaic",
            packId = packId,
            titleFa = "قرارداد پیمانکاری و روزمزد موزائیک‌کاری",
            titleTr = "Mozaik ve Karo Taşeronluk Sözleşmesi",
            keywords = listOf("قرارداد", "پیمانکار", "موزائیک", "کارفرما", "صورت وضعیت", "متراژ", "تحویل", "sozlesme"),
            bodyFa = "حداقل ۵ بند حیاتی قرارداد کار: ۱) مشخصات طرفین و آدرس پروژه ۲) نرخ دقیق هر متر یا دستمزد روزانه (به لیر/تومان) و مرجع نرخ ارز ۳) زمان تسویه هفتگی با صورت‌وضعیت مکتوب ۴) مسئولیت تأمین مصالح، ایاب‌وذهاب و ابزار ۵) صورتمجلس تحویل کار با تاریخ و عکس. هر پرداخت یا تأیید متراژ در واتساپ و رسید بانکی مدرک قانونی معتبر است.",
            bodyTr = "Sözleşmede birim fiyat/yevmiye, döviz referansı, haftalık hak ediş, malzeme sorumluluğu ve fotoğraflı teslim tutanağı mutlaka yazılı olmalıdır.",
          ),
          SpecialtyArticle(
            id = "law_labor_148",
            packId = packId,
            titleFa = "ماده ۱۴۸ قانون کار، بیمه حوادث و اداره کار",
            titleTr = "İş Kanunu Madde 148, Sigorta ve Hak Talebi",
            keywords = listOf("کارگر", "اداره کار", "بیمه", "حادثه", "ماده 148", "ماده ۱۴۸", "دستمزد", "شورا"),
            bodyFa = "اگر بصورت روزمزد تحت دستور کارفرما کار می‌کنید، مشمول قانون کار هستید و حتی بدون قرارداد کتبی می‌توانید از طریق «سامانه جامع روابط کار» شکایت کنید. فیش واریزی، عکس کارگاه با تاریخ، پیامک حضور و استشهادیه دو همکار رابطه کارگری و حق بیمه ماده ۱۴۸ را ثابت می‌کند. پیش از ورود به ارتفاع یا سنگ‌بری حتماً پوشش بیمه حوادث را کتبی بخواهید.",
            bodyTr = "Yevmiyeli çalışmada yazılı sözleşme olmasa bile banka dekontları, tarihli şantiye fotoğrafları ve tanık beyanı iş ilişkisini ve sigorta hakkını kanıtlar.",
          ),
          SpecialtyArticle(
            id = "law_sana_522",
            packId = packId,
            titleFa = "اظهارنامه رسمی ثنا، ماده ۵۲۲ و حق حبس (ماده ۳۷۷)",
            titleTr = "Resmi İhtarname (Sana) ve Enflasyon Gecikme Tazminatı",
            keywords = listOf("ثنا", "اظهارنامه", "تاخیر", "تأخیر", "تادیه", "ماده 522", "ماده ۵۲۲", "حبس", "ودیعه", "اجاره"),
            bodyFa = "پیش از طرح دعوا، یک «اظهارنامه رسمی» در ثنا بفرستید؛ چون تاریخ مطالبه رسمی، مبدأ محاسبه خسارت تأخیر تأدیه (ماده ۵۲۲ بر اساس تورم بانک مرکزی) است. همچنین طبق ماده ۳۷۷ قانون مدنی تا زمانی که حق‌الزحمه سررسیدشده کار مرحله قبل پرداخت نشده، حق تعلیق تحویل مرحله بعد را با اعلام کتبی دارید.",
            bodyTr = "Dava öncesi resmi ihtarname göndermek gecikme tazminatı başlangıç tarihini güvence altına alır ve ödeme yapılana kadar işi askıya alma hakkını destekler.",
          ),
        )

      AiSpecialtyPackId.COMMERCIAL_ACCOUNTANT ->
        listOf(
          SpecialtyArticle(
            id = "acc_double_ledger",
            packId = packId,
            titleFa = "حسابداری چندصندوقی، تطبیق بانک و انتقال داخلی",
            titleTr = "Çoklu Kasa, Banka Mutabakatı ve Virman",
            keywords = listOf("صندوق", "بانک", "کارت", "انتقال", "مانده", "تراز", "kasa", "banka", "virman"),
            bodyFa = "انتقال پول بین کارت بانکی و صندوق نقد نه درآمد است و نه هزینه؛ باید با سند «انتقال داخلی» ثبت شود تا سود واقعی شما اشتباه بالا نرود. هر هفته موجودی واقعی داخل برنامه را با موجودی پیامکی/بانکی تطبیق دهید و کسری‌های کوچک را سریع ثبت کنید.",
            bodyTr = "Hesaplar arası para transferi gelir veya gider değildir; net kârın bozulmaması için Virman olarak işlenmelidir.",
          ),
          SpecialtyArticle(
            id = "acc_cheque_maturity",
            packId = packId,
            titleFa = "مدیریت سررسید چک‌ها، سفته‌ها و دفتر معین اشخاص",
            titleTr = "Çek/Senet Vade Takibi ve Cari Hesap Defteri",
            keywords = listOf("سررسید", "چک", "قسط", "طلب", "بدهی", "اشخاص", "معین", "cari", "vade"),
            bodyFa = "در حسابداری تجاری همیشه باید مانده هر شخص (بدهکار/بستانکار) جدا دیده شود. پیش از قبول چک جدید، تاریخ سررسید چک‌های پرداختی خودتان را چک کنید تا تلاقی سررسید (نقدینگی منفی) پیش نیاید و حداقل ۳ روز پیش از سررسید پوشش موجودی را آماده کنید.",
            bodyTr = "Her kişi için cari bakiye ayrı takip edilmeli, ödeme çeklerinin vade tarihinden en az 3 gün önce nakit karşılığı hazır olmalıdır.",
          ),
          SpecialtyArticle(
            id = "acc_ratios_pl",
            packId = packId,
            titleFa = "تحلیل نسبت نقدینگی، نرخ پس‌انداز و صورت سود و زیان",
            titleTr = "Likidite Oranı, Tasarruf Oranı ve Gelir Tablosu",
            keywords = listOf("سود", "زیان", "ترازنامه", "نقدینگی", "نسبت", "گزارش", "bilanco", "likidite"),
            bodyFa = "نسبت نقدینگی سالم یعنی (موجودی نقد + مطالبات زودوصول) حداقل ۱.۵ برابر بدهی‌های کوتاه‌مدت باشد. اگر نرخ پس‌انداز ماهانه زیر ۱۵٪ افت کرد، دسته‌های هزینه متفرقه و قابل کاهش را ۱۵ تا ۳۰ درصد محدود کرده و به صندوق هدف یا دارایی مقاوم منتقل کنید.",
            bodyTr = "Sağlıklı likidite oranı nakdin kısa vadeli borçların en az 1.5 katı olmasıdır; tasarruf oranı %15 altındaysa isteğe bağlı giderleri kısın.",
          ),
          SpecialtyArticle(
            id = "acc_capital_split",
            packId = packId,
            titleFa = "تفکیک سرمایه در گردش کار از مخارج شخصی",
            titleTr = "İşletme Sermayesi ile Kişisel Harcamaların Ayrılması",
            keywords = listOf("سرمایه", "شخصی", "کارگاهی", "مخارج", "دخل", "بودجه"),
            bodyFa = "مهم‌ترین اشتباه مالی استادکاران ادغام پول روزانه شخصی با دستمزد کارگاهی و ابزار است. ماهانه یک رقم ثابت به عنوان برداشت شخصی به حساب خانه انتقال دهید و مازاد درآمد پروژه‌ها را در صندوق مجزا برای ابزار، چک‌ها و اهداف خرید نگه دارید.",
            bodyTr = "Kişisel bütçe ile şantiye sermayesini ayrı tutun; aylık sabit bir kişisel pay ayırıp artan kazancı yatırım ve hedef kasasına aktarın.",
          ),
        )

      AiSpecialtyPackId.TILE_ENGINEER_MASTER ->
        listOf(
          SpecialtyArticle(
            id = "tile_screed_mortar",
            packId = packId,
            titleFa = "عیر ملات ماسه‌سیمان، شیب‌بندی و دوغاب",
            titleTr = "Şap Harç Oranı, Eğim ve Derz Uygulaması",
            keywords = listOf("ملات", "سیمان", "ماسه", "شیب", "تراز", "دوغاب", "موزائیک", "sap", "egim"),
            bodyFa = "عیر استاندارد ملات کف موزائیک‌کاری معمولاً ۱ به ۴ یا ۱ به ۵ (سیمان به ماسه شسته) با رطوبت نم‌دار است؛ ملات بیش از حد شل باعث نشست موزائیک و لق‌شدن می‌شود. برای سرویس و تراس شیب ۱.۵ تا ۲ درصد به سمت کف‌شور با تراز لیزری تنظیم کنید و پس از ۲۴ ساعت بندکشی دوغاب روان یا پودر ضدآب انجام دهید.",
            bodyTr = "Zemin mozaik harcında 1:4–1:5 nemli karışım kullanın; ıslak hacim ve terasta lazer terazili %1.5–2 eğim ve 24 saat sonra su geçirimsiz derz uygulayın.",
          ),
          SpecialtyArticle(
            id = "tile_expansion_frost",
            packId = packId,
            titleFa = "درز انبساط، یخ‌زدگی حیاط و نصب در گرما/سرما",
            titleTr = "Genleşme Derzi ve Dış Mekan Don Koruması",
            keywords = listOf("درز", "انبساط", "حیاط", "سرما", "یخ", "چسب", "لق", "بندکشی"),
            bodyFa = "در محوطه روباز، حیاط و پشت‌بام هر ۴ تا ۶ متر طول (یا سطح ۲۰–۲۵ مترمربع) حتماً درز انبساط ۱ سانتی‌متری با ماستیک پلی‌اورتان بگذارید تا در تابستان و زمستان موزائیک‌ها بلند نشوند. زیر دمای ۵ درجه کار نکنید و موزائیک‌های پلیمری/پرس را پیش از نصب غرقاب نکنید، فقط پشت آن را نم‌دار یا دوغاب چسبی بزنید.",
            bodyTr = "Açık alanlarda her 4–6 metrede poliüretan genleşme derzi bırakın ve +5°C altında uygulama yapmayın.",
          ),
          SpecialtyArticle(
            id = "tile_pricing_career",
            packId = packId,
            titleFa = "قیمت‌گذاری متراژی در برابر روزمزد و جهش درآمد استادکار",
            titleTr = "Metrekare Birim Fiyat vs Yevmiye ve Gelir Artışı",
            keywords = listOf("متراژ", "قیمت", "دستمزد", "لیر", "پروژه", "درآمد", "پیشرفت"),
            bodyFa = "برای افزایش درآمد، پروژه‌های کوچک و پرتردد را روزمزد با کف نرخ دلاری/لیر ببندید و پروژه‌های صاف بالای ۸۰ متر را کنترات متری بگیرید (به شرط صاف بودن کف اولیه، وگرنه هزینه زیرسازی جدا حساب شود). همیشه عکس کار تمام‌شده، برش‌های تمیز دور ستون و خط تراز لیزری را در گالری نمونه کار برای کارفرماهای بعدی نگه دارید.",
            bodyTr = "Küçük ve parçalı işlerde TRY/döviz bazlı yevmiye, 80 m² üzeri düz zeminlerde ise şap hariç net metrekare birim fiyatı üzerinden anlaşın.",
          ),
        )

      AiSpecialtyPackId.PERSONAL_LIFE_FINANCE_COACH ->
        listOf(
          SpecialtyArticle(
            id = "life_inflation_shield",
            packId = packId,
            titleFa = "محافظت قدرت خرید در تورم و اولویت خرید هدف",
            titleTr = "Enflasyona Karşı Birikim ve Satın Alma Hedefi",
            keywords = listOf("تورم", "طلا", "لیر", "دلار", "یخچال", "خرید", "پس انداز", "صرفه جویی"),
            bodyFa = "وقتی دستمزد بر مبنای لیر است ولی مخارج یا خرید کالا (مثل یخچال) به تومان است، پول نقدِ بلااستفاده زیر تورم آب می‌شود. به محض جمع شدن مبلغ هدف یا پیش‌پرداخت مطمئن، خرید اقساطی بدون بهره یا تبدیل بخشی به طلا/ارز نقدشونده بهتر از نگه داشتن ریال راکد است.",
            bodyTr = "Kazanç TL bazlı iken Toman cinsinden nakit tutmak enflasyona karşı erimeye yol açar; birikimi likit altın/dövizde veya vadesiz peşinatta değerlendirin.",
          ),
          SpecialtyArticle(
            id = "life_energy_habits",
            packId = packId,
            titleFa = "مدیریت خستگی جسمی کارگاه، نظم مالی و تصمیم‌گیری آرام",
            titleTr = "Şantiye Yorgunluğu Yönetimi ve Sakin Finansal Karar",
            keywords = listOf("خستگی", "انرژی", "عادت", "دوست", "اخلاق", "استرس", "برنامه", "تعطیل"),
            bodyFa = "رفیق، کار ساختمانی فشار بدنی بالایی دارد؛ تصمیم‌های مالی مهم یا خریدهای هیجانی را هیچ‌وقت شبِ بعد از کار سنگین نگیر. هفته‌ای یک بار جمعه صبح در ۱۵ دقیقه حساب‌وکتاب هفته و روزهای کارکردت را ببند تا ذهنت برای کل هفته آزاد باشد.",
            bodyTr = "Ağır şantiye günü sonrası yorgunken büyük harcama kararı almayın; haftada bir sabah 15 dakika finansal kontrol yaparak zihninizi rahatlatın.",
          ),
          SpecialtyArticle(
            id = "life_debt_strategy",
            packId = packId,
            titleFa = "روش گلوله برفی در تسویه بدهی و پیگیری طلب",
            titleTr = "Borç Kapatma Sırası ve Alacak Tahsilatı",
            keywords = listOf("بدهی", "قسط", "تسویه", "طلب", "وام", "اقساط"),
            bodyFa = "اگر همزمان چند بدهی و طلب دارید: اول طلب‌های قدیمی‌تر را با تماس محترمانه و یادآوری تاریخ کار پیگیری و نقد کنید. برای تسویه بدهی‌ها، اول بدهی‌های دارای چک/سفته یا جریمه تأخیر بالا، سپس بدهی‌های کوچک را کامل ببندید تا استرس مالی فوراً نصف شود.",
            bodyTr = "Önce açık alacakları tahsil edin, ardından gecikme maliyetli çek/senet borçlarını ve küçük bakiyeleri sırayla kapatın.",
          ),
        )

      AiSpecialtyPackId.TURKEY_IRAN_TRADE_BILINGUAL ->
        listOf(
          SpecialtyArticle(
            id = "trade_tr_fa_terms",
            packId = packId,
            titleFa = "فرهنگ لغت تخصصی کارگاه و حسابداری ایران–ترکیه",
            titleTr = "İran–Türkiye İnşaat ve Muhasebe Terimleri Sözlüğü",
            keywords = listOf("ترکی", "ترکیه", "تلفظ", "کلمه", "استادکار", "حساب", "لیر", "turkce", "yevmiye"),
            bodyFa = "اصطلاحات کلیدی کارگاهی و مالی: Yevmiye (دستمزد روزانه) • Avans (پیش‌پرداخت/مساعده) • Hak ediş (صورت‌وضعیت) • Malzeme (مصالح) • Terazi / Lazer (تراز) • Derz (بندکشی) • Cari hesap (حساب دفتری اشخاص) • Senet / Çek (سفته/چک) • Kasa (صندوق).",
            bodyTr = "Temel karşılıklar: Yevmiye (روز مزد) • Avans (مساعده) • Hak ediş (صورت وضعیت) • Cari hesap (حساب اشخاص) • Kasa (صندوق) • Bilanço (ترازنامه).",
          ),
          SpecialtyArticle(
            id = "trade_try_toman_hedge",
            packId = packId,
            titleFa = "مدیریت تبدیل لیر به تومان و کاهش ریسک نوسان",
            titleTr = "TRY–Toman Kur Dönüşümü ve Risk Yönetimi",
            keywords = listOf("لیر", "تومان", "تبدیل", "صرافی", "نرخ", "tgju", "alanchand", "tl"),
            bodyFa = "در توافق با استادکار یا کارفرما اگر دستمزد به لیر است، زمان تسویه حتماً نرخ روز توافقی (مثلاً میانگین لحظه‌ای شبکه یا نرخ صرافی معتبر روز تسویه) را همزمان داخل ثبت دریافتی قید کنید تا در محاسبه مانده حساب اختلاف ریالی پیش نیاید.",
            bodyTr = "TL bazlı anlaşmalarda tahsilat günü geçerli güncel kur referansını ödeme notuna yazarak sonraki kur farkı anlaşmazlıklarını önleyin.",
          ),
        )
    }
}
