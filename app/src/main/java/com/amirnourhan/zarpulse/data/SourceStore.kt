package com.amirnourhan.zarpulse.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class SourceStore(private val context: Context) {
    private val prefs = context.getSharedPreferences("source_settings", Context.MODE_PRIVATE)

    init { migrateLegacyDefaults() }

    private fun migrateLegacyDefaults() {
        val version = prefs.getInt("config_version", 1)
        if (version < 2) {
            prefs.edit()
                .putBoolean("just_enabled", false)
                .putBoolean("tala_enabled", false)
                .putInt("config_version", 2)
                .apply()
            MarketStore(context).clear()
        }
    }

    var justEnabled: Boolean
        get() = prefs.getBoolean("just_enabled", false)
        set(value) { prefs.edit().putBoolean("just_enabled", value).apply() }

    var justUrl: String
        get() = prefs.getString("just_url", "https://t.me/s/abshdh") ?: "https://t.me/s/abshdh"
        set(value) { prefs.edit().putString("just_url", value.trim()).apply() }

    var talaEnabled: Boolean
        get() = prefs.getBoolean("tala_enabled", false)
        set(value) { prefs.edit().putBoolean("tala_enabled", value).apply() }

    var talaUrl: String
        get() = prefs.getString("tala_url", "https://api.tala.ir/v1/rates/gold18,usd,eur")
            ?: "https://api.tala.ir/v1/rates/gold18,usd,eur"
        set(value) { prefs.edit().putString("tala_url", value.trim()).apply() }

    var aggregationMethod: String
        get() = prefs.getString("aggregation_method", "SMART") ?: "SMART"
        set(value) { prefs.edit().putString("aggregation_method", value).apply() }

    var outlierPercent: Double
        get() = prefs.getString("outlier_percent", "2.5")?.toDoubleOrNull() ?: 2.5
        set(value) { prefs.edit().putString("outlier_percent", value.coerceIn(0.1, 50.0).toString()).apply() }

    var refreshMode: String
        get() = prefs.getString("refresh_mode", "MANUAL") ?: "MANUAL"
        set(value) { prefs.edit().putString("refresh_mode", value).apply() }

    var refreshSeconds: Long
        get() = prefs.getLong("refresh_seconds", 60L).coerceIn(5L, 86400L)
        set(value) { prefs.edit().putLong("refresh_seconds", value.coerceIn(5L, 86400L)).apply() }

    var widgetAssets: List<String>
        get() = prefs.getString("widget_assets", null)
            ?.split(",")?.filter { it in Assets.all }?.take(4)?.takeIf { it.isNotEmpty() }
            ?: listOf(Assets.ABSHODEH, Assets.GOLD18, Assets.USD, Assets.COIN_CASH)
        set(value) { prefs.edit().putString("widget_assets", value.filter { it in Assets.all }.distinct().take(4).joinToString(",")).apply() }

    var widgetTheme: String
        get() = prefs.getString("widget_theme", "AMOLED") ?: "AMOLED"
        set(value) { prefs.edit().putString("widget_theme", value).apply() }

    var widgetAccent: String
        get() = prefs.getString("widget_accent", "GOLD") ?: "GOLD"
        set(value) { prefs.edit().putString("widget_accent", value).apply() }

    var widgetRadius: Int
        get() = prefs.getInt("widget_radius", 24).coerceIn(0, 40)
        set(value) { prefs.edit().putInt("widget_radius", value.coerceIn(0, 40)).apply() }

    var widgetOpacity: Int
        get() = prefs.getInt("widget_opacity", 96).coerceIn(30, 100)
        set(value) { prefs.edit().putInt("widget_opacity", value.coerceIn(30, 100)).apply() }

    var widgetFontSize: Int
        get() = prefs.getInt("widget_font_size", 16).coerceIn(11, 24)
        set(value) { prefs.edit().putInt("widget_font_size", value.coerceIn(11, 24)).apply() }

    var widgetShowSource: Boolean
        get() = prefs.getBoolean("widget_show_source", true)
        set(value) { prefs.edit().putBoolean("widget_show_source", value).apply() }

    var widgetShowTime: Boolean
        get() = prefs.getBoolean("widget_show_time", true)
        set(value) { prefs.edit().putBoolean("widget_show_time", value).apply() }

    var widgetShowTrend: Boolean
        get() = prefs.getBoolean("widget_show_trend", true)
        set(value) { prefs.edit().putBoolean("widget_show_trend", value).apply() }

    fun hasAnyActiveSource(): Boolean =
        justEnabled || (talaEnabled && MarketStore(context).talaApiKey.isNotBlank()) || loadSources().any { it.enabled }

    fun loadSources(): List<SourceConfig> {
        val raw = prefs.getString("custom_sources", "[]") ?: "[]"
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val o = array.getJSONObject(i)
                    add(SourceConfig(
                        id = o.optString("id", UUID.randomUUID().toString()),
                        name = o.optString("name", "منبع"),
                        asset = o.optString("asset", Assets.GOLD18),
                        url = o.optString("url"),
                        regex = o.optString("regex"),
                        enabled = o.optBoolean("enabled", true),
                        includeInAverage = o.optBoolean("includeInAverage", true),
                        weight = o.optDouble("weight", 1.0),
                        multiplier = o.optDouble("multiplier", 1.0),
                        useLogin = o.optBoolean("useLogin", false),
                        username = o.optString("username"),
                        password = o.optString("password"),
                        apiKey = o.optString("apiKey"),
                        apiHeader = o.optString("apiHeader", "x-api-key"),
                        useSmsOtp = o.optBoolean("useSmsOtp", false),
                        otpCode = o.optString("otpCode"),
                        otpHeader = o.optString("otpHeader", "X-OTP-Code")
                    ))
                }
            }
        }.getOrElse { emptyList() }
    }

    fun saveSources(sources: List<SourceConfig>) {
        val array = JSONArray()
        sources.forEach { s ->
            array.put(JSONObject().apply {
                put("id", s.id); put("name", s.name); put("asset", s.asset); put("url", s.url); put("regex", s.regex)
                put("enabled", s.enabled); put("includeInAverage", s.includeInAverage); put("weight", s.weight)
                put("multiplier", s.multiplier); put("useLogin", s.useLogin); put("username", s.username)
                put("password", s.password); put("apiKey", s.apiKey); put("apiHeader", s.apiHeader)
                put("useSmsOtp", s.useSmsOtp); put("otpCode", s.otpCode); put("otpHeader", s.otpHeader)
            })
        }
        prefs.edit().putString("custom_sources", array.toString()).apply()
    }

    fun upsert(source: SourceConfig) {
        val list = loadSources().toMutableList()
        val index = list.indexOfFirst { it.id == source.id }
        if (index >= 0) list[index] = source else list.add(source)
        saveSources(list)
    }

    fun delete(id: String) {
        saveSources(loadSources().filterNot { it.id == id })
        prefs.edit().remove("health_" + id).apply()
    }

    fun health(id: String): SourceHealth {
        val raw = prefs.getString("health_" + id, null) ?: return SourceHealth()
        return runCatching {
            val o = JSONObject(raw)
            SourceHealth(
                ok = o.optBoolean("ok"),
                lastValue = if (o.has("lastValue") && !o.isNull("lastValue")) o.optLong("lastValue") else null,
                latencyMs = o.optLong("latencyMs"),
                checkedAt = o.optLong("checkedAt"),
                error = o.optString("error")
            )
        }.getOrDefault(SourceHealth())
    }

    fun saveHealth(id: String, health: SourceHealth) {
        val o = JSONObject().apply {
            put("ok", health.ok); if (health.lastValue != null) put("lastValue", health.lastValue) else put("lastValue", JSONObject.NULL)
            put("latencyMs", health.latencyMs); put("checkedAt", health.checkedAt); put("error", health.error)
        }
        prefs.edit().putString("health_" + id, o.toString()).apply()
    }

    companion object {
        fun newSource(): SourceConfig = SourceConfig(
            id = UUID.randomUUID().toString(), name = "منبع جدید", asset = Assets.GOLD18,
            url = "", regex = "([0-9۰-۹٠-٩,٬]+)"
        )
    }
}
