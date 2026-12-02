package com.amirnourhan.zarpulse.data

import android.content.Context
object RefreshStatus {
 fun label(context:Context):String {
  val s=SourceStore(context)
  return when {
   !s.hasAnyActiveSource()->"بدون منبع فعال"
   s.refreshMode=="MANUAL"->"بروزرسانی دستی"
   s.livePaused->"پشتیبان ۱۵ دقیقه · برای حالت زنده برنامه را باز کنید"
   s.refreshSeconds>=900->"خودکار · حدود ${s.refreshSeconds/60} دقیقه"
   LiveRefreshService.running->"زنده · هر ${s.refreshSeconds} ثانیه"
   else->"پشتیبان ۱۵ دقیقه · برای حالت زنده برنامه را باز کنید"
  }
 }
}
