package com.henriquesebastiao.downtify.core.data.offline

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.SystemClock
import android.util.Log
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@HiltWorker
class OfflineSyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val offline: OfflineRepository,
) : CoroutineWorker(context, params) {

    private fun notification(total: Int, left: Int, rate: String): ForegroundInfo {
        val builder = Notification.Builder(applicationContext, CHANNEL)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle("Saving music offline")
            .setContentText("$left remaining · $rate")
            .setProgress(total, (total - left).coerceIn(0, total), false)
            .setOnlyAlertOnce(true).setShowWhen(false).setOngoing(true)
            .setCategory(Notification.CATEGORY_PROGRESS)
        applicationContext.packageManager.getLaunchIntentForPackage(applicationContext.packageName)?.let {
            builder.setContentIntent(PendingIntent.getActivity(applicationContext, ID, it,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
        }
        return if (Build.VERSION.SDK_INT >= 29) {
            ForegroundInfo(ID, builder.build(), ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else ForegroundInfo(ID, builder.build())
    }

    private suspend fun promote(info: ForegroundInfo): Boolean = try {
        setForeground(info)
        true
    } catch (cancel: CancellationException) {
        throw cancel
    } catch (denied: Exception) {
        // Android can deny promotion after an automatic background restart.
        Log.w("OfflineSync", "Continuing as scheduled work", denied)
        false
    }

    override suspend fun doWork(): Result {
        val total = offline.pending() ?: return Result.retry()
        if (total == 0) return Result.success()
        applicationContext.getSystemService(NotificationManager::class.java)?.createNotificationChannel(
            NotificationChannel(CHANNEL, "Offline downloads", NotificationManager.IMPORTANCE_LOW),
        )
        var foreground = promote(notification(total, total, "Starting…"))
        val meter = TransferMeter(SystemClock.elapsedRealtime())
        return coroutineScope {
            val ticker = launch {
                while (true) {
                    delay(1000)
                    val transfer = meter.sample(SystemClock.elapsedRealtime())
                    offline.liveTransfer.value = transfer
                    val left = offline.state.value?.downloadIds?.size ?: total
                    if (foreground) foreground = promote(notification(maxOf(total, left), left, transfer.speed))
                }
            }
            offline.workerRunning.value = true
            try {
                downloadQueue(meter)
            } finally {
                ticker.cancel()
                offline.liveTransfer.value = null
                offline.workerRunning.value = false
            }
        }
    }

    private suspend fun downloadQueue(meter: TransferMeter): Result {
        val handled = mutableSetOf<String>()
        var retry = false
        var consecutiveFailures = 0
        while (!isStopped) {
            when (val step = offline.downloadNext(handled, meter)) {
                is OfflineRepository.Step.Handled -> {
                    handled += step.trackId
                    consecutiveFailures = 0
                }
                OfflineRepository.Step.Recheck -> continue
                OfflineRepository.Step.Done -> break
                OfflineRepository.Step.OutOfSpace -> return Result.success()
                is OfflineRepository.Step.Retry -> {
                    retry = true
                    handled += step.trackId
                    // Skip an individual failure, but back off on network/auth or server-wide problems.
                    if (step.status == null || step.status in setOf(401, 429, 507) || ++consecutiveFailures >= 3) break
                }
            }
        }
        return if ((retry || isStopped) && runAttemptCount < MAX_ATTEMPTS) Result.retry() else Result.success()
    }

    private companion object {
        const val CHANNEL = "offline-downloads"
        const val ID = 48211
        const val MAX_ATTEMPTS = 8
    }
}
