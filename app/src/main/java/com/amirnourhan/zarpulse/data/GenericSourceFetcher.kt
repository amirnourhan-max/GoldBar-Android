package com.amirnourhan.zarpulse.data
import java.net.HttpURLConnection
import java.net.URL
import java.util.Base64
class SourceHttpException(val status:Int):Exception("HTTP $status")
object SourceHttp {
 data class Response(val body:String,val status:Int)
 fun get(url:String,headers:Map<String,String> = emptyMap()):Response = request(url,headers,0)
 private fun request(url:String,headers:Map<String,String>,redirects:Int):Response {
  val u=URL(url);require(u.protocol=="https" || u.protocol=="http" && u.host in listOf("127.0.0.1","localhost","10.0.2.2")) { "HTTPS لازم است" }
  val c=(u.openConnection() as HttpURLConnection).apply { connectTimeout=8000;readTimeout=8000;instanceFollowRedirects=false;useCaches=false;setRequestProperty("User-Agent","Mozilla/5.0 ZarPulse/2.0")
   headers.forEach { (k,v)->require(!k.contains('\n')&&!v.contains('\n')&&!v.contains('\r'));setRequestProperty(k,v) }
  }
  try { val code=c.responseCode
   if(code in listOf(301,302,303,307,308)) {
    require(redirects<3) { "تعداد انتقال آدرس بیش از حد است" }
    val next=URL(u,c.getHeaderField("Location") ?: error("آدرس انتقال خالی است"))
    require(next.protocol=="https" && next.host.removePrefix("www.")==u.host.removePrefix("www.")) { "سایت به دامنه دیگری منتقل شد؛ لینک نهایی را وارد کنید" }
    return request(next.toString(),if(next.host==u.host) headers else emptyMap(),redirects+1)
   }
   if(code !in 200..299) throw SourceHttpException(code)
   val bytes=c.inputStream.use { input->val out=java.io.ByteArrayOutputStream();val buf=ByteArray(8192);while(out.size()<=2_000_000) { val n=input.read(buf);if(n<0) break;out.write(buf,0,n) };out.toByteArray() }
   require(bytes.size<=2_000_000) { "پاسخ بیش از حد بزرگ است" };return Response(String(bytes,Charsets.UTF_8),code)
  } finally { c.disconnect() }
 }
}
class GenericSourceFetcher {
 fun fetch(s:SourceConfig)=test(s).first
 fun test(s:SourceConfig):Pair<Long,Int> {
  val h=mutableMapOf<String,String>()
  if(s.useLogin) h["Authorization"]="Basic "+Base64.getEncoder().encodeToString((s.username+":"+s.password).toByteArray())
  if(s.apiKey.isNotBlank()) h[s.apiHeader.ifBlank { "x-api-key" }]=s.apiKey
  if(s.token.isNotBlank()) h["Authorization"]="Bearer "+s.token
  if(s.useSmsOtp && s.otpCode.isNotBlank()) h[s.otpHeader]=s.otpCode
  s.customHeaders.lineSequence().filter { it.isNotBlank() }.forEach { require(it.contains(':'));h[it.substringBefore(':').trim()]=it.substringAfter(':').trim() }
  val response=SourceHttp.get(s.url,h);return PriceExtraction.extract(response.body,s) to response.status
 }
}
