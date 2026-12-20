package com.kvrae.gainy.domain.usecase

import com.kvrae.gainy.domain.model.WeightUnit
import kotlin.math.roundToLong

data class PlateBreakdown(
    /** Plates to load on each side, heaviest first. */
    val perSide: List<Double>,
    /** Weight (total, both sides) that couldn't be loaded with the available plates. */
    val remainder: Double,
)

fun defaultPlates(unit: WeightUnit): List<Double> = when (unit) {
    WeightUnit.KG -> listOf(25.0, 20.0, 15.0, 10.0, 5.0, 2.5, 1.25)
    WeightUnit.LB -> listOf(45.0, 35.0, 25.0, 10.0, 5.0, 2.5)
}

fun barOptions(unit: WeightUnit): List<Double> = when (unit) {
    WeightUnit.KG -> listOf(20.0, 15.0, 10.0)
    WeightUnit.LB -> listOf(45.0, 35.0, 15.0)
}

/**
 * Greedy plate loading for [target] on a [bar] (same unit), assuming unlimited pairs of each plate.
 * Works in hundredths to avoid floating-point drift.
 */
fun calculatePlates(target: Double, bar: Double, plates: List<Double>): PlateBreakdown {
    fun hundredths(value: Double) = (value * 100).roundToLong()
    var perSideLeft = (hundredths(target) - hundredths(bar)).coerceAtLeast(0) / 2
    val loaded = mutableListOf<Double>()
    for (plate in plates.sortedDescending()) {
        val p = hundredths(plate)
        if (p <= 0) continue
        while (perSideLeft >= p) {
            loaded += plate
            perSideLeft -= p
        }
    }
    val below = if (target < bar) hundredths(bar) - hundredths(target) else 0
    return PlateBreakdown(perSide = loaded, remainder = (perSideLeft * 2 + below) / 100.0)
}
