package com.example.mlmvpn

import android.util.Base64
import com.example.data.MlmVpnProfile
import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import org.json.JSONArray
import org.json.JSONObject

object MlmConfigParser {

  fun parseAnyConfigInput(rawInput: String, source: String = "CUSTOM"): List<MlmVpnProfile> {
    val trimmed = rawInput.trim()
    if (trimmed.isEmpty()) return emptyList()

    val expanded =
      if (looksLikeDirectSchemes(trimmed) || trimmed.contains("[Interface]")) {
        trimmed
      } else {
        decodeBase64Safe(trimmed) ?: trimmed
      }

    if (expanded.contains("[Interface]") && expanded.contains("[Peer]")) {
      parseWireGuardIni(expanded, source)?.let { return listOf(it) }
    }

    val results = mutableListOf<MlmVpnProfile>()
    expanded.lineSequence().forEach { line ->
      val clean = line.trim()
      if (clean.isEmpty() || clean.startsWith("#")) return@forEach
      val profile =
        when {
          clean.startsWith("vless://", ignoreCase = true) ->
            parseUriBasedProfile(clean, protocol = "VLESS", defaultEngine = MlmEngineType.XRAY_REALITY.code, source = source)
          clean.startsWith("trojan://", ignoreCase = true) ->
            parseUriBasedProfile(clean, protocol = "TROJAN", defaultEngine = MlmEngineType.FLUX_RACER.code, source = source)
          clean.startsWith("vmess://", ignoreCase = true) ->
            parseVmessProfile(clean, source = source)
          clean.startsWith("ss://", ignoreCase = true) ->
            parseShadowsocksProfile(clean, source = source)
          clean.startsWith("wg://", ignoreCase = true) ->
            parseUriBasedProfile(clean, protocol = "WIREGUARD", defaultEngine = MlmEngineType.WIREGUARD_WARP.code, source = source)
          clean.startsWith("masque://", ignoreCase = true) ->
            parseUriBasedProfile(clean, protocol = "MASQUE", defaultEngine = MlmEngineType.AETHER_MASQUE.code, source = source)
          else -> parseBareHostPort(clean, source = source)
        }
      if (profile != null) results += profile
    }
    return results.distinctBy { "${it.protocol}:${it.host}:${it.port}:${it.name}" }
  }

  private fun looksLikeDirectSchemes(text: String): Boolean =
    text.contains("vless://", ignoreCase = true) ||
      text.contains("vmess://", ignoreCase = true) ||
      text.contains("trojan://", ignoreCase = true) ||
      text.contains("ss://", ignoreCase = true) ||
      text.contains("wg://", ignoreCase = true) ||
      text.contains("masque://", ignoreCase = true)

  private fun parseUriBasedProfile(
    raw: String,
    protocol: String,
    defaultEngine: String,
    source: String,
  ): MlmVpnProfile? {
    return try {
      val uri = URI(raw)
      val host = uri.host?.trim().orEmpty()
      if (host.isEmpty()) return null
      val defaultPort = if (protocol == "WIREGUARD") 51820 else 443
      val port = if (uri.port in 1..65535) uri.port else defaultPort
      val queryParams = parseQueryParams(uri.rawQuery.orEmpty())
      val sni = queryParams["sni"] ?: queryParams["host"] ?: queryParams["peer"] ?: host
      val security = queryParams["security"].orEmpty()
      val engineCode =
        when {
          security.equals("reality", ignoreCase = true) -> MlmEngineType.XRAY_REALITY.code
          queryParams["type"].equals("ws", ignoreCase = true) -> MlmEngineType.FLUX_RACER.code
          else -> defaultEngine
        }
      val fragmentName = uri.rawFragment?.let { decodeUrl(it) }?.takeIf { it.isNotBlank() }
      val name = fragmentName ?: "$protocol • $host:$port"
      MlmVpnProfile(
        name = name.take(120),
        protocol = protocol,
        host = host,
        port = port,
        rawUri = raw,
        engineType = engineCode,
        sni = sni.take(120),
        country = inferRegionFromName(name),
        source = source,
        clientTimeMs = System.currentTimeMillis(),
      )
    } catch (_: Exception) {
      null
    }
  }

