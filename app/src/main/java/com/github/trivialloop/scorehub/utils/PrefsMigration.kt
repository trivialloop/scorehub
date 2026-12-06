package com.github.trivialloop.scorehub.utils

import android.content.Context
import com.github.trivialloop.scorehub.PlayerSelectionActivity

/**
 * One-time migration of per-game prefs files to the uniform `<gameType>_prefs` naming.
 *
 * Before this change Oh Hell and Ticket to Ride stored their last player order in
 * `ohhell_prefs` / `tickettoride_prefs`. Idempotent: does nothing once the legacy files are empty.
 */
object PrefsMigration {
    private val LEGACY_TO_CURRENT = mapOf(
        "ohhell_prefs" to "oh_hell_prefs",
        "tickettoride_prefs" to "ticket_to_ride_prefs"
    )

    fun migrateLegacyPlayerOrderPrefs(context: Context) {
        val key = PlayerSelectionActivity.KEY_LAST_PLAYER_ORDER
        for ((legacy, current) in LEGACY_TO_CURRENT) {
            val old = context.getSharedPreferences(legacy, Context.MODE_PRIVATE)
            val saved = old.getString(key, null) ?: continue
            val target = context.getSharedPreferences(current, Context.MODE_PRIVATE)
            if (!target.contains(key)) target.edit().putString(key, saved).apply()
            old.edit().clear().apply()
        }
    }
}
