package com.speedrunmobile.core.domain.splits

import com.speedrunmobile.core.model.Attempt
import com.speedrunmobile.core.model.AttemptSegmentTime
import com.speedrunmobile.core.model.Segment
import com.speedrunmobile.core.model.SplitSet
import org.w3c.dom.Document
import org.w3c.dom.Element
import java.io.InputStream
import java.io.OutputStream
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory
import javax.xml.transform.OutputKeys
import javax.xml.transform.TransformerFactory
import javax.xml.transform.dom.DOMSource
import javax.xml.transform.stream.StreamResult

class SplitsFormatException(message: String) : Exception(message)

data class SplitsDocument(val splitSet: SplitSet, val attempts: List<Attempt>)

/**
 * Reader/writer for LiveSplit `.lss` files (XML, `Run version="1.7.0"`), verified against
 * LiveSplit's `XMLRunSaver`, `Time.ToXml`, `Attempt.ToXml` and `IndexedTime`:
 *
 * - Segments/Segment: Name, SplitTimes/SplitTime[@name="Personal Best"]/RealTime,
 *   BestSegmentTime/RealTime, SegmentHistory/Time[@id]/RealTime (segment duration per attempt).
 * - AttemptHistory/Attempt[@id, @started, @ended]/RealTime (final time, absent when reset).
 * - Times are .NET TimeSpan strings: `[-][d.]hh:mm:ss[.fffffff]`.
 * - Dates use `MM/dd/yyyy HH:mm:ss` in UTC (InvariantCulture).
 *
 * Only real time is imported/exported; game time is ignored because the local timer measures
 * real time. Auto splitter settings, icons and layouts are not supported.
 */
object LiveSplitCodec {
    const val PERSONAL_BEST = "Personal Best"
    private val dateFormat = DateTimeFormatter.ofPattern("MM/dd/yyyy HH:mm:ss", Locale.US)

    // ---- TimeSpan ----

    fun parseTimeSpan(text: String?): Long? {
        val t = text?.trim().orEmpty()
        if (t.isEmpty()) return null
        val negative = t.startsWith("-")
        val body = t.removePrefix("-")
        val colon = body.split(':')
        if (colon.size != 3) return null
        var days = 0L
        val hoursPart = colon[0]
        val hours = if (hoursPart.contains('.')) {
            val (d, h) = hoursPart.split('.', limit = 2)
            days = d.toLongOrNull() ?: return null
            h.toLongOrNull() ?: return null
        } else hoursPart.toLongOrNull() ?: return null
        val minutes = colon[1].toLongOrNull() ?: return null
        val secParts = colon[2].split('.', limit = 2)
        val seconds = secParts[0].toLongOrNull() ?: return null
        val fraction = if (secParts.size == 2) {
            val f = secParts[1].take(9)
            if (f.any { !it.isDigit() }) return null
            f.padEnd(9, '0').toLong()
        } else 0L
        val total = (((days * 24 + hours) * 60 + minutes) * 60 + seconds) * 1_000_000_000L + fraction
        return if (negative) -total else total
    }

    fun formatTimeSpan(nanos: Long): String {
        val negative = nanos < 0
        val abs = kotlin.math.abs(nanos)
        val ticks = abs / 100 // .NET ticks are 100ns
        val totalSeconds = ticks / 10_000_000
        val fraction = ticks % 10_000_000
        val days = totalSeconds / 86_400
        val hours = (totalSeconds / 3600) % 24
        val minutes = (totalSeconds / 60) % 60
        val seconds = totalSeconds % 60
        return buildString {
            if (negative) append('-')
            if (days > 0) append(days).append('.')
            append(hours.toString().padStart(2, '0')).append(':')
            append(minutes.toString().padStart(2, '0')).append(':')
            append(seconds.toString().padStart(2, '0'))
            if (fraction > 0) append('.').append(fraction.toString().padStart(7, '0'))
        }
    }

    // ---- Import ----

