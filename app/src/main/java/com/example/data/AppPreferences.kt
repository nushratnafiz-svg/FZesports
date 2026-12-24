package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.fzDataStore: DataStore<Preferences> by preferencesDataStore(name = "fz_prefs")

data class UserPrefs(
    val isBangla: Boolean = true,
    val liteAnimations: Boolean = false,
    val soundEnabled: Boolean = true,
    val sfxMode: String = "FULL",
    val notificationsEnabled: Boolean = true,
    val themeId: String = "INFERNO_FLAME",
    val failedLoginAttempts: Int = 0,
    val loginCooldownUntilMillis: Long = 0L,
    val autoUpdateCheck: Boolean = true,
    val lastUpdateCheckMillis: Long = 0L,
)

class AppPreferences(private val context: Context) {
    private val keyLang = stringPreferencesKey("lang")
    private val keyLiteAnim = booleanPreferencesKey("lite_animations")
    private val keySound = booleanPreferencesKey("sound_enabled")
    private val keySfxMode = stringPreferencesKey("sfx_mode")
    private val keyNotif = booleanPreferencesKey("notifications_enabled")
    private val keyThemeId = stringPreferencesKey("theme_id")
    private val keyFailedLogins = intPreferencesKey("failed_login_attempts")
    private val keyCooldownUntil = longPreferencesKey("login_cooldown_until")
    private val keyAutoUpdateCheck = booleanPreferencesKey("auto_update_check")
    private val keyLastUpdateCheck = longPreferencesKey("last_update_check_millis")

    val prefsFlow: Flow<UserPrefs> = context.fzDataStore.data.map { prefs ->
        val sound = prefs[keySound] ?: true
        val mode = prefs[keySfxMode] ?: if (sound) "FULL" else "OFF"
        UserPrefs(
            isBangla = (prefs[keyLang] ?: "bn") == "bn",
            liteAnimations = prefs[keyLiteAnim] ?: false,
            soundEnabled = sound && mode != "OFF",
            sfxMode = if (!sound) "OFF" else mode,
            notificationsEnabled = prefs[keyNotif] ?: true,
            themeId = prefs[keyThemeId] ?: "INFERNO_FLAME",
            failedLoginAttempts = prefs[keyFailedLogins] ?: 0,
            loginCooldownUntilMillis = prefs[keyCooldownUntil] ?: 0L,
            autoUpdateCheck = prefs[keyAutoUpdateCheck] ?: true,
            lastUpdateCheckMillis = prefs[keyLastUpdateCheck] ?: 0L,
        )
    }

    suspend fun setBangla(enabled: Boolean) {
        context.fzDataStore.edit { it[keyLang] = if (enabled) "bn" else "en" }
    }

    suspend fun setLiteAnimations(enabled: Boolean) {
        context.fzDataStore.edit { it[keyLiteAnim] = enabled }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.fzDataStore.edit {
            it[keySound] = enabled
            it[keySfxMode] = if (enabled) (it[keySfxMode]?.takeIf { m -> m != "OFF" } ?: "FULL") else "OFF"
        }
    }

    suspend fun setSfxMode(mode: String) {
        val clean = SfxMode.from(mode).key
        context.fzDataStore.edit {
            it[keySfxMode] = clean
            it[keySound] = clean != "OFF"
        }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.fzDataStore.edit { it[keyNotif] = enabled }
    }

    suspend fun setThemeId(themeId: String) {
        context.fzDataStore.edit { it[keyThemeId] = themeId }
    }

    suspend fun setAutoUpdateCheck(enabled: Boolean) {
        context.fzDataStore.edit { it[keyAutoUpdateCheck] = enabled }
    }

    suspend fun setLastUpdateCheckMillis(millis: Long) {
        context.fzDataStore.edit { it[keyLastUpdateCheck] = millis }
    }

    /**
     * Increments failed password attempt counter and activates an escalating lockout timer:
     * 5-6 failures -> 30s, 7-9 failures -> 60s, 10+ failures -> 120s.
     */
    suspend fun recordFailedLoginAttempt(): Pair<Int, Long> {
        var newAttempts = 0
        var cooldownUntil = 0L
        context.fzDataStore.edit { prefs ->
            newAttempts = (prefs[keyFailedLogins] ?: 0) + 1
            prefs[keyFailedLogins] = newAttempts
            val cooldownSec = when {
                newAttempts >= 10 -> 120L
                newAttempts >= 7 -> 60L
                newAttempts >= 5 -> 30L
                else -> 0L
            }
            if (cooldownSec > 0L) {
                cooldownUntil = System.currentTimeMillis() + cooldownSec * 1000L
                prefs[keyCooldownUntil] = cooldownUntil
            } else {
                cooldownUntil = prefs[keyCooldownUntil] ?: 0L
            }
        }
        return newAttempts to cooldownUntil
    }

    suspend fun resetLoginAttempts() {
        context.fzDataStore.edit {
            it[keyFailedLogins] = 0
            it[keyCooldownUntil] = 0L
        }
    }
}
