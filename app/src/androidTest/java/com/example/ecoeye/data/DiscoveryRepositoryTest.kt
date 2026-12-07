package com.example.ecoeye.data

import android.graphics.Bitmap
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import android.content.Context
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class DiscoveryRepositoryTest {
    private lateinit var context: Context
    private lateinit var database: DiscoveryDatabase
    private lateinit var directory: File
    private lateinit var repo: DiscoveryRepository
    @Before fun setup() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, DiscoveryDatabase::class.java).build()
        directory = File(context.cacheDir, "discovery-test-${UUID.randomUUID()}")
        repo = DiscoveryRepository(context, database, directory)
    }
    @After fun tearDown() { database.close(); directory.deleteRecursively() }

    private fun item(id: String, history: Boolean = true, origin: String = "live") = Discovery(
        id, 1000, origin, if (origin == "live") "Pl@ntNet" else null,
        if (origin == "live") "3039194" else null, "Parthenocissus quinquefolia", "Virginia Creeper",
        "Vitaceae", if (origin == "live") 0.87 else null, null, history, false
    )
    private fun image(): File {
        directory.mkdirs()
        val f = File(directory, "test-source.png")
        Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888).also { bitmap ->
            f.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            bitmap.recycle()
        }
        return f
    }
    @Test fun retainedRecordsRemainDistinctAndKeepProviderAndOrigin() = runBlocking {
        val source = image()
        val first = repo.retain(item("one"), source.path)
        val second = repo.retain(item("two", origin = "demo"), source.path)
        assertEquals(first, repo.retain(item("one"), source.path))
        assertEquals("Pl@ntNet", database.discoveries().get("one")?.provider)
        assertEquals("3039194", database.discoveries().get("one")?.providerId)
        assertEquals(0.87, database.discoveries().get("one")!!.score!!, 0.0)
        assertEquals("demo", database.discoveries().get("two")?.origin)
        assertNotEquals(first.id, second.id)
        assertNotEquals(first.photo, second.photo)
        assertTrue(repo.ownedFile(first.photo!!)!!.isFile)
        val saved = repo.setSaved(first, true, null)!!
        assertNotNull(saved.savedAt)
        val unsaved = repo.setSaved(first, false, null)!!
        assertFalse(unsaved.saved)
        assertNull(unsaved.savedAt)
        assertNotNull(database.discoveries().get("one"))
    }
    @Test fun historyOffIsRetainedOnlyWhenSavedAndCleansPhoto() = runBlocking {
        val source = image()
        val unsaved = item("off", history = false)
        assertNull(database.discoveries().get(unsaved.id))
        val saved = repo.setSaved(unsaved, true, source.path)!!
        assertTrue(saved.saved)
        assertNotNull(saved.savedAt)
        assertEquals(saved, repo.setSaved(unsaved, true, source.path))
        val owned = repo.ownedFile(saved.photo!!)!!
        assertTrue(owned.isFile)
        assertNull(repo.setSaved(saved, false, null))
        assertNull(database.discoveries().get(saved.id))
        assertFalse(owned.exists())
        assertTrue(source.exists())
    }
    @Test fun invalidPhotoCannotCreateMisleadingRecord() = runBlocking {
        try { repo.retain(item("bad"), File(directory, "missing").path); fail("expected failure") }
        catch (_: IllegalArgumentException) { }
        assertNull(database.discoveries().get("bad"))
        assertNull(repo.ownedFile("../outside.jpg"))
        directory.mkdirs()
        val corrupt = File(directory, "corrupt.png").apply { writeText("not an image") }
        try { repo.retain(item("corrupt"), corrupt.path); fail("expected failure") }
        catch (_: IllegalArgumentException) { }
        assertNull(database.discoveries().get("corrupt"))
        assertFalse(File(directory, "corrupt.pending").exists())
        assertTrue(corrupt.exists())
    }

    @Test fun removingPinKeepsDiscoveryAndPhotoAndDisablesAlert() = runBlocking {
        val saved = repo.retain(item("pin").copy(latitude = 41.0, longitude = -72.0,
            locationAccuracy = 4f, locationAt = 1_000L, locationSource = "CAMERA", notifyNearby = true), image().path)
        repo.removePin(saved.id)
        val result = database.discoveries().get(saved.id)!!
        assertEquals(41.0, result.latitude!!, 0.0)
        assertEquals(-72.0, result.longitude!!, 0.0)
        assertFalse(result.pinned)
        assertFalse(result.notifyNearby)
        assertTrue(repo.ownedFile(result.photo!!)!!.isFile)
    }

    @Test fun historyClearKeepsSavedAndSharedPhotosAndDeletesOnlyUnreferenced() = runBlocking {
        val source = image()
        val old = repo.retain(item("old").copy(identifiedAt = 100), source.path)
        val saved = repo.retain(item("saved").copy(identifiedAt = 200), source.path)
        repo.setSaved(saved, true, null)
        val shared = item("shared").copy(identifiedAt = 300, photo = saved.photo)
        database.discoveries().insert(shared)
        assertEquals(listOf("shared", "saved", "old"), repo.records.first().map { it.id })
        val unrelated = File(directory, "unrelated.txt").apply { writeText("keep") }
        assertFalse(repo.clearHistory())
        assertNull(database.discoveries().get(old.id))
        assertNull(database.discoveries().get(shared.id))
        assertFalse(repo.ownedFile(old.photo!!)!!.exists())
        assertTrue(repo.ownedFile(saved.photo!!)!!.exists())
        assertTrue(unrelated.exists())
        val kept = database.discoveries().get(saved.id)!!
        assertTrue(kept.saved)
        assertFalse(kept.inHistory)
        assertTrue(repo.records.first().none { it.inHistory })
    }

    @Test fun clearedSavedHistoryRemainsAbsentAfterDatabaseReopen() = runBlocking {
        val dbName = "task009-test-${UUID.randomUUID()}.db"
        val first = Room.databaseBuilder(context, DiscoveryDatabase::class.java, dbName).build()
        try {
            val testRepo = DiscoveryRepository(context, first, directory)
            val saved = testRepo.retain(item("persistent"), null)
            testRepo.setSaved(saved, true, null)
            assertFalse(testRepo.clearHistory())
            first.close()
            val reopened = Room.databaseBuilder(context, DiscoveryDatabase::class.java, dbName).build()
            try {
                val record = reopened.discoveries().get("persistent")!!
                assertTrue(record.saved)
                assertFalse(record.inHistory)
                assertTrue(reopened.discoveries().observe().first().none { it.inHistory })
            } finally { reopened.close() }
        } finally { first.close(); context.deleteDatabase(dbName) }
    }
    @Test fun exifCoordinatesMatchPinAfterDatabaseReopen() = runBlocking {
        val name = "pin-${UUID.randomUUID()}.db"
        val source = File(directory.apply { mkdirs() }, "geotagged.jpg")
        Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888).also { bitmap ->
            source.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) }; bitmap.recycle()
        }
        writePhotoLocation(source, LocationFix(39.6789, -75.1234, 3f, System.currentTimeMillis()))
        val coordinates = photoLocation(source)!!
        val first = Room.databaseBuilder(context, DiscoveryDatabase::class.java, name).build()
        try {
            val repository = DiscoveryRepository(context, first, directory)
            val saved = repository.setSaved(item("exif").copy(latitude = coordinates.latitude, longitude = coordinates.longitude), true, source.path)!!
            assertFalse(saved.pinned)
            repository.pin(saved.id)
        } finally { first.close() }
        val reopened = Room.databaseBuilder(context, DiscoveryDatabase::class.java, name).build()
        try {
            val pin = reopened.discoveries().get("exif")!!
            val exif = photoLocation(File(directory, pin.photo!!))!!
            assertTrue(pin.pinned); assertEquals(exif.latitude, pin.latitude!!, 0.0); assertEquals(exif.longitude, pin.longitude!!, 0.0)
            DiscoveryRepository(context, reopened, directory).removePin(pin.id)
            val unpinned = reopened.discoveries().get(pin.id)!!
            assertFalse(unpinned.pinned); assertEquals(exif.latitude, unpinned.latitude!!, 0.0); assertTrue(unpinned.saved)
        } finally { reopened.close(); context.deleteDatabase(name) }
    }

}
