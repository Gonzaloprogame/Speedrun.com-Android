package com.speedrunmobile.core.navigation

import kotlinx.serialization.Serializable

/*
 * Type-safe destinations shared by every feature. Features never depend on each other: they
 * navigate by emitting one of these routes through [AppNavigator].
 */

// Top-level (bottom navigation)
@Serializable data object HomeRoute
@Serializable data object GamesRoute
@Serializable data object LeaderboardsRoute
/** [videoUrl]: optional YouTube link shown as a floating reference video (e.g. the world record). */
@Serializable data class TimerRoute(val splitSetId: Long = 0L, val videoUrl: String? = null)
@Serializable data object ProfileRoute

// Data features
@Serializable data class SearchRoute(val query: String = "")
@Serializable data class GameDetailRoute(val gameId: String)
@Serializable data class CategoryRoute(val gameId: String, val categoryId: String)
@Serializable data class LeaderboardRoute(val gameId: String, val categoryId: String, val levelId: String? = null)
@Serializable data class RunRoute(val runId: String)
@Serializable data class UserRoute(val userId: String)
@Serializable data object UserSearchRoute

// Personal
@Serializable data object FavoritesRoute
@Serializable data object SettingsRoute
@Serializable data object PrivacyPolicyRoute
@Serializable data object NotificationsRoute

// Moderation (game moderators verify submitted runs)
@Serializable data class ModerationRoute(val gameId: String? = null)
@Serializable data class ReviewRunRoute(val runId: String)

// Toolkit
@Serializable data object SplitsListRoute
@Serializable data class SplitEditorRoute(val splitSetId: Long = 0L)
@Serializable data object StatisticsRoute
@Serializable data class SplitStatsRoute(val splitSetId: Long)
@Serializable data object CompetitionsRoute
@Serializable data object MultiTimerRoute
@Serializable data class RaceResultRoute(val raceId: Long)

/** Navigation abstraction handed to feature graphs. */
interface AppNavigator {
    fun navigate(route: Any)
    fun back()
    /** Opens an external http(s) link (video, weblink) in the browser. */
    fun openExternal(url: String)
}
