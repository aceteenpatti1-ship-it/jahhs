package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.MessageDigest

private val Context.twinDataStore: DataStore<Preferences> by preferencesDataStore(name = "twinspace_prefs")

enum class ThemeMode {
    SYSTEM,
    DARK,
    LIGHT
}

class TwinPreferencesRepository(private val context: Context) {

    private object Keys {
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val HIDE_SYSTEM_APPS = booleanPreferencesKey("hide_system_apps")
    }

    val isPinEnabled: Flow<Boolean> = context.twinDataStore.data.map { prefs ->
        !prefs[Keys.PIN_HASH].isNullOrEmpty()
    }

    val themeMode: Flow<ThemeMode> = context.twinDataStore.data.map { prefs ->
        runCatching {
            ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: ThemeMode.DARK.name)
        }.getOrDefault(ThemeMode.DARK)
    }

    val hideSystemApps: Flow<Boolean> = context.twinDataStore.data.map { prefs ->
        prefs[Keys.HIDE_SYSTEM_APPS] ?: true
    }

    suspend fun setPin(pin: String?) {
        context.twinDataStore.edit { prefs ->
            if (pin.isNullOrBlank()) {
                prefs.remove(Keys.PIN_HASH)
            } else {
                prefs[Keys.PIN_HASH] = sha256(pin)
            }
        }
    }

    suspend fun verifyPin(pin: String): Boolean {
        val stored = context.twinDataStore.data.first()[Keys.PIN_HASH] ?: return true
        return stored == sha256(pin)
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.twinDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun setHideSystemApps(hide: Boolean) {
        context.twinDataStore.edit { prefs ->
            prefs[Keys.HIDE_SYSTEM_APPS] = hide
        }
    }

    private fun sha256(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