  private fun parseVmessProfile(raw: String, source: String): MlmVpnProfile? {
    val body = raw.substringAfter("vmess://").trim()
    val decoded = decodeBase64Safe(body) ?: return null
    return try {
      val json = JSONObject(decoded)
      val host = json.optString("add").trim()
      val port = json.optString("port").toIntOrNull() ?: json.optInt("port", 443)
      if (host.isEmpty() || port !in 1..65535) return null
      val ps = json.optString("ps").trim().ifEmpty { "VMess • $host:$port" }
      val sni = json.optString("sni").ifBlank { json.optString("host") }.ifBlank { host }
      val engine =
        if (json.optString("net").equals("ws", ignoreCase = true)) MlmEngineType.FLUX_RACER.code
        else MlmEngineType.MAE_ADAPTIVE.code
      MlmVpnProfile(
        name = ps.take(120),
        protocol = "VMESS",
        host = host,
        port = port,
        rawUri = raw,
        engineType = engine,
        sni = sni.take(120),
        country = inferRegionFromName(ps),
        source = source,
        clientTimeMs = System.currentTimeMillis(),
      )
    } catch (_: Exception) {
      null
    }
  }

  private fun parseShadowsocksProfile(raw: String, source: String): MlmVpnProfile? {
    return try {
      val withoutScheme = raw.substringAfter("ss://")
      val fragment = withoutScheme.substringAfter("#", "").takeIf { withoutScheme.contains("#") }
      val mainPart = withoutScheme.substringBefore("#").substringBefore("?")
      val hostPortPart =
        if (mainPart.contains("@")) {
          mainPart.substringAfter("@")
        } else {
          val decoded = decodeBase64Safe(mainPart) ?: return null
          decoded.substringAfter("@", "")
        }
      val host = hostPortPart.substringBeforeLast(":").trim('[', ']', ' ')
      val port = hostPortPart.substringAfterLast(":").toIntOrNull() ?: return null
      if (host.isEmpty() || port !in 1..65535) return null
      val name = fragment?.let { decodeUrl(it) }?.takeIf { it.isNotBlank() } ?: "Shadowsocks • $host:$port"
      MlmVpnProfile(
        name = name.take(120),
        protocol = "SHADOWSOCKS",
        host = host,
        port = port,
        rawUri = raw,
        engineType = MlmEngineType.MAE_ADAPTIVE.code,
        sni = host,
        country = inferRegionFromName(name),
        source = source,
        clientTimeMs = System.currentTimeMillis(),
      )
    } catch (_: Exception) {
      null
    }
  }

  private fun parseWireGuardIni(iniText: String, source: String): MlmVpnProfile? {
    val endpointLine =
      iniText.lineSequence()
        .map { it.trim() }
        .firstOrNull { it.startsWith("Endpoint", ignoreCase = true) && it.contains("=") }
        ?: return null
    val endpoint = endpointLine.substringAfter("=").trim()
    val host = endpoint.substringBeforeLast(":").trim('[', ']', ' ')
    val port = endpoint.substringAfterLast(":").toIntOrNull() ?: 51820
    if (host.isEmpty() || port !in 1..65535) return null
    val uri = "wg://mozaik@$host:$port?engine=WIREGUARD_WARP#WireGuard-$host"
    return MlmVpnProfile(
      name = "WireGuard • $host:$port",
      protocol = "WIREGUARD",
      host = host,
      port = port,
      rawUri = uri,
      engineType = MlmEngineType.WIREGUARD_WARP.code,
      sni = host,
      country = "GLOBAL",
      source = source,
      clientTimeMs = System.currentTimeMillis(),
    )
  }

  private fun parseBareHostPort(line: String, source: String): MlmVpnProfile? {
    if (line.contains(" ") || !line.contains(":")) return null
    val host = line.substringBeforeLast(":").trim()
    val port = line.substringAfterLast(":").toIntOrNull() ?: return null
    if (host.isEmpty() || port !in 1..65535) return null
    return MlmVpnProfile(
      name = "Node • $host:$port",
      protocol = "VLESS",
      host = host,
      port = port,
      rawUri = buildDefaultUri("VLESS", host, port, host, "Node-$host"),
      engineType = MlmEngineType.MAE_ADAPTIVE.code,
      sni = host,
      country = "GLOBAL",
      source = source,
      clientTimeMs = System.currentTimeMillis(),
    )
  }

  fun parseSubscriptionUserinfo(header: String?): MlmSubUsageInfo? {
    if (header.isNullOrBlank()) return null
    var upload = 0L
    var download = 0L
    var total = 0L
    var expire = 0L
    header.split(";").forEach { part ->
      val kv = part.trim().split("=", limit = 2)
      if (kv.size == 2) {
        val k = kv[0].trim().lowercase()
        val v = kv[1].trim().toLongOrNull() ?: 0L
        when (k) {
          "upload" -> upload = v
          "download" -> download = v
          "total" -> total = v
          "expire" -> expire = v
        }
      }
    }
    return MlmSubUsageInfo(
      uploadBytes = upload,
      downloadBytes = download,
      totalBytes = total,
      expireEpochSec = expire,
      rawHeader = header,
    )
  }

