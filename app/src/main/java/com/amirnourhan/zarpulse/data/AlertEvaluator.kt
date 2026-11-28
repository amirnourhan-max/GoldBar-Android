package com.amirnourhan.zarpulse.data
import kotlin.math.abs
object AlertEvaluator {
 fun hit(r:PriceAlert,current:Long,baseline:Long?,samples:List<Long>)=when(r.kind) {
  "CHANGE"->baseline!=null&&baseline>0&&abs(current-baseline)*100.0/baseline>=r.percent
  "DIVERGENCE"->samples.size>=2&&samples.min()>0&&(samples.max()-samples.min())*100.0/samples.min()>=r.percent
  else->if(r.above) current>=r.target else current<=r.target
 }
}
