package com.example.ecoeye.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal data class AppSettings(val alerts: Boolean = true, val history: Boolean = true, val pets: Boolean = true)
internal enum class Setting { ALERTS, HISTORY, PETS }
internal interface SettingsStorage {
    val values: Flow<AppSettings>
    suspend fun set(setting: Setting, value: Boolean): AppSettings
}

private val Context.settingsDataStore by preferencesDataStore(name = "ecoeye_settings")

internal class DataStoreSettingsStorage(private val store: DataStore<Preferences>) : SettingsStorage {
    companion object {
        private val alerts = booleanPreferencesKey("safety_alerts")
        private val history = booleanPreferencesKey("save_to_history")
        private val pets = booleanPreferencesKey("pet_warnings")
        fun forContext(context: Context) = DataStoreSettingsStorage(context.applicationContext.settingsDataStore)
        private fun read(prefs: Preferences) = AppSettings(prefs[alerts] ?: true, prefs[history] ?: true, prefs[pets] ?: true)
    }
    override val values = store.data.map(::read)
    override suspend fun set(setting: Setting, value: Boolean): AppSettings = read(store.edit { prefs ->
        prefs[when (setting) { Setting.ALERTS -> alerts; Setting.HISTORY -> history; Setting.PETS -> pets }] = value
    })
}
