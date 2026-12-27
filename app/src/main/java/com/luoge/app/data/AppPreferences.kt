package com.luoge.app.data

import android.content.Context
import androidx.core.content.edit

class AppPreferences(context: Context) {
    private val preferences = context.getSharedPreferences("luoge_preferences", Context.MODE_PRIVATE)

    var seeded: Boolean
        get() = preferences.getBoolean(KEY_SEEDED, false)
        set(value) {
            preferences.edit(commit = true) { putBoolean(KEY_SEEDED, value) }
        }

    var selectedCategoryId: Long
        get() = preferences.getLong(KEY_SELECTED_CATEGORY, 0L)
        set(value) {
            preferences.edit { putLong(KEY_SELECTED_CATEGORY, value) }
        }

    private companion object {
        const val KEY_SEEDED = "seeded_v1"
        const val KEY_SELECTED_CATEGORY = "selected_category"
    }
}
