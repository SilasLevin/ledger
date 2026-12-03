package com.workbuddy.ledger.core.datastore

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "ledger_settings")

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class AppPreferences(
    val onboarded: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
)

@Singleton
class SettingsRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val onboardedKey = booleanPreferencesKey("onboarded")
    private val themeKey = stringPreferencesKey("theme_mode")

    val preferences: Flow<AppPreferences> = context.settingsDataStore.data.map { values ->
        AppPreferences(
            onboarded = values[onboardedKey] ?: false,
            themeMode = values[themeKey]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.SYSTEM,
        )
    }

    suspend fun setOnboarded(value: Boolean) {
        context.settingsDataStore.edit { it[onboardedKey] = value }
    }

    suspend fun setThemeMode(value: ThemeMode) {
        context.settingsDataStore.edit { it[themeKey] = value.name }
    }
}
