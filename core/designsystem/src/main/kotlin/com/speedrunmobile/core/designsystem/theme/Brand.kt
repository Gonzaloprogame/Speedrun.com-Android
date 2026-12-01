package com.speedrunmobile.core.designsystem.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import kotlin.math.abs

/** Brand gradients. Violet energy → teal precision is the signature of Speedrun Mobile. */
object Brand {
    val Violet = Color(0xFF7C5CFF)
    val VioletDeep = Color(0xFF4B2FD6)
    val Teal = Color(0xFF2FE6C0)
    val Pink = Color(0xFFFF5FA2)
    val Amber = Color(0xFFFFC145)
    val Orange = Color(0xFFFF7A45)

    val primaryGradient = Brush.linearGradient(listOf(Violet, Teal))
    val warmGradient = Brush.linearGradient(listOf(Pink, Amber))
    val goldGradient = Brush.linearGradient(listOf(Color(0xFFFFE08A), Color(0xFFF5B800), Color(0xFFE08E00)))
    val silverGradient = Brush.linearGradient(listOf(Color(0xFFF2F5FA), Color(0xFFAEB8C8)))
    val bronzeGradient = Brush.linearGradient(listOf(Color(0xFFF1B07A), Color(0xFFB8682E)))

    /** Deterministic pair of colors for placeholders (same name → same colors). */
    private val palette = listOf(
        Violet to Teal, Pink to Violet, Teal to Color(0xFF2F80FF), Orange to Pink,
        Color(0xFF2F80FF) to Violet, Amber to Orange, Color(0xFF00B894) to Teal, Color(0xFF9B5CFF) to Pink,
    )

    fun pairFor(seed: String): Pair<Color, Color> = palette[abs(seed.hashCode()) % palette.size]
    fun gradientFor(seed: String): Brush = pairFor(seed).let { Brush.linearGradient(listOf(it.first, it.second)) }
}

/** Soft card border that catches the light like glass. */
@Composable
@ReadOnlyComposable
fun glassBorder(): Brush {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return if (dark) {
        Brush.linearGradient(listOf(Color.White.copy(alpha = 0.14f), Color.White.copy(alpha = 0.03f), Brand.Violet.copy(alpha = 0.18f)))
    } else {
        Brush.linearGradient(listOf(Color.Black.copy(alpha = 0.08f), Color.Black.copy(alpha = 0.03f), Brand.Violet.copy(alpha = 0.18f)))
    }
}

internal fun Color.luminance(): Float = 0.2126f * red + 0.7152f * green + 0.0722f * blue

/** Initials for placeholders: "Super Mario 64" → "SM", "celeste" → "CE". */
fun initialsOf(text: String): String {
    val words = text.split(Regex("[\\s:\\-_.]+")).filter { it.isNotBlank() }
    return when {
        words.isEmpty() -> "?"
        words.size == 1 -> words[0].take(2).uppercase()
        else -> (words[0].take(1) + words[1].take(1)).uppercase()
    }
}