  fun buildShareableUri(profile: MlmVpnProfile, engine: MlmEngineType): String {
    if (profile.rawUri.isNotBlank()) return profile.rawUri
    return buildDefaultUri(
      protocol = profile.protocol.ifBlank { engine.defaultProtocol },
      host = profile.host,
      port = profile.port.takeIf { it in 1..65535 } ?: engine.defaultPort,
      sni = profile.sni.ifBlank { profile.host },
      name = profile.name.ifBlank { "${engine.displayName}-${profile.host}" },
    )
  }

  private fun buildDefaultUri(
    protocol: String,
    host: String,
    port: Int,
    sni: String,
    name: String,
  ): String {
    val encodedName = URLEncoder.encode(name, StandardCharsets.UTF_8.name())
    val encodedSni = URLEncoder.encode(sni, StandardCharsets.UTF_8.name())
    return when (protocol.uppercase()) {
      "TROJAN" -> "trojan://mlm-studio@$host:$port?security=tls&sni=$encodedSni#$encodedName"
      "WIREGUARD" -> "wg://mlm-warp@$host:$port?mtu=1280#$encodedName"
      "MASQUE" -> "masque://mlm-aether@$host:$port?sni=$encodedSni&alpn=h3#$encodedName"
      else ->
        "vless://11111111-2222-4333-8444-555555555555@$host:$port?encryption=none&security=tls&type=ws&sni=$encodedSni&host=$encodedSni&path=%2Fws#$encodedName"
    }
  }

  fun buildCustomJsonConfig(
    profile: MlmVpnProfile,
    engine: MlmEngineType,
    splitMode: MlmSplitMode,
    customBypassDomains: List<String>,
  ): String {
    val root = JSONObject()
    root.put("engine", engine.code)
    root.put("engineTitle", engine.displayName)
    root.put("splitMode", splitMode.code)
    root.put("serverHost", profile.host)
    root.put("serverPort", profile.port)
    root.put("protocol", profile.protocol)
    root.put("sni", profile.sni.ifBlank { profile.host })
    root.put("rawUri", buildShareableUri(profile, engine))

    val bypassArr = JSONArray()
    customBypassDomains.forEach { if (it.isNotBlank()) bypassArr.put(it.trim()) }
    root.put("bypassIranDomains", bypassArr)

    val tlsObj = JSONObject()
    tlsObj.put("serverName", profile.sni.ifBlank { profile.host })
    tlsObj.put("fragmentEnabled", engine == MlmEngineType.FLUX_RACER || engine == MlmEngineType.MAE_ADAPTIVE)
    tlsObj.put("fragmentLength", "10-40")
    tlsObj.put("fragmentIntervalMs", "10-25")
    root.put("tlsTransport", tlsObj)

    return root.toString(2)
  }

  private fun decodeBase64Safe(raw: String): String? {
    return try {
      val cleaned = raw.trim().replace("\r", "").replace("\n", "")
      val flags = Base64.DEFAULT or Base64.NO_WRAP or Base64.URL_SAFE
      val bytes =
        try {
          Base64.decode(cleaned, Base64.DEFAULT)
        } catch (_: Exception) {
          Base64.decode(cleaned, flags)
        }
      val text = String(bytes, StandardCharsets.UTF_8)
      if (text.any { it.code in 0..8 }) null else text
    } catch (_: Exception) {
      null
    }
  }

  private fun parseQueryParams(query: String): Map<String, String> {
    if (query.isBlank()) return emptyMap()
    val out = linkedMapOf<String, String>()
    query.split("&").forEach { pair ->
      val idx = pair.indexOf('=')
      if (idx > 0) {
        val k = decodeUrl(pair.substring(0, idx))
        val v = decodeUrl(pair.substring(idx + 1))
        out[k.lowercase()] = v
      }
    }
    return out
  }

  private fun decodeUrl(s: String): String =
    try {
      URLDecoder.decode(s, StandardCharsets.UTF_8.name())
    } catch (_: Exception) {
      s
    }

  private fun inferRegionFromName(name: String): String {
    val upper = name.uppercase()
    return when {
      upper.contains("DE") || upper.contains("GERMANY") || upper.contains("FRANKFURT") -> "DE"
      upper.contains("NL") || upper.contains("NETHERLANDS") || upper.contains("AMSTERDAM") -> "NL"
      upper.contains("TR") || upper.contains("TURKEY") || upper.contains("ISTANBUL") -> "TR"
      upper.contains("US") || upper.contains("USA") -> "US"
      upper.contains("FIN") || upper.contains("HELSINKI") -> "FI"
      upper.contains("IR") || upper.contains("TEHRAN") -> "IR"
      else -> "GLOBAL"
    }
  }
}
