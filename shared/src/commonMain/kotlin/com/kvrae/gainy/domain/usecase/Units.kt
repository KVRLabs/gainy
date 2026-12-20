package com.kvrae.gainy.domain.usecase

import com.kvrae.gainy.domain.model.WeightUnit
import kotlin.math.roundToLong

const val KG_PER_LB = 0.45359237

/** Converts a stored kilogram value to [unit], rounded to 0.1. */
fun kgTo(unit: WeightUnit, kg: Double): Double = roundTenth(
    when (unit) {
        WeightUnit.KG -> kg
        WeightUnit.LB -> kg / KG_PER_LB
    }
)

/** Converts a value entered in [unit] to kilograms for storage (not rounded, so it converts back exactly). */
fun toKg(unit: WeightUnit, value: Double): Double = when (unit) {
    WeightUnit.KG -> value
    WeightUnit.LB -> value * KG_PER_LB
}

fun roundTenth(value: Double): Double = (value * 10).roundToLong() / 10.0
