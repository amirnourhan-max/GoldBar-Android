package com.amirnourhan.zarpulse.data

/** Direct sources never enter an average. Use the best direct source if no aggregate is available. */
object MarketSelection {
 fun select(included:List<SourceSample>,direct:List<SourceSample>,method:String,threshold:Double,outliers:Boolean,fallback:String):PriceAggregator.Result? {
  return PriceAggregator.aggregate(included,method,threshold,outliers,fallback)
   ?: direct.filter { it.value>0 }.sortedWith(compareBy<SourceSample> { if(it.id==fallback) 0 else 1 }.thenBy { it.priority }.thenBy { it.id }).firstOrNull()?.let {
    PriceAggregator.Result(it.value,1,0,it.source,setOf(it.id))
   }
 }
}
