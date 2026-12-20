package com.kvrae.gainy.core

import kotlin.time.Clock
import kotlin.uuid.Uuid

/** Multiplatform replacements for java.util.UUID / System.currentTimeMillis(). */
fun randomId(): String = Uuid.random().toString()

fun currentTimeMillis(): Long = Clock.System.now().toEpochMilliseconds()
