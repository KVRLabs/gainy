package com.kvrae.gainy.presentation.body

import com.kvrae.gainy.domain.model.MeasurementKind
import com.kvrae.gainy.domain.model.MeasurementType
import com.kvrae.gainy.domain.model.WeightUnit
import com.kvrae.gainy.domain.usecase.cmTo
import com.kvrae.gainy.domain.usecase.kgTo
import com.kvrae.gainy.domain.usecase.lengthLabel
import com.kvrae.gainy.domain.usecase.roundTenth
import com.kvrae.gainy.domain.usecase.toCm
import com.kvrae.gainy.domain.usecase.toKg
import com.kvrae.gainy.presentation.common.formatNumber

fun MeasurementType.unitLabel(unit: WeightUnit): String = when (kind) {
    MeasurementKind.WEIGHT -> unit.label
    MeasurementKind.PERCENT -> "%"
    MeasurementKind.LENGTH -> lengthLabel(unit)
}

/** Stored value (kg / % / cm) to the user's display unit. */
fun MeasurementType.display(stored: Double, unit: WeightUnit): Double = when (kind) {
    MeasurementKind.WEIGHT -> kgTo(unit, stored)
    MeasurementKind.PERCENT -> roundTenth(stored)
    MeasurementKind.LENGTH -> cmTo(unit, stored)
}

/** Entered value in display units back to storage units. */
fun MeasurementType.toStored(entered: Double, unit: WeightUnit): Double = when (kind) {
    MeasurementKind.WEIGHT -> toKg(unit, entered)
    MeasurementKind.PERCENT -> entered
    MeasurementKind.LENGTH -> toCm(unit, entered)
}

fun MeasurementType.format(stored: Double, unit: WeightUnit): String {
    val label = unitLabel(unit)
    val number = formatNumber(display(stored, unit))
    return if (label == "%") "$number%" else "$number $label"
}
