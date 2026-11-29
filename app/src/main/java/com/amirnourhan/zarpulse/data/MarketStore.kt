package com.amirnourhan.zarpulse.data

import android.content.Context

class MarketStore(private val context: Context) {
    private val prefs = context.getSharedPreferences("market_cache", Context.MODE_PRIVATE)
    private val settings = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    private val secrets=SecretStore(context)
    init { if(settings.contains("tala_api_key")) { secrets.put("tala_api_key",settings.getString("tala_api_key","").orEmpty());settings.edit().remove("tala_api_key").commit() } }
    var talaApiKey:String
        get()=secrets.get("tala_api_key")
        set(v) { secrets.put("tala_api_key",v.trim()) }
    val epoch:Long get()=prefs.getLong("epoch",0)
    fun clear() { val next=epoch+1;prefs.edit().clear().putLong("epoch",next).commit()
        val s=context.getSharedPreferences("source_settings",0);s.edit().apply { s.all.keys.filter { it.startsWith("health_") }.forEach { remove(it) } }.commit()
    }
    fun visible(s:SourceStore,now:Long=System.currentTimeMillis())=CachePolicy.visible(load(),s.activeIds(),s.showCached,s.maxCacheAgeMinutes.coerceIn(1,43200)*60000,now)

    fun save(snapshot: MarketSnapshot) {
        prefs.edit().apply {
            putQuote("abshodeh", snapshot.abshodeh); putQuote("gramTelegram", snapshot.gramTelegram)
            putQuote("coinCash", snapshot.coinCash); putQuote("coinHavaleh", snapshot.coinHavaleh)
            putQuote("gold18", snapshot.gold18); putQuote("usd", snapshot.usd); putQuote("eur", snapshot.eur)
            putQuote("ounce", snapshot.ounce); putQuote("usdt", snapshot.usdt)
            putStringSet("extra_assets",snapshot.extra.keys);snapshot.extra.forEach { (a,q)->putQuote(a,q) }
            putLong("updatedAt", snapshot.updatedAt); putBoolean("telegramOk", snapshot.telegramOk); putBoolean("talaOk", snapshot.talaOk)
        }.apply()
    }

    fun load(): MarketSnapshot = MarketSnapshot(
        abshodeh = getQuote("abshodeh", "آبشده"), gramTelegram = getQuote("gramTelegram", "گرم طلا"),
        coinCash = getQuote("coinCash", "سکه نقدی"), coinHavaleh = getQuote("coinHavaleh", "سکه حواله"),
        gold18 = getQuote("gold18", "طلای ۱۸ عیار"), usd = getQuote("usd", "دلار"),
        eur = getQuote("eur", "یورو"), ounce = getQuote("ounce", "اونس"), usdt = getQuote("usdt", "تتر"),
        updatedAt = prefs.getLong("updatedAt", 0L), telegramOk = prefs.getBoolean("telegramOk", false),
        talaOk = prefs.getBoolean("talaOk", false),extra=prefs.getStringSet("extra_assets",emptySet()).orEmpty().associateWith { getQuote(it,Assets.label(it)) }
    )

    private fun android.content.SharedPreferences.Editor.putQuote(prefix: String, q: Quote) {
        q.value?.let { putLong(prefix + "_value", it) } ?: remove(prefix + "_value")
        putString(prefix + "_unit", q.unit); putInt(prefix + "_direction", q.direction); putString(prefix + "_source", q.source)
        putLong(prefix+"_timestamp",q.timestamp);putString(prefix+"_change",q.changePercent?.toString());putBoolean(prefix+"_cached",q.cached);putStringSet(prefix+"_ids",q.sourceIds);putInt(prefix+"_decimals",q.decimals)
    }

    private fun getQuote(prefix: String, label: String): Quote {
        val has = prefs.contains(prefix + "_value")
        return Quote(label, if (has) prefs.getLong(prefix + "_value", 0L) * (if(prefix=="ounce"&&!prefs.contains(prefix+"_decimals")) 100 else 1) else null,
            prefs.getString(prefix + "_unit", "تومان").orEmpty(), prefs.getInt(prefix + "_direction", 0),
            prefs.getString(prefix + "_source", "").orEmpty(),prefs.getLong(prefix+"_timestamp",prefs.getLong("updatedAt",0)),
            prefs.getString(prefix+"_change",null)?.toDoubleOrNull(),prefs.getBoolean(prefix+"_cached",false),prefs.getStringSet(prefix+"_ids",emptySet()).orEmpty().toSet(),prefs.getInt(prefix+"_decimals",if(prefix=="ounce") 2 else 0))
    }
}
