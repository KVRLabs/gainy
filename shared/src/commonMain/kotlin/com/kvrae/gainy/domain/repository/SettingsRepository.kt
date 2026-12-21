package com.kvrae.gainy.domain.repository

import com.kvrae.gainy.domain.model.UserSettings
import com.kvrae.gainy.domain.model.WeightUnit
import kotlinx.coroutines.flow.StateFlow

interface SettingsRepository {
    val settings: StateFlow<UserSettings>
    fun setWeightUnit(unit: WeightUnit)
    fun setDefaultRestSeconds(seconds: Int)
}
