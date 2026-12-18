package com.example.data

import java.util.concurrent.TimeUnit
import kotlin.math.roundToLong
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

enum class RateSourcePreference(val code: String) {
  BOTH("BOTH"),
  TGJU("TGJU"),
  ALANCHAND("ALANCHAND");

  companion object {
    fun fromCode(raw: String?): RateSourcePreference =
      entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: BOTH
  }
}

data class LiveTryRateResult(
  val liraRateToman: Long,
  val tgjuTryToman: Long = 0L,
  val alanchandTryToman: Long = 0L,
  val usdRateToman: Long = 0L,
  val gold18Toman: Long = 0L,
  val fetchedAtMillis: Long,
  val sourceLabel: String,
)

/**
 * Strictly fetches live purchase & market quotes ONLY from:
 * 1) https://www.tgju.org/profile/price_try (and TGJU USD / Gold18)
 * 2) https://alanchand.com/currencies-price/try (and Alanchand USD / Gold18)
 *
 * No third-party crypto/FX APIs (e.g., Nobitex, Frankfurter, open.er-api) are ever queried.
 * Prioritizes purchase price ("قیمت خرید" / "خرید" / buyPrice) first.
 */
object LiveExchangeRateService {

  const val TGJU_TRY_URL = "https://www.tgju.org/profile/price_try"
  private const val TGJU_USD_URL = "https://www.tgju.org/profile/price_dollar_rl"
  private const val TGJU_GOLD18_URL = "https://www.tgju.org/profile/geram18"

  const val ALANCHAND_TRY_URL = "https://alanchand.com/currencies-price/try"
  private const val ALANCHAND_USD_URL = "https://alanchand.com/currencies-price/usd"
  private const val ALANCHAND_GOLD18_URL = "https://alanchand.com/gold-price/18ayar"
  private const val ALANCHAND_GOLD_INDEX_URL = "https://alanchand.com/gold-price"

  private val client =
    OkHttpClient.Builder()
      .connectTimeout(10, TimeUnit.SECONDS)
      .readTimeout(10, TimeUnit.SECONDS)
      .followRedirects(true)
      .build()

  suspend fun fetchLiveTryToToman(
    preference: RateSourcePreference = RateSourcePreference.BOTH,
    httpClients: List<OkHttpClient> = listOf(client),
  ): Result<LiveTryRateResult> =
    withContext(Dispatchers.IO) {
      try {
        val pool = httpClients.ifEmpty { listOf(client) }
        val (tgjuRates, alanchandRates) =
          coroutineScope {
            val tgjuDef =
              if (preference == RateSourcePreference.BOTH || preference == RateSourcePreference.TGJU) {
                async { fetchAllFromTgju(pool) }
              } else null
            val alanDef =
              if (preference == RateSourcePreference.BOTH || preference == RateSourcePreference.ALANCHAND) {
                async { fetchAllFromAlanchand(pool) }
              } else null
            (tgjuDef?.await() ?: PortalQuoteBundle()) to (alanDef?.await() ?: PortalQuoteBundle())
          }

        val now = System.currentTimeMillis()
        val tryToman = pickRate(preference, tgjuRates.tryToman, alanchandRates.tryToman)
        if (tryToman == null || tryToman <= 0L) {
          return@withContext Result.failure(
            IllegalStateException("دریافت قیمت خرید از tgju.org و alanchand.com ناموفق بود")
          )
        }

        val usdToman = pickRate(preference, tgjuRates.usdToman, alanchandRates.usdToman) ?: 0L
        val gold18 = pickRate(preference, tgjuRates.gold18Toman, alanchandRates.gold18Toman) ?: 0L

        val sourceLabel =
          buildSourceLabel(
            preference = preference,
            hasTgju = tgjuRates.tryToman != null,
            hasAlanchand = alanchandRates.tryToman != null,
          )

        Result.success(
          LiveTryRateResult(
            liraRateToman = tryToman,
            tgjuTryToman = tgjuRates.tryToman ?: 0L,
            alanchandTryToman = alanchandRates.tryToman ?: 0L,
            usdRateToman = usdToman,
            gold18Toman = gold18,
            fetchedAtMillis = now,
            sourceLabel = sourceLabel,
          )
        )
      } catch (e: Exception) {
        Result.failure(e)
      }
    }

