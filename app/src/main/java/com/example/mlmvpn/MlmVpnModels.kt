package com.example.mlmvpn

import com.example.data.MlmVpnProfile

enum class MlmEngineType(
  val code: String,
  val displayName: String,
  val subtitleFa: String,
  val subtitleTr: String,
  val defaultProtocol: String,
  val defaultPort: Int,
) {
  MAE_ADAPTIVE(
    code = "MAE_ADAPTIVE",
    displayName = "MAE Adaptive",
    subtitleFa = "موتور هوشمند ضدسانسور چندلایه + انتخاب خودکار بهترین مسیر",
    subtitleTr = "Çok katmanlı akıllı sansür aşma ve otomatik rota",
    defaultProtocol = "VLESS",
    defaultPort = 443,
  ),
  FLUX_RACER(
    code = "FLUX_RACER",
    displayName = "FLUX Racer",
    subtitleFa = "موتور پرسرعت وب‌سوکت تکه‌تکه (TLS Fragment) برای نت همراه و وای‌فای",
    subtitleTr = "TLS Fragment ve yüksek hızlı WebSocket motoru",
    defaultProtocol = "VLESS",
    defaultPort = 443,
  ),
  AETHER_MASQUE(
    code = "AETHER_MASQUE",
    displayName = "Aether MASQUE",
    subtitleFa = "تونل HTTP/3 QUIC MASQUE مقاوم در برابر اختلال و محدودیت",
    subtitleTr = "HTTP/3 QUIC MASQUE tüneli",
    defaultProtocol = "MASQUE",
    defaultPort = 443,
  ),
  XRAY_REALITY(
    code = "XRAY_REALITY",
    displayName = "Xray REALITY",
    subtitleFa = "XTLS-Vision + REALITY با پوشش کامل TLS روی پورت ۴۴۳",
    subtitleTr = "XTLS-Vision + REALITY TLS gizleme",
    defaultProtocol = "VLESS",
    defaultPort = 443,
  ),
  WIREGUARD_WARP(
    code = "WIREGUARD_WARP",
    displayName = "WireGuard / WARP",
    subtitleFa = "تونل سبک WireGuard با پیکربندی اختصاصی و پینگ پایین",
    subtitleTr = "Düşük gecikmeli WireGuard & WARP çekirdeği",
    defaultProtocol = "WIREGUARD",
    defaultPort = 51820,
  ),
  PSIPHON_GHOST(
    code = "PSIPHON_GHOST",
    displayName = "Psiphon Ghost",
    subtitleFa = "حالت اضطراری عبوری ویژه شرایط اختلال شدید اینترنت",
    subtitleTr = "Ağır kısıtlamalar için acil geçiş modu",
    defaultProtocol = "TROJAN",
    defaultPort = 8443,
  );

  companion object {
    fun fromCode(raw: String?): MlmEngineType =
      entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: MAE_ADAPTIVE
  }
}

enum class MlmSplitMode(val code: String) {
  AUTO_GEO("AUTO_GEO"),
  GLOBAL_ALL("GLOBAL_ALL"),
  IRAN_BYPASS("IRAN_BYPASS");

  companion object {
    fun fromCode(raw: String?): MlmSplitMode =
      entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: AUTO_GEO
  }
}

enum class VpnConnectionPhase(val code: String) {
  IDLE("IDLE"),
  CONNECTING("CONNECTING"),
  CONNECTED("CONNECTED"),
  FAILED("FAILED");

  companion object {
    fun fromCode(raw: String?): VpnConnectionPhase =
      entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: IDLE
  }
}

data class MlmSubUsageInfo(
  val uploadBytes: Long = 0L,
  val downloadBytes: Long = 0L,
  val totalBytes: Long = 0L,
  val expireEpochSec: Long = 0L,
  val rawHeader: String = "",
) {
  val usedBytes: Long
    get() = (uploadBytes + downloadBytes).coerceAtLeast(0L)

  val usageFraction: Float
    get() =
      if (totalBytes > 0L) (usedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
      else 0f
}

data class SubscriptionFetchResult(
  val profiles: List<MlmVpnProfile>,
  val usageInfo: MlmSubUsageInfo? = null,
)

data class StudioHealthResponse(
  val ok: Boolean,
  val version: String = "",
  val nodeCount: Int = 0,
  val message: String = "",
)
