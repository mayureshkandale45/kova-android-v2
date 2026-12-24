package com.kova.focus

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Local-only preferences and focus-session history. */
object Prefs {
    private const val FILE_NAME = "kova_local_preferences"
    private const val KEY_PRIVACY_VERSION = "accepted_privacy_version"
    private const val KEY_ALLOWED_APPS = "allowed_app_packages"
    private const val KEY_LOCK_END = "lock_end_time_millis"
    private const val KEY_LOCK_START = "lock_start_time_millis"
    private const val KEY_LOCK_DURATION = "lock_duration_minutes"
    private const val KEY_HISTORY = "session_history"
    private const val KEY_INTERNET_PAUSE = "internet_pause_enabled"
    private const val MAX_HISTORY_ENTRIES = 200

    const val PRIVACY_VERSION = 4

    private val sessionMutex = Any()

    private fun store(context: Context) =
        context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    fun hasAcceptedPrivacy(context: Context): Boolean =
        store(context).getInt(KEY_PRIVACY_VERSION, 0) >= PRIVACY_VERSION

    fun acceptPrivacy(context: Context) {
        store(context).edit().putInt(KEY_PRIVACY_VERSION, PRIVACY_VERSION).apply()
    }

    fun allowedApps(context: Context): Set<String> =
        HashSet(store(context).getStringSet(KEY_ALLOWED_APPS, emptySet()) ?: emptySet())

    fun saveAllowedApps(context: Context, packages: Set<String>) {
        store(context).edit().putStringSet(KEY_ALLOWED_APPS, HashSet(packages)).apply()
    }

    fun lockEndTimeMillis(context: Context): Long =
        store(context).getLong(KEY_LOCK_END, 0L)

    fun lockStartTimeMillis(context: Context): Long =
        store(context).getLong(KEY_LOCK_START, 0L)

    fun lockDurationMinutes(context: Context): Int =
        store(context).getInt(KEY_LOCK_DURATION, 0)

    fun setInternetPauseEnabled(context: Context, enabled: Boolean) {
        store(context).edit().putBoolean(KEY_INTERNET_PAUSE, enabled).apply()
    }

    fun isInternetPauseEnabled(context: Context): Boolean =
        store(context).getBoolean(KEY_INTERNET_PAUSE, false)

    /** Returns whether a timed session is active; expired sessions are recorded once. */
    fun isSessionActive(context: Context): Boolean = synchronized(sessionMutex) {
        val end = lockEndTimeMillis(context)
        when {
            end <= 0L -> false
            System.currentTimeMillis() >= end -> {
                finishSessionLocked(context)
                false
            }
            else -> true
        }
    }

    fun startSession(context: Context, durationMinutes: Int) = synchronized(sessionMutex) {
        require(durationMinutes in 1..24 * 60) {
            "Duration must be between 1 and 1440 minutes."
        }
        val now = System.currentTimeMillis()
        val prefs = store(context)
        val previousEnd = prefs.getLong(KEY_LOCK_END, 0L)
        if (previousEnd > 0L) {
            if (now < previousEnd) {
                throw IllegalStateException("A focus session is already active.")
            }
            finishSessionLocked(context)
        }
        prefs.edit()
            .putLong(KEY_LOCK_START, now)
            .putLong(KEY_LOCK_END, now + durationMinutes * 60_000L)
            .putInt(KEY_LOCK_DURATION, durationMinutes)
            .putBoolean(KEY_INTERNET_PAUSE, false)
            .apply()
    }

    /** Records the current session at most once, then clears its active timer. */
    fun finishSession(context: Context): Boolean = synchronized(sessionMutex) {
        finishSessionLocked(context)
    }

    private fun finishSessionLocked(context: Context): Boolean {
        val prefs = store(context)
        val startedAt = prefs.getLong(KEY_LOCK_START, 0L)
        val endsAt = prefs.getLong(KEY_LOCK_END, 0L)
        val duration = prefs.getInt(KEY_LOCK_DURATION, 0)
        if (startedAt <= 0L || endsAt <= 0L) {
            prefs.edit()
                .remove(KEY_LOCK_START)
                .remove(KEY_LOCK_END)
                .remove(KEY_LOCK_DURATION)
                .putBoolean(KEY_INTERNET_PAUSE, false)
                .apply()
            return false
        }

        val endedAt = System.currentTimeMillis()
        val oldHistory = try {
            JSONArray(prefs.getString(KEY_HISTORY, "[]") ?: "[]")
        } catch (_: Exception) {
            JSONArray()
        }
        val updatedHistory = JSONArray()
        val firstKeptIndex = (oldHistory.length() - MAX_HISTORY_ENTRIES + 1).coerceAtLeast(0)
        for (index in firstKeptIndex until oldHistory.length()) {
            updatedHistory.put(oldHistory.get(index))
        }
        updatedHistory.put(
            JSONObject()
                .put("startedAt", startedAt)
                .put("plannedEndAt", endsAt)
                .put("endedAt", endedAt)
                .put("plannedMinutes", duration)
                .put("endedAtOrAfterPlan", endedAt >= endsAt)
        )

        prefs.edit()
            .putString(KEY_HISTORY, updatedHistory.toString())
            .remove(KEY_LOCK_START)
            .remove(KEY_LOCK_END)
            .remove(KEY_LOCK_DURATION)
            .putBoolean(KEY_INTERNET_PAUSE, false)
            .apply()
        return true
    }

    fun sessionCount(context: Context): Int = try {
        JSONArray(store(context).getString(KEY_HISTORY, "[]") ?: "[]").length()
    } catch (_: Exception) {
        0
    }
}
