package com.speedrunmobile.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Brand palette: "Neon Split" — violet energy, teal precision, amber trophies.
internal val Violet40 = Color(0xFF5B3FE0)
internal val Violet80 = Color(0xFFB7A6FF)
internal val Violet90 = Color(0xFFE5DEFF)
internal val Violet20 = Color(0xFF2A1A80)
internal val Teal40 = Color(0xFF007A66)
internal val Teal80 = Color(0xFF3EF0CB)
internal val Teal90 = Color(0xFFB8FFEF)
internal val Amber40 = Color(0xFF8A5A00)
internal val Amber80 = Color(0xFFFFC45C)
internal val Red40 = Color(0xFFBA1A1A)
internal val Red80 = Color(0xFFFFB4AB)

internal val Ink0 = Color(0xFF07080C)
internal val Ink5 = Color(0xFF0C0E14)
internal val Ink10 = Color(0xFF12151D)
internal val Ink15 = Color(0xFF181C26)
internal val Ink20 = Color(0xFF1F2430)
internal val Ink30 = Color(0xFF2B3140)
internal val Ink60 = Color(0xFF8B93A7)
internal val Ink90 = Color(0xFFE3E6EE)
internal val Paper = Color(0xFFF7F7FB)
internal val Paper2 = Color(0xFFEDEEF5)

/**
 * Speedrun-specific semantic colors that Material does not model: timing deltas, golds and podium.
 */
@Immutable
data class SpeedrunColors(
    val ahead: Color,
    val aheadLosing: Color,
    val behind: Color,
    val behindGaining: Color,
    val gold: Color,
    val podiumGold: Color,
    val podiumSilver: Color,
    val podiumBronze: Color,
    val verified: Color,
    val pending: Color,
    val rejected: Color,
    val local: Color,
)

internal val DarkSpeedrunColors = SpeedrunColors(
    ahead = Color(0xFF2BD67B),
    aheadLosing = Color(0xFF7FE0A8),
    behind = Color(0xFFFF5A5F),
    behindGaining = Color(0xFFFF9A9D),
    gold = Color(0xFFF5C542),
    podiumGold = Color(0xFFF5C542),
    podiumSilver = Color(0xFFC9D1DE),
    podiumBronze = Color(0xFFD9925B),
    verified = Color(0xFF2BD67B),
    pending = Color(0xFFFFC45C),
    rejected = Color(0xFFFF5A5F),
    local = Color(0xFF3EF0CB),
)

internal val LightSpeedrunColors = SpeedrunColors(
    ahead = Color(0xFF0E8A4A),
    aheadLosing = Color(0xFF4FA875),
    behind = Color(0xFFC62828),
    behindGaining = Color(0xFFE06666),
    gold = Color(0xFFB8860B),
    podiumGold = Color(0xFFB8860B),
    podiumSilver = Color(0xFF6E7787),
    podiumBronze = Color(0xFF9A5B2C),
    verified = Color(0xFF0E8A4A),
    pending = Color(0xFF9A6A00),
    rejected = Color(0xFFC62828),
    local = Color(0xFF007A66),
)

val LocalSpeedrunColors = staticCompositionLocalOf { DarkSpeedrunColors }
