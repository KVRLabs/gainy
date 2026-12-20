package com.kvrae.gainy.presentation

import com.kvrae.gainy.fakes.exercise
import com.kvrae.gainy.presentation.exercises.filterExercises
import kotlin.test.Test
import kotlin.test.assertEquals

class FilterExercisesTest {
    private val all = listOf(
        exercise("1", "Barbell Bench Press - Medium Grip", listOf("chest")),
        exercise("2", "Barbell Squat", listOf("quadriceps")),
        exercise("3", "Dumbbell Bench Press", listOf("chest")),
    )

    @Test
    fun matchesWordsInAnyOrder() {
        assertEquals(listOf("1", "3"), filterExercises(all, "press bench", null).map { it.id })
    }

    @Test
    fun isCaseInsensitive() {
        assertEquals(listOf("2"), filterExercises(all, "SQUAT", null).map { it.id })
    }

    @Test
    fun filtersByPrimaryMuscle() {
        assertEquals(listOf("3"), filterExercises(all, "dumbbell", "chest").map { it.id })
        assertEquals(emptyList(), filterExercises(all, "squat", "chest").map { it.id })
    }

    @Test
    fun blankQueryReturnsEverything() {
        assertEquals(3, filterExercises(all, "  ", null).size)
    }
}
