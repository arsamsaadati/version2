package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.AppThemePreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONObject

private val Context.prefsDataStore by preferencesDataStore(name = "mozaik_kar_prefs")

data class CachedLiveRate(
  val liraRateToman: Long = 2_400L,
  val tgjuTryToman: Long = 0L,
  val alanchandTryToman: Long = 0L,
  val usdRateToman: Long = 0L,
  val gold18Toman: Long = 0L,
  val updatedAtMillis: Long = 0L,
  val sourceLabel: String = "",
)

class LocalPrefsStore(private val context: Context) {
  private val keyLanguage = stringPreferencesKey("language_code")
  private val keyThemeId = stringPreferencesKey("selected_theme_id")
  private val keyBiometricEnabled = booleanPreferencesKey("biometric_enabled")
  private val keyRateSourceMode = stringPreferencesKey("rate_source_mode")
  private val keyCachedRateToman = longPreferencesKey("cached_rate_toman")
  private val keyCachedTgjuTryToman = longPreferencesKey("cached_tgju_try_toman")
  private val keyCachedAlanchandTryToman = longPreferencesKey("cached_alanchand_try_toman")
  private val keyCachedUsdToman = longPreferencesKey("cached_usd_toman")
  private val keyCachedGold18Toman = longPreferencesKey("cached_gold18_toman")
  private val keyCachedRateUpdatedMs = longPreferencesKey("cached_rate_updated_ms")
  private val keyCachedRateSource = stringPreferencesKey("cached_rate_source")
  private val keyLastOfflineArchiveMs = longPreferencesKey("last_offline_archive_ms")
  private val keyCategoryBudgetsJson = stringPreferencesKey("personal_category_budgets_json")

  // Always-Running & Top Connection Status Display
  private val keyAlwaysRunInBackground = booleanPreferencesKey("always_run_in_background")
  private val keyHideWifiAs4GPlus = booleanPreferencesKey("hide_wifi_as_4g_plus")
  private val keyGlobalOverlay4GPlus = booleanPreferencesKey("global_overlay_4g_plus")
  private val keyOverlayPosX = intPreferencesKey("global_overlay_pos_x")
  private val keyOverlayPosY = intPreferencesKey("global_overlay_pos_y")

  // Standalone AI Studio Preferences
  private val keyAiOfflineOnlyMode = booleanPreferencesKey("ai_offline_only_mode")
  private val keyAiCustomSystemRule = stringPreferencesKey("ai_custom_system_rule")
  private val keyAiCreativityLevel = stringPreferencesKey("ai_creativity_level")

  // MLM VPN Suite Preferences
  private val keyVpnActiveEngine = stringPreferencesKey("mlm_vpn_active_engine")
  private val keyVpnSubscriptionUrl = stringPreferencesKey("mlm_vpn_subscription_url")
  private val keyVpnStudioEndpoint = stringPreferencesKey("mlm_vpn_studio_endpoint")
  private val keyVpnStudioToken = stringPreferencesKey("mlm_vpn_studio_token")
  private val keyVpnSelectedProfileId = stringPreferencesKey("mlm_vpn_selected_profile_id")
  private val keyVpnSplitMode = stringPreferencesKey("mlm_vpn_split_mode")
  private val keyVpnCustomBypassDomains = stringPreferencesKey("mlm_vpn_custom_bypass_domains")

  val languageCodeFlow: Flow<String> =
    context.prefsDataStore.data.map { prefs -> prefs[keyLanguage] ?: "fa" }

  val selectedThemeIdFlow: Flow<String> =
    context.prefsDataStore.data.map { prefs ->
      prefs[keyThemeId] ?: AppThemePreset.SLATE_TERRACOTTA.id
    }

  val biometricEnabledFlow: Flow<Boolean> =
    context.prefsDataStore.data.map { prefs -> prefs[keyBiometricEnabled] ?: true }

  val rateSourceModeFlow: Flow<String> =
    context.prefsDataStore.data.map { prefs ->
      prefs[keyRateSourceMode] ?: RateSourcePreference.BOTH.code
    }

