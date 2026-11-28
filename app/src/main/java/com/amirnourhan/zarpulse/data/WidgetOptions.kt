package com.amirnourhan.zarpulse.data
import org.json.JSONObject

data class WidgetOptions(
 val assets:List<String> = listOf(Assets.ABSHODEH,Assets.GOLD18,Assets.USD),val sources:Map<String,String> = emptyMap(),val rows:Int=3,
 val theme:String="AMOLED",val background:String="",val accent:String="#E4BD67",val text:String="",val opacity:Int=96,val radius:Int=24,val padding:Int=16,val fontSize:Int=16,
 val showSource:Boolean=true,val showTime:Boolean=true,val showTrend:Boolean=true,val showChange:Boolean=true,val showLive:Boolean=true,val showHeader:Boolean=true,val showRefresh:Boolean=true
) {
 fun toJson()=JSONObject().apply {
  put("assets",assets.joinToString(","));put("sources",JSONObject(sources));put("rows",rows);put("theme",theme);put("background",background);put("accent",accent);put("text",text)
  put("opacity",opacity);put("radius",radius);put("padding",padding);put("fontSize",fontSize);put("showSource",showSource);put("showTime",showTime);put("showTrend",showTrend)
  put("showChange",showChange);put("showLive",showLive);put("showHeader",showHeader);put("showRefresh",showRefresh)
 }.toString()
 companion object { fun fromJson(raw:String?):WidgetOptions {
  if(raw==null) return WidgetOptions()
  val o=JSONObject(raw);val m=o.optJSONObject("sources") ?: JSONObject()
  return WidgetOptions(o.optString("assets").split(",").filter { it in Assets.all }.distinct(),m.keys().asSequence().associateWith { m.getString(it) },o.optInt("rows",3).coerceIn(1,8),
   o.optString("theme","AMOLED"),o.optString("background"),o.optString("accent","#E4BD67"),o.optString("text"),o.optInt("opacity",96).coerceIn(0,100),o.optInt("radius",24).coerceIn(0,40),o.optInt("padding",16).coerceIn(4,32),o.optInt("fontSize",16).coerceIn(11,28),
   o.optBoolean("showSource",true),o.optBoolean("showTime",true),o.optBoolean("showTrend",true),o.optBoolean("showChange",true),o.optBoolean("showLive",true),o.optBoolean("showHeader",true),o.optBoolean("showRefresh",true))
 } }
}
