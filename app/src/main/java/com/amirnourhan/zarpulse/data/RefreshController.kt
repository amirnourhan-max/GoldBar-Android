package com.amirnourhan.zarpulse.data
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.work.WorkManager
object RefreshController {
 fun apply(context:Context,userInitiated:Boolean=false) {
  val s=SourceStore(context);if(userInitiated) { s.livePaused=false;s.refreshError="" }
  val engine=RefreshPolicy.engine(s.refreshMode,s.refreshSeconds,s.hasAnyActiveSource(),s.livePaused)
  if(engine!=RefreshPolicy.Engine.WORK) WorkManager.getInstance(context).apply { cancelUniqueWork("zar_pulse_market_refresh") }
  if(engine!=RefreshPolicy.Engine.FOREGROUND) context.stopService(Intent(context,LiveRefreshService::class.java))
  if(s.livePaused&&s.refreshMode!="MANUAL"&&s.hasAnyActiveSource()) MarketWorker.schedule(context,recovery=true)
  when(engine) {
   RefreshPolicy.Engine.FOREGROUND->if(userInitiated) {
    MarketWorker.schedule(context,recovery=true)
    try { ContextCompat.startForegroundService(context,Intent(context,LiveRefreshService::class.java)) } catch(e:RuntimeException) { s.livePaused=true;s.refreshError="Android اجازه شروع حالت زنده را نداد؛ بروزرسانی پشتیبان فعال است." }
   }
   RefreshPolicy.Engine.WORK->MarketWorker.schedule(context)
   else->Unit
  }
 }
}
