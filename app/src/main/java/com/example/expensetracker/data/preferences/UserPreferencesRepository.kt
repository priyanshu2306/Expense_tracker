package com.example.expensetracker.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_preferences")

enum class ThemeMode {
    SYSTEM, LIGHT, DARK, AMOLED
}

/**
 * Advances the quick theme toggle through LIGHT -> DARK -> AMOLED -> LIGHT,
 * leaving SYSTEM exclusively in Settings.
 */
fun nextCycleThemeMode(current: ThemeMode, isCurrentlyDark: Boolean): ThemeMode = when (current) {
    ThemeMode.LIGHT -> ThemeMode.DARK
    ThemeMode.DARK -> ThemeMode.AMOLED
    ThemeMode.AMOLED -> ThemeMode.LIGHT
    ThemeMode.SYSTEM -> if (isCurrentlyDark) ThemeMode.AMOLED else ThemeMode.DARK
}

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val lastDarkTheme: ThemeMode = ThemeMode.DARK,
    val currencyCode: String = "INR",
    val defaultAccountId: Int? = null,
    val biometricLockEnabled: Boolean = false
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LAST_DARK_THEME = stringPreferencesKey("last_dark_theme")
        val CURRENCY_CODE = stringPreferencesKey("currency_code")
        val DEFAULT_ACCOUNT_ID = intPreferencesKey("default_account_id")
        val BIOMETRIC_LOCK_ENABLED = booleanPreferencesKey("biometric_lock_enabled")
    }

    val preferences: Flow<UserPreferences> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            val themeName = prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name
            val themeMode = runCatching { ThemeMode.valueOf(themeName) }.getOrDefault(ThemeMode.SYSTEM)
            val lastDarkName = prefs[Keys.LAST_DARK_THEME] ?: ThemeMode.DARK.name
            val lastDarkTheme = when (runCatching { ThemeMode.valueOf(lastDarkName) }.getOrDefault(ThemeMode.DARK)) {
                ThemeMode.AMOLED -> ThemeMode.AMOLED
                else -> ThemeMode.DARK
            }
            val currencyCode = prefs[Keys.CURRENCY_CODE] ?: "INR"
            val defaultAccountId = prefs[Keys.DEFAULT_ACCOUNT_ID]?.takeIf { it > 0 }
            val biometricEnabled = prefs[Keys.BIOMETRIC_LOCK_ENABLED] ?: false
            UserPreferences(
                themeMode = themeMode,
                lastDarkTheme = lastDarkTheme,
                currencyCode = currencyCode,
                defaultAccountId = defaultAccountId,
                biometricLockEnabled = biometricEnabled
            )
        }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit {
            it[Keys.THEME_MODE] = mode.name
            if (mode == ThemeMode.DARK || mode == ThemeMode.AMOLED) {
                it[Keys.LAST_DARK_THEME] = mode.name
            }
        }
    }

    suspend fun setCurrencyCode(code: String) {
        context.dataStore.edit { it[Keys.CURRENCY_CODE] = code }
    }

    suspend fun setDefaultAccountId(accountId: Int?) {
        context.dataStore.edit {
            if (accountId == null || accountId <= 0) {
                it.remove(Keys.DEFAULT_ACCOUNT_ID)
            } else {
                it[Keys.DEFAULT_ACCOUNT_ID] = accountId
            }
        }
    }

    suspend fun setBiometricLockEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BIOMETRIC_LOCK_ENABLED] = enabled }
    }
}
