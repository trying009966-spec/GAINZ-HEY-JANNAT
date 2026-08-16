package com.example.assistant

import android.content.Context

class AssistantPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("hey_jannat", Context.MODE_PRIVATE)
    var voiceEnabled: Boolean
        get() = prefs.getBoolean("voice_enabled", false)
        set(value) { prefs.edit().putBoolean("voice_enabled", value).apply() }
    var lockScreenEnabled: Boolean
        get() = prefs.getBoolean("lock_screen_enabled", true)
        set(value) { prefs.edit().putBoolean("lock_screen_enabled", value).apply() }
    var language: String
        get() = prefs.getString("language", "bn-BD") ?: "bn-BD"
        set(value) { prefs.edit().putString("language", value).apply() }
}
