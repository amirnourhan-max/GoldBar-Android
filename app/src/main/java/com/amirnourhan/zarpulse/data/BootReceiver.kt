package com.amirnourhan.zarpulse.data
import android.content.*
class BootReceiver:BroadcastReceiver() {
 override fun onReceive(context:Context,intent:Intent) {
  val s=SourceStore(context)
  if(s.refreshMode!="MANUAL"&&s.refreshSeconds<900&&s.hasAnyActiveSource()) { s.livePaused=true;s.refreshError="پس از راه‌اندازی، حالت زنده را از داخل برنامه فعال کنید." }
  RefreshController.apply(context)
 }
}