  val cachedLiveRateFlow: Flow<CachedLiveRate> =
    context.prefsDataStore.data.map { prefs ->
      CachedLiveRate(
        liraRateToman = prefs[keyCachedRateToman] ?: 2_400L,
        tgjuTryToman = prefs[keyCachedTgjuTryToman] ?: 0L,
        alanchandTryToman = prefs[keyCachedAlanchandTryToman] ?: 0L,
        usdRateToman = prefs[keyCachedUsdToman] ?: 0L,
        gold18Toman = prefs[keyCachedGold18Toman] ?: 0L,
        updatedAtMillis = prefs[keyCachedRateUpdatedMs] ?: 0L,
        sourceLabel = prefs[keyCachedRateSource] ?: "",
      )
    }

  val lastOfflineArchiveMsFlow: Flow<Long> =
    context.prefsDataStore.data.map { prefs -> prefs[keyLastOfflineArchiveMs] ?: 0L }

  val categoryBudgetsFlow: Flow<Map<String, Long>> =
    context.prefsDataStore.data.map { prefs ->
      parseBudgetsJson(prefs[keyCategoryBudgetsJson].orEmpty())
    }

  val alwaysRunInBackgroundFlow: Flow<Boolean> =
    context.prefsDataStore.data.map { prefs -> prefs[keyAlwaysRunInBackground] ?: true }

  val hideWifiAs4GPlusFlow: Flow<Boolean> =
    context.prefsDataStore.data.map { prefs -> prefs[keyHideWifiAs4GPlus] ?: false }

  val globalOverlay4GPlusFlow: Flow<Boolean> =
    context.prefsDataStore.data.map { prefs -> prefs[keyGlobalOverlay4GPlus] ?: true }

  val overlayPositionFlow: Flow<Pair<Int, Int>> =
    context.prefsDataStore.data.map { prefs ->
      (prefs[keyOverlayPosX] ?: -1) to (prefs[keyOverlayPosY] ?: -1)
    }

  val aiOfflineOnlyModeFlow: Flow<Boolean> =
    context.prefsDataStore.data.map { prefs -> prefs[keyAiOfflineOnlyMode] ?: false }

  val aiCustomSystemRuleFlow: Flow<String> =
    context.prefsDataStore.data.map { prefs -> prefs[keyAiCustomSystemRule] ?: "" }

  val aiCreativityLevelFlow: Flow<String> =
    context.prefsDataStore.data.map { prefs -> prefs[keyAiCreativityLevel] ?: "BALANCED" }

  val vpnActiveEngineFlow: Flow<String> =
    context.prefsDataStore.data.map { prefs -> prefs[keyVpnActiveEngine] ?: "MAE_ADAPTIVE" }

  val vpnSubscriptionUrlFlow: Flow<String> =
    context.prefsDataStore.data.map { prefs -> prefs[keyVpnSubscriptionUrl] ?: "" }

  val vpnStudioEndpointFlow: Flow<String> =
    context.prefsDataStore.data.map { prefs -> prefs[keyVpnStudioEndpoint] ?: "" }

  val vpnStudioTokenFlow: Flow<String> =
    context.prefsDataStore.data.map { prefs -> prefs[keyVpnStudioToken] ?: "" }

  val vpnSelectedProfileIdFlow: Flow<String> =
    context.prefsDataStore.data.map { prefs -> prefs[keyVpnSelectedProfileId] ?: "" }

  val vpnSplitModeFlow: Flow<String> =
    context.prefsDataStore.data.map { prefs -> prefs[keyVpnSplitMode] ?: "AUTO_GEO" }

  val vpnCustomBypassDomainsFlow: Flow<String> =
    context.prefsDataStore.data.map { prefs ->
      prefs[keyVpnCustomBypassDomains] ?: "tgju.org,alanchand.com,app.kafineteiran.com"
    }

  suspend fun setLanguageCode(code: String) {
    context.prefsDataStore.edit { prefs -> prefs[keyLanguage] = code }
  }

  suspend fun setSelectedThemeId(themeId: String) {
    context.prefsDataStore.edit { prefs -> prefs[keyThemeId] = themeId }
  }

  suspend fun setBiometricEnabled(enabled: Boolean) {
    context.prefsDataStore.edit { prefs -> prefs[keyBiometricEnabled] = enabled }
  }

  suspend fun setRateSourceMode(modeCode: String) {
    context.prefsDataStore.edit { prefs -> prefs[keyRateSourceMode] = modeCode }
  }

