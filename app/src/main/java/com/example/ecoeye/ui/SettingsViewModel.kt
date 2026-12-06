package com.example.ecoeye.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.annotation.StringRes
import com.example.ecoeye.R
import com.example.ecoeye.data.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

internal sealed interface SettingsState {
    data object Loading : SettingsState
    data object Error : SettingsState
    data class Ready(val settings: AppSettings, val writing: Boolean = false, @StringRes val error: Int? = null) : SettingsState
}

internal class SettingsController(private val storage: SettingsStorage, private val scope: CoroutineScope) {
    private val mutableState = MutableStateFlow<SettingsState>(SettingsState.Loading)
    val state = mutableState.asStateFlow()
    private var readJob: Job? = null
    private var writing = false

    init { retry() }
    fun retry() {
        readJob?.cancel()
        mutableState.value = SettingsState.Loading
        readJob = scope.launch {
            try { storage.values.collect { if (!writing) mutableState.value = SettingsState.Ready(it) } }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { mutableState.value = SettingsState.Error }
        }
    }
    fun set(setting: Setting, value: Boolean) = update { storage.set(setting, value) }

    fun setAppearance(value: Appearance) = update { storage.setAppearance(value) }
    fun setPet(value: PetType, selected: Boolean) = update { storage.setPet(value, selected) }
    fun clearPets() = update { storage.clearPets() }

    fun completeIntroduction() = update { storage.completeIntroduction() }

    private fun update(save: suspend () -> AppSettings) {
        val previous = mutableState.value as? SettingsState.Ready ?: return
        if (writing) return
        writing = true
        mutableState.value = previous.copy(writing = true, error = null)
        scope.launch {
            try {
                val saved = save()
                if (mutableState.value !is SettingsState.Error) mutableState.value = SettingsState.Ready(saved)
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) {
                if (mutableState.value !is SettingsState.Error) mutableState.value = previous.copy(error = R.string.error_save_setting)
            } finally { writing = false }
        }
    }
}

internal class SettingsViewModel(app: Application) : AndroidViewModel(app) {
    val controller = SettingsController(DataStoreSettingsStorage.forContext(app), viewModelScope)
}
