package com.speedrunmobile.core.domain.repository

import com.speedrunmobile.core.model.AlertType
import com.speedrunmobile.core.model.AppLanguage
import com.speedrunmobile.core.model.Attempt
import com.speedrunmobile.core.model.Challenge
import com.speedrunmobile.core.model.Favorite
import com.speedrunmobile.core.model.FavoriteType
import com.speedrunmobile.core.model.HistoryItem
import com.speedrunmobile.core.model.LocalAlert
import com.speedrunmobile.core.model.Race
import com.speedrunmobile.core.model.SplitSet
import com.speedrunmobile.core.model.ThemeMode
import com.speedrunmobile.core.model.UserPreferences
import com.speedrunmobile.core.domain.timer.PersistedTimerSession
import kotlinx.coroutines.flow.Flow

interface FavoritesRepository {
    fun observeAll(): Flow<List<Favorite>>
    fun observeByType(type: FavoriteType): Flow<List<Favorite>>
    fun observeIsFavorite(type: FavoriteType, targetId: String): Flow<Boolean>
    suspend fun add(favorite: Favorite)
    suspend fun remove(type: FavoriteType, targetId: String)
    suspend fun setFollowed(type: FavoriteType, targetId: String, followed: Boolean)
    suspend fun getFollowed(): List<Favorite>
}

interface HistoryRepository {
    fun observeRecent(limit: Int = 30): Flow<List<HistoryItem>>
    suspend fun record(item: HistoryItem)
    suspend fun clear()
}

interface PreferencesRepository {
    val preferences: Flow<UserPreferences>
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setLanguage(language: AppLanguage)
    suspend fun setNotificationsEnabled(enabled: Boolean)
    suspend fun setCheckIntervalHours(hours: Int)
    suspend fun setWifiOnlySync(enabled: Boolean)
    suspend fun setTimerShowMillis(enabled: Boolean)
    suspend fun setTimerKeepScreenOn(enabled: Boolean)
    suspend fun setTimerHaptics(enabled: Boolean)
    suspend fun setInAppVideo(enabled: Boolean)
    suspend fun setTimerHardwareKeys(enabled: Boolean)
    suspend fun setLinkedUser(id: String?, name: String?)
    suspend fun setOnboardingCompleted(done: Boolean)
}

interface SplitsRepository {
    fun observeSplitSets(): Flow<List<SplitSet>>
    fun observeSplitSet(id: Long): Flow<SplitSet?>
    suspend fun getSplitSet(id: Long): SplitSet?
    /** Inserts or updates the set and its segments (segments with id 0 are created). */
    suspend fun save(splitSet: SplitSet): Long
    suspend fun delete(id: Long)
    fun observeAttempts(splitSetId: Long): Flow<List<Attempt>>
    suspend fun getAttempts(splitSetId: Long): List<Attempt>
    /** Persists an attempt and the updated split set (golds/PB) atomically. */
    suspend fun recordAttempt(attempt: Attempt, updatedSet: SplitSet): Long
    /** Imports a split set with its full attempt history. Returns the new set id. */
    suspend fun import(splitSet: SplitSet, attempts: List<Attempt>): Long
}

interface TimerSessionRepository {
    suspend fun save(session: PersistedTimerSession)
    suspend fun load(): PersistedTimerSession?
    suspend fun clear()
}

interface ChallengeRepository {
    fun observeChallenges(): Flow<List<Challenge>>
    suspend fun save(challenge: Challenge): Long
    suspend fun delete(id: Long)
    suspend fun getActiveForSplitSet(splitSetId: Long): List<Challenge>
}

interface RaceRepository {
    fun observeRaces(): Flow<List<Race>>
    fun observeRace(id: Long): Flow<Race?>
    suspend fun save(race: Race): Long
    suspend fun delete(id: Long)
}

interface AlertRepository {
    fun observeAlerts(): Flow<List<LocalAlert>>
    fun observeUnreadCount(): Flow<Int>
    suspend fun add(type: AlertType, title: String, body: String, runId: String?, gameId: String?, categoryId: String?, userId: String?): Long
    suspend fun markAllRead()
    suspend fun clear()
}

/** Checks followed favourites against the API and produces local alerts. */
interface FollowTracker {
    suspend fun checkForUpdates(): List<LocalAlert>
}
