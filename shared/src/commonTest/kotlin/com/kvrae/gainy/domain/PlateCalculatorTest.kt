package com.kvrae.gainy.domain

import com.kvrae.gainy.domain.model.WeightUnit
import com.kvrae.gainy.domain.usecase.calculatePlates
import com.kvrae.gainy.domain.usecase.defaultPlates
import com.kvrae.gainy.domain.usecase.kgTo
import com.kvrae.gainy.domain.usecase.toKg
import kotlin.test.Test
import kotlin.test.assertEquals

class PlateCalculatorTest {
    private val kg = defaultPlates(WeightUnit.KG)
    private val lb = defaultPlates(WeightUnit.LB)

    @Test
    fun loadsHeaviestPlatesFirst() {
        val result = calculatePlates(102.5, 20.0, kg)
        assertEquals(listOf(25.0, 15.0, 1.25), result.perSide)
        assertEquals(0.0, result.remainder)
    }

    @Test
    fun poundsUseThePoundPlateSet() {
        assertEquals(listOf(45.0, 45.0), calculatePlates(225.0, 45.0, lb).perSide)
    }

    @Test
    fun reportsWhatCannotBeLoaded() {
        val result = calculatePlates(61.0, 20.0, kg)
        assertEquals(listOf(20.0), result.perSide)
        assertEquals(1.0, result.remainder)
    }

    @Test
    fun belowTheBarLoadsNothing() {
        val result = calculatePlates(15.0, 20.0, kg)
        assertEquals(emptyList(), result.perSide)
        assertEquals(5.0, result.remainder)
    }

    @Test
    fun poundRoundTripIsStable() {
        assertEquals(225.0, kgTo(WeightUnit.LB, toKg(WeightUnit.LB, 225.0)))
        assertEquals(102.1, kgTo(WeightUnit.KG, toKg(WeightUnit.LB, 225.0)))
    }
}

class LengthUnitsTest {
    @Test
    fun lengthsFollowTheWeightUnit() {
        assertEquals(80.0, com.kvrae.gainy.domain.usecase.cmTo(WeightUnit.KG, 80.0))
        assertEquals(31.5, com.kvrae.gainy.domain.usecase.cmTo(WeightUnit.LB, 80.0))
        assertEquals(80.0, com.kvrae.gainy.domain.usecase.cmTo(WeightUnit.KG, com.kvrae.gainy.domain.usecase.toCm(WeightUnit.LB, 31.496)))
    }
}
