package com.kvrae.gainy.data.storage

import android.content.Context

/** Uses the same preferences file as the pre-KMP app so existing data is preserved. */
class SharedPreferencesStore(context: Context) : KeyValueStore {
    private val prefs = context.getSharedPreferences("gainy_workout_store", Context.MODE_PRIVATE)

    override fun getString(key: String): String? = prefs.getString(key, null)

    override fun putString(key: String, value: String) {
        prefs.edit().putString(key, value).apply()
    }
}
