package com.example.vpn

import java.util.concurrent.ConcurrentHashMap

enum class RouteTarget {
  DOMESTIC_IR,
  GLOBAL_AI,
}

data class GeoClassification(
  val target: RouteTarget,
  val matchedHost: String = "",
)

object GeoSplitClassifier {

  private val domesticDomainSuffixes =
    listOf(
      ".ir",
      "tgju.org",
      "alanchand.com",
      "app.kafineteiran.com",
      "kafineteiran.com",
      "shaparak.ir",
      "bmi.ir",
      "bankmellat.ir",
      "bsi.ir",
      "tejaratbank.ir",
      "bki.ir",
      "banksepah.ir",
    )

  // Representative Iranian IPv4 /16 prefix ranges used by domestic portals
  private val iranianPrefix16 =
    setOf(
      (5 shl 8) or 160,
      (5 shl 8) or 202,
      (31 shl 8) or 2,
      (31 shl 8) or 24,
      (37 shl 8) or 32,
      (37 shl 8) or 156,
      (46 shl 8) or 143,
      (78 shl 8) or 38,
      (78 shl 8) or 39,
      (79 shl 8) or 127,
      (80 shl 8) or 191,
      (85 shl 8) or 133,
      (85 shl 8) or 185,
      (89 shl 8) or 165,
      (91 shl 8) or 98,
      (91 shl 8) or 99,
      (94 shl 8) or 182,
      (94 shl 8) or 183,
      (178 shl 8) or 131,
      (185 shl 8) or 143,
      (185 shl 8) or 10,
      (185 shl 8) or 11,
      (188 shl 8) or 158,
      (194 shl 8) or 225,
      (217 shl 8) or 218,
      (217 shl 8) or 219,
    )

  private val dnsCache = ConcurrentHashMap<Int, String>()

  fun classifyHost(
    host: String,
    customBypassDomains: Set<String> = emptySet(),
  ): RouteTarget {
    val clean = host.trim().lowercase().trimEnd('.')
    if (clean.isBlank()) return RouteTarget.GLOBAL_AI
    val isCustomBypass =
      customBypassDomains.any { rule ->
        val r = rule.trim().lowercase().trimEnd('.')
        r.isNotEmpty() && (clean == r || clean.endsWith(".$r"))
      }
    if (isCustomBypass) return RouteTarget.DOMESTIC_IR
    val isDomestic =
      domesticDomainSuffixes.any { suffix ->
        if (suffix.startsWith(".")) clean.endsWith(suffix)
        else clean == suffix || clean.endsWith(".$suffix")
      }
    return if (isDomestic) RouteTarget.DOMESTIC_IR else RouteTarget.GLOBAL_AI
  }

  fun isIranianIpString(ip: String): Boolean {
    val parts = ip.trim().split('.')
    if (parts.size != 4) return false
    val bytes = ByteArray(4)
    for (i in 0 until 4) {
      val v = parts[i].toIntOrNull() ?: return false
      if (v !in 0..255) return false
      bytes[i] = v.toByte()
    }
    return isIranianIpInt(bytesToInt(bytes))
  }

  fun isIranianIpInt(ip: Int): Boolean {
    val prefix16 = (ip ushr 16) and 0xFFFF
    return prefix16 in iranianPrefix16
  }

  fun bytesToInt(bytes: ByteArray): Int {
    require(bytes.size == 4) { "IPv4 address must be 4 bytes" }
    return ((bytes[0].toInt() and 0xFF) shl 24) or
      ((bytes[1].toInt() and 0xFF) shl 16) or
      ((bytes[2].toInt() and 0xFF) shl 8) or
      (bytes[3].toInt() and 0xFF)
  }

  fun intToIpString(ip: Int): String =
    "${(ip ushr 24) and 0xFF}.${(ip ushr 16) and 0xFF}.${(ip ushr 8) and 0xFF}.${ip and 0xFF}"

  fun cacheDnsResolution(host: String, ips: List<Int>) {
    val normalized = host.trim().lowercase().trimEnd('.')
    if (normalized.isBlank()) return
    ips.forEach { ip -> dnsCache[ip] = normalized }
  }

  fun classifyDestination(
    dstIp: Int,
    sniOrHost: String? = null,
    customBypassDomains: Set<String> = emptySet(),
  ): GeoClassification {
    val explicitHost = sniOrHost?.trim().orEmpty()
    if (explicitHost.isNotBlank()) {
      return GeoClassification(
        target = classifyHost(explicitHost, customBypassDomains),
        matchedHost = explicitHost,
      )
    }
    val cachedHost = dnsCache[dstIp]
    if (!cachedHost.isNullOrBlank()) {
      return GeoClassification(
        target = classifyHost(cachedHost, customBypassDomains),
        matchedHost = cachedHost,
      )
    }
    val target = if (isIranianIpInt(dstIp)) RouteTarget.DOMESTIC_IR else RouteTarget.GLOBAL_AI
    return GeoClassification(target = target, matchedHost = intToIpString(dstIp))
  }
}
