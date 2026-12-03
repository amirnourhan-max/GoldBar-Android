package com.amirnourhan.zarpulse.data
import android.content.Context
import android.os.SystemClock
import kotlinx.coroutines.*
class SourceTester(private val context:Context) {
 suspend fun test(s:SourceConfig)=measure(s.id) { GenericSourceFetcher().test(s) }
 suspend fun just(url:String)=measure("JUST") { val t=TelegramPublicSource().fetch(url);(t.abshodeh?.value ?: t.gram?.value ?: t.coinCash?.value ?: error("بدون قیمت")) to 200 }
 suspend fun tala(url:String,key:String)=measure("TALA") { val t=TalaApiSource().fetch(key,url);(t.gold18?.value ?: t.usd?.value ?: error("بدون قیمت")) to 200 }
 suspend fun measure(id:String,call:()->Pair<Long,Int>):SourceHealth=withContext(Dispatchers.IO) {
  val s=SourceStore(context);val revision=s.configRevision;val old=s.health(id);val start=SystemClock.elapsedRealtime();val now=System.currentTimeMillis()
  val h=try { val(v,status)=call();SourceHealth(true,v,SystemClock.elapsedRealtime()-start,now,"",status,now) }
  catch(e:CancellationException) { throw e } catch(e:Exception) { old.copy(ok=false,latencyMs=SystemClock.elapsedRealtime()-start,checkedAt=now,error=(e.message ?: "خطای اتصال").take(180),httpStatus=(e as? SourceHttpException)?.status ?: 0) }
  if(revision==s.configRevision) s.saveHealth(id,h);h
 }
}
