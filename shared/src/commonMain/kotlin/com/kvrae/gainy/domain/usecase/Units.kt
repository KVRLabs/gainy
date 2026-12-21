package com.kvrae.gainy.domain.usecase

import com.kvrae.gainy.domain.model.WeightUnit
import kotlin.math.roundToLong

const val KG_PER_LB = 0.45359237
const val CM_PER_INCH = 2.54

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

/** Lengths follow the weight unit: centimeters with kg, inches with lb. */
fun lengthLabel(unit: WeightUnit): String = if (unit == WeightUnit.KG) "cm" else "in"

fun cmTo(unit: WeightUnit, cm: Double): Double = roundTenth(if (unit == WeightUnit.KG) cm else cm / CM_PER_INCH)

fun toCm(unit: WeightUnit, value: Double): Double = if (unit == WeightUnit.KG) value else value * CM_PER_INCH
