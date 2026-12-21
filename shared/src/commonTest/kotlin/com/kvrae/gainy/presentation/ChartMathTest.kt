package com.kvrae.gainy.presentation

import com.kvrae.gainy.presentation.charts.formatTick
import com.kvrae.gainy.presentation.charts.niceTicks
import kotlin.test.Test
import kotlin.test.assertEquals

class ChartMathTest {
    @Test
    fun ticksUseCleanSteps() {
        assertEquals(listOf(0.0, 25.0, 50.0, 75.0, 100.0), niceTicks(0.0, 92.0))
        assertEquals(listOf(80.0, 90.0, 100.0, 110.0), niceTicks(82.0, 103.0))
    }

    @Test
    fun flatSeriesStillGetsTwoTicks() {
        assertEquals(2, niceTicks(100.0, 100.0).size)
    }

    @Test
    fun largeValuesAreCompact() {
        assertEquals("12K", formatTick(12_000.0))
        assertEquals("12.5K", formatTick(12_500.0))
        assertEquals("2000", formatTick(2_000.0))
        assertEquals("82.5", formatTick(82.5))
    }
}
