package com.amirnourhan.zarpulse.data
import android.content.Context
import com.amirnourhan.zarpulse.widget.MarketWidget
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
class MarketRepository(private val context:Context) {
 companion object { private val mutex=Mutex() }
 suspend fun refresh():MarketSnapshot=mutex.withLock { withContext(Dispatchers.IO) {
  val s=SourceStore(context);val store=MarketStore(context)
  if(!s.hasAnyActiveSource()) { MarketWidget.updateAll(context);return@withContext store.visible(s) }
  val previous=store.load();val revision=s.configRevision;val epoch=store.epoch;val now=System.currentTimeMillis();s.lastRefreshAt=now
  val assets=(Assets.all+s.loadSources().map { it.asset }).distinct()
  val samples=assets.associateWith { mutableListOf<SourceSample>() };val direct=assets.associateWith { mutableListOf<SourceSample>() }
  fun add(a:String,q:Quote?,name:String,id:String) { q?.value?.takeIf { it>0 }?.let { samples.getValue(a).add(SourceSample(it,name,id=id));s.saveHealth("$id:$a",SourceHealth(true,it,0,now,"",200,now)) } }
  val tester=SourceTester(context)
  if(s.justEnabled) tester.measure("JUST") { val t=TelegramPublicSource().fetch(s.justUrl);add(Assets.ABSHODEH,t.abshodeh,"JUST","JUST");add(Assets.GRAM,t.gram,"JUST","JUST");add(Assets.GOLD18,t.gram,"JUST","JUST");add(Assets.COIN_CASH,t.coinCash,"JUST","JUST");add(Assets.COIN_HAVALEH,t.coinHavaleh,"JUST","JUST");(t.abshodeh?.value ?: t.gram?.value ?: t.coinCash?.value ?: 0) to 200 }
  if(s.talaEnabled) tester.measure("TALA") { val t=TalaApiSource().fetch(store.talaApiKey,s.talaUrl);add(Assets.GOLD18,t.gold18,"Tala.ir","TALA");add(Assets.USD,t.usd,"Tala.ir","TALA");add(Assets.EUR,t.eur,"Tala.ir","TALA");(t.gold18?.value ?: t.usd?.value ?: error("بدون قیمت")) to 200 }
  val pageResponses=mutableMapOf<String,Result<SourceHttp.Response>>()
  s.loadSources().filter { it.enabled&&!it.needsReview }.forEach { cfg->
   val h=if(cfg.siteId.isBlank()) tester.test(cfg) else tester.measure(cfg.id) {
    val page=pageResponses.getOrPut(cfg.url) { runCatching { SourceHttp.get(cfg.url) } }.getOrThrow()
    PriceExtraction.extract(page.body,cfg) to page.status
   };if(h.ok&&h.lastValue!=null) (if(cfg.includeInAverage) samples else direct).getValue(cfg.asset).add(SourceSample(h.lastValue,cfg.name,cfg.weight,cfg.priority,cfg.id)) }
  // Both cards explicitly represent one gram of 750 gold; reuse the same samples.
  samples.getValue(Assets.GOLD18).forEach { q->if(samples.getValue(Assets.GRAM).none { it.id==q.id }) samples.getValue(Assets.GRAM).add(q) }
  direct.getValue(Assets.GOLD18).forEach { q->if(direct.getValue(Assets.GRAM).none { it.id==q.id }) direct.getValue(Assets.GRAM).add(q) }
  if(epoch!=store.epoch) { store.clear();return@withContext store.visible(s) }
  if(revision!=s.configRevision) return@withContext store.visible(s)
  var result=previous;var fresh=false
  PriceHistoryDb(context).use { db->assets.forEach { a->
   val old=previous.quoteFor(a);val v=MarketSelection.select(samples.getValue(a),direct.getValue(a),s.aggregationMethod,s.outlierPercent,s.outlierEnabled,s.fallbackSource)
   val q=if(v==null) old.copy(cached=true) else { fresh=true;Quote(Assets.label(a),v.value,Assets.unit(a),old.value?.let { v.value.compareTo(it) } ?: 0,v.sourceLabel,now,old.value?.takeIf { it>0 }?.let { (v.value-it)*100.0/it },false,v.ids,Assets.decimals(a)) }
   result=result.withQuote(a,q);if(v!=null) db.record(a,q,now);samples.getValue(a).forEach { db.recordSource(a,it,now) }
  };db.prune() }
  result=result.copy(updatedAt=if(fresh) now else previous.updatedAt,telegramOk=s.justEnabled&&s.health("JUST").ok,talaOk=s.talaEnabled&&s.health("TALA").ok)
  val failures=s.loadSources().filter { it.enabled&&!it.needsReview }.map { s.health(it.id) }.filter { !it.ok }
  if(!s.livePaused) s.refreshError=when { failures.isNotEmpty()->"${failures.size} قیمت دریافت نشد: ${failures.first().error}";!fresh->"دریافت قیمت معتبر انجام نشد؛ اتصال و منابع را بررسی کنید";else->"" }
  store.save(result);if(fresh) NotificationHelper.evaluate(context,result,samples)
  MarketWidget.updateAll(context,onlyIfPriceChanged=s.refreshMode=="CHANGE");store.visible(s)
 } }
}
