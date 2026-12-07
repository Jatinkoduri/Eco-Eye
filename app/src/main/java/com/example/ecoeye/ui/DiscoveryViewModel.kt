package com.example.ecoeye.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.annotation.StringRes
import com.example.ecoeye.R
import com.example.ecoeye.data.Discovery
import com.example.ecoeye.data.DiscoveryRepository
import com.example.ecoeye.data.PhotoCleanupException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

internal sealed interface DiscoveryEvent {
    data class Confirmed(val discovery: Discovery) : DiscoveryEvent
    data class Saved(val id: String, val discovery: Discovery?, val saved: Boolean, val cleanupFailed: Boolean = false) : DiscoveryEvent
    data class Failed(@StringRes val message: Int) : DiscoveryEvent
    data class HistoryCleared(val cleanupFailed: Boolean) : DiscoveryEvent
}

internal sealed interface DiscoveryLoadState {
    data object Loading : DiscoveryLoadState
    data class Ready(val records: List<Discovery>) : DiscoveryLoadState
    data object Error : DiscoveryLoadState
}

internal class DiscoveryViewModel(app: Application) : AndroidViewModel(app) {
    val repository = DiscoveryRepository.get(app)
    var busy by mutableStateOf(false)
        private set
    var event by mutableStateOf<DiscoveryEvent?>(null)
        private set
    private val mutableLoadState = MutableStateFlow<DiscoveryLoadState>(DiscoveryLoadState.Loading)
    val loadState = mutableLoadState.asStateFlow()
    private var loadJob: Job? = null

    init {
        retryLoading()
        viewModelScope.launch {
            try { repository.cleanAbandonedPhotos() }
            catch (_: Exception) { event = DiscoveryEvent.Failed(R.string.error_photo_storage_check) }
        }
    }

    fun retryLoading() {
        loadJob?.cancel()
        mutableLoadState.value = DiscoveryLoadState.Loading
        loadJob = viewModelScope.launch {
            try { repository.records.collect { mutableLoadState.value = DiscoveryLoadState.Ready(it) } }
            catch (e: kotlinx.coroutines.CancellationException) { throw e }
            catch (_: Exception) { mutableLoadState.value = DiscoveryLoadState.Error }
        }
    }

    fun clearHistory() {
        if (busy) return
        busy = true
        viewModelScope.launch {
            try { event = DiscoveryEvent.HistoryCleared(repository.clearHistory()) }
            catch (_: Exception) { event = DiscoveryEvent.Failed(R.string.error_clear_history) }
            finally { busy = false }
        }
    }

    fun consume() { event = null }
    fun pin(id: String) = mutatePin { repository.pin(id) }
    fun removePin(id: String) = mutatePin { repository.removePin(id) }
    fun placeManualPin(id: String, latitude: Double, longitude: Double) = mutatePin { repository.placeManualPin(id, latitude, longitude) }
    fun setNearbyAlert(id: String, enabled: Boolean) = mutatePin { repository.setNearbyAlert(id, enabled) }
    private fun mutatePin(action: suspend () -> Unit) {
        viewModelScope.launch {
            try { action() }
            catch (e: kotlinx.coroutines.CancellationException) { throw e }
            catch (_: Exception) { event = DiscoveryEvent.Failed(R.string.error_update_saved) }
        }
    }
    fun confirm(item: Discovery, source: String?) {
        if (busy) return
        busy = true
        viewModelScope.launch {
            try {
                val result = if (item.inHistory) repository.retain(item, source) else item
                event = DiscoveryEvent.Confirmed(result)
            } catch (_: Exception) {
                event = DiscoveryEvent.Failed(R.string.error_retain_discovery)
            } finally { busy = false }
        }
    }
    fun save(item: Discovery, source: String?, value: Boolean) {
        if (busy) return
        busy = true
        viewModelScope.launch {
            try {
                event = DiscoveryEvent.Saved(item.id, repository.setSaved(item, value, source), value)
            } catch (_: PhotoCleanupException) {
                event = DiscoveryEvent.Saved(item.id, null, false, cleanupFailed = true)
            } catch (_: Exception) {
                event = DiscoveryEvent.Failed(R.string.error_update_saved)
            } finally { busy = false }
        }
    }
}
