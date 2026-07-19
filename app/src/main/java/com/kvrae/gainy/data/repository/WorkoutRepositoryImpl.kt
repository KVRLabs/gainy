package com.kvrae.gainy.data.repository

import android.content.Context
import com.kvrae.gainy.domain.model.*
import com.kvrae.gainy.domain.repository.WorkoutRepository
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import kotlin.math.roundToInt

class WorkoutRepositoryImpl(context: Context) : WorkoutRepository {
    private val prefs = context.getSharedPreferences("gainy_workout_store", Context.MODE_PRIVATE)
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

    override fun getHistory(): List<WorkoutSession> = history.sortedByDescending { it.startedAt }.toList()

    override fun saveWorkout(session: WorkoutSession) {
        history.add(0, session)
        persist()
    }

    override fun getPersonalRecords(): List<PersonalRecord> = personalRecords.sortedByDescending { it.date }.toList()

    override fun trackSet(exerciseName: String, weight: Double, reps: Int) {
        val normalizedName = exerciseName.trim().lowercase(Locale.US)
        val current = personalRecords.firstOrNull { it.exerciseName.trim().lowercase(Locale.US) == normalizedName }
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
        val json = prefs.getString(key, null) ?: return
        val root = JSONObject(json)
        templates.clear()
        history.clear()
        personalRecords.clear()

        root.optJSONArray("templates")?.let { array ->
            for (index in 0 until array.length()) {
                templates.add(parseTemplate(array.getJSONObject(index)))
            }
        }

        root.optJSONArray("history")?.let { array ->
            for (index in 0 until array.length()) {
                history.add(parseSession(array.getJSONObject(index)))
            }
        }

        root.optJSONArray("personalRecords")?.let { array ->
            for (index in 0 until array.length()) {
                personalRecords.add(parseRecord(array.getJSONObject(index)))
            }
        }
    }

    private fun persist() {
        val root = JSONObject()
        root.put("templates", JSONArray(templates.map { it.toJson() }))
        root.put("history", JSONArray(history.map { it.toJson() }))
        root.put("personalRecords", JSONArray(personalRecords.map { it.toJson() }))
        prefs.edit().putString(key, root.toString()).apply()
    }

    private fun parseTemplate(json: JSONObject): WorkoutTemplate {
        val exercises = mutableListOf<ExerciseTemplate>()
        json.optJSONArray("exercises")?.let { array ->
            for (index in 0 until array.length()) {
                val exerciseJson = array.getJSONObject(index)
                exercises.add(
                    ExerciseTemplate(
                        id = exerciseJson.optString("id"),
                        name = exerciseJson.optString("name"),
                        muscleGroup = exerciseJson.optString("muscleGroup", "General"),
                        notes = exerciseJson.optString("notes", "")
                    )
                )
            }
        }
        return WorkoutTemplate(
            id = json.optString("id"),
            name = json.optString("name"),
            description = json.optString("description", ""),
            exercises = exercises,
            createdAt = json.optLong("createdAt", System.currentTimeMillis())
        )
    }

    private fun parseSession(json: JSONObject): WorkoutSession {
        val exercises = mutableListOf<WorkoutExerciseEntry>()
        json.optJSONArray("exercises")?.let { array ->
            for (index in 0 until array.length()) {
                val exerciseJson = array.getJSONObject(index)
                val sets = mutableListOf<WorkoutSetEntry>()
                exerciseJson.optJSONArray("sets")?.let { setArray ->
                    for (setIndex in 0 until setArray.length()) {
                        val setJson = setArray.getJSONObject(setIndex)
                        sets.add(
                            WorkoutSetEntry(
                                id = setJson.optString("id"),
                                reps = setJson.optInt("reps"),
                                weight = setJson.optDouble("weight"),
                                isWarmup = setJson.optBoolean("isWarmup"),
                                rir = setJson.optInt("rir")
                            )
                        )
                    }
                }
                exercises.add(
                    WorkoutExerciseEntry(
                        id = exerciseJson.optString("id"),
                        name = exerciseJson.optString("name"),
                        notes = exerciseJson.optString("notes", ""),
                        sets = sets
                    )
                )
            }
        }
        return WorkoutSession(
            id = json.optString("id"),
            title = json.optString("title"),
            startedAt = json.optLong("startedAt", System.currentTimeMillis()),
            endedAt = json.optLong("endedAt", 0L).takeIf { it > 0L },
            durationSeconds = json.optLong("durationSeconds", 0L),
            notes = json.optString("notes", ""),
            exercises = exercises
        )
    }

    private fun parseRecord(json: JSONObject): PersonalRecord {
        return PersonalRecord(
            id = json.optString("id"),
            exerciseName = json.optString("exerciseName"),
            weight = json.optDouble("weight"),
            reps = json.optInt("reps"),
            estimated1RM = json.optDouble("estimated1RM"),
            date = json.optLong("date", System.currentTimeMillis())
        )
    }
}

private fun WorkoutTemplate.toJson(): JSONObject {
    val json = JSONObject()
    json.put("id", id)
    json.put("name", name)
    json.put("description", description)
    json.put("createdAt", createdAt)
    val exercisesArray = JSONArray()
    exercises.forEach { exercise ->
        val exerciseJson = JSONObject()
        exerciseJson.put("id", exercise.id)
        exerciseJson.put("name", exercise.name)
        exerciseJson.put("muscleGroup", exercise.muscleGroup)
        exerciseJson.put("notes", exercise.notes)
        exercisesArray.put(exerciseJson)
    }
    json.put("exercises", exercisesArray)
    return json
}

private fun WorkoutSession.toJson(): JSONObject {
    val json = JSONObject()
    json.put("id", id)
    json.put("title", title)
    json.put("startedAt", startedAt)
    json.put("endedAt", endedAt ?: 0L)
    json.put("durationSeconds", durationSeconds)
    json.put("notes", notes)
    val exercisesArray = JSONArray()
    exercises.forEach { exercise ->
        val exerciseJson = JSONObject()
        exerciseJson.put("id", exercise.id)
        exerciseJson.put("name", exercise.name)
        exerciseJson.put("notes", exercise.notes)
        val setsArray = JSONArray()
        exercise.sets.forEach { set ->
            val setJson = JSONObject()
            setJson.put("id", set.id)
            setJson.put("reps", set.reps)
            setJson.put("weight", set.weight)
            setJson.put("isWarmup", set.isWarmup)
            setJson.put("rir", set.rir)
            setsArray.put(setJson)
        }
        exerciseJson.put("sets", setsArray)
        exercisesArray.put(exerciseJson)
    }
    json.put("exercises", exercisesArray)
    return json
}

private fun PersonalRecord.toJson(): JSONObject {
    val json = JSONObject()
    json.put("id", id)
    json.put("exerciseName", exerciseName)
    json.put("weight", weight)
    json.put("reps", reps)
    json.put("estimated1RM", estimated1RM)
    json.put("date", date)
    return json
}
