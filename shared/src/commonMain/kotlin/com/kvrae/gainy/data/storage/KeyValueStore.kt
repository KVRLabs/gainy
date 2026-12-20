package com.kvrae.gainy.data.storage

/**
 * Minimal persistent string storage. Implemented per platform:
 * SharedPreferences on Android, NSUserDefaults on iOS.
 */
interface KeyValueStore {
    fun getString(key: String): String?
    fun putString(key: String, value: String)
}
