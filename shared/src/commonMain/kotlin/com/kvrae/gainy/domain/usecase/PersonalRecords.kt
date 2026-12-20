package com.kvrae.gainy.domain.usecase

import kotlin.math.roundToInt

/** Epley estimate of a one-rep max, rounded to the nearest whole unit. */
fun estimateOneRepMax(weight: Double, reps: Int): Double = when {
    reps <= 0 || weight <= 0.0 -> 0.0
    reps == 1 -> weight
    else -> (weight * (1 + reps / 30.0)).roundToInt().toDouble()
}
