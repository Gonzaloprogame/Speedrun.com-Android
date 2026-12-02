package com.speedrunmobile.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.speedrunmobile.core.model.AppLanguage
import com.speedrunmobile.core.model.ThemeMode
import com.speedrunmobile.core.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/** User preferences (theme, language, notification and timer options) stored with DataStore. */
@Singleton
class PreferencesDataSource @Inject constructor(
    @UserPrefs private val dataStore: DataStore<Preferences>,
) {
    private object Keys {
        val theme = stringPreferencesKey("theme_mode")
        val language = stringPreferencesKey("language")
        val notifications = booleanPreferencesKey("notifications_enabled")
        val interval = intPreferencesKey("check_interval_hours")
        val wifiOnly = booleanPreferencesKey("wifi_only_sync")
        val timerMillis = booleanPreferencesKey("timer_show_millis")
        val keepScreenOn = booleanPreferencesKey("timer_keep_screen_on")
        val haptics = booleanPreferencesKey("timer_haptics")
        val inAppVideo = booleanPreferencesKey("in_app_video")
        val hardwareKeys = booleanPreferencesKey("timer_hardware_keys")
        val linkedUserId = stringPreferencesKey("linked_user_id")
        val linkedUserName = stringPreferencesKey("linked_user_name")
        val onboardingDone = booleanPreferencesKey("onboarding_completed")
    }

    val preferences: Flow<UserPreferences> = dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { p ->
            val defaults = UserPreferences()
            UserPreferences(
                themeMode = p[Keys.theme]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: defaults.themeMode,
                language = p[Keys.language]?.let { runCatching { AppLanguage.valueOf(it) }.getOrNull() } ?: defaults.language,
                notificationsEnabled = p[Keys.notifications] ?: defaults.notificationsEnabled,
                checkIntervalHours = p[Keys.interval] ?: defaults.checkIntervalHours,
                timerShowMillis = p[Keys.timerMillis] ?: defaults.timerShowMillis,
                timerKeepScreenOn = p[Keys.keepScreenOn] ?: defaults.timerKeepScreenOn,
                timerHaptics = p[Keys.haptics] ?: defaults.timerHaptics,
                wifiOnlySync = p[Keys.wifiOnly] ?: defaults.wifiOnlySync,
                inAppVideo = p[Keys.inAppVideo] ?: defaults.inAppVideo,
                timerHardwareKeys = p[Keys.hardwareKeys] ?: defaults.timerHardwareKeys,
                linkedUserId = p[Keys.linkedUserId],
                linkedUserName = p[Keys.linkedUserName],
                onboardingCompleted = p[Keys.onboardingDone] ?: defaults.onboardingCompleted,
            )
        }

    suspend fun setTheme(mode: ThemeMode) = dataStore.edit { it[Keys.theme] = mode.name }
    suspend fun setLanguage(language: AppLanguage) = dataStore.edit { it[Keys.language] = language.name }
    suspend fun setNotifications(enabled: Boolean) = dataStore.edit { it[Keys.notifications] = enabled }
    suspend fun setInterval(hours: Int) = dataStore.edit { it[Keys.interval] = hours.coerceIn(1, 24) }
    suspend fun setWifiOnly(enabled: Boolean) = dataStore.edit { it[Keys.wifiOnly] = enabled }
    suspend fun setInAppVideo(enabled: Boolean) = dataStore.edit { it[Keys.inAppVideo] = enabled }
    suspend fun setHardwareKeys(enabled: Boolean) = dataStore.edit { it[Keys.hardwareKeys] = enabled }
    suspend fun setTimerMillis(enabled: Boolean) = dataStore.edit { it[Keys.timerMillis] = enabled }
    suspend fun setKeepScreenOn(enabled: Boolean) = dataStore.edit { it[Keys.keepScreenOn] = enabled }
    suspend fun setHaptics(enabled: Boolean) = dataStore.edit { it[Keys.haptics] = enabled }
    suspend fun setOnboardingCompleted(done: Boolean) = dataStore.edit { it[Keys.onboardingDone] = done }
    suspend fun setLinkedUser(id: String?, name: String?) = dataStore.edit {
        if (id == null) it.remove(Keys.linkedUserId) else it[Keys.linkedUserId] = id
        if (name == null) it.remove(Keys.linkedUserName) else it[Keys.linkedUserName] = name
    }
}
