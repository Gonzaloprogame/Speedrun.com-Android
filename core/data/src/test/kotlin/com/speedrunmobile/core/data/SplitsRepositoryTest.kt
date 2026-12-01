package com.speedrunmobile.core.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.speedrunmobile.core.data.repository.SplitsRepositoryImpl
import com.speedrunmobile.core.database.SpeedrunDatabase
import com.speedrunmobile.core.domain.timer.AttemptFinalizer
import com.speedrunmobile.core.domain.timer.TimerEngine
import com.speedrunmobile.core.domain.timer.TimerState
import com.speedrunmobile.core.model.Segment
import com.speedrunmobile.core.model.SplitSet
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SplitsRepositoryTest {
    private lateinit var db: SpeedrunDatabase
    private lateinit var repo: SplitsRepositoryImpl
    private val s = 1_000_000_000L

    @Before fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), SpeedrunDatabase::class.java)
            .allowMainThreadQueries().build()
        repo = SplitsRepositoryImpl(db, db.splitsDao())
    }

    @After fun tearDown() = db.close()

    private fun newSet() = SplitSet(
        0, "SM64 16", "Super Mario 64", "16 Star", null, null, 0, 0,
        listOf(Segment(0, "BoB", 0, null, null), Segment(0, "WF", 1, null, null)), 1, 1,
    )

    @Test fun saveEditAndDelete() = runTest {
        val id = repo.save(newSet())
        val saved = repo.getSplitSet(id)!!
        assertEquals(listOf("BoB", "WF"), saved.segments.map { it.name })
        // Reorder, rename and add a segment.
        val edited = saved.copy(segments = listOf(saved.segments[1].copy(name = "Whomp"), saved.segments[0], Segment(0, "BitDW", 2, null, null)))
        repo.save(edited)
        val reloaded = repo.getSplitSet(id)!!
        assertEquals(listOf("Whomp", "BoB", "BitDW"), reloaded.segments.map { it.name })
        assertEquals(saved.segments[1].id, reloaded.segments[0].id)
        repo.delete(id)
        assertNull(repo.getSplitSet(id))
    }

    @Test fun recordAttemptPersistsPbAndHistory() = runTest {
        val id = repo.save(newSet())
        val set = repo.getSplitSet(id)!!
        var st = TimerEngine.start(TimerState(2), 0, 100)
        st = TimerEngine.split(st, 10 * s)
        st = TimerEngine.split(st, 25 * s)
        val result = AttemptFinalizer.finalize(set, st, 25 * s, 200)!!
        repo.recordAttempt(result.attempt, result.updatedSet)
        val after = repo.getSplitSet(id)!!
        assertEquals(25 * s, after.pbNanos)
        assertEquals(1, after.attemptCount)
        val attempts = repo.observeAttempts(id).first()
        assertEquals(1, attempts.size)
        assertEquals(listOf(10 * s, 15 * s), attempts[0].segmentTimes.map { it.segmentNanos })
        assertEquals(after.segments.map { it.id }, attempts[0].segmentTimes.map { it.segmentId })
    }
}
