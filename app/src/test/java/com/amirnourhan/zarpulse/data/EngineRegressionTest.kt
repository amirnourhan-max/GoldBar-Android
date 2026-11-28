package com.amirnourhan.zarpulse.data
import org.junit.Assert.*
import org.junit.Test
class EngineRegressionTest {
 private val now=1_000_000L
 private fun cached(ids:Set<String> = setOf("JUST"),offline:Boolean=false)=MarketSnapshot(abshodeh=Quote("آبشده",100,source="JUST",timestamp=now-1000,cached=offline,sourceIds=ids))
 @Test fun cleanInstallHasNoPrices() { assertTrue(Assets.all.all { MarketSnapshot().quoteFor(it).value==null }) }
 @Test fun disabledSourceNeverLeaksCurrentPrice() { assertNull(CachePolicy.visible(cached(),emptySet(),false,60000,now).abshodeh.value) }
 @Test fun disabledSourceOptInIsMarkedCached() { val q=CachePolicy.visible(cached(),emptySet(),true,60000,now).abshodeh;assertEquals(100L,q.value);assertTrue(q.cached) }
 @Test fun activeValidPriceIsVisible() { assertEquals(100L,CachePolicy.visible(cached(),setOf("JUST"),false,60000,now).abshodeh.value) }
 @Test fun offlineCacheIsOptIn() { assertNull(CachePolicy.visible(cached(offline=true),setOf("JUST"),false,60000,now).abshodeh.value);assertTrue(CachePolicy.visible(cached(offline=true),setOf("JUST"),true,60000,now).abshodeh.cached) }
 @Test fun expiredPriceHiddenEvenWithOptIn() { assertNull(CachePolicy.visible(cached(),emptySet(),true,500,now).abshodeh.value) }
 @Test fun upgradeCacheWithoutProvenanceFailsClosed() { assertNull(CachePolicy.visible(cached(emptySet()),setOf("JUST"),false,60000,now).abshodeh.value) }
 @Test fun partialDisabledAggregateFailsClosed() { assertNull(CachePolicy.visible(cached(setOf("JUST","TALA")),setOf("JUST"),false,60000,now).abshodeh.value) }
 @Test fun manualNeverSchedulesNetwork() { listOf(5L,20L,900L,3600L).forEach { assertEquals(RefreshPolicy.Engine.NONE,RefreshPolicy.engine("MANUAL",it,true)) } }
 @Test fun twentySecondsUsesForeground() { assertEquals(RefreshPolicy.Engine.FOREGROUND,RefreshPolicy.engine("INTERVAL",20,true)) }
 @Test fun changeModePollsAtChosenInterval() { assertEquals(RefreshPolicy.Engine.FOREGROUND,RefreshPolicy.engine("CHANGE",20,true)) }
 @Test fun noSourcesNeverStartsService() { assertEquals(RefreshPolicy.Engine.NONE,RefreshPolicy.engine("INTERVAL",20,false)) }
 @Test fun timedOutServiceStaysPaused() { assertEquals(RefreshPolicy.Engine.NONE,RefreshPolicy.engine("CHANGE",20,true,true)) }
 @Test fun workManagerBoundaryIsFifteenMinutes() { assertEquals(RefreshPolicy.Engine.FOREGROUND,RefreshPolicy.engine("INTERVAL",899,true));assertEquals(RefreshPolicy.Engine.WORK,RefreshPolicy.engine("INTERVAL",900,true)) }
 @Test fun conflictingSourcesDoNotReenterAverage() { assertNull(PriceAggregator.aggregate(listOf(SourceSample(100,"a"),SourceSample(500,"b")),"SMART",5.0)) }
 @Test fun explicitFallbackResolvesConflict() { assertEquals(100L,PriceAggregator.aggregate(listOf(SourceSample(100,"a"),SourceSample(500,"b")),"SMART",5.0,true,"a")!!.value) }
 @Test fun weightedAndPriorityHaveDistinctEffects() { val s=listOf(SourceSample(100,"a",1.0,1),SourceSample(200,"b",1.0,10));assertEquals(150L,PriceAggregator.aggregate(s,"WEIGHTED",50.0,false)!!.value);assertEquals(109L,PriceAggregator.aggregate(s,"SMART",50.0,false)!!.value) }
 @Test fun badValuesAreExcluded() { assertNull(PriceAggregator.aggregate(listOf(SourceSample(-1,"a"),SourceSample(10,"b",Double.NaN)),"MEAN",5.0)) }
 private fun source()=SourceConfig("s","s",Assets.GOLD18,"https://example.com")
 @Test fun jsonPathExtractsNestedPrice() { assertEquals(12340L,PriceExtraction.extract("""{"data":{"items":[{"price":"۱۲۳٬۴۰۰"}]}}""",source().copy(jsonPath="$.data.items[0].price",unitConversion="RIAL_TO_TOMAN"))) }
 @Test fun cssExtractsPrice() { assertEquals(2400L,PriceExtraction.extract("<div class='price'>۲٬۴۰۰</div>",source().copy(cssSelector=".price"))) }
 @Test fun regexExtractsCaptureOnly() { assertEquals(120L,PriceExtraction.extract("date 2026 price=120",source().copy(regex="price=(\\d+)"))) }
 @Test(expected=Exception::class) fun malformedSourceFails() { PriceExtraction.extract("no data",source().copy(jsonPath="$.price")) }
 @Test(expected=Exception::class) fun negativePriceFails() { PriceExtraction.extract("<b>-100</b>",source().copy(cssSelector="b")) }
 @Test fun ounceKeepsCents() { assertEquals(417075L,PriceExtraction.extract("<b>۴٬۱۷۰٫۷۵</b>",source().copy(asset=Assets.OUNCE,cssSelector="b"))) }
 @Test fun calculatorUsesExactPurity() { assertEquals("12500",GoldCalculator.calculate("12.5","750","1000")!!.value.toPlainString());assertEquals("16667",GoldCalculator.calculate("12.5","24","1000")!!.value.toPlainString());assertEquals("16650",GoldCalculator.calculate("12.5","999","1000")!!.value.toPlainString()) }
 @Test fun mithqalConversion() { assertEquals("4.6083",GoldCalculator.calculate("1","750","1000",true)!!.grams.toPlainString()) }
 @Test fun calculatorRejectsNegativeInputs() { assertNull(GoldCalculator.calculate("-1","750","100")) }
 @Test fun percentAlertUsesHistoricalBaseline() { val r=PriceAlert("a",Assets.USD,true,0,kind="CHANGE",percent=5.0);assertTrue(AlertEvaluator.hit(r,106,100,emptyList()));assertFalse(AlertEvaluator.hit(r,106,null,emptyList())) }
 @Test fun divergenceNeedsTwoSources() { val r=PriceAlert("a",Assets.USD,true,0,kind="DIVERGENCE",percent=5.0);assertTrue(AlertEvaluator.hit(r,100,null,listOf(100,120)));assertFalse(AlertEvaluator.hit(r,100,null,listOf(100))) }
 @Test fun widgetOptionsRoundTrip() { val o=WidgetOptions(assets=listOf(Assets.USD,Assets.GOLD18),sources=mapOf(Assets.USD to "a"),theme="LIGHT",fontSize=23,opacity=60,padding=24,showHeader=false);assertEquals(o,WidgetOptions.fromJson(o.toJson())) }
}
