package com.amirnourhan.zarpulse.data
import kotlin.math.abs
import kotlin.math.roundToLong
object PriceAggregator {
 data class Result(val value:Long,val used:Int,val rejected:Int,val sourceLabel:String,val ids:Set<String> = emptySet())
 fun aggregate(samples:List<SourceSample>,method:String,outlierPercent:Double,outlierEnabled:Boolean=true,fallbackId:String=""):Result? {
  val valid=samples.filter { it.value>0 && it.weight>0 && it.weight.isFinite() };if(valid.isEmpty()) return null
  val center=median(valid.map { it.value });var used=if(!outlierEnabled) valid else valid.filter { abs(it.value-center)/center*100<=outlierPercent.coerceAtLeast(.1) }
  if(used.isEmpty()) used=listOfNotNull(valid.find { it.id==fallbackId });if(used.isEmpty()) return null
  val value=when(method) { "MEAN"->used.map { it.value }.average().roundToLong();"MEDIAN"->median(used.map { it.value }).roundToLong();else->{
   val weights=used.map { it.weight*(if(method=="SMART") 1.0/it.priority.coerceAtLeast(1) else 1.0) };(used.indices.sumOf { used[it].value*weights[it] }/weights.sum()).roundToLong()
  } }
  return Result(value,used.size,samples.size-used.size,if(used.size==1) used.first().source else "تجمیع ${used.size} منبع",used.map { it.id }.toSet())
 }
 private fun median(v:List<Long>)=v.sorted().let { if(it.size%2==0) (it[it.size/2-1].toDouble()+it[it.size/2])/2 else it[it.size/2].toDouble() }
}