  suspend fun saveCachedLiveRate(rate: CachedLiveRate) {
    context.prefsDataStore.edit { prefs ->
      prefs[keyCachedRateToman] = rate.liraRateToman
      prefs[keyCachedTgjuTryToman] = rate.tgjuTryToman
      prefs[keyCachedAlanchandTryToman] = rate.alanchandTryToman
      prefs[keyCachedUsdToman] = rate.usdRateToman
      prefs[keyCachedGold18Toman] = rate.gold18Toman
      prefs[keyCachedRateUpdatedMs] = rate.updatedAtMillis
      prefs[keyCachedRateSource] = rate.sourceLabel
    }
  }

  suspend fun setLastOfflineArchiveMs(millis: Long) {
    context.prefsDataStore.edit { prefs -> prefs[keyLastOfflineArchiveMs] = millis }
  }

  suspend fun setAlwaysRunInBackground(enabled: Boolean) {
    context.prefsDataStore.edit { prefs -> prefs[keyAlwaysRunInBackground] = enabled }
  }

  suspend fun setHideWifiAs4GPlus(enabled: Boolean) {
    context.prefsDataStore.edit { prefs -> prefs[keyHideWifiAs4GPlus] = enabled }
  }

  suspend fun setGlobalOverlay4GPlus(enabled: Boolean) {
    context.prefsDataStore.edit { prefs -> prefs[keyGlobalOverlay4GPlus] = enabled }
  }

  suspend fun saveOverlayPosition(x: Int, y: Int) {
    context.prefsDataStore.edit { prefs ->
      prefs[keyOverlayPosX] = x
      prefs[keyOverlayPosY] = y
    }
  }

  suspend fun setAiOfflineOnlyMode(enabled: Boolean) {
    context.prefsDataStore.edit { prefs -> prefs[keyAiOfflineOnlyMode] = enabled }
  }

  suspend fun setAiCustomSystemRule(rule: String) {
    context.prefsDataStore.edit { prefs -> prefs[keyAiCustomSystemRule] = rule.take(1_200) }
  }

  suspend fun setAiCreativityLevel(level: String) {
    context.prefsDataStore.edit { prefs -> prefs[keyAiCreativityLevel] = level }
  }

  suspend fun setVpnActiveEngine(engineCode: String) {
    context.prefsDataStore.edit { prefs -> prefs[keyVpnActiveEngine] = engineCode }
  }

  suspend fun setVpnSubscriptionUrl(url: String) {
    context.prefsDataStore.edit { prefs -> prefs[keyVpnSubscriptionUrl] = url.trim().take(500) }
  }

  suspend fun setVpnStudioEndpoint(url: String) {
    context.prefsDataStore.edit { prefs -> prefs[keyVpnStudioEndpoint] = url.trim().take(500) }
  }

  suspend fun setVpnStudioToken(token: String) {
    context.prefsDataStore.edit { prefs -> prefs[keyVpnStudioToken] = token.trim().take(300) }
  }

  suspend fun setVpnSelectedProfileId(profileId: String) {
    context.prefsDataStore.edit { prefs -> prefs[keyVpnSelectedProfileId] = profileId }
  }

  suspend fun setVpnSplitMode(splitMode: String) {
    context.prefsDataStore.edit { prefs -> prefs[keyVpnSplitMode] = splitMode }
  }

  suspend fun setVpnCustomBypassDomains(domains: String) {
    context.prefsDataStore.edit { prefs -> prefs[keyVpnCustomBypassDomains] = domains.take(1_000) }
  }

  suspend fun saveCategoryBudgets(budgets: Map<String, Long>) {
    val obj = JSONObject()
    budgets.forEach { (k, v) ->
      if (k.isNotBlank() && v > 0L) obj.put(k, v)
    }
    context.prefsDataStore.edit { prefs ->
      prefs[keyCategoryBudgetsJson] = obj.toString()
    }
  }

  private fun parseBudgetsJson(raw: String): Map<String, Long> {
    if (raw.isBlank()) return emptyMap()
    return try {
      val obj = JSONObject(raw)
      val out = linkedMapOf<String, Long>()
      val keys = obj.keys()
      while (keys.hasNext()) {
        val key = keys.next()
        val cap = obj.optLong(key, 0L)
        if (cap > 0L) out[key] = cap
      }
      out
    } catch (_: Exception) {
      emptyMap()
    }
  }
}