    fun read(input: InputStream, nowMillis: Long): SplitsDocument {
        val doc = try {
            secureFactory().newDocumentBuilder().parse(input)
        } catch (e: Exception) {
            throw SplitsFormatException("Invalid XML: ${e.message}")
        }
        val root = doc.documentElement
        if (root == null || root.tagName != "Run") throw SplitsFormatException("Not a LiveSplit file (missing <Run>)")

        val gameName = root.childText("GameName").orEmpty()
        val categoryName = root.childText("CategoryName").orEmpty()
        val offset = parseTimeSpan(root.childText("Offset")) ?: 0L
        val attemptCount = root.childText("AttemptCount")?.trim()?.toIntOrNull() ?: 0

        val segmentsEl = root.child("Segments") ?: throw SplitsFormatException("Missing <Segments>")
        val segmentEls = segmentsEl.children("Segment")
        if (segmentEls.isEmpty()) throw SplitsFormatException("The file has no segments")

        data class RawSegment(val name: String, val pb: Long?, val best: Long?, val history: Map<Int, Long?>)

        val raw = segmentEls.map { s ->
            val pb = s.child("SplitTimes")?.children("SplitTime")
                ?.firstOrNull { it.getAttribute("name") == PERSONAL_BEST }
                ?.childText("RealTime").let(::parseTimeSpan)
            val best = s.child("BestSegmentTime")?.childText("RealTime").let(::parseTimeSpan)
            val history = s.child("SegmentHistory")?.children("Time").orEmpty().mapNotNull { t ->
                val id = t.getAttribute("id").toIntOrNull() ?: return@mapNotNull null
                id to parseTimeSpan(t.childText("RealTime"))
            }.toMap()
            RawSegment(s.childText("Name").orEmpty().ifBlank { "Segment" }, pb, best, history)
        }

        val segments = raw.mapIndexed { i, r ->
            Segment(id = 0, name = r.name.take(80), position = i, pbSplitNanos = r.pb, bestSegmentNanos = r.best)
        }

        val attempts = root.child("AttemptHistory")?.children("Attempt").orEmpty().mapNotNull { a ->
            val id = a.getAttribute("id").toIntOrNull() ?: return@mapNotNull null
            if (id <= 0) return@mapNotNull null
            val started = parseDate(a.getAttribute("started"))
            val ended = parseDate(a.getAttribute("ended"))
            val finalTime = parseTimeSpan(a.childText("RealTime"))
            val pause = parseTimeSpan(a.childText("PauseTime")) ?: 0L
            var cumulative: Long? = 0L
            var reachedEnd = true
            val segTimes = raw.mapIndexed { i, r ->
                val has = r.history.containsKey(id)
                val segNanos = r.history[id]
                if (!has) reachedEnd = false
                cumulative = if (reachedEnd && cumulative != null && segNanos != null) cumulative!! + segNanos else null
                AttemptSegmentTime(segmentId = 0, segmentIndex = i, segmentNanos = if (has) segNanos else null, splitNanos = if (has) cumulative else null)
            }
            Attempt(
                id = 0, splitSetId = 0,
                startedAtMillis = started ?: ended ?: nowMillis,
                endedAtMillis = ended,
                finished = finalTime != null,
                realTimeNanos = finalTime,
                pausedNanos = pause,
                segmentTimes = segTimes,
                wasPersonalBest = false,
            )
        }

        val set = SplitSet(
            id = 0, name = listOf(gameName, categoryName).filter { it.isNotBlank() }.joinToString(" - ").ifBlank { "Imported splits" },
            gameName = gameName, categoryName = categoryName, gameId = null, categoryId = null,
            offsetNanos = offset, attemptCount = maxOf(attemptCount, attempts.size), segments = segments,
            createdAtMillis = nowMillis, updatedAtMillis = nowMillis,
        )
        return SplitsDocument(set, attempts)
    }

    // ---- Export ----

