package com.kvrae.gainy.domain.repository

import com.kvrae.gainy.domain.model.*

interface WorkoutRepository {
    fun getTemplates(): List<WorkoutTemplate>
    fun createTemplate(template: WorkoutTemplate)
    fun deleteTemplate(templateId: String)
    fun getHistory(): List<WorkoutSession>
    fun saveWorkout(session: WorkoutSession)
    fun getPersonalRecords(): List<PersonalRecord>
    fun trackSet(exerciseName: String, weight: Double, reps: Int)
}
