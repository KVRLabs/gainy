package com.kvrae.gainy.presentation.body

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kvrae.gainy.core.currentTimeMillis
import com.kvrae.gainy.domain.model.BodyMeasurement
import com.kvrae.gainy.domain.model.MeasurementType
import com.kvrae.gainy.domain.repository.BodyMeasurementRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class BodyUiState(
    val selected: MeasurementType = MeasurementType.BODY_WEIGHT,
    /** Entries of the selected type, oldest first. */
    val entries: List<BodyMeasurement> = emptyList(),
    /** Types that have at least one entry. */
    val loggedTypes: Set<MeasurementType> = emptySet(),
)

class BodyViewModel(private val repository: BodyMeasurementRepository) : ViewModel() {
    private val selected = MutableStateFlow(MeasurementType.BODY_WEIGHT)

    val uiState: StateFlow<BodyUiState> = combine(repository.observeMeasurements(), selected) { all, type ->
        BodyUiState(
            selected = type,
            entries = all.filter { it.type == type },
            loggedTypes = all.map { it.type }.toSet(),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BodyUiState())

    fun select(type: MeasurementType) {
        selected.value = type
    }

    /** [storedValue] is already converted to kg / % / cm. */
    fun log(storedValue: Double) {
        val type = selected.value
        viewModelScope.launch { repository.add(type, storedValue, currentTimeMillis()) }
    }

    fun delete(id: String) {
        viewModelScope.launch { repository.delete(id) }
    }
}
