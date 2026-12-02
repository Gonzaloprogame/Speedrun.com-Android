package com.speedrunmobile.core.model

/** Things a user can save to favourites. */
enum class FavoriteType { GAME, CATEGORY, USER, RUN }

data class Favorite(
    val type: FavoriteType,
    val targetId: String,
    val title: String,
    val subtitle: String?,
    val imageUrl: String?,
    /** Extra identifiers needed for navigation, e.g. gameId for a category. */
    val gameId: String?,
    val levelId: String? = null,
    /** When true, the background worker tracks this item for changes. */
    val followed: Boolean,
    val createdAtMillis: Long,
)

enum class HistoryType { GAME, RUN, USER, LEADERBOARD }

data class HistoryItem(
    val type: HistoryType,
    val targetId: String,
    val title: String,
    val subtitle: String?,
    val imageUrl: String?,
    val gameId: String?,
    val extraId: String? = null,
    val viewedAtMillis: Long,
)

/** [RUN_STATUS] alerts carry the new [RunStatusType] name as body, localized when shown. */
enum class AlertType { NEW_RECORD, RANKING_CHANGE, NEW_RUN, GAME_UPDATE, RUN_STATUS }

/** Locally generated alert from the follow tracker (not an official speedrun.com notification). */
data class LocalAlert(
    val id: Long,
    val type: AlertType,
    val title: String,
    val body: String,
    val createdAtMillis: Long,
    val read: Boolean,
    val runId: String?,
    val gameId: String?,
    val categoryId: String?,
    val userId: String?,
)

enum class ThemeMode { SYSTEM, DARK, LIGHT }
enum class AppLanguage(val tag: String) { SYSTEM(""), ENGLISH("en"), SPANISH("es") }

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val language: AppLanguage = AppLanguage.SYSTEM,
    val notificationsEnabled: Boolean = false,
    val checkIntervalHours: Int = 6,
    val timerShowMillis: Boolean = false,
    val timerKeepScreenOn: Boolean = true,
    val timerHaptics: Boolean = true,
    /** Volume keys, headset buttons and Bluetooth remotes control the timer while it is shown. */
    val timerHardwareKeys: Boolean = false,
    val wifiOnlySync: Boolean = false,
    /** Play YouTube run videos inside the app (official embedded player) instead of opening them. */
    val inAppVideo: Boolean = true,
    val linkedUserId: String? = null,
    val linkedUserName: String? = null,
    /** False until the first-launch introduction has been completed or skipped. */
    val onboardingCompleted: Boolean = false,
)

/**
 * Category favourites are per (category, level): an individual-level category can be followed
 * separately for each level, so the favourite ID is `categoryId|levelId`.
 */
fun categoryFavoriteId(categoryId: String, levelId: String?): String =
    if (levelId == null) categoryId else "$categoryId|$levelId"

/** The category ID of a CATEGORY favourite (see [categoryFavoriteId]). */
val Favorite.categoryId: String get() = targetId.substringBefore('|')
