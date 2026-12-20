package com.kvrae.gainy.data.timer

import com.kvrae.gainy.core.currentTimeMillis
import com.kvrae.gainy.data.storage.KeyValueStore
import com.kvrae.gainy.domain.model.RestTimerState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Shows the user a "rest is over" alert while the app is in the background.
 * Implemented per platform (Android notification + alarm, iOS local notification).
 */
interface RestTimerNotifier {
    fun schedule(endsAtMillis: Long, exerciseName: String)
    fun cancel()
}

object NoOpRestTimerNotifier : RestTimerNotifier {
    override fun schedule(endsAtMillis: Long, exerciseName: String) = Unit
    override fun cancel() = Unit
}

/** App-wide rest timer. State is persisted so a countdown survives the app being killed. */
class RestTimer(
    private val store: KeyValueStore,
    private val notifier: RestTimerNotifier,
    private val now: () -> Long = ::currentTimeMillis,
) {
    private val _state = MutableStateFlow(load())
    val state: StateFlow<RestTimerState?> = _state.asStateFlow()

    fun start(seconds: Int, exerciseName: String) {
        if (seconds <= 0) return dismiss()
        set(RestTimerState(endsAt = now() + seconds * 1000L, totalSeconds = seconds, exerciseName = exerciseName))
    }

    /** Adds (or with a negative value, removes) time; ends the timer if nothing is left. */
    fun adjust(seconds: Int) {
        val current = _state.value ?: return
        val endsAt = current.endsAt + seconds * 1000L
        if (endsAt <= now()) return dismiss()
        set(current.copy(endsAt = endsAt, totalSeconds = (current.totalSeconds + seconds).coerceAtLeast(1)))
    }

    fun dismiss() {
        _state.value = null
        store.putString(KEY, "")
        notifier.cancel()
    }

    fun remainingSeconds(state: RestTimerState): Int =
        ((state.endsAt - now() + 999) / 1000).toInt().coerceAtLeast(0)

    private fun set(state: RestTimerState) {
        _state.value = state
        store.putString(KEY, "${state.endsAt}|${state.totalSeconds}|${state.exerciseName}")
        notifier.schedule(state.endsAt, state.exerciseName)
    }

    private fun load(): RestTimerState? {
        val parts = store.getString(KEY)?.split('|', limit = 3) ?: return null
        if (parts.size != 3) return null
        val endsAt = parts[0].toLongOrNull() ?: return null
        val total = parts[1].toIntOrNull() ?: return null
        // A timer that ended while the app was closed is simply gone.
        return RestTimerState(endsAt, total, parts[2]).takeIf { endsAt > now() }
    }

    private companion object {
        const val KEY = "rest_timer"
    }
}
