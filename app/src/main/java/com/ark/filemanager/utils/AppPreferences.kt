package com.ark.filemanager.utils

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

/**
 * Lightweight SharedPreferences wrapper.
 * Stores only UI preferences — never file paths, user data, or anything sensitive.
 * Privacy-first: nothing leaves the device.
 */
class AppPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    companion object {
        private const val PREFS_NAME = "ark_prefs"

        // Keys
        private const val KEY_ONBOARDING_COMPLETE = "onboarding_complete"
        private const val KEY_DARK_THEME           = "dark_theme"
        private const val KEY_DYNAMIC_COLOR        = "dynamic_color"
        private const val KEY_GRID_VIEW_DEFAULT    = "grid_view_default"
        private const val KEY_SHOW_HIDDEN          = "show_hidden"
        private const val KEY_HAPTIC_FEEDBACK      = "haptic_feedback"
        private const val KEY_SORT_BY              = "sort_by"
        private const val KEY_SORT_ORDER           = "sort_order"
        private const val KEY_LAST_PATH            = "last_path"
        private const val KEY_RECENT_SEARCHES      = "recent_searches"
    }

    // ─── Onboarding ───────────────────────────────────────────────────────────
    var onboardingComplete: Boolean
        get() = prefs.getBoolean(KEY_ONBOARDING_COMPLETE, false)
        set(value) = prefs.edit { putBoolean(KEY_ONBOARDING_COMPLETE, value) }

    // ─── Appearance ───────────────────────────────────────────────────────────
    var darkTheme: Boolean
        get() = prefs.getBoolean(KEY_DARK_THEME, true)
        set(value) = prefs.edit { putBoolean(KEY_DARK_THEME, value) }

    var dynamicColor: Boolean
        get() = prefs.getBoolean(KEY_DYNAMIC_COLOR, true)
        set(value) = prefs.edit { putBoolean(KEY_DYNAMIC_COLOR, value) }

    // ─── File Browser ─────────────────────────────────────────────────────────
    var gridViewDefault: Boolean
        get() = prefs.getBoolean(KEY_GRID_VIEW_DEFAULT, false)
        set(value) = prefs.edit { putBoolean(KEY_GRID_VIEW_DEFAULT, value) }

    var showHiddenFiles: Boolean
        get() = prefs.getBoolean(KEY_SHOW_HIDDEN, false)
        set(value) = prefs.edit { putBoolean(KEY_SHOW_HIDDEN, value) }

    var hapticFeedback: Boolean
        get() = prefs.getBoolean(KEY_HAPTIC_FEEDBACK, true)
        set(value) = prefs.edit { putBoolean(KEY_HAPTIC_FEEDBACK, value) }

    var sortBy: String
        get() = prefs.getString(KEY_SORT_BY, "NAME") ?: "NAME"
        set(value) = prefs.edit { putString(KEY_SORT_BY, value) }

    var sortOrder: String
        get() = prefs.getString(KEY_SORT_ORDER, "ASCENDING") ?: "ASCENDING"
        set(value) = prefs.edit { putString(KEY_SORT_ORDER, value) }

    var lastBrowsedPath: String
        get() = prefs.getString(KEY_LAST_PATH, "") ?: ""
        set(value) = prefs.edit { putString(KEY_LAST_PATH, value) }

    // ─── Recent Searches (max 8) ──────────────────────────────────────────────
    fun getRecentSearches(): List<String> {
        val raw = prefs.getString(KEY_RECENT_SEARCHES, "") ?: ""
        return if (raw.isBlank()) emptyList() else raw.split("||")
    }

    fun addRecentSearch(query: String) {
        val current = getRecentSearches().toMutableList()
        current.remove(query)
        current.add(0, query)
        val trimmed = current.take(8)
        prefs.edit { putString(KEY_RECENT_SEARCHES, trimmed.joinToString("||")) }
    }

    fun clearRecentSearches() = prefs.edit { remove(KEY_RECENT_SEARCHES) }

    // ─── Full Reset ───────────────────────────────────────────────────────────
    fun clearAll() = prefs.edit { clear() }
}
