package com.amirnourhan.zarpulse.data
object RefreshPolicy {
 enum class Engine { NONE,FOREGROUND,WORK }
 fun engine(mode:String,seconds:Long,active:Boolean,paused:Boolean=false)=when { mode=="MANUAL"||!active||paused->Engine.NONE;seconds<900->Engine.FOREGROUND;else->Engine.WORK }
}
