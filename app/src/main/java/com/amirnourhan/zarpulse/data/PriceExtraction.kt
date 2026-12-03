package com.amirnourhan.zarpulse.data
import com.jayway.jsonpath.JsonPath
import org.jsoup.Jsoup
import java.math.BigDecimal
import java.math.RoundingMode
object PriceExtraction {
 fun normalize(s:String)=buildString { s.forEach { append(if(it.isDigit()) Character.getNumericValue(it).toString() else it.toString()) } }.replace("٬","").replace(",","").replace("٫",".").replace(" ","").replace("\u00a0","")
 fun extract(body:String,s:SourceConfig):Long {
  require(!s.needsReview) { "منبع قدیمی نیاز به شناسایی و تأیید دوباره دارد" }
  if(s.discoveredUnit.isNotBlank()) {
   require(s.asset==SourceDiscovery.asset(s.expectedLabel,s.discoveredUnit.replace("ریال","تومان"))) { "دارایی یا واحد با نتیجه کشف‌شده مطابقت ندارد؛ دوباره جستجو کنید" }
  }
  var token=when {
   s.adapter=="MESGHAL"->MesghalFeed.value(body,s)
   s.jsonPath.isNotBlank()->{ val v=JsonPath.read<Any>(body,s.jsonPath);if(v is List<*>) { require(v.size==1) { "JSONPath باید یک قیمت برگرداند" };v.single().toString() } else v.toString() }
   s.cssSelector.isNotBlank()->{
    val doc=Jsoup.parse(body);val nodes=doc.select(s.cssSelector)
    require(nodes.size==1) { "ساختار سایت تغییر کرده یا نتیجه مبهم است؛ دوباره جستجو کنید" }
    val node=nodes.first()!!
    if(s.expectedLabel.isNotBlank()) {
     val scope=node.closest("tr,article,li,[itemscope],.product,.card") ?: doc.body()
     val title=scope.selectFirst("th,[itemprop=name],h1,h2,h3,h4")?.text() ?: if(scope.tagName()=="tr") scope.selectFirst("td")?.text().orEmpty() else doc.selectFirst("h1")?.text().orEmpty()
     require(SourceDiscovery.normalize(title)==SourceDiscovery.normalize(s.expectedLabel)) { "عنوان قیمت تغییر کرده؛ دوباره جستجو کنید" }
     val text=scope.text();val currency=when { text.contains("تومان")->"تومان";text.contains("ریال")->"ریال";else->"" }
     require(currency.isBlank()||s.discoveredUnit.isBlank()||s.discoveredUnit.startsWith(currency)) { "واحد قیمت تغییر کرده؛ دوباره جستجو کنید" }
    }
    if(s.valueAttribute.isNotEmpty()) node.attr(s.valueAttribute) else node.text()
   }
   else->body
  }
  if(s.regex.isNotBlank()) { require(s.regex.length<=1000);val m=Regex(s.regex,setOf(RegexOption.IGNORE_CASE,RegexOption.DOT_MATCHES_ALL)).find(token) ?: error("قیمت با Regex پیدا نشد");token=if(m.groups.size>1) m.groupValues[1] else m.value }
  else require(s.jsonPath.isNotBlank()||s.cssSelector.isNotBlank()||s.adapter.isNotBlank()) { "روش استخراج لازم است" }
  require(s.multiplier.isFinite()&&s.multiplier>0) { "ضریب باید مثبت باشد" }
  val n=normalize(token).toBigDecimalOrNull() ?: error("نتیجه عدد نیست")
  val factor=when(s.unitConversion) { "RIAL_TO_TOMAN"->BigDecimal("0.1");"MITHQAL740_TO_GRAM750"->BigDecimal("750").divide(BigDecimal("4.6083").multiply(BigDecimal("740")),12,RoundingMode.HALF_UP);else->BigDecimal.ONE }
  val value=n.multiply(BigDecimal.valueOf(s.multiplier)).multiply(factor).movePointRight(Assets.decimals(s.asset)).setScale(0,RoundingMode.HALF_UP).longValueExact()
  require(value>0) { "قیمت باید مثبت باشد" };return value
 }
}
