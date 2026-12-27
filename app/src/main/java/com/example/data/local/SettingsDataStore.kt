package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ml.MlModelType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.truthLensSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "truthlens_settings"
)

enum class ThemePreference(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

data class UserSettings(
    val analystName: String = "News Analyst",
    val analystRole: String = "Independent Researcher",
    val defaultModel: MlModelType = MlModelType.LOGISTIC_REGRESSION,
    val themePreference: ThemePreference = ThemePreference.LIGHT,
    val showFirstTimeGuide: Boolean = true,
    val verifyBandHalfWidth: Double = 0.15
)

class SettingsDataStore(private val context: Context) {
    private object Keys {
        val ANALYST_NAME = stringPreferencesKey("analyst_name")
        val ANALYST_ROLE = stringPreferencesKey("analyst_role")
        val DEFAULT_MODEL = stringPreferencesKey("default_model")
        val THEME_PREF = stringPreferencesKey("theme_preference")
        val SHOW_GUIDE = booleanPreferencesKey("show_first_time_guide")
        val VERIFY_BAND = doublePreferencesKey("verify_band_half_width")
    }

    val settingsFlow: Flow<UserSettings> = context.truthLensSettingsDataStore.data.map { prefs ->
        UserSettings(
            analystName = prefs[Keys.ANALYST_NAME] ?: "News Analyst",
            analystRole = prefs[Keys.ANALYST_ROLE] ?: "Independent Researcher",
            defaultModel = MlModelType.fromName(prefs[Keys.DEFAULT_MODEL]),
            themePreference = runCatching {
                ThemePreference.valueOf(prefs[Keys.THEME_PREF] ?: ThemePreference.LIGHT.name)
            }.getOrDefault(ThemePreference.LIGHT),
            showFirstTimeGuide = prefs[Keys.SHOW_GUIDE] ?: true,
            verifyBandHalfWidth = (prefs[Keys.VERIFY_BAND] ?: 0.15).coerceIn(0.05, 0.25)
        )
    }

    suspend fun updateProfile(name: String, role: String) {
        context.truthLensSettingsDataStore.edit {
            it[Keys.ANALYST_NAME] = name.trim().ifBlank { "News Analyst" }
            it[Keys.ANALYST_ROLE] = role.trim().ifBlank { "Independent Researcher" }
        }
    }

    suspend fun updateDefaultModel(model: MlModelType) {
        context.truthLensSettingsDataStore.edit { it[Keys.DEFAULT_MODEL] = model.name }
    }

    suspend fun updateTheme(theme: ThemePreference) {
        context.truthLensSettingsDataStore.edit { it[Keys.THEME_PREF] = theme.name }
    }

    suspend fun updateShowGuide(show: Boolean) {
        context.truthLensSettingsDataStore.edit { it[Keys.SHOW_GUIDE] = show }
    }

    suspend fun updateVerifyBand(halfWidth: Double) {
        context.truthLensSettingsDataStore.edit { it[Keys.VERIFY_BAND] = halfWidth.coerceIn(0.05, 0.25) }
    }
}
