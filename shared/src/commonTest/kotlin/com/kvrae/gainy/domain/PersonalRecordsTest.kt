package com.kvrae.gainy.domain

import com.kvrae.gainy.domain.usecase.estimateOneRepMax
import kotlin.test.Test
import kotlin.test.assertEquals

class PersonalRecordsTest {
    @Test
    fun singleRepIsTheWeightItself() = assertEquals(100.0, estimateOneRepMax(100.0, 1))

    @Test
    fun usesEpleyFormulaRounded() {
        // 100 * (1 + 5/30) = 116.67
        assertEquals(117.0, estimateOneRepMax(100.0, 5))
    }

    @Test
    fun invalidSetsScoreZero() {
        assertEquals(0.0, estimateOneRepMax(0.0, 5))
        assertEquals(0.0, estimateOneRepMax(100.0, 0))
    }
}
