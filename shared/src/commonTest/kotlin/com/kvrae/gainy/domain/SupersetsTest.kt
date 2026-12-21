package com.kvrae.gainy.domain

import com.kvrae.gainy.domain.usecase.isLastInSuperset
import com.kvrae.gainy.domain.usecase.linkWithNext
import com.kvrae.gainy.domain.usecase.supersetLabels
import com.kvrae.gainy.domain.usecase.unlink
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SupersetsTest {
    @Test
    fun linkingCreatesANewGroup() {
        assertEquals(listOf(1, 1, null), linkWithNext(listOf(null, null, null), 0))
    }

    @Test
    fun linkingExtendsAnExistingGroup() {
        assertEquals(listOf(1, 1, 1), linkWithNext(listOf(1, 1, null), 1))
    }

    @Test
    fun linkingMergesTheNextGroup() {
        assertEquals(listOf(1, 1, 1, 1), linkWithNext(listOf(1, 1, 2, 2), 1))
    }

    @Test
    fun linkingTheLastItemDoesNothing() {
        assertEquals(listOf(null, null), linkWithNext(listOf(null, null), 1))
    }

    @Test
    fun unlinkingLeavesNoLoneMember() {
        assertEquals(listOf(null, null, 3), unlink(listOf(1, 1, 3), 0))
        assertEquals(listOf(null, 1, 1), unlink(listOf(1, 1, 1), 0))
    }

    @Test
    fun labelsFollowOrderOfAppearance() {
        assertEquals(listOf("A", "A", null, "B", "B"), supersetLabels(listOf(5, 5, null, 2, 2)))
    }

    @Test
    fun restStartsAfterTheLastExerciseOfASuperset() {
        val groups = listOf(1, 1, null)
        assertFalse(isLastInSuperset(groups, 0))
        assertTrue(isLastInSuperset(groups, 1))
        assertTrue(isLastInSuperset(groups, 2))
    }
}
