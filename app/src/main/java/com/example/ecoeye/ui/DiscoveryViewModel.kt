package com.example.ecoeye.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ecoeye.data.Discovery
import com.example.ecoeye.data.DiscoveryRepository
import com.example.ecoeye.data.PhotoCleanupException
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

internal sealed interface DiscoveryEvent {
    data class Confirmed(val discovery: Discovery) : DiscoveryEvent
    data class Saved(val id: String, val discovery: Discovery?, val saved: Boolean, val cleanupFailed: Boolean = false) : DiscoveryEvent
    data class Failed(val message: String) : DiscoveryEvent
}

internal class DiscoveryViewModel(app: Application) : AndroidViewModel(app) {
    val repository = DiscoveryRepository.get(app)
    var busy by mutableStateOf(false)
        private set
    var event by mutableStateOf<DiscoveryEvent?>(null)
        private set
    val records = repository.records.catch {
        event = DiscoveryEvent.Failed("Could not load saved discoveries.")
        emit(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            try { repository.cleanAbandonedPhotos() }
            catch (_: Exception) { event = DiscoveryEvent.Failed("Could not check discovery photo storage.") }
        }
    }

    fun consume() { event = null }
    fun confirm(item: Discovery, source: String?) {
        if (busy) return
        busy = true
        viewModelScope.launch {
            try {
                val result = if (item.inHistory) repository.retain(item, source) else item
                event = DiscoveryEvent.Confirmed(result)
            } catch (_: Exception) {
                event = DiscoveryEvent.Failed("Could not retain this discovery and photo. Please try again.")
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
                event = DiscoveryEvent.Failed("Could not update the saved discovery. Please try again.")
            } finally { busy = false }
        }
    }
}
