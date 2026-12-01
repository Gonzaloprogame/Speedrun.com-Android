package com.speedrunmobile.app.audit

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.AdaptiveIconDrawable
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.speedrunmobile.app.R
import com.speedrunmobile.core.designsystem.component.GradientIcon
import com.speedrunmobile.core.designsystem.component.SegmentProgress
import com.speedrunmobile.core.designsystem.theme.Brand
import com.speedrunmobile.core.designsystem.theme.JetBrainsMono
import com.speedrunmobile.core.designsystem.theme.SpaceGrotesk
import com.speedrunmobile.core.designsystem.theme.SpeedrunTheme
import java.io.File
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper

/**
 * Google Play graphics: 512×512 icon (from the adaptive launcher icon) and the 1024×500 feature
 * graphic. Opt-in: ./gradlew :app:testDebugUnitTest -PstoreAssets=true --tests '*Store*'
 * Output: app/build/outputs/store/graphics/.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StoreGraphicsTest {

    private val out = File("build/outputs/store/graphics").apply { mkdirs() }

    @Before fun enabled() = assumeTrue(System.getProperty("storeAssets") == "true")

    @Test fun icon512() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val icon = ContextCompat.getDrawable(context, R.mipmap.ic_launcher) as AdaptiveIconDrawable
        val size = 512
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        // Play applies its own rounded mask to a full-bleed square. A slight zoom into the 108dp
        // layers keeps the whole glyph (including the speed lines) inside the visible area.
        val bleed = (size * 0.06f).toInt()
        listOfNotNull(icon.background, icon.foreground).forEach {
            it.setBounds(-bleed, -bleed, size + bleed, size + bleed)
            it.draw(canvas)
        }
        File(out, "icon-512.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun featureGraphicEs() = feature("es", "Leaderboards de speedrun.com y un timer con splits para practicar", "feature-graphic-es.png")

    @Test fun featureGraphicEn() = feature("en", "speedrun.com leaderboards and a split timer to practice your runs", "feature-graphic-en.png")

    private fun feature(lang: String, tagline: String, file: String) {
        RuntimeEnvironment.setQualifiers("$lang-w1024dp-h500dp-land-mdpi")
        ActivityScenario.launch(ComponentActivity::class.java).use { scenario ->
            scenario.onActivity { it.setContent { SpeedrunTheme(darkTheme = true) { FeatureGraphic(tagline) } } }
            repeat(4) { ShadowLooper.idleMainLooper() }
            scenario.onActivity { activity ->
                val view = activity.window.decorView
                val bitmap = Bitmap.createBitmap(1024, 500, Bitmap.Config.ARGB_8888)
                view.draw(Canvas(bitmap))
                File(out, file).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            }
        }
    }
}

@Composable
private fun FeatureGraphic(tagline: String) {
    Box(
        Modifier.fillMaxSize()
            .background(Brush.linearGradient(listOf(Color(0xFF0C0E14), Color(0xFF1A1240), Color(0xFF0B2A2B)))),
    ) {
        // Soft brand glows.
        Box(Modifier.size(420.dp).offset(x = 640.dp, y = (-120).dp).clip(CircleShape).background(Brush.radialGradient(listOf(Brand.Violet.copy(alpha = 0.45f), Color.Transparent))))
        Box(Modifier.size(360.dp).offset(x = (-120).dp, y = 260.dp).clip(CircleShape).background(Brush.radialGradient(listOf(Brand.Teal.copy(alpha = 0.30f), Color.Transparent))))
        Row(Modifier.fillMaxSize().padding(horizontal = 56.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GradientIcon(Icons.Rounded.Timer, Brand.primaryGradient, size = 64.dp)
                    Spacer(Modifier.width(18.dp))
                    Text(
                        "Speedrun Mobile",
                        style = TextStyle(fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold, fontSize = 46.sp, color = Color.White),
                    )
                }
                Spacer(Modifier.height(18.dp))
                Text(tagline, style = TextStyle(fontFamily = SpaceGrotesk, fontWeight = FontWeight.Medium, fontSize = 22.sp, lineHeight = 30.sp, color = Color.White.copy(alpha = 0.78f)))
                Spacer(Modifier.height(26.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    GradientIcon(Icons.Rounded.Leaderboard, Brush.linearGradient(listOf(Brand.Violet, Color(0xFF2F80FF))), size = 44.dp)
                    GradientIcon(Icons.Rounded.EmojiEvents, Brand.goldGradient, size = 44.dp)
                    GradientIcon(Icons.Rounded.Timer, Brand.warmGradient, size = 44.dp)
                }
            }
            Column(
                Modifier.width(360.dp).clip(RoundedCornerShape(28.dp)).background(Color.White.copy(alpha = 0.06f)).padding(26.dp),
                horizontalAlignment = Alignment.End,
            ) {
                listOf("Forest Path" to "-1.2", "Crystal Cave" to "-0.4", "Sky Bridge" to "+0.3").forEach { (name, delta) ->
                    Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(name, style = TextStyle(fontFamily = SpaceGrotesk, fontSize = 17.sp, color = Color.White.copy(alpha = 0.8f)), modifier = Modifier.weight(1f))
                        Text(delta, style = TextStyle(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = if (delta.startsWith("-")) Color(0xFF3EE08F) else Color(0xFFFF6B6B)))
                    }
                }
                Spacer(Modifier.height(10.dp))
                SegmentProgress(total = 5, completed = 3, goldIndices = setOf(1))
                Spacer(Modifier.height(8.dp))
                Text(
                    "12:34.56",
                    style = TextStyle(fontFamily = JetBrainsMono, fontWeight = FontWeight.ExtraBold, fontSize = 56.sp, letterSpacing = (-2).sp, brush = Brand.goldGradient),
                )
            }
        }
    }
}
