package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class ThemeMode {
    DARK,
    LIGHT,
    SYSTEM
}

private val Context.zeroIndexDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "zero_index_preferences"
)

class UserPreferencesRepository(private val context: Context) {

    private val themeModeKey = stringPreferencesKey("theme_mode")
    private val apiBaseUrlKey = stringPreferencesKey("zero_index_api_base_url")

    val themeMode: Flow<ThemeMode> = context.zeroIndexDataStore.data.map { preferences ->
        when (preferences[themeModeKey]) {
            ThemeMode.LIGHT.name -> ThemeMode.LIGHT
            ThemeMode.SYSTEM.name -> ThemeMode.SYSTEM
            else -> ThemeMode.DARK
        }
    }

    val apiBaseUrl: Flow<String> = context.zeroIndexDataStore.data.map { preferences ->
        preferences[apiBaseUrlKey].orEmpty()
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.zeroIndexDataStore.edit { preferences ->
            preferences[themeModeKey] = mode.name
        }
    }

    suspend fun setApiBaseUrl(url: String) {
        val cleaned = url.trim().trimEnd('/')
        context.zeroIndexDataStore.edit { preferences ->
            preferences[apiBaseUrlKey] = cleaned
        }
    }
}
