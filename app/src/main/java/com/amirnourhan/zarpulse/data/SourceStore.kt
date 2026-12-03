package com.amirnourhan.zarpulse.data
import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class SourceStore(private val context:Context) {
 private val prefs=context.getSharedPreferences("source_settings",0)
 private val secrets=SecretStore(context)
 init {
  // Preserve legitimate stored values; quarantine unbound legacy HTML extraction.
  if(prefs.contains("custom_sources")) {
   secrets.put("sources",prefs.getString("custom_sources","[]").orEmpty())
   check(prefs.edit().remove("custom_sources").commit())
  }
  if(prefs.getInt("binding_migration",0)<1) {
   val old=loadManualSources();val unsafe=old.filter { it.adapter.isBlank()&&it.expectedLabel.isBlank()&&it.jsonPath.isBlank() }
   if(unsafe.isNotEmpty()) {
    val ids=unsafe.map { it.id }.toSet()
    secrets.put("sources",JSONArray().apply { old.forEach { put((if(it.id in ids) it.copy(needsReview=true,enabled=false) else it).json()) } }.toString())
    val market=MarketStore(context);var snapshot=market.load()
    (Assets.all+snapshot.extra.keys).forEach { a->if(snapshot.quoteFor(a).sourceIds.any { it in ids }) snapshot=snapshot.withQuote(a,Quote(Assets.label(a),unit=Assets.unit(a),decimals=Assets.decimals(a))) }
    market.save(snapshot)
    prefs.edit().apply { ids.forEach { remove("health_$it") } }.commit()
   }
   prefs.edit().putInt("binding_migration",1).commit()
  }
 }
 var justEnabled:Boolean
  get()=prefs.getBoolean("just_enabled",false)
  set(v) { prefs.edit().putBoolean("just_enabled",v).commit(); invalidate(setOf("JUST"),recheck=false) }
 var justUrl:String
  get()=prefs.getString("just_url","https://t.me/s/abshdh").orEmpty()
  set(v) { prefs.edit().putString("just_url",v).commit(); invalidate(setOf("JUST"),recheck=true) }
 var talaEnabled:Boolean
  get()=prefs.getBoolean("tala_enabled",false)
  set(v) { prefs.edit().putBoolean("tala_enabled",v).commit(); invalidate(setOf("TALA"),recheck=false) }
 var talaUrl:String
  get()=prefs.getString("tala_url","https://api.tala.ir/v1/rates/gold18,usd,eur").orEmpty()
  set(v) { prefs.edit().putString("tala_url",v).commit(); invalidate(setOf("TALA"),recheck=true) }
 var aggregationMethod:String
  get()=prefs.getString("aggregation_method","SMART").orEmpty()
  set(v) { prefs.edit().putString("aggregation_method",v).commit(); invalidate() }
 var outlierEnabled:Boolean
  get()=prefs.getBoolean("outlier_enabled",true)
  set(v) { prefs.edit().putBoolean("outlier_enabled",v).commit(); invalidate() }
 var outlierPercent:Double
  get()=prefs.getString("outlier_percent","2.5")?.toDoubleOrNull() ?: 2.5
  set(v) { prefs.edit().putString("outlier_percent",v.toString()).commit(); invalidate() }
 var fallbackSource:String
  get()=prefs.getString("fallback_source","").orEmpty()
  set(v) { prefs.edit().putString("fallback_source",v).commit(); invalidate() }
 var refreshMode:String
  get()=prefs.getString("refresh_mode","MANUAL").orEmpty()
  set(v) { prefs.edit().putString("refresh_mode",v).commit() }
 var refreshSeconds:Long
  get()=prefs.getLong("refresh_seconds",60L)
  set(v) { prefs.edit().putLong("refresh_seconds",v).commit() }
 var showCached:Boolean
  get()=prefs.getBoolean("show_cached",false)
  set(v) { prefs.edit().putBoolean("show_cached",v).commit() }
 var maxCacheAgeMinutes:Long
  get()=prefs.getLong("max_cache_minutes",1440L)
  set(v) { prefs.edit().putLong("max_cache_minutes",v).commit() }
 var livePaused:Boolean
  get()=prefs.getBoolean("live_paused",false)
  set(v) { prefs.edit().putBoolean("live_paused",v).commit() }
 var refreshError:String
  get()=prefs.getString("refresh_error","").orEmpty()
  set(v) { prefs.edit().putString("refresh_error",v).commit() }
 var lastRefreshAt:Long
  get()=prefs.getLong("last_refresh_at",0)
  set(v) { prefs.edit().putLong("last_refresh_at",v).apply() }
 val configRevision:Long get()=prefs.getLong("revision",0)
 fun invalidate(ids:Set<String> = emptySet(),recheck:Boolean=false,assets:Set<String> = emptySet()) {
  prefs.edit().apply { putLong("revision",configRevision+1)
   if(recheck) prefs.all.keys.filter { key->ids.any { key=="health_$it"||key.startsWith("health_$it:") } }.forEach { remove(it) }
  }.commit()
  val store=MarketStore(context);var snapshot=store.load()
  (Assets.all+snapshot.extra.keys).forEach { a->val q=snapshot.quoteFor(a)
   if(ids.isEmpty()||q.sourceIds.any { it in ids }||a in assets||a==Assets.GRAM&&Assets.GOLD18 in assets) snapshot=snapshot.withQuote(a,q.copy(cached=true))
  };store.save(snapshot)
  MarketProjection.rebuild(context,this)
 }
 private fun updateBindings(before:List<SourceConfig>,after:List<SourceConfig>) {
  val previous=before.associateBy { it.id };val next=after.associateBy { it.id }
  fun extraction(c:SourceConfig)=c.copy(name="",enabled=true,includeInAverage=true,weight=1.0,priority=10)
  val changed=(previous.keys+next.keys).filter { previous[it]!=next[it] }.toSet()
  val recheck=changed.filter { id->previous[id]!=null&&next[id]!=null&&extraction(previous.getValue(id))!=extraction(next.getValue(id)) }.toSet()
  if(recheck.isNotEmpty()) invalidate(recheck,recheck=true)
  if(changed.isNotEmpty()) invalidate(changed,assets=(before+after).filter { it.id in changed }.map { it.asset }.toSet())
 }
 fun loadManualSources():List<SourceConfig> {
  val raw=secrets.get("sources").ifBlank { "[]" };val a=JSONArray(raw)
  return (0 until a.length()).map { SourceConfig.from(a.getJSONObject(it)) }
 }
 fun loadSites():List<SiteSource> { val a=JSONArray(secrets.get("sites").ifBlank { "[]" });return (0 until a.length()).map { SiteSource.from(a.getJSONObject(it)) } }
 fun saveSite(site:SiteSource) { val before=loadSources();val old=loadSites();val all=if(old.any { it.id==site.id }) old.map { if(it.id==site.id) site else it } else old+site;secrets.put("sites",JSONArray().apply { all.forEach { put(it.json()) } }.toString());updateBindings(before,loadSources()) }
 fun deleteSite(id:String) { val before=loadSources();secrets.put("sites",JSONArray().apply { loadSites().filterNot { it.id==id }.forEach { put(it.json()) } }.toString());updateBindings(before,loadSources()) }
 fun loadSources():List<SourceConfig> = loadManualSources()+loadSites().flatMap { it.sources() }
 fun saveSources(list:List<SourceConfig>) { val before=loadSources();secrets.put("sources",JSONArray().apply { list.forEach { put(it.json()) } }.toString());updateBindings(before,loadSources()) }
 fun upsert(s:SourceConfig) { val list=loadManualSources();saveSources(if(list.any { it.id==s.id }) list.map { if(it.id==s.id) s else it } else list+s) }
 fun delete(id:String) { saveSources(loadManualSources().filterNot { it.id==id });prefs.edit().remove("health_$id").commit() }
 fun hasAnyActiveSource()=justEnabled || talaEnabled || loadSources().any { it.enabled&&!it.needsReview }
 fun activeIds():Set<String> = buildSet { if(justEnabled) add("JUST");if(talaEnabled) add("TALA");addAll(loadSources().filter { it.enabled&&!it.needsReview }.map { it.id }) }
 fun health(id:String):SourceHealth {
  val o=JSONObject(prefs.getString("health_$id","{}").orEmpty())
  return SourceHealth(o.optBoolean("ok"),if(o.has("lastValue")&&!o.isNull("lastValue")) o.getLong("lastValue") else null,o.optLong("latencyMs"),o.optLong("checkedAt"),o.optString("error"),o.optInt("httpStatus"),o.optLong("lastSuccessAt"))
 }
 fun saveHealth(id:String,h:SourceHealth) { prefs.edit().putString("health_$id",JSONObject().apply {
  put("ok",h.ok);put("lastValue",h.lastValue);put("latencyMs",h.latencyMs);put("checkedAt",h.checkedAt);put("error",h.error);put("httpStatus",h.httpStatus);put("lastSuccessAt",h.lastSuccessAt)
 }.toString()).commit() }
 fun widgetOptions()=WidgetOptions.fromJson(prefs.getString("widget_options",null))
 fun saveWidgetOptions(o:WidgetOptions) { prefs.edit().putString("widget_options",o.toJson()).commit() }
 companion object { fun newSource()=SourceConfig(UUID.randomUUID().toString(),"منبع جدید",Assets.GOLD18,"",regex="") }
}
