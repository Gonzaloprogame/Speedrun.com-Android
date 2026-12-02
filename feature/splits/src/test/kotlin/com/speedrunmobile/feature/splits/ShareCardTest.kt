package com.speedrunmobile.feature.splits

import android.graphics.Bitmap
import androidx.test.core.app.ApplicationProvider
import com.speedrunmobile.core.model.Segment
import com.speedrunmobile.core.model.SplitSet
import com.speedrunmobile.core.ui.share.ShareCard
import com.speedrunmobile.core.ui.share.ShareCardRenderer
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "es")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ShareCardTest {
    private val s = 1_000_000_000L
    private val set = SplitSet(
        1, "Pixel Quest Any%", "Pixel Quest", "Any%", null, null, 0, 42,
        listOf(
            Segment(1, "Forest Path", 0, 58 * s, 56 * s), Segment(2, "Crystal Cave", 1, 150 * s, 88 * s),
            Segment(3, "Sky Bridge", 2, 225 * s, 72 * s), Segment(4, "Lava Keep", 3, 300 * s, 70 * s),
            Segment(5, "Final Boss with a very long segment name", 4, 420 * s, 115 * s), Segment(6, "Credits", 5, 430 * s, 9 * s), Segment(7, "Epilogue", 6, 440 * s, 9 * s), Segment(8, "Bonus", 7, 450 * s, 9 * s),
        ),
        0, 0,
    )

    private fun save(b: Bitmap, name: String) =
        File("build/outputs/share").apply { mkdirs() }.resolve(name).outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }

    @Test fun personalBestCardFromSplits() {
        val card = ShareCard.fromSplitSet(set)!!
        assertEquals(450 * s, card.pbNanos)
        assertEquals(8, card.segments.size)
        val b = ShareCardRenderer.render(ApplicationProvider.getApplicationContext(), card)
        assertEquals(1080, b.width); assertEquals(1350, b.height)
        assertNotEquals(b.getPixel(0, 0), b.getPixel(540, 700)) // something was drawn
        save(b, "pb_card.png")
    }

    @Test fun noCardWithoutPb() {
        assertNull(ShareCard.fromSplitSet(set.copy(segments = set.segments.map { it.copy(pbSplitNanos = null) })))
    }

    @Test fun officialRunCard() {
        val card = ShareCard.OfficialRun("Pixel Quest", "Any%", "46:11.000", "Nova", verified = true, date = "2026-11-25", platform = "Console", weblink = "https://www.speedrun.com/pq/run/abc123")
        val b = ShareCardRenderer.render(ApplicationProvider.getApplicationContext(), card)
        assertEquals(1350, b.height)
        save(b, "run_card.png")
    }
}
