package com.kvrae.gainy.data.repository

import com.kvrae.gainy.data.storage.KeyValueStore
import com.kvrae.gainy.domain.model.UserSettings
import com.kvrae.gainy.domain.model.WeightUnit
import com.kvrae.gainy.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class SettingsRepositoryImpl(private val store: KeyValueStore) : SettingsRepository {

    private val _settings = MutableStateFlow(load())
    override val settings: StateFlow<UserSettings> = _settings.asStateFlow()

    override fun setWeightUnit(unit: WeightUnit) {
        store.putString(KEY_UNIT, unit.name)
        _settings.update { it.copy(weightUnit = unit) }
    }

    override fun setDefaultRestSeconds(seconds: Int) {
        store.putString(KEY_REST, seconds.toString())
        _settings.update { it.copy(defaultRestSeconds = seconds) }
    }

    private fun load(): UserSettings {
        val defaults = UserSettings()
        return UserSettings(
            weightUnit = WeightUnit.entries.firstOrNull { it.name == store.getString(KEY_UNIT) } ?: defaults.weightUnit,
            defaultRestSeconds = store.getString(KEY_REST)?.toIntOrNull() ?: defaults.defaultRestSeconds,
        )
    }

    private companion object {
        const val KEY_UNIT = "settings_weight_unit"
        const val KEY_REST = "settings_default_rest_seconds"
    }
}
