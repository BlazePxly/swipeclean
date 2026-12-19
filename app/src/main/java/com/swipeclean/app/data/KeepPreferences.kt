package com.swipeclean.app.data

import android.content.Context

class KeepPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("swipeclean_prefs", Context.MODE_PRIVATE)

    fun getKeptIds(): Set<Long> {
        val raw = prefs.getStringSet(KEY_KEPT_IDS, emptySet()).orEmpty()
        return raw.mapNotNull { it.toLongOrNull() }.toSet()
    }

    fun markKept(id: Long) {
        val updated = prefs.getStringSet(KEY_KEPT_IDS, emptySet()).orEmpty().toMutableSet()
        updated.add(id.toString())
        prefs.edit().putStringSet(KEY_KEPT_IDS, updated).apply()
    }

    fun unmarkKept(id: Long) {
        val updated = prefs.getStringSet(KEY_KEPT_IDS, emptySet()).orEmpty().toMutableSet()
        if (updated.remove(id.toString())) {
            prefs.edit().putStringSet(KEY_KEPT_IDS, updated).apply()
        }
    }

    fun clearKept() {
        prefs.edit().remove(KEY_KEPT_IDS).apply()
    }

    fun isDarkMode(): Boolean = prefs.getBoolean(KEY_DARK_MODE, true)

    fun setDarkMode(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DARK_MODE, enabled).apply()
    }

    private companion object {
        const val KEY_KEPT_IDS = "kept_media_ids"
        const val KEY_DARK_MODE = "dark_mode_enabled"
    }
}
