package com.speedrunmobile.core.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.speedrunmobile.core.designsystem.component.PlaceBadge
import com.speedrunmobile.core.designsystem.component.Pill
import com.speedrunmobile.core.designsystem.component.RemoteImage
import com.speedrunmobile.core.designsystem.theme.TimerTextStyles
import com.speedrunmobile.core.model.GameSummary
import com.speedrunmobile.core.model.Player
import com.speedrunmobile.core.model.PlayerRef
import com.speedrunmobile.core.model.Run
import com.speedrunmobile.core.model.RunDetail
import com.speedrunmobile.core.model.RunStatusType
import com.speedrunmobile.core.model.TimingMethod
import com.speedrunmobile.core.model.User

@Composable
private fun rowModifier(onClick: () -> Unit) = Modifier
    .fillMaxWidth()
    .clickable(role = Role.Button, onClick = onClick)
    .semantics(mergeDescendants = true) {}
    .padding(horizontal = 16.dp, vertical = 10.dp)

@Composable
fun GameListItem(game: GameSummary, onClick: () -> Unit, trailing: @Composable (() -> Unit)? = null) {
    Row(rowModifier(onClick), verticalAlignment = Alignment.CenterVertically) {
        RemoteImage(game.coverUrl, contentDescription = null, placeholderSeed = game.name, modifier = Modifier.size(width = 46.dp, height = 62.dp), shape = MaterialTheme.shapes.medium)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(game.name, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            val sub = listOfNotNull(game.releaseYear?.toString(), game.abbreviation).joinToString(" · ")
            if (sub.isNotEmpty()) Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        trailing?.invoke()
    }
}

@Composable
fun UserListItem(user: User, onClick: () -> Unit, subtitle: String? = null) {
    Row(rowModifier(onClick), verticalAlignment = Alignment.CenterVertically) {
        RemoteImage(user.iconUrl ?: user.imageUrl, contentDescription = null, placeholderSeed = user.name, modifier = Modifier.size(44.dp), shape = CircleShape)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            UserNameText(user)
            val sub = subtitle ?: listOfNotNull(user.countryName, user.pronouns).joinToString(" · ")
            if (sub.isNotEmpty()) Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

/** Names of the players of a run, resolving user IDs through [players] when available. */
fun Run.playerNames(players: Map<String, Player> = emptyMap(), embedded: List<Player> = emptyList(), guestLabel: String = "guest"): String =
    if (embedded.isNotEmpty()) embedded.joinToString { it.name }
    else this.players.joinToString { ref ->
        when (ref) {
            is PlayerRef.UserRef -> players[ref.id]?.name ?: ref.displayName ?: ref.id
            is PlayerRef.GuestRef -> "${ref.name} ($guestLabel)"
        }
    }

/** A ranked leaderboard row: place, players, time and run metadata. */
@Composable
fun LeaderboardRow(
    place: Int,
    run: Run,
    playerNames: String,
    timing: TimingMethod,
    showMillis: Boolean,
    subtitle: String?,
    onClick: () -> Unit,
    selected: Boolean = false,
    avatarUrl: String? = null,
    showAvatar: Boolean = false,
) {
    Row(
        rowModifier(onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PlaceBadge(place, size = 30.dp)
        Spacer(Modifier.width(10.dp))
        if (showAvatar) {
            RemoteImage(avatarUrl, contentDescription = null, placeholderSeed = playerNames, modifier = Modifier.size(38.dp), shape = CircleShape)
            Spacer(Modifier.width(10.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                playerNames, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (run.videoLinks.isNotEmpty()) {
            Icon(Icons.Rounded.Videocam, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            run.formattedTime(timing, showMillis), style = TimerTextStyles.Row.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold),
            color = if (place == 1) com.speedrunmobile.core.designsystem.theme.SpeedrunTheme.colors.podiumGold else MaterialTheme.colorScheme.onSurface,
        )
    }
}

/** A run from a feed (latest runs, user history) with game/category context. */
@Composable
fun RunFeedItem(detail: RunDetail, onClick: () -> Unit) {
    val run = detail.run
    com.speedrunmobile.core.designsystem.component.SrCard(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 5.dp), onClick = onClick,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(10.dp),
    ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        RemoteImage(detail.game?.coverUrl, contentDescription = null, placeholderSeed = detail.game?.name ?: run.gameId, modifier = Modifier.size(width = 46.dp, height = 62.dp), shape = MaterialTheme.shapes.medium)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(detail.game?.name ?: run.gameId, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                listOfNotNull(detail.category?.name, detail.level?.name).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1,
            )
            Text(
                run.playerNames(embedded = detail.players, guestLabel = stringResource(R.string.ui_guest)),
                style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(run.formattedTime(null, detail.gameRuleset?.showMilliseconds ?: false), style = TimerTextStyles.Row.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold))
            Spacer(Modifier.size(4.dp))
            if (run.status.type != RunStatusType.VERIFIED) {
                Pill(run.status.type.label(), run.status.type.color())
            } else {
                run.date?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
        }
    }
    }
}

/** Cover card for horizontal carousels. */
@Composable
fun GameCoverCard(title: String, coverUrl: String?, onClick: () -> Unit, modifier: Modifier = Modifier, subtitle: String? = null, badge: String? = null) {
    com.speedrunmobile.core.designsystem.component.CoverCard(title, coverUrl, onClick, modifier.padding(horizontal = 4.dp), width = 124.dp, subtitle = subtitle, badge = badge)
}
