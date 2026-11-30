package com.speedrunmobile.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.speedrunmobile.core.designsystem.R

/*
 * Brand typography (both SIL Open Font License, see /licenses):
 *  - Space Grotesk: geometric, slightly technical display face for titles and labels.
 *  - JetBrains Mono: monospaced digits for times, so numbers never jitter while a timer runs.
 * Both are variable fonts; each weight is a variation instance of the same file.
 */
@OptIn(ExperimentalTextApi::class)
private fun variable(res: Int, weight: Int) =
    Font(res, FontWeight(weight), variationSettings = FontVariation.Settings(FontVariation.weight(weight)))

val SpaceGrotesk = FontFamily(
    variable(R.font.space_grotesk, 400),
    variable(R.font.space_grotesk, 500),
    variable(R.font.space_grotesk, 600),
    variable(R.font.space_grotesk, 700),
)

val JetBrainsMono = FontFamily(
    variable(R.font.jetbrains_mono, 400),
    variable(R.font.jetbrains_mono, 500),
    variable(R.font.jetbrains_mono, 700),
    variable(R.font.jetbrains_mono, 800),
)

private val base = Typography()

private fun TextStyle.display(weight: FontWeight, spacing: Float = 0f) =
    copy(fontFamily = SpaceGrotesk, fontWeight = weight, letterSpacing = spacing.sp)

val SpeedrunTypography = Typography(
    displayLarge = base.displayLarge.display(FontWeight.Bold, -1.5f),
    displayMedium = base.displayMedium.display(FontWeight.Bold, -1f),
    displaySmall = base.displaySmall.display(FontWeight.Bold, -0.5f),
    headlineLarge = base.headlineLarge.display(FontWeight.Bold, -0.5f),
    headlineMedium = base.headlineMedium.display(FontWeight.Bold, -0.3f),
    headlineSmall = base.headlineSmall.display(FontWeight.Bold, -0.2f),
    titleLarge = base.titleLarge.display(FontWeight.Bold),
    titleMedium = base.titleMedium.display(FontWeight.SemiBold),
    titleSmall = base.titleSmall.display(FontWeight.SemiBold),
    labelLarge = base.labelLarge.display(FontWeight.SemiBold, 0.2f),
    labelMedium = base.labelMedium.display(FontWeight.Medium, 0.3f),
    labelSmall = base.labelSmall.display(FontWeight.Medium, 0.6f),
)

/** Monospaced styles for every time shown in the app. */
object TimerTextStyles {
    val Main = TextStyle(fontFamily = JetBrainsMono, fontWeight = FontWeight.ExtraBold, fontSize = 64.sp, letterSpacing = (-2).sp)
    val Large = TextStyle(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold, fontSize = 40.sp, letterSpacing = (-1).sp)
    val Segment = TextStyle(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold, fontSize = 22.sp)
    val Row = TextStyle(fontFamily = JetBrainsMono, fontWeight = FontWeight.Medium, fontSize = 15.sp)
    val Small = TextStyle(fontFamily = JetBrainsMono, fontWeight = FontWeight.Medium, fontSize = 12.sp)
}

/** Small uppercase "overline" label used above section content and in hero headers. */
val OverlineStyle = TextStyle(fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold, fontSize = 11.sp, letterSpacing = 1.6.sp)