  private fun pickRate(
    preference: RateSourcePreference,
    tgjuVal: Long?,
    alanVal: Long?,
  ): Long? =
    when (preference) {
      RateSourcePreference.TGJU -> tgjuVal ?: alanVal
      RateSourcePreference.ALANCHAND -> alanVal ?: tgjuVal
      RateSourcePreference.BOTH ->
        when {
          tgjuVal != null && alanVal != null -> ((tgjuVal + alanVal) / 2.0).roundToLong()
          else -> tgjuVal ?: alanVal
        }
    }

  private fun buildSourceLabel(
    preference: RateSourcePreference,
    hasTgju: Boolean,
    hasAlanchand: Boolean,
  ): String =
    when (preference) {
      RateSourcePreference.TGJU ->
        if (hasTgju) "tgju.org" else "alanchand.com"
      RateSourcePreference.ALANCHAND ->
        if (hasAlanchand) "alanchand.com" else "tgju.org"
      RateSourcePreference.BOTH ->
        when {
          hasTgju && hasAlanchand -> "TGJU + Alanchand"
          hasTgju -> "tgju.org"
          else -> "alanchand.com"
        }
    }

  private data class PortalQuoteBundle(
    val tryToman: Long? = null,
    val usdToman: Long? = null,
    val gold18Toman: Long? = null,
  )

  private suspend fun fetchAllFromTgju(clients: List<OkHttpClient>): PortalQuoteBundle = coroutineScope {
    val tryDef = async { fetchText(TGJU_TRY_URL, clients)?.let(::parseTgjuHtmlToToman) }
    val usdDef = async { fetchText(TGJU_USD_URL, clients)?.let(::parseTgjuUsdToToman) }
    val goldDef = async { fetchText(TGJU_GOLD18_URL, clients)?.let(::parseTgjuGold18ToToman) }
    PortalQuoteBundle(
      tryToman = tryDef.await(),
      usdToman = usdDef.await(),
      gold18Toman = goldDef.await(),
    )
  }

  private suspend fun fetchAllFromAlanchand(clients: List<OkHttpClient>): PortalQuoteBundle = coroutineScope {
    val tryDef = async { fetchText(ALANCHAND_TRY_URL, clients)?.let(::parseAlanchandHtmlToToman) }
    val usdDef = async { fetchText(ALANCHAND_USD_URL, clients)?.let(::parseAlanchandUsdToToman) }
    val goldDef =
      async {
        fetchText(ALANCHAND_GOLD18_URL, clients)?.let(::parseAlanchandGold18ToToman)
          ?: fetchText(ALANCHAND_GOLD_INDEX_URL, clients)?.let(::parseAlanchandGold18ToToman)
      }
    PortalQuoteBundle(
      tryToman = tryDef.await(),
      usdToman = usdDef.await(),
      gold18Toman = goldDef.await(),
    )
  }

  internal fun parseTgjuHtmlToToman(rawHtml: String): Long? =
    parseTgjuPriceInRange(rawHtml, minToman = 500L, maxToman = 50_000L)

  internal fun parseTgjuUsdToToman(rawHtml: String): Long? =
    parseTgjuPriceInRange(rawHtml, minToman = 10_000L, maxToman = 500_000L)

  internal fun parseTgjuGold18ToToman(rawHtml: String): Long? =
    parseTgjuPriceInRange(rawHtml, minToman = 500_000L, maxToman = 80_000_000L)

  private fun parseTgjuPriceInRange(rawHtml: String, minToman: Long, maxToman: Long): Long? {
    val html = normalizePersianDigits(rawHtml)
    val patterns =
      listOf(
        // Prioritize buy/purchase quote if TGJU table exposes it
        Regex("""(?:قیمت خرید|نرخ خرید|خرید)[\s\S]{0,180}?>\s*([0-9,]{4,12})\s*<"""),
        Regex(""""(?:buyPrice|buy_price|buy)"\s*:\s*"?([0-9,]{4,12})"?"""),
        // Standard live quote
        Regex("""data-col=["']info\.last_trade\.PDrCotVal["'][^>]*>\s*([0-9,]{4,12})"""),
        Regex("""نرخ فعلی[\s\S]{0,180}?>\s*([0-9,]{4,12})\s*<"""),
        Regex(""""PDrCotVal"\s*:\s*"?([0-9,]{4,12})"?"""),
        Regex(""""price"\s*:\s*"?([0-9,]{4,12})"?"""),
        Regex("""<meta[^>]+name=["']description["'][^>]+content=["'][^"']*?([0-9,]{4,12})\s*ریال"""),
        Regex("""([0-9,]{4,12})\s*(?:<[^>]+>\s*)*ریال"""),
      )

    for (regex in patterns) {
      val match = regex.find(html) ?: continue
      val rawNumber = match.groupValues[1].replace(",", "").toLongOrNull() ?: continue
      val toman = if (rawNumber >= minToman * 10L) (rawNumber / 10.0).roundToLong() else rawNumber
      if (toman in minToman..maxToman) return toman
    }
    return null
  }

