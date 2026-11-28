package com.amirnourhan.zarpulse.data
import com.jayway.jsonpath.JsonPath
import org.jsoup.Jsoup
import java.math.BigDecimal
import java.math.RoundingMode
object PriceExtraction {
 fun normalize(s:String)=buildString { s.forEach { append(if(it.isDigit()) Character.getNumericValue(it).toString() else it.toString()) } }.replace("٬","").replace(",","").replace("٫",".").replace(" ","").replace("\u00a0","")
 fun extract(body:String,s:SourceConfig):Long {
  var token=when {
   s.jsonPath.isNotBlank()->{ val v=JsonPath.read<Any>(body,s.jsonPath);if(v is List<*>) { require(v.size==1) { "JSONPath باید یک قیمت برگرداند" };v.single().toString() } else v.toString() }
   s.cssSelector.isNotBlank()->Jsoup.parse(body).selectFirst(s.cssSelector)?.text() ?: error("CSS نتیجه نداشت")
   else->body
  }
  if(s.regex.isNotBlank()) { require(s.regex.length<=1000);val m=Regex(s.regex,setOf(RegexOption.IGNORE_CASE,RegexOption.DOT_MATCHES_ALL)).find(token) ?: error("قیمت با Regex پیدا نشد");token=if(m.groups.size>1) m.groupValues[1] else m.value }
  else require(s.jsonPath.isNotBlank()||s.cssSelector.isNotBlank()) { "روش استخراج لازم است" }
  require(s.multiplier.isFinite()&&s.multiplier>0) { "ضریب باید مثبت باشد" }
  val n=normalize(token).toBigDecimalOrNull() ?: error("نتیجه عدد نیست")
  val factor=when(s.unitConversion) { "RIAL_TO_TOMAN"->BigDecimal("0.1");"MITHQAL740_TO_GRAM750"->BigDecimal("750").divide(BigDecimal("4.6083").multiply(BigDecimal("740")),12,RoundingMode.HALF_UP);else->BigDecimal.ONE }
  val value=n.multiply(BigDecimal.valueOf(s.multiplier)).multiply(factor).movePointRight(if(s.asset==Assets.OUNCE) 2 else 0).setScale(0,RoundingMode.HALF_UP).longValueExact()
  require(value>0) { "قیمت باید مثبت باشد" };return value
 }
}
