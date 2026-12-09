package com.example.data.prefs

import android.content.Context
import com.example.ui.theme.HomieAppTheme

object HomiePreferences {
    private const val PREFS_NAME = "homie_prefs"
    private const val KEY_THEME = "selected_theme"
    private const val KEY_AUTO_DETECT = "auto_detect_songs"
    private const val KEY_DELETED_PRESETS = "deleted_preset_ids"
    private const val KEY_PRESET_TITLE_PREFIX = "preset_title_"
    private const val KEY_PRESET_URI_PREFIX = "preset_uri_"
    private const val KEY_TOTAL_APP_TIME_MS = "total_app_time_ms"
    private const val KEY_TOTAL_LISTEN_TIME_MS = "total_listen_time_ms"
    private const val KEY_APP_SESSIONS = "app_session_count"

    fun getSelectedTheme(context: Context): HomieAppTheme {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return HomieAppTheme.fromId(prefs.getString(KEY_THEME, HomieAppTheme.MIDNIGHT_PURPLE.id))
    }

    fun setSelectedTheme(context: Context, theme: HomieAppTheme) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_THEME, theme.id)
            .apply()
    }

    fun isAutoDetectEnabled(context: Context): Boolean {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_AUTO_DETECT, true)
    }

    fun setAutoDetectEnabled(context: Context, enabled: Boolean) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_AUTO_DETECT, enabled)
            .apply()
    }

    fun getDeletedPresetIds(context: Context): Set<String> {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getStringSet(KEY_DELETED_PRESETS, emptySet()) ?: emptySet()
    }

    fun markPresetDeleted(context: Context, songId: String) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val current = prefs.getStringSet(KEY_DELETED_PRESETS, emptySet())?.toMutableSet() ?: mutableSetOf()
        current.add(songId)
        prefs.edit().putStringSet(KEY_DELETED_PRESETS, current).apply()
    }

    fun savePresetRename(context: Context, songId: String, newTitle: String, newUri: String) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString("$KEY_PRESET_TITLE_PREFIX$songId", newTitle)
            .putString("$KEY_PRESET_URI_PREFIX$songId", newUri)
            .apply()
    }

    fun getPresetRenamedTitle(context: Context, songId: String): String? {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString("$KEY_PRESET_TITLE_PREFIX$songId", null)
    }

    fun getPresetRenamedUri(context: Context, songId: String): String? {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString("$KEY_PRESET_URI_PREFIX$songId", null)
    }

    fun getTotalAppTimeMs(context: Context): Long {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getLong(KEY_TOTAL_APP_TIME_MS, 0L).coerceAtLeast(0L)
    }

    fun addAppTimeMs(context: Context, deltaMs: Long): Long {
        if (deltaMs <= 0L) return getTotalAppTimeMs(context)
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val updated = prefs.getLong(KEY_TOTAL_APP_TIME_MS, 0L).coerceAtLeast(0L) + deltaMs
        prefs.edit().putLong(KEY_TOTAL_APP_TIME_MS, updated).apply()
        return updated
    }

    fun getTotalMusicListenMs(context: Context): Long {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getLong(KEY_TOTAL_LISTEN_TIME_MS, 0L).coerceAtLeast(0L)
    }

    fun addMusicListenMs(context: Context, deltaMs: Long): Long {
        if (deltaMs <= 0L) return getTotalMusicListenMs(context)
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val updated = prefs.getLong(KEY_TOTAL_LISTEN_TIME_MS, 0L).coerceAtLeast(0L) + deltaMs
        prefs.edit().putLong(KEY_TOTAL_LISTEN_TIME_MS, updated).apply()
        return updated
    }

    fun getAppSessionCount(context: Context): Int {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getInt(KEY_APP_SESSIONS, 0).coerceAtLeast(0)
    }

    fun incrementAppSessionCount(context: Context): Int {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val updated = prefs.getInt(KEY_APP_SESSIONS, 0).coerceAtLeast(0) + 1
        prefs.edit().putInt(KEY_APP_SESSIONS, updated).apply()
        return updated
    }

    fun resetUsageCounters(context: Context) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putLong(KEY_TOTAL_APP_TIME_MS, 0L)
            .putLong(KEY_TOTAL_LISTEN_TIME_MS, 0L)
            .apply()
    }
}
