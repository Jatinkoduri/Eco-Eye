package com.example.ecoeye.data

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class SettingsStoreTest {
    @Test fun preferencesSurviveReopenAndHistoryOffPreservesExistingAndExplicitSaves() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dir = File(context.cacheDir, "settings-test-${UUID.randomUUID()}").apply { mkdirs() }
        val file = File(dir, "settings.preferences_pb")
        val job1 = SupervisorJob()
        val store1 = DataStoreSettingsStorage(PreferenceDataStoreFactory.create(scope = CoroutineScope(job1 + Dispatchers.IO)) { file })
        val database = Room.inMemoryDatabaseBuilder(context, DiscoveryDatabase::class.java).build()
        try {
            assertEquals(AppSettings(), store1.values.first())
            store1.set(Setting.ALERTS, false)
            store1.set(Setting.HISTORY, false)
            store1.set(Setting.PETS, false)
            store1.setAppearance(Appearance.DARK)
            store1.setPet(PetType.DOG, true)
            store1.setPet(PetType.CAT, true)
            store1.completeIntroduction()
            job1.cancelAndJoin()
            val job2 = SupervisorJob()
            try {
                val store2 = DataStoreSettingsStorage(PreferenceDataStoreFactory.create(scope = CoroutineScope(job2 + Dispatchers.IO)) { file })
                val reloaded = store2.values.first()
                assertEquals(AppSettings(false, false, false, Appearance.DARK, true, setOf(PetType.DOG, PetType.CAT)), reloaded)
                store2.setPet(PetType.DOG, false)
                assertEquals(setOf(PetType.CAT), store2.values.first().selectedPets)
                store2.clearPets()
                assertTrue(store2.values.first().selectedPets.isEmpty())
                val repository = DiscoveryRepository(context, database, File(dir, "photos"))
                fun item(id: String, history: Boolean) = Discovery(id, 100L, "demo", null, null,
                    "Acer negundo", "Box Elder", "Sapindaceae", null, null, history, false)
                val old = repository.retain(item("old", true), null)
                val newItem = item("new", reloaded.history)
                if (newItem.inHistory) repository.retain(newItem, null)
                assertNull(database.discoveries().get("new"))
                assertTrue(database.discoveries().get(old.id)!!.inHistory)
                assertTrue(repository.setSaved(newItem, true, null)!!.saved)
                assertFalse(database.discoveries().get("new")!!.inHistory)
            } finally { job2.cancelAndJoin() }
        } finally { job1.cancelAndJoin(); database.close(); dir.deleteRecursively() }
    }
}