  internal fun parseAlanchandHtmlToToman(rawHtml: String): Long? =
    parseAlanchandPriceInRange(
      rawHtml = rawHtml,
      keywordRegex = """(?:قیمت خرید|نرخ خرید|خرید|نرخ لحظه[\u200c ]*ای|لیر ترکیه|قیمت فروش)""",
      minToman = 500L,
      maxToman = 50_000L,
    )

  internal fun parseAlanchandUsdToToman(rawHtml: String): Long? =
    parseAlanchandPriceInRange(
      rawHtml = rawHtml,
      keywordRegex = """(?:قیمت خرید|خرید|نرخ لحظه[\u200c ]*ای|دلار آمریکا|دلار آزاد|قیمت فروش)""",
      minToman = 10_000L,
      maxToman = 500_000L,
    )

  internal fun parseAlanchandGold18ToToman(rawHtml: String): Long? =
    parseAlanchandPriceInRange(
      rawHtml = rawHtml,
      keywordRegex = """(?:قیمت خرید|طلای? 18 عیار|گرم طلا|قیمت فعلی|نرخ لحظه[\u200c ]*ای|فروش)""",
      minToman = 500_000L,
      maxToman = 80_000_000L,
    )

  private fun parseAlanchandPriceInRange(
    rawHtml: String,
    keywordRegex: String,
    minToman: Long,
    maxToman: Long,
  ): Long? {
    val html = normalizePersianDigits(rawHtml)
    val patterns =
      listOf(
        // Prioritize buy price explicitly requested by user ("دریافت قیمت خرید")
        Regex("""(?:قیمت خرید|نرخ خرید|خرید)[\s\S]{0,240}?>\s*([0-9,]{3,11})\s*(?:تومان)?\s*<"""),
        Regex(""""(?:buy|buyPrice|buy_price)"\s*:\s*"?([0-9,]{3,11})"?"""),
        Regex("""class=["'][^"']*buy[^"']*["'][^>]*>\s*([0-9,]{3,11})"""),
        Regex("""$keywordRegex[\s\S]{0,240}?>\s*([0-9,]{3,11})\s*(?:تومان)?\s*<"""),
        Regex(""""(?:price|rate|sell|sellPrice)"\s*:\s*"?([0-9,]{3,11})"?"""),
        Regex("""class=["'][^"']*(?:price|currency-price|gold-price|sell)[^"']*["'][^>]*>\s*([0-9,]{3,11})"""),
        Regex("""([0-9,]{3,11})\s*(?:<[^>]+>\s*)*تومان"""),
      )

    for (regex in patterns) {
      val match = regex.find(html) ?: continue
      val num = match.groupValues[1].replace(",", "").toLongOrNull() ?: continue
      if (num in minToman..maxToman) return num
    }
    return null
  }

  private fun normalizePersianDigits(input: String): String {
    val sb = StringBuilder(input.length)
    for (ch in input) {
      when (ch) {
        in '۰'..'۹' -> sb.append(('0'.code + (ch.code - '۰'.code)).toChar())
        in '٠'..'٩' -> sb.append(('0'.code + (ch.code - '٠'.code)).toChar())
        '٬' -> sb.append(',')
        else -> sb.append(ch)
      }
    }
    return sb.toString()
  }

  private fun fetchText(url: String, clients: List<OkHttpClient> = listOf(client)): String? {
    for (http in clients) {
      try {
        val req =
          Request.Builder()
            .url(url)
            .header(
              "User-Agent",
              "Mozilla/5.0 (Linux; Android 15; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36",
            )
            .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
            .header("Accept-Language", "fa-IR,fa;q=0.9,en-US;q=0.8,en;q=0.7")
            .build()
        http.newCall(req).execute().use { resp ->
          if (resp.isSuccessful) {
            val txt = resp.body?.string()
            if (!txt.isNullOrBlank()) return txt
          }
        }
      } catch (_: Exception) {
        // Try next client
      }
    }
    return null
  }
}
