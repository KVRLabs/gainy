package com.kvrae.gainy.presentation.charts

import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

/** Clean axis ticks (steps of 1, 2, 2.5 or 5 × 10ⁿ) covering [min]..[max]. */
fun niceTicks(min: Double, max: Double, targetCount: Int = 4): List<Double> {
    if (max <= min) {
        val step = if (max == 0.0) 1.0 else niceStep(kotlin.math.abs(max) / targetCount)
        val base = floor(min / step) * step
        return listOf(base, base + step)
    }
    val step = niceStep((max - min) / targetCount)
    val start = floor(min / step) * step
    val end = ceil(max / step) * step
    val count = ((end - start) / step).toInt()
    return (0..count).map { start + it * step }
}

private fun niceStep(raw: Double): Double {
    val magnitude = 10.0.pow(floor(log10(raw)))
    val fraction = raw / magnitude
    val nice = when {
        fraction <= 1.0 -> 1.0
        fraction <= 2.0 -> 2.0
        fraction <= 2.5 -> 2.5
        fraction <= 5.0 -> 5.0
        else -> 10.0
    }
    return nice * magnitude
}

/** Axis label: compact from 10,000 up (12K), otherwise the number without a trailing ".0". */
fun formatTick(value: Double): String = when {
    value >= 10_000 -> {
        val k = value / 1000
        if (k % 1.0 == 0.0) "${k.toLong()}K" else "${(k * 10).toLong() / 10.0}K"
    }
    value % 1.0 == 0.0 -> value.toLong().toString()
    else -> ((value * 10).toLong() / 10.0).toString()
}