    fun write(document: SplitsDocument, output: OutputStream) {
        val set = document.splitSet
        val doc = secureFactory().newDocumentBuilder().newDocument()
        val run = doc.createElement("Run").apply { setAttribute("version", "1.7.0") }
        doc.appendChild(run)
        run.appendChild(doc.createElement("GameIcon"))
        run.appendText(doc, "GameName", set.gameName)
        run.appendText(doc, "CategoryName", set.categoryName)
        run.appendChild(doc.createElement("LayoutPath"))
        val metadata = doc.createElement("Metadata")
        metadata.appendChild(doc.createElement("Run").apply { setAttribute("id", "") })
        metadata.appendChild(doc.createElement("Platform").apply { setAttribute("usesEmulator", "False") })
        metadata.appendChild(doc.createElement("Region"))
        metadata.appendChild(doc.createElement("Variables"))
        metadata.appendChild(doc.createElement("CustomVariables"))
        run.appendChild(metadata)
        run.appendText(doc, "Offset", formatTimeSpan(set.offsetNanos))
        run.appendText(doc, "AttemptCount", maxOf(set.attemptCount, document.attempts.size).toString())

        val ordered = document.attempts.sortedBy { it.startedAtMillis }
        val history = doc.createElement("AttemptHistory")
        ordered.forEachIndexed { i, a ->
            val el = doc.createElement("Attempt")
            el.setAttribute("id", (i + 1).toString())
            el.setAttribute("started", formatDate(a.startedAtMillis))
            el.setAttribute("isStartedSynced", "False")
            a.endedAtMillis?.let {
                el.setAttribute("ended", formatDate(it))
                el.setAttribute("isEndedSynced", "False")
            }
            a.realTimeNanos?.let { el.appendText(doc, "RealTime", formatTimeSpan(it)) }
            if (a.pausedNanos > 0) el.appendText(doc, "PauseTime", formatTimeSpan(a.pausedNanos))
            history.appendChild(el)
        }
        run.appendChild(history)

        val segmentsEl = doc.createElement("Segments")
        set.segments.forEachIndexed { index, seg ->
            val s = doc.createElement("Segment")
            s.appendText(doc, "Name", seg.name)
            s.appendChild(doc.createElement("Icon"))
            val splitTimes = doc.createElement("SplitTimes")
            val pb = doc.createElement("SplitTime").apply { setAttribute("name", PERSONAL_BEST) }
            seg.pbSplitNanos?.let { pb.appendText(doc, "RealTime", formatTimeSpan(it)) }
            splitTimes.appendChild(pb)
            s.appendChild(splitTimes)
            val best = doc.createElement("BestSegmentTime")
            seg.bestSegmentNanos?.let { best.appendText(doc, "RealTime", formatTimeSpan(it)) }
            s.appendChild(best)
            val segHistory = doc.createElement("SegmentHistory")
            ordered.forEachIndexed { i, a ->
                val st = a.segmentTimes.firstOrNull { it.segmentId == seg.id && seg.id != 0L }
                    ?: a.segmentTimes.getOrNull(index)
                if (st != null && (st.splitNanos != null || st.segmentNanos != null || isSkippedInside(a, index))) {
                    val t = doc.createElement("Time").apply { setAttribute("id", (i + 1).toString()) }
                    st.segmentNanos?.let { t.appendText(doc, "RealTime", formatTimeSpan(it)) }
                    segHistory.appendChild(t)
                }
            }
            s.appendChild(segHistory)
            segmentsEl.appendChild(s)
        }
        run.appendChild(segmentsEl)
        run.appendChild(doc.createElement("AutoSplitterSettings"))

        val transformer = TransformerFactory.newInstance().newTransformer().apply {
            setOutputProperty(OutputKeys.ENCODING, "UTF-8")
            setOutputProperty(OutputKeys.INDENT, "yes")
        }
        transformer.transform(DOMSource(doc), StreamResult(output))
    }

    /** A segment reached but skipped (later splits exist) is written as an empty <Time>. */
    private fun isSkippedInside(a: Attempt, index: Int): Boolean =
        a.segmentTimes.drop(index + 1).any { it.splitNanos != null }

    private fun parseDate(value: String?): Long? {
        if (value.isNullOrBlank()) return null
        return try {
            LocalDateTime.parse(value.trim(), dateFormat).toInstant(ZoneOffset.UTC).toEpochMilli()
        } catch (_: Exception) {
            null
        }
    }

    private fun formatDate(millis: Long): String =
        LocalDateTime.ofEpochSecond(millis / 1000, 0, ZoneOffset.UTC).format(dateFormat)

    /** Disables DTDs/external entities to prevent XXE attacks from imported files. */
    private fun secureFactory(): DocumentBuilderFactory = DocumentBuilderFactory.newInstance().apply {
        isNamespaceAware = false
        isExpandEntityReferences = false
        trySet("http://apache.org/xml/features/disallow-doctype-decl", true)
        trySet("http://xml.org/sax/features/external-general-entities", false)
        trySet("http://xml.org/sax/features/external-parameter-entities", false)
    }

    private fun DocumentBuilderFactory.trySet(feature: String, value: Boolean) {
        try { setFeature(feature, value) } catch (_: Exception) { /* not supported on this parser */ }
    }

    private fun Element.child(name: String): Element? = children(name).firstOrNull()
    private fun Element.children(name: String): List<Element> {
        val result = mutableListOf<Element>()
        val nodes = childNodes
        for (i in 0 until nodes.length) {
            val n = nodes.item(i)
            if (n is Element && n.tagName == name) result += n
        }
        return result
    }
    private fun Element.childText(name: String): String? = child(name)?.textContent
    private fun Element.appendText(doc: Document, name: String, text: String) {
        appendChild(doc.createElement(name).apply { textContent = text })
    }
}
