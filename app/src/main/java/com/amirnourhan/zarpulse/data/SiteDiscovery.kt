package com.amirnourhan.zarpulse.data

import org.jsoup.Jsoup
import java.net.URI

object SiteDiscovery {
 val dashboard=listOf(Assets.ABSHODEH,Assets.GOLD18,Assets.COIN_CASH,Assets.USD,Assets.EUR,Assets.USDT,Assets.OUNCE)
 data class Match(val config:SourceConfig,val value:Long)
 data class Scan(val matches:List<Match>,val notice:String="") {
  val groups get()=matches.groupBy { it.config.asset }
  val automatic get()=groups.filterValues { it.size==1 }.filter { (a,m)->a in dashboard || listOf("نقره","پلاتین","پالادیوم").any { m.single().config.expectedLabel.contains(it) } }.mapValues { it.value.single() }
 }
 fun parse(html:String,url:String):List<Match> {
  val doc=Jsoup.parse(html,url)
  val configs=if(MesghalFeed.supports(url)) MesghalFeed.records(html).mapNotNull { row ->
   val unit=MesghalFeed.unit(row);if(unit.isBlank()) return@mapNotNull null
   val name=row.getString("name");val asset=SourceDiscovery.asset(name,unit.replace("ریال","تومان"))
   SourceConfig("",name,asset,url,adapter="MESGHAL",bindingKey=row.getString("slug"),expectedLabel=name,discoveredUnit=unit,unitConversion=if(unit.startsWith("ریال")) "RIAL_TO_TOMAN" else "NONE")
  } else SourceDiscovery.parse(html,url,"").mapNotNull { candidate ->
   if(candidate.unit.isBlank()) return@mapNotNull null
   val asset=SourceDiscovery.asset(candidate.title,candidate.unit.replace("ریال","تومان"))
   // On TGJU several different exchange markets share the label دلار. Only the
   // explicitly identified free-market row may feed the dashboard currency card.
   if(URI(url).host?.removePrefix("www.")=="tgju.org") {
    val slug=doc.select(candidate.selector).first()?.closest("tr")?.attr("data-market-row").orEmpty()
    val accepted=when(asset) { Assets.USD->"price_dollar_rl";Assets.EUR->"price_eur";Assets.GOLD18->"geram18";Assets.USDT->"crypto-tether-irr";Assets.OUNCE->"ons";Assets.ABSHODEH->"gold_futures";Assets.COIN_CASH->"sekee";else->"" }
    if(accepted.isNotEmpty()&&slug!=accepted) return@mapNotNull null
   }
   candidate.config("",asset).let { cfg->
    if(URI(url).host?.removePrefix("www.")=="tgju.org") cfg.copy(bindingKey=doc.select(candidate.selector).first()?.closest("tr")?.attr("data-market-row").orEmpty()) else cfg
   }
  }
  return configs.mapNotNull { cfg->runCatching { Match(cfg,PriceExtraction.extract(html,cfg)) }.getOrNull() }
   .distinctBy { listOf(it.config.asset,it.config.discoveredUnit,it.config.bindingKey.ifBlank { it.config.cssSelector },it.value.toString()) }.take(120)
 }
 fun scan(rawUrl:String):Scan {
  val url=SourceDiscovery.url(rawUrl);val html=SourceHttp.get(url).body
  require(!html.contains("suspendedpage.cgi",true)&&!html.contains("Сайт заблокирован",true)) { "این دامنه تعلیق شده و صفحه قیمت ندارد" }
  val results=parse(html,url).toMutableList();val host=URI(url).host
  val missing=dashboard.filter { a->results.none { it.config.asset==a } }
  val links=Jsoup.parse(html,url).select("a[href]").toList().filter { a->missing.any { SourceDiscovery.matches(a.text(),Assets.label(it)) } }
   .map { it.absUrl("href").substringBefore('#') }.filter { runCatching { val u=URI(it);u.scheme=="https"&&u.host==host&&u.userInfo==null&&it!=url }.getOrDefault(false) }.distinct().take(4)
  var failed=0
  for(link in links) runCatching { parse(SourceHttp.get(link).body,link) }.onSuccess { more->
   val present=results.map { it.config.asset }.toSet();results.addAll(more.filter { it.config.asset !in present })
  }.onFailure { failed++ }
  require(results.isNotEmpty()) { "قیمت قابل اعتبارسنجی پیدا نشد؛ ممکن است سایت نیازمند ورود، JavaScript یا دسترسی دیگری باشد" }
  return Scan(results,if(failed>0) "برخی صفحات در دسترس نبودند؛ فقط قیمت‌های تأییدشده اضافه می‌شوند" else "")
 }
 fun bind(siteId:String,matches:List<Match>):List<SourceConfig> = matches.map { it.config.copy(id="$siteId:${it.config.asset}",siteId=siteId) }
}
