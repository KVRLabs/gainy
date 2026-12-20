package com.kvrae.gainy.presentation.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import com.kvrae.gainy.domain.model.WeightUnit
import com.kvrae.gainy.domain.usecase.kgTo

/** The user's preferred weight unit; provided at the app root from settings. */
val LocalWeightUnit = staticCompositionLocalOf { WeightUnit.KG }

/** Formats a stored kilogram value in [unit] with its label, e.g. "82.5 kg" or "185 lb". */
fun formatWeight(kg: Double, unit: WeightUnit): String = "${formatNumber(kgTo(unit, kg))} ${unit.label}"

/** The number only, in [unit] (for text fields). */
fun formatWeightValue(kg: Double, unit: WeightUnit): String = formatNumber(kgTo(unit, kg))

@Composable
@ReadOnlyComposable
fun Double.asWeight(): String = formatWeight(this, LocalWeightUnit.current)
