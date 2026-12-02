package com.speedrunmobile.core.ui.share

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.speedrunmobile.core.common.TimeFormat
import com.speedrunmobile.core.model.SplitSet
import com.speedrunmobile.core.ui.R
import com.speedrunmobile.core.designsystem.R as DsR

/** Content of a shareable image card. */
sealed interface ShareCard {
    /** A local personal best from the timer: always labelled as a local, unofficial result. */
    data class PersonalBest(
        val gameName: String,
        val categoryName: String,
        val setName: String,
        val pbNanos: Long,
        val sumOfBestNanos: Long?,
        val attempts: Int,
        val segments: List<SegmentLine>,
    ) : ShareCard

    /** A run published on speedrun.com (status as returned by the API, with attribution). */
    data class OfficialRun(
        val gameName: String,
        val categoryName: String,
        val time: String,
        val runners: String,
        val verified: Boolean,
        val date: String?,
        val platform: String?,
        val weblink: String,
    ) : ShareCard

    data class SegmentLine(val name: String, val bestSegmentNanos: Long?, val pbSplitNanos: Long?)

    companion object {
        fun fromSplitSet(set: SplitSet): PersonalBest? {
            val pb = set.pbNanos ?: return null
            return PersonalBest(
                gameName = set.gameName.ifBlank { set.name }, categoryName = set.categoryName, setName = set.name,
                pbNanos = pb, sumOfBestNanos = set.sumOfBestNanos, attempts = set.attemptCount,
                segments = set.segments.map { SegmentLine(it.name, it.bestSegmentNanos, it.pbSplitNanos) },
            )
        }
    }
}

/** Draws [ShareCard]s as 1080×1350 PNG-ready bitmaps in the app's visual style. */
object ShareCardRenderer {
    const val WIDTH = 1080
    const val HEIGHT = 1350
    private const val M = 80f // side margin
    private val VIOLET = 0xFF7C5CFF.toInt()
    private val TEAL = 0xFF2FE6C0.toInt()
    private val GOLD_1 = 0xFFFFE08A.toInt()
    private val GOLD_2 = 0xFFF5B800.toInt()
    private val GREEN = 0xFF22C55E.toInt()
    private val MUTED = 0xFFB9B4D8.toInt()

    fun render(context: Context, card: ShareCard): Bitmap {
        val bmp = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val sans = ResourcesCompat.getFont(context, DsR.font.space_grotesk) ?: Typeface.DEFAULT
        val mono = ResourcesCompat.getFont(context, DsR.font.jetbrains_mono) ?: Typeface.MONOSPACE
        fun paint(tf: Typeface, size: Float, weight: Int, color: Int = 0xFFFFFFFF.toInt()) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tf; textSize = size; this.color = color
            runCatching { fontVariationSettings = "'wght' $weight" }
        }
        background(c)
        brand(c, paint(sans, 40f, 700), context)

        var y = 236f
        val (overline, accent) = when (card) {
            is ShareCard.PersonalBest -> context.getString(R.string.share_my_pb) to TEAL
            is ShareCard.OfficialRun -> context.getString(R.string.share_official_run) to VIOLET
        }
        pill(c, M, y, overline, paint(sans, 30f, 700, accent), accent)
        y += 96f
        val game = when (card) { is ShareCard.PersonalBest -> card.gameName; is ShareCard.OfficialRun -> card.gameName }
        val category = when (card) { is ShareCard.PersonalBest -> card.categoryName.ifBlank { card.setName }; is ShareCard.OfficialRun -> card.categoryName }
        y = fitText(c, game, M, y, paint(sans, 72f, 700), WIDTH - 2 * M, minSize = 44f)
        y = fitText(c, category, M, y + 10f, paint(sans, 46f, 500, 0xFFD6CFFF.toInt()), WIDTH - 2 * M, minSize = 30f)

        // big time with the gold gradient
        val time = when (card) { is ShareCard.PersonalBest -> TimeFormat.formatTimer(card.pbNanos, 2); is ShareCard.OfficialRun -> card.time }
        val tp = paint(mono, 168f, 800)
        while (tp.measureText(time) > WIDTH - 2 * M && tp.textSize > 80f) tp.textSize -= 4f
        val ty = y + 24f + tp.textSize * 0.82f
        tp.shader = LinearGradient(M, ty - tp.textSize, M + tp.measureText(time), ty, intArrayOf(GOLD_1, GOLD_2, 0xFFE08E00.toInt()), null, Shader.TileMode.CLAMP)
        c.drawText(time, M, ty, tp)
        y = ty + 44f

