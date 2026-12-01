package com.speedrunmobile.feature.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.hilt.work.HiltWorker
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.speedrunmobile.core.common.AppError
import com.speedrunmobile.core.common.toAppError
import com.speedrunmobile.core.domain.repository.FollowTracker
import com.speedrunmobile.core.model.AlertType
import com.speedrunmobile.core.model.LocalAlert
import com.speedrunmobile.core.model.RunStatusType
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Periodically checks followed items. Network constraints and exponential backoff keep it gentle
 * with the speedrun.com rate limit; each run is capped (see FollowTrackerImpl).
 */
@HiltWorker
class FollowUpdatesWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val tracker: FollowTracker,
    private val notifier: AlertNotifier,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = try {
        val alerts = tracker.checkForUpdates()
        notifier.notify(alerts)
        Result.success()
    } catch (e: Exception) {
        when (e.toAppError()) {
            AppError.Network, is AppError.RateLimited, is AppError.Server -> if (runAttemptCount < 3) Result.retry() else Result.failure()
            else -> Result.failure()
        }
    }

    companion object {
        const val PERIODIC_NAME = "follow-updates"
        const val ONE_SHOT_NAME = "follow-updates-now"
    }
}

@Singleton
class FollowWorkScheduler @Inject constructor(@ApplicationContext private val context: Context) {
    private val workManager get() = WorkManager.getInstance(context)

    private fun constraints(wifiOnly: Boolean) = Constraints.Builder()
        .setRequiredNetworkType(if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED)
        .setRequiresBatteryNotLow(true)
        .build()

    fun schedule(intervalHours: Int, wifiOnly: Boolean) {
        val request = PeriodicWorkRequestBuilder<FollowUpdatesWorker>(intervalHours.coerceIn(1, 24).toLong(), TimeUnit.HOURS)
            .setConstraints(constraints(wifiOnly))
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.MINUTES)
            .build()
        workManager.enqueueUniquePeriodicWork(FollowUpdatesWorker.PERIODIC_NAME, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    fun cancel() {
        workManager.cancelUniqueWork(FollowUpdatesWorker.PERIODIC_NAME)
    }

    /** Manual check; KEEP avoids stacking duplicate requests when tapped repeatedly. */
    fun runNow() {
        val request = OneTimeWorkRequestBuilder<FollowUpdatesWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        workManager.enqueueUniqueWork(FollowUpdatesWorker.ONE_SHOT_NAME, ExistingWorkPolicy.KEEP, request)
    }

    fun observeRunning(): Flow<Boolean> = workManager.getWorkInfosForUniqueWorkFlow(FollowUpdatesWorker.ONE_SHOT_NAME)
        .map { infos -> infos.any { it.state == WorkInfo.State.RUNNING || it.state == WorkInfo.State.ENQUEUED } }
}

@Singleton
class AlertNotifier @Inject constructor(@ApplicationContext private val context: Context) {

    fun createChannels() {
        // minSdk 26: notification channels are always available.
        val channel = NotificationChannel(CHANNEL_FOLLOW, context.getString(R.string.notif_channel_follow), NotificationManager.IMPORTANCE_DEFAULT)
            .apply { description = context.getString(R.string.notif_channel_follow_desc) }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    fun title(type: AlertType): String = context.getString(
        when (type) {
            AlertType.NEW_RECORD -> R.string.alert_new_record
            AlertType.RANKING_CHANGE -> R.string.alert_ranking_change
            AlertType.NEW_RUN -> R.string.alert_new_run
            AlertType.GAME_UPDATE -> R.string.alert_game_update
            AlertType.RUN_STATUS -> R.string.alert_run_status
        },
    )

    /** Body text; run-status alerts store the raw status and are localized here. */
    fun body(alert: LocalAlert): String =
        if (alert.type != AlertType.RUN_STATUS) alert.body
        else when (runCatching { RunStatusType.valueOf(alert.body) }.getOrNull()) {
            RunStatusType.VERIFIED -> context.getString(R.string.alert_status_verified)
            RunStatusType.REJECTED -> context.getString(R.string.alert_status_rejected)
            RunStatusType.NEW -> context.getString(R.string.alert_status_new)
            null -> alert.body
        }

    fun notify(alerts: List<LocalAlert>) {
        if (alerts.isEmpty()) return
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
        val pending = launch?.let { PendingIntent.getActivity(context, 0, it, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT) }
        val manager = NotificationManagerCompat.from(context)
        alerts.take(MAX_NOTIFICATIONS).forEach { alert ->
            val notification = NotificationCompat.Builder(context, CHANNEL_FOLLOW)
                .setSmallIcon(R.drawable.ic_stat_speedrun)
                .setContentTitle("${title(alert.type)} · ${alert.title}")
                .setContentText(body(alert))
                .setStyle(NotificationCompat.BigTextStyle().bigText(body(alert)))
                .setAutoCancel(true)
                .setContentIntent(pending)
                .setGroup(GROUP)
                .build()
            try {
                manager.notify(NOTIFICATION_BASE + (alert.id % 10_000).toInt(), notification)
            } catch (_: SecurityException) {
                // Permission revoked between the check and the call.
            }
        }
    }

    companion object {
        const val CHANNEL_FOLLOW = "follow_updates"
        private const val GROUP = "speedrun_follow"
        private const val NOTIFICATION_BASE = 1_000
        private const val MAX_NOTIFICATIONS = 5
    }
}
