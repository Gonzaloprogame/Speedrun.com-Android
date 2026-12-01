package com.speedrunmobile.core.model

import kotlinx.serialization.Serializable

@Serializable
data class NameStyle(
    val colorFromLight: String?,
    val colorFromDark: String?,
    val colorToLight: String?,
    val colorToDark: String?,
)

@Serializable
data class User(
    val id: String,
    val name: String,
    val japaneseName: String?,
    val weblink: String,
    val role: String?,
    val signup: String?,
    val countryCode: String?,
    val countryName: String?,
    val regionName: String?,
    val pronouns: String?,
    val iconUrl: String?,
    val imageUrl: String?,
    val nameStyle: NameStyle?,
    val twitchUrl: String?,
    val youtubeUrl: String?,
    val twitterUrl: String?,
)

/** A resolved participant (embedded players). */
@Serializable
sealed interface Player {
    val name: String

    @Serializable
    data class Registered(val user: User) : Player {
        override val name: String get() = user.name
    }

    @Serializable
    data class Guest(override val name: String) : Player
}

/** Notification from speedrun.com (requires API key). */
@Serializable
data class SrcNotification(
    val id: String,
    val created: String?,
    val read: Boolean,
    val text: String,
    val itemType: String?,
    val itemUri: String?,
    val runId: String?,
    val gameId: String?,
)

@Serializable
data class Page<T>(
    val items: List<T>,
    val offset: Int,
    val hasNext: Boolean,
)
