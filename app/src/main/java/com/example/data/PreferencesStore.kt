package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.solvoraDataStore by preferencesDataStore(name = "solvora_prefs")

class PreferencesStore(private val context: Context) {
    private object Keys {
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
    }

    val languageCode: Flow<String> = context.solvoraDataStore.data.map { prefs ->
        prefs[Keys.LANGUAGE_CODE] ?: "en"
    }

    val darkTheme: Flow<Boolean> = context.solvoraDataStore.data.map { prefs ->
        prefs[Keys.DARK_THEME] ?: true
    }

    suspend fun setLanguageCode(code: String) {
        context.solvoraDataStore.edit { prefs ->
            prefs[Keys.LANGUAGE_CODE] = code
        }
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.solvoraDataStore.edit { prefs ->
            prefs[Keys.DARK_THEME] = enabled
        }
    }
}
