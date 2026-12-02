package com.amirnourhan.zarpulse.data

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

class MarketWorker(appContext: Context, params: WorkerParameters) : CoroutineWorker(appContext, params) {
    override suspend fun doWork():Result {
        val s=SourceStore(applicationContext)
        val recovery=inputData.getBoolean("recovery",false)&&(s.livePaused||!LiveRefreshService.running)&&s.refreshMode!="MANUAL"&&s.hasAnyActiveSource()
        if(!recovery&&!inputData.getBoolean("user_initiated",false)&&RefreshPolicy.engine(s.refreshMode,s.refreshSeconds,s.hasAnyActiveSource(),s.livePaused)!=RefreshPolicy.Engine.WORK) return Result.success()
        return try { MarketRepository(applicationContext).refresh();Result.success() } catch(e:kotlinx.coroutines.CancellationException) { throw e } catch(e:Exception) { Result.retry() }
    }

    companion object {
        private const val PERIODIC_WORK = "zar_pulse_market_refresh"
        private const val NOW_WORK = "zar_pulse_market_refresh_now"
        private fun networkConstraint() = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

        fun schedule(context: Context,recovery:Boolean=false) {
            val seconds = if(recovery) 900L else SourceStore(context).refreshSeconds.coerceAtLeast(900L)
            val request = PeriodicWorkRequestBuilder<MarketWorker>(seconds, TimeUnit.SECONDS).setConstraints(networkConstraint()).setInputData(androidx.work.workDataOf("recovery" to recovery)).apply { if(recovery) setInitialDelay(15,TimeUnit.MINUTES) }.build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(PERIODIC_WORK, ExistingPeriodicWorkPolicy.UPDATE, request)
        }

        fun refreshNow(context: Context, explicit:Boolean=true) {
            val request = OneTimeWorkRequestBuilder<MarketWorker>().setInputData(androidx.work.workDataOf("user_initiated" to explicit)).build()
            WorkManager.getInstance(context).enqueueUniqueWork(NOW_WORK, ExistingWorkPolicy.REPLACE, request)
        }
    }
}
