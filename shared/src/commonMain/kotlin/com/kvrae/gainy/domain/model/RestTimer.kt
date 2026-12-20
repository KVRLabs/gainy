package com.kvrae.gainy.domain.model

/** A running rest countdown. [endsAt] is epoch millis, so it survives process death. */
data class RestTimerState(
    val endsAt: Long,
    val totalSeconds: Int,
    val exerciseName: String,
)
