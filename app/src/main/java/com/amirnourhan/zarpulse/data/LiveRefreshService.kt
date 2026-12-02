package com.amirnourhan.zarpulse.data
import android.app.*
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.amirnourhan.zarpulse.MainActivity
import com.amirnourhan.zarpulse.R
import kotlinx.coroutines.*
class LiveRefreshService:Service() {
 companion object { @Volatile var running=false
 private set }
 private val scope=CoroutineScope(SupervisorJob()+Dispatchers.IO);private var loop:Job?=null
 override fun onStartCommand(intent:Intent?,flags:Int,startId:Int):Int {
  val s=SourceStore(this)
  if(intent?.action=="STOP") { s.refreshMode="MANUAL";RefreshController.apply(this);stopSelf();return START_NOT_STICKY }
  val open=PendingIntent.getActivity(this,0,Intent(this,MainActivity::class.java),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
  val stop=PendingIntent.getService(this,1,Intent(this,LiveRefreshService::class.java).setAction("STOP"),PendingIntent.FLAG_IMMUTABLE)
  getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel("live_refresh","قیمت زنده",NotificationManager.IMPORTANCE_LOW))
  try { startForeground(731,NotificationCompat.Builder(this,"live_refresh").setSmallIcon(R.drawable.ic_stat_gold).setContentTitle("ZAR PULSE · قیمت زنده").setContentText("هر ${s.refreshSeconds} ثانیه").setContentIntent(open).setOnlyAlertOnce(true).setOngoing(true).addAction(R.drawable.ic_stat_gold,"توقف",stop).build()) }
  catch(e:RuntimeException) { s.livePaused=true;s.refreshError="حالت زنده توسط Android متوقف شد";stopSelf();return START_NOT_STICKY }
  if(RefreshPolicy.engine(s.refreshMode,s.refreshSeconds,s.hasAnyActiveSource(),s.livePaused)!=RefreshPolicy.Engine.FOREGROUND) { stopSelf();return START_NOT_STICKY }
  running=true
  if(loop?.isActive==true) return START_NOT_STICKY
  loop=scope.launch { var failures=0
   while(isActive) {
    val cfg=SourceStore(this@LiveRefreshService)
    if(RefreshPolicy.engine(cfg.refreshMode,cfg.refreshSeconds,cfg.hasAnyActiveSource(),cfg.livePaused)!=RefreshPolicy.Engine.FOREGROUND) break
    val start=android.os.SystemClock.elapsedRealtime()
    try { val result=MarketRepository(this@LiveRefreshService).refresh();failures=if((Assets.all+result.extra.keys).any { result.quoteFor(it).value!=null&&!result.quoteFor(it).cached }) 0 else (failures+1).coerceAtMost(4) }
    catch(e:CancellationException) { throw e } catch(e:Exception) { failures=(failures+1).coerceAtMost(4) }
    delay((cfg.refreshSeconds.coerceIn(5,86400)*1000*(1L shl failures)-(android.os.SystemClock.elapsedRealtime()-start)).coerceAtLeast(1000))
   };stopSelf()
  };return START_NOT_STICKY
 }
 override fun onTimeout(startId:Int,fgsType:Int) { SourceStore(this).apply { livePaused=true;refreshError="سقف زمانی حالت زنده Android تمام شد؛ برای ادامه دوباره فعال کنید." };running=false;loop?.cancel();stopForeground(STOP_FOREGROUND_REMOVE);stopSelf();MarketWorker.schedule(this,recovery=true);com.amirnourhan.zarpulse.widget.MarketWidget.updateAll(this) }
 override fun onDestroy() { running=false;scope.cancel();com.amirnourhan.zarpulse.widget.MarketWidget.updateAll(this);super.onDestroy() }
 override fun onBind(intent:Intent?):IBinder?=null
}
