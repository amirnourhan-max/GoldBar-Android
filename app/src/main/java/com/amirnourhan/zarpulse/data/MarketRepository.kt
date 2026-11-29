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
  val previous=store.load();val revision=s.configRevision;val epoch=store.epoch;val now=System.currentTimeMillis()
  val assets=(Assets.all+s.loadSources().map { it.asset }).distinct()
  val samples=assets.associateWith { mutableListOf<SourceSample>() }
  fun add(a:String,q:Quote?,name:String,id:String) { q?.value?.takeIf { it>0 }?.let { samples.getValue(a).add(SourceSample(it,name,id=id));s.saveHealth("$id:$a",SourceHealth(true,it,0,now,"",200,now)) } }
  val tester=SourceTester(context)
  if(s.justEnabled) tester.measure("JUST") { val t=TelegramPublicSource().fetch(s.justUrl);add(Assets.ABSHODEH,t.abshodeh,"JUST","JUST");add(Assets.GRAM,t.gram,"JUST","JUST");add(Assets.GOLD18,t.gram,"JUST","JUST");add(Assets.COIN_CASH,t.coinCash,"JUST","JUST");add(Assets.COIN_HAVALEH,t.coinHavaleh,"JUST","JUST");(t.abshodeh?.value ?: t.gram?.value ?: t.coinCash?.value ?: 0) to 200 }
  if(s.talaEnabled) tester.measure("TALA") { val t=TalaApiSource().fetch(store.talaApiKey,s.talaUrl);add(Assets.GOLD18,t.gold18,"Tala.ir","TALA");add(Assets.USD,t.usd,"Tala.ir","TALA");add(Assets.EUR,t.eur,"Tala.ir","TALA");(t.gold18?.value ?: t.usd?.value ?: error("بدون قیمت")) to 200 }
  s.loadSources().filter { it.enabled }.forEach { cfg->val h=tester.test(cfg);if(h.ok&&cfg.includeInAverage&&h.lastValue!=null) samples.getValue(cfg.asset).add(SourceSample(h.lastValue,cfg.name,cfg.weight,cfg.priority,cfg.id)) }
  if(epoch!=store.epoch) { store.clear();return@withContext store.visible(s) }
  if(revision!=s.configRevision) return@withContext store.visible(s)
  var result=previous;var fresh=false
  PriceHistoryDb(context).use { db->assets.forEach { a->
   val old=previous.quoteFor(a);val v=PriceAggregator.aggregate(samples.getValue(a),s.aggregationMethod,s.outlierPercent,s.outlierEnabled,s.fallbackSource)
   val q=if(v==null) old.copy(cached=true) else { fresh=true;Quote(Assets.label(a),v.value,Assets.unit(a),old.value?.let { v.value.compareTo(it) } ?: 0,v.sourceLabel,now,old.value?.takeIf { it>0 }?.let { (v.value-it)*100.0/it },false,v.ids,Assets.decimals(a)) }
   result=result.withQuote(a,q);if(v!=null) db.record(a,q,now);samples.getValue(a).forEach { db.recordSource(a,it,now) }
  };db.prune() }
  result=result.copy(updatedAt=if(fresh) now else previous.updatedAt,telegramOk=s.justEnabled&&s.health("JUST").ok,talaOk=s.talaEnabled&&s.health("TALA").ok)
  store.save(result);if(fresh) NotificationHelper.evaluate(context,result,samples)
  MarketWidget.updateAll(context,onlyIfPriceChanged=s.refreshMode=="CHANGE");store.visible(s)
 } }
}
