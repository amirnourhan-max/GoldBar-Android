package com.amirnourhan.zarpulse.data

import org.junit.Test
import org.junit.Assert.*
import org.json.JSONArray

class SiteDiscoveryTest {
 private fun flight(rows:String)="<script>self.__next_f.push("+JSONArray().put(1).put(rows).toString()+")</script>"
 @Test fun mesghalBindsAllSevenDashboardAssets() {
  val rows="""[
   {"slug":"usd","name":"دلار آمریکا","unit":"IRT","price":"105600.00"},
   {"slug":"eur","name":"یورو","unit":"IRT","price":"120000"},
   {"slug":"usdt","name":"تتر","unit":"IRT","price":"106000","priceUsd":"0.9992"},
   {"slug":"gold-18k","name":"طلا 18 عیار","unit":"IRT","price":"19068725"},
   {"slug":"gold-mesghal","name":"مثقال طلای آبشده","unit":"IRT","price":"82600000"},
   {"slug":"gold-ounce","name":"اونس طلا","unit":"USD","price":"4170.75"},
   {"slug":"coin-emami","name":"سکه طرح امامی","unit":"IRT","price":"187200000"} ]"""
  val matches=SiteDiscovery.parse(flight(rows),"https://mesghal.site")
  assertEquals(SiteDiscovery.dashboard.toSet(),matches.map { it.config.asset }.toSet())
  assertEquals(106000L,matches.single { it.config.asset==Assets.USDT }.value)
  assertEquals(417075L,matches.single { it.config.asset==Assets.OUNCE }.value)
  assertEquals("تومان / گرم",Assets.unit(Assets.GOLD18))
 }
 @Test fun repeatedSlugsOrChangedUnitsFailClosed() {
  val row="""{"slug":"gold-18k","name":"طلا 18 عیار","unit":"IRT","price":"123"}"""
  val html=flight("[$row]");val cfg=SiteDiscovery.parse(html,"https://mesghal.site").single().config
  assertTrue(runCatching { PriceExtraction.extract(flight("[$row,${row.replace("123","456")}]"),cfg) }.isFailure)
  assertTrue(runCatching { PriceExtraction.extract(html.replace("IRT","USD"),cfg) }.isFailure)
 }
 @Test fun tgjuFreeMarketRowsAndUnits() {
  val html="""<table><tr data-market-row='price_dollar_rl' data-price='1056000'><th>دلار</th></tr>
   <tr data-market-row='other-market' data-price='900000'><th>دلار</th><td>ریال</td></tr>
   <tr data-market-row='geram18' data-price='190687250'><th>طلا ۱۸</th></tr>
   <tr data-market-row='gold_futures' data-price='826000000'><th>آبشده نقدی</th></tr></table>"""
  val matches=SiteDiscovery.parse(html,"https://www.tgju.org/")
  assertEquals(3,matches.size);assertEquals(105600L,matches.single { it.config.asset==Assets.USD }.value)
  assertEquals(19068725L,matches.single { it.config.asset==Assets.GOLD18 }.value)
 }
 @Test fun unknownUnitsAreNotAutoBound() {
  assertTrue(SiteDiscovery.parse("<article><h2>دلار</h2><b class='price'>123</b></article>","https://example.org").isEmpty())
 }
 @Test fun ambiguousMatchesRequireSelection() {
  val html="<table><tr data-price='100'><th>دلار</th><td>تومان</td></tr><tr data-price='200'><th>دلار آزاد</th><td>تومان</td></tr></table>"
  val scan=SiteDiscovery.Scan(SiteDiscovery.parse(html,"https://example.org"))
  assertEquals(2,scan.groups.getValue(Assets.USD).size);assertFalse(scan.automatic.containsKey(Assets.USD))
 }
 @Test fun wrongMetalAndMithqalAreNotGold18OrUsd() {
  assertNotEquals(Assets.USD,SourceDiscovery.asset("مثقال حواله دلار","تومان / مثقال"))
  assertNotEquals(Assets.GOLD18,SourceDiscovery.asset("طلای 24 عیار","تومان / گرم"))
 }
 @Test fun siteRoundtripKeepsBindingsAndControls() {
  val matches=SiteDiscovery.parse("<table><tr data-price='100'><th>دلار</th><td>تومان</td></tr></table>","https://example.org")
  val site=SiteSource("site","Example","https://example.org",SiteDiscovery.bind("site",matches),enabled=false,weight=2.5,priority=3)
  assertEquals(site,SiteSource.from(site.json()));assertFalse(site.sources().single().enabled);assertEquals("site",site.sources().single().siteId)
 }
 @Test fun quarantineBlocksEvenAdvancedExtraction() {
  assertTrue(runCatching { PriceExtraction.extract("{\"price\":123}",SourceConfig("x","x",Assets.USD,"https://example.org",jsonPath="$.price",needsReview=true)) }.isFailure)
 }
 @Test fun equivalentTgjuGoldAliasesAreOneAutomaticBinding() {
  val html="""<table><tr data-market-row='geram18' data-price='268376000'><th>طلا ۱۸</th></tr>
   <tr data-market-row='geram18' data-price='268376000'><th>طلای 18 عیار</th></tr></table>"""
  val scan=SiteDiscovery.Scan(SiteDiscovery.parse(html,"https://www.tgju.org/"))
  val match=scan.automatic.getValue(Assets.GOLD18)
  assertEquals(1,scan.matches.size);assertEquals(26837600L,match.value)
  assertEquals(match.value,PriceExtraction.extract(html,match.config))
  val conflict=SiteDiscovery.Scan(SiteDiscovery.parse(html.replace("<th>طلای 18 عیار", "<th>طلای 18 عیار").replace("data-price='268376000'><th>طلای", "data-price='270000000'><th>طلای"),"https://www.tgju.org/"))
  assertFalse(conflict.automatic.containsKey(Assets.GOLD18))
 }
 @Test fun savedBindingRejectsCurrencyChange() {
  val html="<table><tr data-price='1000'><th>دلار</th><td>ریال</td></tr></table>"
  val cfg=SiteDiscovery.parse(html,"https://example.org").single().config
  assertTrue(runCatching { PriceExtraction.extract(html.replace("ریال","تومان"),cfg) }.isFailure)
 }

}
