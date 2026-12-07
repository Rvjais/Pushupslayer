package com.example.pushupsslayer.data

import android.content.Context

data class SavedSession(
    val token: String,
    val username: String,
    val displayName: String,
)

data class SavedPreferences(
    val reducedMotion: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val voiceCoachEnabled: Boolean = true,
)

interface SessionStore {
    fun loadSession(): SavedSession?
    fun saveSession(token: String, username: String, displayName: String)
    fun clearSession()
    fun loadPreferences(): SavedPreferences?
    fun savePreferences(prefs: SavedPreferences)
}

class InMemorySessionStore : SessionStore {
    private var session: SavedSession? = null
    private var prefs: SavedPreferences? = null

    override fun loadSession(): SavedSession? = session

    override fun saveSession(token: String, username: String, displayName: String) {
        session = SavedSession(token = token, username = username, displayName = displayName)
    }

    override fun clearSession() {
        session = null
    }

    override fun loadPreferences(): SavedPreferences? = prefs

    override fun savePreferences(prefs: SavedPreferences) {
        this.prefs = prefs
    }
}

class SharedPreferencesSessionStore(context: Context) : SessionStore {
    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun loadSession(): SavedSession? {
        val token = prefs.getString(KEY_TOKEN, null)?.trim().orEmpty()
        if (token.isEmpty()) return null
        val username = prefs.getString(KEY_USERNAME, null)?.trim().orEmpty()
        val displayName = prefs.getString(KEY_DISPLAY_NAME, null)?.trim().orEmpty()
        return SavedSession(
            token = token,
            username = username.ifEmpty { "warrior" },
            displayName = displayName.ifEmpty { username.ifEmpty { "Warrior" } },
        )
    }

    override fun saveSession(token: String, username: String, displayName: String) {
        prefs.edit()
            .putString(KEY_TOKEN, token)
            .putString(KEY_USERNAME, username)
            .putString(KEY_DISPLAY_NAME, displayName)
            .apply()
    }

    override fun clearSession() {
        prefs.edit()
            .remove(KEY_TOKEN)
            .remove(KEY_USERNAME)
            .remove(KEY_DISPLAY_NAME)
            .apply()
    }

    override fun loadPreferences(): SavedPreferences? {
        if (!prefs.contains(KEY_REDUCED_MOTION) &&
            !prefs.contains(KEY_HAPTICS_ENABLED) &&
            !prefs.contains(KEY_VOICE_COACH_ENABLED)
        ) {
            return null
        }
        return SavedPreferences(
            reducedMotion = prefs.getBoolean(KEY_REDUCED_MOTION, false),
            hapticsEnabled = prefs.getBoolean(KEY_HAPTICS_ENABLED, true),
            voiceCoachEnabled = prefs.getBoolean(KEY_VOICE_COACH_ENABLED, true),
        )
    }

    override fun savePreferences(prefs: SavedPreferences) {
        this.prefs.edit()
            .putBoolean(KEY_REDUCED_MOTION, prefs.reducedMotion)
            .putBoolean(KEY_HAPTICS_ENABLED, prefs.hapticsEnabled)
            .putBoolean(KEY_VOICE_COACH_ENABLED, prefs.voiceCoachEnabled)
            .apply()
    }

    private companion object {
        const val PREFS_NAME = "pushups_slayer_session"
        const val KEY_TOKEN = "auth_token"
        const val KEY_USERNAME = "auth_username"
        const val KEY_DISPLAY_NAME = "auth_display_name"
        const val KEY_REDUCED_MOTION = "pref_reduced_motion"
        const val KEY_HAPTICS_ENABLED = "pref_haptics_enabled"
        const val KEY_VOICE_COACH_ENABLED = "pref_voice_coach_enabled"
    }
}
