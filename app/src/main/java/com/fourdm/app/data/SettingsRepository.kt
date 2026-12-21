package com.fourdm.app.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.dataStore by preferencesDataStore(name = "settings")

class SettingsRepository(private val context: Context) {
    private val themeKey = stringPreferencesKey("theme_mode")
    private val conflictPolicyKey = stringPreferencesKey("conflict_policy")

    private val preferences: Flow<Preferences> = context.dataStore.data
        .catch { throwable ->
            if (throwable is IOException) emit(emptyPreferences()) else throw throwable
        }

    val themeMode: Flow<String> = preferences.map { values ->
        values[themeKey] ?: THEME_SYSTEM
    }

    val conflictPolicy: Flow<ConflictPolicy> = preferences.map { values ->
        val stored = values[conflictPolicyKey] ?: ConflictPolicy.RENAME.name
        runCatching { ConflictPolicy.valueOf(stored) }.getOrDefault(ConflictPolicy.RENAME)
    }

    suspend fun setThemeMode(mode: String) {
        context.dataStore.edit { values ->
            values[themeKey] = mode
        }
    }

    suspend fun setConflictPolicy(policy: ConflictPolicy) {
        context.dataStore.edit { values ->
            values[conflictPolicyKey] = policy.name
        }
    }

    companion object {
        const val THEME_SYSTEM = "system"
        const val THEME_LIGHT = "light"
        const val THEME_DARK = "dark"
    }
}
