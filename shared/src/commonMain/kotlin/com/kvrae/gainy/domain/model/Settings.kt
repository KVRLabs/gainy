package com.kvrae.gainy.domain.model

enum class WeightUnit(val label: String) {
    KG("kg"),
    LB("lb"),
}

data class UserSettings(
    val weightUnit: WeightUnit = WeightUnit.KG,
    val defaultRestSeconds: Int = 90,
)
