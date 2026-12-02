package com.amirnourhan.zarpulse.data
import org.json.JSONObject

data class SourceConfig(
 val id:String,val name:String,val asset:String,val url:String,val regex:String="",
 val enabled:Boolean=true,val includeInAverage:Boolean=true,val weight:Double=1.0,val multiplier:Double=1.0,
 val useLogin:Boolean=false,val username:String="",val password:String="",val apiKey:String="",val apiHeader:String="x-api-key",
 val useSmsOtp:Boolean=false,val otpCode:String="",val otpHeader:String="X-OTP-Code",val token:String="",
 val customHeaders:String="",val jsonPath:String="",val cssSelector:String="",val priority:Int=10,val unitConversion:String="NONE",val valueAttribute:String="",val expectedLabel:String="",val discoveredUnit:String="",val siteId:String="",val adapter:String="",val bindingKey:String="",val needsReview:Boolean=false
) {
 fun json()=JSONObject().apply {
  put("id",id);put("name",name);put("asset",asset);put("url",url);put("regex",regex);put("enabled",enabled);put("includeInAverage",includeInAverage)
  put("weight",weight);put("multiplier",multiplier);put("useLogin",useLogin);put("username",username);put("password",password)
  put("apiKey",apiKey);put("apiHeader",apiHeader);put("useSmsOtp",useSmsOtp);put("otpCode",otpCode);put("otpHeader",otpHeader)
  put("token",token);put("customHeaders",customHeaders);put("jsonPath",jsonPath);put("cssSelector",cssSelector);put("priority",priority);put("unitConversion",unitConversion);put("valueAttribute",valueAttribute);put("expectedLabel",expectedLabel);put("discoveredUnit",discoveredUnit);put("siteId",siteId);put("adapter",adapter);put("bindingKey",bindingKey);put("needsReview",needsReview)
 }
 companion object { fun from(o:JSONObject)=SourceConfig(o.getString("id"),o.optString("name"),o.optString("asset",Assets.GOLD18),o.optString("url"),o.optString("regex"),
  o.optBoolean("enabled",true),o.optBoolean("includeInAverage",true),o.optDouble("weight",1.0),o.optDouble("multiplier",1.0),
  o.optBoolean("useLogin"),o.optString("username"),o.optString("password"),o.optString("apiKey"),o.optString("apiHeader","x-api-key"),
  o.optBoolean("useSmsOtp"),o.optString("otpCode"),o.optString("otpHeader","X-OTP-Code"),o.optString("token"),o.optString("customHeaders"),
  o.optString("jsonPath"),o.optString("cssSelector"),o.optInt("priority",10),o.optString("unitConversion","NONE"),o.optString("valueAttribute"),o.optString("expectedLabel"),o.optString("discoveredUnit"),o.optString("siteId"),o.optString("adapter"),o.optString("bindingKey"),o.optBoolean("needsReview")) }
}
data class SourceHealth(val ok:Boolean=false,val lastValue:Long?=null,val latencyMs:Long=0,val checkedAt:Long=0,val error:String="",val httpStatus:Int=0,val lastSuccessAt:Long=0)
data class SourceSample(val value:Long,val source:String,val weight:Double=1.0,val priority:Int=10,val id:String=source)
