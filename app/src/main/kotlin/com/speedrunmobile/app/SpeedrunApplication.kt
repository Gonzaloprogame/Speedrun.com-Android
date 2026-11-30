package com.speedrunmobile.app

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.speedrunmobile.core.common.ApplicationScope
import com.speedrunmobile.core.domain.repository.PreferencesRepository
import com.speedrunmobile.feature.notifications.AlertNotifier
import com.speedrunmobile.feature.notifications.FollowWorkScheduler
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class SpeedrunApplication : Application(), Configuration.Provider {

    @Inject lateinit var workerFactory: HiltWorkerFactory
    @Inject lateinit var preferences: PreferencesRepository
    @Inject lateinit var scheduler: FollowWorkScheduler
    @Inject lateinit var notifier: AlertNotifier
    @Inject @ApplicationScope lateinit var appScope: CoroutineScope

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()

    override fun onCreate() {
        super.onCreate()
        notifier.createChannels()
        // Keep the periodic follow check in sync with the user's notification settings.
        appScope.launch {
            preferences.preferences
                .map { Triple(it.notificationsEnabled, it.checkIntervalHours, it.wifiOnlySync) }
                .distinctUntilChanged()
                .collect { (enabled, hours, wifiOnly) ->
                    if (enabled) scheduler.schedule(hours, wifiOnly) else scheduler.cancel()
                }
        }
    }
}
