package com.kvrae.gainy.data

import com.kvrae.gainy.data.timer.RestTimer
import com.kvrae.gainy.data.timer.RestTimerNotifier
import com.kvrae.gainy.fakes.InMemoryStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class RestTimerTest {
    private var now = 1_000_000L
    private val store = InMemoryStore()
    private val notifier = RecordingNotifier()

    private fun timer() = RestTimer(store, notifier, now = { now })

    @Test
    fun startSchedulesTheBackgroundAlert() {
        val timer = timer()
        timer.start(90, "Bench")
        assertEquals(now + 90_000, notifier.scheduledAt)
        assertEquals(90, timer.remainingSeconds(timer.state.value!!))
    }

    @Test
    fun survivesRestart() {
        timer().start(90, "Bench")
        now += 30_000
        val restored = timer()
        assertEquals(60, restored.remainingSeconds(restored.state.value!!))
        assertEquals("Bench", restored.state.value!!.exerciseName)
    }

    @Test
    fun aTimerThatEndedWhileClosedIsDropped() {
        timer().start(30, "Bench")
        now += 31_000
        assertNull(timer().state.value)
    }

    @Test
    fun adjustingBelowZeroDismisses() {
        val timer = timer()
        timer.start(10, "Bench")
        timer.adjust(-15)
        assertNull(timer.state.value)
        assertEquals(true, notifier.cancelled)
    }

    @Test
    fun adjustingAddsTimeAndReschedules() {
        val timer = timer()
        timer.start(60, "Bench")
        timer.adjust(15)
        assertEquals(75, timer.remainingSeconds(timer.state.value!!))
        assertEquals(now + 75_000, notifier.scheduledAt)
    }

    private class RecordingNotifier : RestTimerNotifier {
        var scheduledAt: Long? = null
        var cancelled = false
        override fun schedule(endsAtMillis: Long, exerciseName: String) {
            scheduledAt = endsAtMillis
        }
        override fun cancel() {
            cancelled = true
        }
    }
}
