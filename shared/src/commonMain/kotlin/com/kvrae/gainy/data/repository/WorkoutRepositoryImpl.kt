package com.kvrae.gainy.data.repository

import com.kvrae.gainy.data.storage.KeyValueStore
import com.kvrae.gainy.domain.model.PersonalRecord
import com.kvrae.gainy.domain.model.WorkoutSession
import com.kvrae.gainy.domain.model.WorkoutTemplate
import com.kvrae.gainy.domain.repository.WorkoutRepository
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.math.roundToInt

/**
 * JSON persistence. The stored document keeps the same shape (and storage key) as the
 * original Android-only implementation, so existing user data keeps loading.
 */
class WorkoutRepositoryImpl(private val store: KeyValueStore) : WorkoutRepository {
    private val key = "gainy_state"

    private val templates = mutableListOf<WorkoutTemplate>()
    private val history = mutableListOf<WorkoutSession>()
    private val personalRecords = mutableListOf<PersonalRecord>()

    init {
        loadState()
    }

    override fun getTemplates(): List<WorkoutTemplate> = templates.toList()

    override fun createTemplate(template: WorkoutTemplate) {
        templates.add(template)
        persist()
    }

    override fun deleteTemplate(templateId: String) {
        templates.removeAll { it.id == templateId }
        persist()
    }

    override fun getHistory(): List<WorkoutSession> = history.sortedByDescending { it.startedAt }

    override fun saveWorkout(session: WorkoutSession) {
        history.add(0, session)
        persist()
    }

    override fun getPersonalRecords(): List<PersonalRecord> = personalRecords.sortedByDescending { it.date }

    override fun trackSet(exerciseName: String, weight: Double, reps: Int) {
        val normalizedName = exerciseName.trim().lowercase()
        val current = personalRecords.firstOrNull { it.exerciseName.trim().lowercase() == normalizedName }
        val estimated1RM = weight * (1 + reps / 30.0)
        val updatedRecord = if (current == null || weight > current.weight || (weight == current.weight && reps > current.reps)) {
            PersonalRecord(
                exerciseName = exerciseName.trim(),
                weight = weight,
                reps = reps,
                estimated1RM = estimated1RM.roundToInt().toDouble()
            )
        } else {
            current
        }
        if (current == null) {
            personalRecords.add(updatedRecord)
        } else if (updatedRecord !== current) {
            val index = personalRecords.indexOfFirst { it.id == current.id }
            personalRecords[index] = updatedRecord
        }
        persist()
    }

    private fun loadState() {
        val raw = store.getString(key) ?: return
        val state = runCatching { json.decodeFromString<StoredState>(raw) }.getOrNull() ?: return
        templates.clear()
        history.clear()
        personalRecords.clear()
        templates.addAll(state.templates)
        // The legacy format stored "no end time" as 0.
        history.addAll(state.history.map { it.copy(endedAt = it.endedAt?.takeIf { end -> end > 0L }) })
        personalRecords.addAll(state.personalRecords)
    }

    private fun persist() {
        val state = StoredState(
            templates = templates.toList(),
            history = history.toList(),
            personalRecords = personalRecords.toList()
        )
        store.putString(key, json.encodeToString(StoredState.serializer(), state))
    }

    @Serializable
    private data class StoredState(
        val templates: List<WorkoutTemplate> = emptyList(),
        val history: List<WorkoutSession> = emptyList(),
        val personalRecords: List<PersonalRecord> = emptyList()
    )

    private companion object {
        val json = Json {
            ignoreUnknownKeys = true
            coerceInputValues = true
            encodeDefaults = true
        }
    }
}
