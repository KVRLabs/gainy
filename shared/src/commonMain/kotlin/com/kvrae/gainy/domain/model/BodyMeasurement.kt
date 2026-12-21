package com.kvrae.gainy.domain.model

enum class MeasurementKind { WEIGHT, PERCENT, LENGTH }

enum class MeasurementType(val label: String, val kind: MeasurementKind) {
    BODY_WEIGHT("Body weight", MeasurementKind.WEIGHT),
    BODY_FAT("Body fat", MeasurementKind.PERCENT),
    WAIST("Waist", MeasurementKind.LENGTH),
    CHEST("Chest", MeasurementKind.LENGTH),
    HIPS("Hips", MeasurementKind.LENGTH),
    ARMS("Arms", MeasurementKind.LENGTH),
    THIGHS("Thighs", MeasurementKind.LENGTH),
    CALVES("Calves", MeasurementKind.LENGTH),
    SHOULDERS("Shoulders", MeasurementKind.LENGTH),
    NECK("Neck", MeasurementKind.LENGTH),
}

/** [value] is stored in kg (weight), % (body fat) or cm (lengths). */
data class BodyMeasurement(
    val id: String,
    val type: MeasurementType,
    val value: Double,
    val date: Long,
)
