package com.amirnourhan.zarpulse.data
import org.junit.Test
import org.junit.Assert.*

class SourceDiscoveryTest {
 @Test fun tablePriceAndRialConversion() {
  val html="<table><tr><th>نام</th><th>قیمت</th></tr><tr><th>دلار</th><td class='price'>123,400 ریال</td></tr></table>"
  val c=SourceDiscovery.parse(html,"https://example.org","دلار").single()
  assertEquals("ریال",c.unit);assertEquals(12340L,PriceExtraction.extract(html,c.config("s",Assets.USD)))
 }
 @Test fun multipleDollarMeaningsRemainSeparate() {
  val html="<table><tr data-price='123'><th>دلار</th></tr><tr data-price='900'><th>مثقال حواله دلار</th></tr></table>"
  val found=SourceDiscovery.parse(html,"https://example.org","دلار")
  assertEquals(2,found.size);assertEquals(Assets.USD,SourceDiscovery.asset("دلار","تومان"))
  assertTrue(SourceDiscovery.asset("مثقال حواله دلار","تومان / مثقال").startsWith("custom:"))
 }
 @Test fun unknownUnitsAreNeverGuessed() {
  val c=SourceDiscovery.parse("<article><h2>Silver 999</h2><span class='price'>32.50</span></article>","https://metal.example","silver").single()
  assertEquals("",c.unit)
 }
 @Test fun structuredProductAndCustomPrecision() {
  val html="<article itemscope><h2 itemprop='name'>Silver 999</h2><span itemprop='price' content='32.51'>32.51 USD</span></article>"
  val c=SourceDiscovery.parse(html,"https://example.org","silver").single();assertEquals("دلار",c.unit)
  val key=Assets.custom(c.title,c.unit);assertEquals(3251L,PriceExtraction.extract(html,c.config("s",key)))
 }
 @Test fun noMatchAndAmbiguousNumberFailClosed() {
  assertTrue(SourceDiscovery.parse("<article><h2>Gold</h2><span class='price'>10 20</span></article>","https://example.org","gold").isEmpty())
  assertTrue(SourceDiscovery.parse("<p>Silver</p><p>2026</p>","https://example.org","silver").isEmpty())
 }
 @Test fun titleChangeCannotSilentlyChangeAsset() {
  val html="<table><tr data-price='123'><th>دلار</th></tr></table>";val c=SourceDiscovery.parse(html,"https://example.org","دلار").single()
  assertTrue(runCatching { PriceExtraction.extract(html.replace("دلار","مثقال حواله دلار"),c.config("s",Assets.USD)) }.isFailure)
 }
 @Test fun customUnitsAndPuritiesHaveSeparateKeys() {
  assertNotEquals(Assets.custom("نقره 999","تومان / گرم"),Assets.custom("نقره 925","تومان / گرم"))
  assertNotEquals(Assets.custom("نقره 999","تومان / گرم"),Assets.custom("نقره 999","دلار / اونس"))
 }
 @Test fun tgjuDataAttributeIsSupported() {
  val html="<table><tr data-market-row='price_dollar_rl' data-price='1,230,000'><th>دلار</th><td>قیمت</td></tr></table>"
  val c=SourceDiscovery.parse(html,"https://www.tgju.org","دلار").single();assertEquals("ریال",c.unit)
  assertEquals(123000L,PriceExtraction.extract(html,c.config("s",Assets.USD)))
 }
 @Test fun cannotReassignDiscoveredMithqalToDollar() {
  val c=SourceDiscovery.Candidate("مثقال حواله دلار","https://example.org",".price","","123","تومان / مثقال")
  assertTrue(runCatching { PriceExtraction.extract("<span class='price'>123</span>",c.config("s",Assets.USD)) }.isFailure)
 }
 @Test fun searchNormalizationAndHttps() {
  assertTrue(SourceDiscovery.matches("آبشده نقدی","ابشده"));assertEquals("https://example.org",SourceDiscovery.url("example.org"))
  assertTrue(runCatching { SourceDiscovery.url("http://example.org") }.isFailure)
 }
 @Test fun ambiguousSelectorIsNotOffered() {
  val html="<article><h2>Silver</h2><b id='p' class='price'>32</b></article><article><h2>Gold</h2><b id='p' class='price'>90</b></article>"
  assertTrue(SourceDiscovery.parse(html,"https://example.org","Silver").isEmpty())
 }
 @Test fun exactTitleRanksBeforeRelatedAssets() {
  val html="<table><tr data-price='40'><th>دلار کانادا</th></tr><tr data-price='50'><th>دلار</th></tr></table>"
  assertEquals("دلار",SourceDiscovery.parse(html,"https://example.org","دلار").first().title)
 }
 @Test fun extractionBindingSurvivesStorage() {
  val c=SourceConfig("s","gold",Assets.GOLD18,"https://example.org",valueAttribute="data-price",expectedLabel="Gold")
  assertEquals(c,SourceConfig.from(c.json()))
 }
}
