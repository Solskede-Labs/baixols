package br.com.solskedelabs.baixols.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import br.com.solskedelabs.baixols.core.common.AppLanguage
import br.com.solskedelabs.baixols.core.common.DefaultQuality
import br.com.solskedelabs.baixols.core.common.OutputFormat
import br.com.solskedelabs.baixols.core.common.ThemeMode
import br.com.solskedelabs.baixols.domain.repository.SettingsRepository
import br.com.solskedelabs.baixols.domain.repository.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.baixolsDataStore: DataStore<Preferences> by preferencesDataStore(name = "baixols_settings")

class SettingsDataStore(private val context: Context) : SettingsRepository {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE = stringPreferencesKey("language")
        val DEFAULT_QUALITY_HEIGHT = intPreferencesKey("default_quality_height")
        val DEFAULT_FORMAT = stringPreferencesKey("default_format")
        val MAX_CONCURRENT = intPreferencesKey("max_concurrent")
        val WIFI_ONLY = booleanPreferencesKey("wifi_only")
    }

    override val settings: Flow<UserSettings> = context.baixolsDataStore.data.map { prefs ->
        val rawHeight = prefs[Keys.DEFAULT_QUALITY_HEIGHT] ?: -1
        UserSettings(
            themeMode = ThemeMode.fromStorage(prefs[Keys.THEME_MODE]),
            language = AppLanguage.fromTag(prefs[Keys.LANGUAGE]),
            defaultQuality = DefaultQuality.fromMaxHeight(if (rawHeight > 0) rawHeight else null),
            defaultFormat = OutputFormat.fromExtension(prefs[Keys.DEFAULT_FORMAT]),
            maxConcurrentDownloads = (prefs[Keys.MAX_CONCURRENT] ?: 1).coerceIn(1, 2),
            wifiOnly = prefs[Keys.WIFI_ONLY] ?: false,
        )
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        context.baixolsDataStore.edit { it[Keys.THEME_MODE] = mode.storageValue }
    }

    override suspend fun setLanguage(language: AppLanguage) {
        context.baixolsDataStore.edit { it[Keys.LANGUAGE] = language.tag }
    }

    override suspend fun setDefaultQuality(quality: DefaultQuality) {
        context.baixolsDataStore.edit { it[Keys.DEFAULT_QUALITY_HEIGHT] = quality.maxHeight ?: -1 }
    }

    override suspend fun setDefaultFormat(format: OutputFormat) {
        context.baixolsDataStore.edit { it[Keys.DEFAULT_FORMAT] = format.name }
    }

    override suspend fun setMaxConcurrentDownloads(count: Int) {
        context.baixolsDataStore.edit { it[Keys.MAX_CONCURRENT] = count.coerceIn(1, 2) }
    }

    override suspend fun setWifiOnly(wifiOnly: Boolean) {
        context.baixolsDataStore.edit { it[Keys.WIFI_ONLY] = wifiOnly }
    }
}