        when (card) {
            is ShareCard.PersonalBest -> {
                val stats = buildList {
                    card.sumOfBestNanos?.let { add(context.getString(R.string.share_sum_of_best) to TimeFormat.formatTimer(it, 2)) }
                    add(context.getString(R.string.share_attempts) to card.attempts.toString())
                    add(context.getString(R.string.share_segments) to card.segments.size.toString())
                }
                y = statChips(c, stats, y, paint(sans, 26f, 500, MUTED), paint(mono, 38f, 700))
                y = segmentTable(c, card.segments, y + 28f, paint(sans, 32f, 500), paint(mono, 32f, 700), paint(sans, 24f, 600, MUTED), context)
                footer(c, context.getString(R.string.share_local_note), context.getString(R.string.share_made_with), paint(sans, 28f, 500, TEAL), paint(sans, 26f, 500, MUTED))
            }
            is ShareCard.OfficialRun -> {
                y = fitText(c, card.runners, M, y + 10f, paint(sans, 56f, 700, 0xFFFFFFFF.toInt()), WIDTH - 2 * M, minSize = 32f)
                val status = context.getString(if (card.verified) R.string.share_verified else R.string.share_pending)
                val statusPaint = paint(sans, 30f, 700, if (card.verified) GREEN else 0xFFFFC145.toInt())
                pill(c, M, y + 40f + statusPaint.textSize + 30f, status, statusPaint, statusPaint.color)
                y += 40f + statusPaint.textSize + 30f + 40f
                val details = listOfNotNull(card.platform, card.date).joinToString("  ·  ")
                if (details.isNotBlank()) y = fitText(c, details, M, y, paint(sans, 36f, 500, MUTED), WIDTH - 2 * M, minSize = 24f)
                fitText(c, card.weblink.removePrefix("https://").removePrefix("www."), M, y + 30f, paint(mono, 30f, 600, TEAL), WIDTH - 2 * M, minSize = 18f)
                footer(c, context.getString(R.string.share_data_note), context.getString(R.string.share_made_with), paint(sans, 28f, 500, MUTED), paint(sans, 26f, 500, MUTED))
            }
        }
        return bmp
    }

    private fun background(c: Canvas) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = LinearGradient(0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(), intArrayOf(0xFF0C0E14.toInt(), 0xFF1A1240.toInt(), 0xFF0B2A2B.toInt()), null, Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(), p)
        fun glow(x: Float, y: Float, r: Float, color: Int) {
            p.shader = RadialGradient(x, y, r, intArrayOf(color, color and 0x00FFFFFF), null, Shader.TileMode.CLAMP)
            c.drawCircle(x, y, r, p)
        }
        glow(WIDTH * 0.85f, 120f, 620f, 0x667C5CFF)
        glow(100f, HEIGHT - 80f, 520f, 0x442FE6C0)
    }

    /** Small stopwatch mark + "Speedrun Mobile" wordmark. */
    private fun brand(c: Canvas, text: Paint, context: Context) {
        val cx = M + 34f; val cy = 118f
        val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 9f; color = 0xFFB6A7FF.toInt() }
        c.drawCircle(cx, cy, 28f, ring)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = TEAL }
        c.drawRoundRect(RectF(cx - 12f, cy - 50f, cx + 12f, cy - 38f), 4f, 4f, fill)
        val chev = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 8f; color = TEAL; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
        val path = android.graphics.Path().apply { moveTo(cx - 9f, cy - 13f); lineTo(cx + 9f, cy); lineTo(cx - 9f, cy + 13f) }
        c.drawPath(path, chev)
        val a = "Speedrun "; c.drawText(a, cx + 50f, cy + 14f, text)
        val w = text.measureText(a)
        c.drawText("Mobile", cx + 50f + w, cy + 14f, Paint(text).apply { color = TEAL })
    }

    private fun pill(c: Canvas, x: Float, top: Float, label: String, text: Paint, color: Int) {
        val w = text.measureText(label) + 48f; val h = text.textSize + 30f
        val r = RectF(x, top - h, x + w, top)
        c.drawRoundRect(r, h / 2, h / 2, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = (color and 0x00FFFFFF) or 0x2E000000 })
        c.drawRoundRect(r, h / 2, h / 2, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 3f; this.color = (color and 0x00FFFFFF) or (0x99 shl 24) })
        c.drawText(label, x + 24f, top - 15f - text.descent() / 2, text)
    }

    /** Draws a single line, shrinking it (then ellipsizing) to fit; returns the next baseline. */
    private fun fitText(c: Canvas, text: String, x: Float, top: Float, p: Paint, maxW: Float, minSize: Float): Float {
        while (p.measureText(text) > maxW && p.textSize > minSize) p.textSize -= 2f
        var t = text
        if (p.measureText(t) > maxW) {
            while (t.isNotEmpty() && p.measureText("$t…") > maxW) t = t.dropLast(1)
            t = "$t…"
        }
        val baseline = top + p.textSize
        c.drawText(t, x, baseline, p)
        return baseline + p.textSize * 0.25f
    }

    private fun statChips(c: Canvas, stats: List<Pair<String, String>>, top: Float, label: Paint, value: Paint): Float {
        val gap = 20f
        val w = (WIDTH - 2 * M - gap * (stats.size - 1)) / stats.size
        val h = 112f
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x1AFFFFFF }
        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2f; color = 0x33FFFFFF }
        stats.forEachIndexed { i, (l, v) ->
            val x = M + i * (w + gap)
            val r = RectF(x, top, x + w, top + h)
            c.drawRoundRect(r, 28f, 28f, bg); c.drawRoundRect(r, 28f, 28f, border)
            val vp = Paint(value).apply { while (measureText(v) > w - 40f && textSize > 22f) textSize -= 2f }
            c.drawText(v, x + 24f, top + 54f, vp)
            val lp = Paint(label).apply { while (measureText(l) > w - 40f && textSize > 16f) textSize -= 1f }
            c.drawText(l, x + 24f, top + 92f, lp)
        }
        return top + h
    }

    private fun segmentTable(c: Canvas, segments: List<ShareCard.SegmentLine>, top: Float, name: Paint, time: Paint, header: Paint, context: Context): Float {
        val rowH = 60f
        val space = (HEIGHT - 150f) - (top + 50f) // stop above the footer line
        val fitting = (space / rowH).toInt().coerceAtLeast(1)
        val maxRows = if (segments.size > fitting) fitting - 1 else fitting // keep a line for "+N"
        val shown = segments.take(maxRows)
        val colPb = WIDTH - M
        val colBest = WIDTH - M - 230f
        c.drawText(context.getString(R.string.share_col_segment), M, top + 30f, header)
        val hb = context.getString(R.string.share_col_best); c.drawText(hb, colBest - header.measureText(hb), top + 30f, header)
        val hp = context.getString(R.string.share_col_pb); c.drawText(hp, colPb - header.measureText(hp), top + 30f, header)
        var y = top + 50f
        val line = Paint().apply { color = 0x22FFFFFF; strokeWidth = 2f }
        val gold = Paint(time).apply { color = GOLD_2 }
        shown.forEach { s ->
            c.drawLine(M, y, WIDTH - M, y, line)
            val base = y + 43f
            var n = s.name
            while (n.isNotEmpty() && name.measureText(n) > colBest - M - 200f) n = n.dropLast(1)
            c.drawText(if (n.length < s.name.length) "$n…" else n, M, base, name)
            s.bestSegmentNanos?.let { val t = TimeFormat.formatTimer(it, 2); c.drawText(t, colBest - gold.measureText(t), base, gold) }
            s.pbSplitNanos?.let { val t = TimeFormat.formatTimer(it, 2); c.drawText(t, colPb - time.measureText(t), base, time) }
            y += rowH
        }
        if (segments.size > maxRows) c.drawText("+${segments.size - maxRows}", M, y + 40f, header)
        return y
    }

    private fun footer(c: Canvas, note: String, madeWith: String, notePaint: Paint, madePaint: Paint) {
        val y = HEIGHT - 140f
        c.drawLine(M, y, WIDTH - M, y, Paint().apply { color = 0x33FFFFFF; strokeWidth = 2f })
        var n = note
        while (notePaint.measureText(n) > WIDTH - 2 * M && notePaint.textSize > 18f) notePaint.textSize -= 1f
        c.drawText(n, M, y + 50f, notePaint)
        c.drawText(madeWith, M, y + 96f, madePaint)
    }
}
