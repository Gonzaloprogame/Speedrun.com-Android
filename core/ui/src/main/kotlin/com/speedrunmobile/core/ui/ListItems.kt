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
        RemoteImage(game.coverUrl, contentDescription = null, modifier = Modifier.size(width = 44.dp, height = 58.dp))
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
        if (user.iconUrl != null) {
            RemoteImage(user.iconUrl, contentDescription = null, modifier = Modifier.size(40.dp), shape = CircleShape)
        } else {
            Icon(Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(40.dp))
        }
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
) {
    Row(
        rowModifier(onClick).then(if (selected) Modifier else Modifier),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PlaceBadge(place)
        Spacer(Modifier.width(12.dp))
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
        Text(run.formattedTime(timing, showMillis), style = TimerTextStyles.Row)
    }
}

/** A run from a feed (latest runs, user history) with game/category context. */
@Composable
fun RunFeedItem(detail: RunDetail, onClick: () -> Unit) {
    val run = detail.run
    Row(rowModifier(onClick), verticalAlignment = Alignment.CenterVertically) {
        RemoteImage(detail.game?.coverUrl, contentDescription = null, modifier = Modifier.size(width = 40.dp, height = 52.dp))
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
        Column(horizontalAlignment = Alignment.End) {
            Text(run.formattedTime(null, detail.gameRuleset?.showMilliseconds ?: false), style = TimerTextStyles.Row)
            if (run.status.type != RunStatusType.VERIFIED) {
                Pill(run.status.type.label(), run.status.type.color())
            } else {
                run.date?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
        }
    }
}

/** Cover card for horizontal carousels. */
@Composable
fun GameCoverCard(title: String, coverUrl: String?, onClick: () -> Unit, modifier: Modifier = Modifier, subtitle: String? = null) {
    Column(
        modifier.width(112.dp).clickable(role = Role.Button, onClick = onClick).semantics(mergeDescendants = true) {}.padding(4.dp),
    ) {
        RemoteImage(coverUrl, contentDescription = null, modifier = Modifier.fillMaxWidth().size(width = 104.dp, height = 140.dp), shape = MaterialTheme.shapes.medium)
        Spacer(Modifier.size(6.dp))
        Text(title, style = MaterialTheme.typography.labelLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
