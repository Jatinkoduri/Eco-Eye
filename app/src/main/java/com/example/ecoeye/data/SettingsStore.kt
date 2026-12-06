package com.example.ecoeye.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal enum class Appearance { SYSTEM, LIGHT, DARK }
internal enum class PetType { DOG, CAT, RABBIT }

internal data class AppSettings(val alerts: Boolean = true, val history: Boolean = true, val pets: Boolean = true, val appearance: Appearance = Appearance.SYSTEM, val introductionSeen: Boolean = false, val selectedPets: Set<PetType> = emptySet())
internal enum class Setting { ALERTS, HISTORY, PETS }
internal interface SettingsStorage {
    val values: Flow<AppSettings>
    suspend fun set(setting: Setting, value: Boolean): AppSettings
    suspend fun setAppearance(value: Appearance): AppSettings
    suspend fun setPet(value: PetType, selected: Boolean): AppSettings
    suspend fun clearPets(): AppSettings
    suspend fun completeIntroduction(): AppSettings
}

private val Context.settingsDataStore by preferencesDataStore(name = "ecoeye_settings")

internal class DataStoreSettingsStorage(private val store: DataStore<Preferences>) : SettingsStorage {
    companion object {
        private val alerts = booleanPreferencesKey("safety_alerts")
        private val history = booleanPreferencesKey("save_to_history")
        private val pets = booleanPreferencesKey("pet_warnings")
        private val appearance = stringPreferencesKey("appearance")
        private val introductionSeen = booleanPreferencesKey("introduction_seen")
        private val selectedPets = stringSetPreferencesKey("selected_pets")
        fun forContext(context: Context) = DataStoreSettingsStorage(context.applicationContext.settingsDataStore)
        private fun read(prefs: Preferences) = AppSettings(
            prefs[alerts] ?: true, prefs[history] ?: true, prefs[pets] ?: true,
            Appearance.entries.firstOrNull { it.name == prefs[appearance] } ?: Appearance.SYSTEM,
            prefs[introductionSeen] ?: false,
            prefs[selectedPets].orEmpty().mapNotNull { value -> PetType.entries.firstOrNull { it.name == value } }.toSet()
        )
    }
    override val values = store.data.map(::read)
    override suspend fun completeIntroduction(): AppSettings = read(store.edit { it[introductionSeen] = true })
    override suspend fun setAppearance(value: Appearance): AppSettings = read(store.edit { it[appearance] = value.name })
    override suspend fun setPet(value: PetType, selected: Boolean): AppSettings = read(store.edit { prefs ->
        val current = prefs[selectedPets].orEmpty()
        prefs[selectedPets] = if (selected) current + value.name else current - value.name
    })
    override suspend fun clearPets(): AppSettings = read(store.edit { it[selectedPets] = emptySet() })
    override suspend fun set(setting: Setting, value: Boolean): AppSettings = read(store.edit { prefs ->
        prefs[when (setting) { Setting.ALERTS -> alerts; Setting.HISTORY -> history; Setting.PETS -> pets }] = value
    })
}
