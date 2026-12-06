package com.example.ecoeye.ui

import com.example.ecoeye.data.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.junit.Assert.*
import org.junit.Test
import java.io.IOException

class SettingsControllerTest {
    private class FakeStorage : SettingsStorage {
        var failRead = false
        var failWrite = false
        var hangRead = false
        private val data = MutableStateFlow(AppSettings())
        override val values: Flow<AppSettings> get() = when {
            failRead -> flow { throw IOException("read") }
            hangRead -> flow { awaitCancellation() }
            else -> data
        }
        override suspend fun completeIntroduction(): AppSettings {
            if (failWrite) throw IOException("write")
            return data.value.copy(introductionSeen = true).also { data.value = it }
        }
        override suspend fun setAppearance(value: Appearance): AppSettings {
            if (failWrite) throw IOException("write")
            return data.value.copy(appearance = value).also { data.value = it }
        }
        override suspend fun setPet(value: PetType, selected: Boolean): AppSettings {
            if (failWrite) throw IOException("write")
            val pets = data.value.selectedPets
            return data.value.copy(selectedPets = if (selected) pets + value else pets - value).also { data.value = it }
        }
        override suspend fun clearPets(): AppSettings {
            if (failWrite) throw IOException("write")
            return data.value.copy(selectedPets = emptySet()).also { data.value = it }
        }
        override suspend fun set(setting: Setting, value: Boolean): AppSettings {
            if (failWrite) throw IOException("write")
            val next = when (setting) {
                Setting.ALERTS -> data.value.copy(alerts = value)
                Setting.HISTORY -> data.value.copy(history = value)
                Setting.PETS -> data.value.copy(pets = value)
            }
            data.value = next
            return next
        }
    }
    @Test fun petSelectionsAreIndependentOfWarningVisibility() {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val controller = SettingsController(FakeStorage(), scope)
            controller.setPet(PetType.DOG, true)
            controller.setPet(PetType.RABBIT, true)
            controller.set(Setting.PETS, false)
            assertEquals(setOf(PetType.DOG, PetType.RABBIT), (controller.state.value as SettingsState.Ready).settings.selectedPets)
            controller.setPet(PetType.DOG, false)
            assertEquals(setOf(PetType.RABBIT), (controller.state.value as SettingsState.Ready).settings.selectedPets)
            controller.clearPets()
            assertTrue((controller.state.value as SettingsState.Ready).settings.selectedPets.isEmpty())
        } finally { scope.cancel() }
    }
    @Test fun appearanceDefaultsToSystemAndRetainsValueOnFailedWrite() {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val fake = FakeStorage()
            val controller = SettingsController(fake, scope)
            assertEquals(Appearance.SYSTEM, (controller.state.value as SettingsState.Ready).settings.appearance)
            controller.setAppearance(Appearance.DARK)
            assertEquals(Appearance.DARK, (controller.state.value as SettingsState.Ready).settings.appearance)
            fake.failWrite = true
            controller.setAppearance(Appearance.LIGHT)
            val state = controller.state.value as SettingsState.Ready
            assertEquals(Appearance.DARK, state.settings.appearance)
            assertNotNull(state.error)
        } finally { scope.cancel() }
    }
    @Test fun loadingDoesNotSupplyAHistoryDefaultAndReadFailureCanRetry() {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val fake = FakeStorage().apply { hangRead = true }
            val controller = SettingsController(fake, scope)
            assertEquals(SettingsState.Loading, controller.state.value)
            fake.hangRead = false; fake.failRead = true; controller.retry()
            assertEquals(SettingsState.Error, controller.state.value)
            fake.failRead = false; controller.retry()
            assertEquals(AppSettings(), (controller.state.value as SettingsState.Ready).settings)
        } finally { scope.cancel() }
    }
    @Test fun failedWriteKeepsPreviousValueAndSuccessfulRetryUpdates() {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val fake = FakeStorage()
            val controller = SettingsController(fake, scope)
            fake.failWrite = true; controller.set(Setting.HISTORY, false)
            val failed = controller.state.value as SettingsState.Ready
            assertTrue(failed.settings.history)
            assertNotNull(failed.error)
            assertFalse(failed.writing)
            fake.failWrite = false; controller.set(Setting.HISTORY, false)
            val saved = controller.state.value as SettingsState.Ready
            assertFalse(saved.settings.history)
            assertNull(saved.error)
        } finally { scope.cancel() }
    }
}
