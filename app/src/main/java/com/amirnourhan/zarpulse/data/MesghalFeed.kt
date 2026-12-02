package com.amirnourhan.zarpulse.data

import org.jsoup.Jsoup
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.net.URI

/** Reads public, server-rendered JSON strings. Never executes JavaScript. */
object MesghalFeed {
 fun supports(url:String)=URI(url).host?.removePrefix("www.")=="mesghal.site"
 fun records(html:String):List<JSONObject> {
  val found=mutableListOf<JSONObject>()
  Jsoup.parse(html).select("script:not([src])").forEach { script ->
   val text=script.data().trim();val prefix="self.__next_f.push("
   if(text.startsWith(prefix)) runCatching {
    val a=JSONArray(text.removePrefix(prefix).removeSuffix(";").removeSuffix(")"))
    val payload=a.opt(1) as? String ?: return@runCatching
    Regex("\\{\\\"slug\\\"\\s*:").findAll(payload).forEach { m ->
     runCatching { (JSONTokener(payload.substring(m.range.first)).nextValue() as? JSONObject)?.takeIf { it.has("price")&&it.has("unit")&&it.has("name") }?.let { found.add(it) } }
    }
   }
  }
  return found.distinctBy { it.toString() }
 }
 fun unit(o:JSONObject):String {
  val currency=when(o.optString("unit")) { "IRT"->"تومان";"IRR"->"ریال";"USD"->"دلار";else->return "" }
  val measure=when(o.optString("slug")) { "gold-ounce"->"اونس";"gold-mesghal"->"مثقال";"gold-18k","silver-999"->"گرم";else->o.optString("quantityUnit").takeUnless { it=="null" }.orEmpty() }
  return currency+if(measure.isBlank()) "" else " / $measure"
 }
 fun value(html:String,s:SourceConfig):String {
  require(supports(s.url)) { "دامنه منبع مثقال تغییر کرده است" }
  val rows=records(html).filter { it.optString("slug")==s.bindingKey }
  require(rows.size==1) { "ردیف قیمت حذف یا مبهم شده؛ سایت را دوباره شناسایی کنید" }
  val row=rows.single()
  require(SourceDiscovery.normalize(row.getString("name"))==SourceDiscovery.normalize(s.expectedLabel)&&unit(row)==s.discoveredUnit) { "نام یا واحد قیمت تغییر کرده؛ شناسایی دوباره لازم است" }
  return row.getString("price")
 }
}
