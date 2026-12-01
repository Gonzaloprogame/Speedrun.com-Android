package com.speedrunmobile.core.domain.splits

import com.speedrunmobile.core.domain.S
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

class LiveSplitCodecTest {
    private val sample = """
        <?xml version="1.0" encoding="UTF-8"?>
        <Run version="1.7.0">
          <GameIcon />
          <GameName>Super Mario 64</GameName>
          <CategoryName>16 Star</CategoryName>
          <LayoutPath></LayoutPath>
          <Offset>-00:00:01.5000000</Offset>
          <AttemptCount>3</AttemptCount>
          <AttemptHistory>
            <Attempt id="1" started="01/02/2024 10:00:00" isStartedSynced="True" ended="01/02/2024 10:16:00" isEndedSynced="True">
              <RealTime>00:15:30.2500000</RealTime>
            </Attempt>
            <Attempt id="2" started="01/03/2024 10:00:00" isStartedSynced="True" ended="01/03/2024 10:03:00" isEndedSynced="True" />
          </AttemptHistory>
          <Segments>
            <Segment>
              <Name>BoB</Name>
              <Icon />
              <SplitTimes>
                <SplitTime name="Personal Best"><RealTime>00:02:00</RealTime></SplitTime>
              </SplitTimes>
              <BestSegmentTime><RealTime>00:01:55.1000000</RealTime></BestSegmentTime>
              <SegmentHistory>
                <Time id="1"><RealTime>00:02:00</RealTime></Time>
                <Time id="2"><RealTime>00:02:10</RealTime></Time>
                <Time id="-1"><RealTime>00:01:55.1000000</RealTime></Time>
              </SegmentHistory>
            </Segment>
            <Segment>
              <Name>BitS</Name>
              <Icon />
              <SplitTimes>
                <SplitTime name="Personal Best"><RealTime>00:15:30.2500000</RealTime></SplitTime>
              </SplitTimes>
              <BestSegmentTime><RealTime>00:13:00</RealTime></BestSegmentTime>
              <SegmentHistory>
                <Time id="1"><RealTime>00:13:30.2500000</RealTime></Time>
              </SegmentHistory>
            </Segment>
          </Segments>
          <AutoSplitterSettings />
        </Run>
    """.trimIndent()

    @Test fun parsesTimeSpans() {
        assertEquals(90 * S + 250_000_000, LiveSplitCodec.parseTimeSpan("00:01:30.2500000"))
        assertEquals(-1_500_000_000L, LiveSplitCodec.parseTimeSpan("-00:00:01.5000000"))
        assertEquals((86_400 + 3_600) * S, LiveSplitCodec.parseTimeSpan("1.01:00:00"))
        assertNull(LiveSplitCodec.parseTimeSpan("garbage"))
        assertEquals("00:01:30.2500000", LiveSplitCodec.formatTimeSpan(90 * S + 250_000_000))
        assertEquals("1.01:00:00", LiveSplitCodec.formatTimeSpan((86_400 + 3_600) * S))
    }

    @Test fun readsLiveSplitFile() {
        val doc = LiveSplitCodec.read(ByteArrayInputStream(sample.toByteArray()), 0)
        val set = doc.splitSet
        assertEquals("Super Mario 64", set.gameName)
        assertEquals("16 Star", set.categoryName)
        assertEquals(-1_500_000_000L, set.offsetNanos)
        assertEquals(3, set.attemptCount)
        assertEquals(listOf("BoB", "BitS"), set.segments.map { it.name })
        assertEquals(930 * S + 250_000_000, set.pbNanos)
        assertEquals(115 * S + 100_000_000, set.segments[0].bestSegmentNanos)
        assertEquals(2, doc.attempts.size)
        val first = doc.attempts[0]
        assertTrue(first.finished)
        assertEquals(930 * S + 250_000_000, first.segmentTimes[1].splitNanos)
        val second = doc.attempts[1]
        assertFalse(second.finished)
        assertEquals(130 * S, second.segmentTimes[0].segmentNanos)
        assertNull(second.segmentTimes[1].splitNanos)
    }

    @Test fun roundTrip() {
        val doc = LiveSplitCodec.read(ByteArrayInputStream(sample.toByteArray()), 0)
        val out = ByteArrayOutputStream()
        LiveSplitCodec.write(doc, out)
        val again = LiveSplitCodec.read(ByteArrayInputStream(out.toByteArray()), 0)
        assertEquals(doc.splitSet.segments, again.splitSet.segments)
        assertEquals(doc.splitSet.offsetNanos, again.splitSet.offsetNanos)
        assertEquals(doc.attempts.map { it.realTimeNanos }, again.attempts.map { it.realTimeNanos })
        assertEquals(doc.attempts.map { it.startedAtMillis }, again.attempts.map { it.startedAtMillis })
        assertTrue(out.toString(Charsets.UTF_8).contains("<SplitTime name=\"Personal Best\">"))
    }

    @Test(expected = SplitsFormatException::class)
    fun rejectsDoctypeEntities() {
        val xxe = """<?xml version="1.0"?><!DOCTYPE r [<!ENTITY x SYSTEM "file:///etc/passwd">]><Run><GameName>&x;</GameName></Run>"""
        LiveSplitCodec.read(ByteArrayInputStream(xxe.toByteArray()), 0)
    }

    @Test(expected = SplitsFormatException::class)
    fun rejectsNonLiveSplitXml() {
        LiveSplitCodec.read(ByteArrayInputStream("<foo/>".toByteArray()), 0)
    }
}
