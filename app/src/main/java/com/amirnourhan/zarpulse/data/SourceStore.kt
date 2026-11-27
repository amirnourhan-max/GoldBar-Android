package com.amirnourhan.zarpulse.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class SourceStore(context: Context) {
    private val prefs = context.getSharedPreferences("source_settings", Context.MODE_PRIVATE)

    var justEnabled: Boolean
        get() = prefs.getBoolean("just_enabled", true)
        set(value) { prefs.edit().putBoolean("just_enabled", value).apply() }

    var justUrl: String
        get() = prefs.getString("just_url", "https://t.me/s/abshdh") ?: "https://t.me/s/abshdh"
        set(value) { prefs.edit().putString("just_url", value.trim()).apply() }

    var talaEnabled: Boolean
        get() = prefs.getBoolean("tala_enabled", true)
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

    var refreshMinutes: Long
        get() = prefs.getLong("refresh_minutes", 15L).coerceAtLeast(15L)
        set(value) { prefs.edit().putLong("refresh_minutes", value.coerceAtLeast(15L)).apply() }

    var widgetAssets: List<String>
        get() = prefs.getString("widget_assets", null)
            ?.split(",")
            ?.filter { it in Assets.all }
            ?.take(4)
            ?.takeIf { it.isNotEmpty() }
            ?: listOf(Assets.ABSHODEH, Assets.GRAM, Assets.COIN_CASH, Assets.USD)
        set(value) {
            val clean = value.filter { it in Assets.all }.distinct().take(4)
            prefs.edit().putString("widget_assets", clean.joinToString(",")).apply()
        }

    fun loadSources(): List<SourceConfig> {
        val raw = prefs.getString("custom_sources", "[]") ?: "[]"
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val o = array.getJSONObject(i)
                    add(
                        SourceConfig(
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
                        )
                    )
                }
            }
        }.getOrElse { emptyList() }
    }

    fun saveSources(sources: List<SourceConfig>) {
        val array = JSONArray()
        sources.forEach { s ->
            array.put(JSONObject().apply {
                put("id", s.id)
                put("name", s.name)
                put("asset", s.asset)
                put("url", s.url)
                put("regex", s.regex)
                put("enabled", s.enabled)
                put("includeInAverage", s.includeInAverage)
                put("weight", s.weight)
                put("multiplier", s.multiplier)
                put("useLogin", s.useLogin)
                put("username", s.username)
                put("password", s.password)
                put("apiKey", s.apiKey)
                put("apiHeader", s.apiHeader)
                put("useSmsOtp", s.useSmsOtp)
                put("otpCode", s.otpCode)
                put("otpHeader", s.otpHeader)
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
            put("ok", health.ok)
            if (health.lastValue != null) put("lastValue", health.lastValue) else put("lastValue", JSONObject.NULL)
            put("latencyMs", health.latencyMs)
            put("checkedAt", health.checkedAt)
            put("error", health.error)
        }
        prefs.edit().putString("health_" + id, o.toString()).apply()
    }

    companion object {
        fun newSource(): SourceConfig = SourceConfig(
            id = UUID.randomUUID().toString(),
            name = "منبع جدید",
            asset = Assets.GOLD18,
            url = "",
            regex = "([0-9۰-۹٠-٩,٬]+)"
        )
    }
}
