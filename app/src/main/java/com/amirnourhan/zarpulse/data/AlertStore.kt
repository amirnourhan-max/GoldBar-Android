package com.amirnourhan.zarpulse.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class PriceAlert(
    val id: String,
    val asset: String,
    val above: Boolean,
    val target: Long,
    val enabled: Boolean = true,
    val lastTriggeredAt: Long = 0L,
    val kind:String="TARGET",val percent:Double=2.0,val minutes:Int=5,val wasHit:Boolean=false
)

class AlertStore(context: Context) {
    private val prefs = context.getSharedPreferences("alerts", Context.MODE_PRIVATE)

    fun load(): List<PriceAlert> {
        val raw = prefs.getString("rules", "[]") ?: "[]"
        return runCatching {
            val a = JSONArray(raw)
            buildList {
                for (i in 0 until a.length()) {
                    val o = a.getJSONObject(i)
                    add(
                        PriceAlert(
                            id = o.optString("id", UUID.randomUUID().toString()),
                            asset = o.optString("asset", Assets.GOLD18),
                            above = o.optBoolean("above", true),
                            target = o.optLong("target"),
                            enabled = o.optBoolean("enabled", true),
                            lastTriggeredAt = o.optLong("lastTriggeredAt"),kind=o.optString("kind","TARGET"),percent=o.optDouble("percent",2.0),minutes=o.optInt("minutes",5),wasHit=o.optBoolean("wasHit")
                        )
                    )
                }
            }
        }.getOrElse { emptyList() }
    }

    fun save(list: List<PriceAlert>) {
        val a = JSONArray()
        list.forEach { r ->
            a.put(JSONObject().apply {
                put("id", r.id)
                put("asset", r.asset)
                put("above", r.above)
                put("target", r.target)
                put("enabled", r.enabled)
                put("lastTriggeredAt", r.lastTriggeredAt);put("kind",r.kind);put("percent",r.percent);put("minutes",r.minutes);put("wasHit",r.wasHit)
            })
        }
        prefs.edit().putString("rules", a.toString()).apply()
    }

    fun add(asset: String, above: Boolean, target: Long) {
        save(load() + PriceAlert(UUID.randomUUID().toString(), asset, above, target))
    }

    fun delete(id: String) = save(load().filterNot { it.id == id })

    fun update(rule: PriceAlert) {
        val list=load();save(if(list.any { it.id==rule.id }) list.map { if(it.id==rule.id) rule else it } else list+rule)
    }
}
