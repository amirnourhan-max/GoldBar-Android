package com.amirnourhan.zarpulse.data

import android.content.Context

/** Reapply source controls locally without fetching or changing successful observation times. */
object MarketProjection {
 fun rebuild(context:Context,s:SourceStore) {
  val store=MarketStore(context);val old=store.load();var result=old;val now=System.currentTimeMillis()
  val configs=s.loadSources().filter { it.enabled&&!it.needsReview }
  (Assets.all+old.extra.keys+configs.map { it.asset }).distinct().forEach { asset->
   val included=mutableListOf<SourceSample>();val direct=mutableListOf<SourceSample>();val times=mutableMapOf<String,Long>()
   fun add(id:String,name:String,h:SourceHealth,include:Boolean=true,weight:Double=1.0,priority:Int=10) {
    if(h.ok&&h.lastValue!=null&&h.lastSuccessAt>0&&now-h.lastSuccessAt in 0..s.maxCacheAgeMinutes.coerceIn(1,43200)*60000) {
     (if(include) included else direct).add(SourceSample(h.lastValue,name,weight,priority,id));times[id]=h.lastSuccessAt
    }
   }
   if(s.justEnabled&&s.health("JUST").ok) add("JUST","JUST",s.health("JUST:$asset"))
   if(s.talaEnabled&&s.health("TALA").ok) add("TALA","Tala.ir",s.health("TALA:$asset"))
   configs.filter { it.asset==asset || asset==Assets.GRAM&&it.asset==Assets.GOLD18 }.forEach { add(it.id,it.name,s.health(it.id),it.includeInAverage,it.weight,it.priority) }
   val chosen=MarketSelection.select(included,direct,s.aggregationMethod,s.outlierPercent,s.outlierEnabled,s.fallbackSource)
   val previous=old.quoteFor(asset)
   // Missing health is not proof of failure; retain unaffected legacy quotes using active provenance.
   if(chosen!=null) result=result.withQuote(asset,Quote(Assets.label(asset),chosen.value,Assets.unit(asset),
    if(chosen.ids==previous.sourceIds&&chosen.value==previous.value) previous.direction else 0,
    chosen.sourceLabel,if(chosen.ids==previous.sourceIds&&chosen.value==previous.value&&previous.timestamp>0) minOf(previous.timestamp,chosen.ids.minOf { times.getValue(it) }) else chosen.ids.minOf { times.getValue(it) },
    if(chosen.ids==previous.sourceIds&&chosen.value==previous.value) previous.changePercent else null,false,chosen.ids,Assets.decimals(asset)))
  }
  store.save(result)
 }
}
