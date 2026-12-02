package com.amirnourhan.zarpulse.data

import org.json.JSONArray
import org.json.JSONObject

/** One website owns many independently bound asset quotes. */
data class SiteSource(val id:String,val name:String,val url:String,val bindings:List<SourceConfig>,val enabled:Boolean=true,val includeInAverage:Boolean=true,val weight:Double=1.0,val priority:Int=10) {
 fun sources()=bindings.map { it.copy(siteId=id,name=name,enabled=enabled&&it.enabled,includeInAverage=includeInAverage&&it.includeInAverage,weight=weight,priority=priority) }
 fun json()=JSONObject().apply { put("id",id);put("name",name);put("url",url);put("enabled",enabled);put("include",includeInAverage);put("weight",weight);put("priority",priority);put("bindings",JSONArray().apply { bindings.forEach { put(it.json()) } }) }
 companion object { fun from(o:JSONObject):SiteSource { val a=o.getJSONArray("bindings");return SiteSource(o.getString("id"),o.getString("name"),o.getString("url"),(0 until a.length()).map { SourceConfig.from(a.getJSONObject(it)) },o.optBoolean("enabled",true),o.optBoolean("include",true),o.optDouble("weight",1.0),o.optInt("priority",10)) } }
}
