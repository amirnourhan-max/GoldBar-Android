package com.amirnourhan.zarpulse.data
object CachePolicy {
 fun visible(raw:MarketSnapshot,active:Set<String>,showCached:Boolean,maxAgeMs:Long,now:Long):MarketSnapshot {
  var result=raw
  (Assets.all+raw.extra.keys).forEach { a->val q=raw.quoteFor(a);val current=q.sourceIds.isNotEmpty() && q.sourceIds.all { it in active } && !q.cached
   val valid=q.value!=null && q.timestamp>0 && now-q.timestamp in 0..maxAgeMs && (current || showCached)
   result=result.withQuote(a,if(valid) q.copy(cached=!current) else Quote(Assets.label(a),unit=Assets.unit(a),decimals=Assets.decimals(a)))
  };return result
 }
}
