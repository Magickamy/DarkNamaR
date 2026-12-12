package com.dark.darknama.utils

import android.content.Context

/**
 * DarkNama has no online accounts, so the "profile" is a local display name that personalises
 * the greeting on the launcher home.
 */
object ProfileStore {
    private const val PREFS = "launcher_profile"
    private const val KEY_NAME = "display_name"

    fun name(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_NAME, "") ?: ""

    fun save(context: Context, name: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_NAME, name.trim().take(24)).apply()
    }
}
