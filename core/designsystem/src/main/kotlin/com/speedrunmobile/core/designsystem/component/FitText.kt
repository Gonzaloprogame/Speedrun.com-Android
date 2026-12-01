package com.speedrunmobile.core.designsystem.component

import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp

/**
 * Single-line text that shrinks (down to [minFontSize]) instead of wrapping mid-word or being
 * clipped. Used for big times, tab labels, stat captions and button labels, which must stay
 * readable with long translations, narrow screens and large system font sizes.
 */
@Composable
fun FitText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    minFontSize: TextUnit = 9.sp,
    textAlign: TextAlign? = null,
    fontWeight: FontWeight? = null,
) {
    val max = if (style.fontSize.isSpecified) style.fontSize else 14.sp
    Text(
        text = text,
        modifier = modifier,
        color = color,
        style = style,
        fontWeight = fontWeight,
        textAlign = textAlign,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        autoSize = TextAutoSize.StepBased(minFontSize = minOf(minFontSize.value, max.value).sp, maxFontSize = max, stepSize = 0.5.sp),
    )
}
