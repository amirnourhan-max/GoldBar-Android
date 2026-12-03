package com.amirnourhan.zarpulse.data
import org.junit.Test
import org.junit.Assert.*
class MarketSelectionTest {
 @Test fun directOnlyUsesPriorityWithoutAveraging() {
  val result=MarketSelection.select(emptyList(),listOf(SourceSample(100,"A",priority=20),SourceSample(200,"B",priority=10)),"MEAN",5.0,true,"")!!
  assertEquals(200L,result.value);assertEquals(setOf("B"),result.ids)
 }
 @Test fun directNeverContaminatesAggregate() {
  val result=MarketSelection.select(listOf(SourceSample(100,"A"),SourceSample(120,"B")),listOf(SourceSample(999,"C")),"MEAN",5.0,false,"")!!
  assertEquals(110L,result.value);assertEquals(setOf("A","B"),result.ids)
 }
 @Test fun rejectedAggregateCanFallBackToDirect() {
  assertEquals(150L,MarketSelection.select(listOf(SourceSample(100,"A"),SourceSample(200,"B")),listOf(SourceSample(150,"C")),"MEAN",1.0,true,"")!!.value)
 }
}
