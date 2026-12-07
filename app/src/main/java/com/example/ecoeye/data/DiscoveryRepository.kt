package com.example.ecoeye.data

import android.annotation.SuppressLint
import android.content.Context
import android.net.Uri
import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.ecoeye.data.model.Plant
import com.example.ecoeye.data.model.Risk
import com.example.ecoeye.ui.components.decodePhoto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.Serializable

@Entity(tableName = "discoveries")
internal data class Discovery(
    @PrimaryKey val id: String,
    val identifiedAt: Long,
    val origin: String,
    val provider: String?,
    val providerId: String?,
    val scientific: String,
    val common: String?,
    val family: String?,
    val score: Double?,
    val photo: String?,
    val inHistory: Boolean,
    val saved: Boolean,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val locationAccuracy: Float? = null,
    val locationAt: Long? = null,
    val locationSource: String? = null,
    @ColumnInfo(defaultValue = "0") val notifyNearby: Boolean = false,
    @ColumnInfo(defaultValue = "0") val pinned: Boolean = false,
    val savedAt: Long? = null
) : Serializable

@Dao
internal interface DiscoveryDao {
    @Query("SELECT * FROM discoveries ORDER BY identifiedAt DESC, id DESC")
    fun observe(): Flow<List<Discovery>>
    @Query("SELECT * FROM discoveries WHERE id = :id")
    suspend fun get(id: String): Discovery?
    @Query("SELECT COUNT(*) FROM discoveries WHERE photo = :path")
    suspend fun photoReferences(path: String): Int
    @Query("SELECT photo FROM discoveries WHERE photo IS NOT NULL")
    suspend fun photoNames(): List<String>
    @Query("SELECT photo FROM discoveries WHERE inHistory = 1 AND saved = 0 AND photo IS NOT NULL")
    suspend fun removableHistoryPhotos(): List<String>
    @Query("DELETE FROM discoveries WHERE inHistory = 1 AND saved = 0")
    suspend fun deleteUnsavedHistory()
    @Query("UPDATE discoveries SET inHistory = 0 WHERE inHistory = 1 AND saved = 1")
    suspend fun detachSavedHistory()
    @Query("UPDATE discoveries SET pinned = 0, notifyNearby = 0 WHERE id = :id")
    suspend fun clearPin(id: String)
    @Query("UPDATE discoveries SET latitude = :latitude, longitude = :longitude, locationAccuracy = NULL, locationAt = :atMillis, locationSource = 'MANUAL', notifyNearby = 0 WHERE id = :id")
    suspend fun setManualPin(id: String, latitude: Double, longitude: Double, atMillis: Long)
    @Query("UPDATE discoveries SET pinned = 1 WHERE id = :id AND saved = 1 AND latitude IS NOT NULL AND longitude IS NOT NULL")
    suspend fun pin(id: String)
    @Query("UPDATE discoveries SET notifyNearby = :enabled WHERE id = :id")
    suspend fun setNearbyAlert(id: String, enabled: Boolean)
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(item: Discovery): Long
    @Update suspend fun update(item: Discovery)
    @Delete suspend fun delete(item: Discovery)
}

@Database(entities = [Discovery::class], version = 4, exportSchema = false)
internal abstract class DiscoveryDatabase : RoomDatabase() {
    abstract fun discoveries(): DiscoveryDao
}

internal val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE discoveries ADD COLUMN latitude REAL")
        db.execSQL("ALTER TABLE discoveries ADD COLUMN longitude REAL")
        db.execSQL("ALTER TABLE discoveries ADD COLUMN locationAccuracy REAL")
        db.execSQL("ALTER TABLE discoveries ADD COLUMN locationAt INTEGER")
        db.execSQL("ALTER TABLE discoveries ADD COLUMN locationSource TEXT")
        db.execSQL("ALTER TABLE discoveries ADD COLUMN notifyNearby INTEGER NOT NULL DEFAULT 0")
    }
}

internal val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE discoveries ADD COLUMN pinned INTEGER NOT NULL DEFAULT 0")
        db.execSQL("UPDATE discoveries SET pinned = 1 WHERE saved = 1 AND latitude IS NOT NULL AND longitude IS NOT NULL")
        db.execSQL("UPDATE discoveries SET notifyNearby = 0 WHERE pinned = 0")
    }
}

internal val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE discoveries ADD COLUMN savedAt INTEGER")
    }
}

// English placeholder stored on non-curated plants; the UI substitutes a localized label (see Plant.localized).
internal const val FAMILY_UNAVAILABLE = "Family unavailable"

internal fun Discovery.plant(): Plant {
    val matched = matchCuratedSpecies(providerId, scientific)
    val known = plants.firstOrNull { it.scientific == matched }
    return known?.copy(isDemo = origin == "demo", providerId = providerId) ?: Plant(
        name = common ?: scientific, scientific = scientific, family = family ?: FAMILY_UNAVAILABLE,
        habitat = "Habitat information unavailable", description = "Description unavailable for this species.",
        safety = "Safety information unavailable.", risk = Risk.UNKNOWN, pets = "Unavailable", people = "Unavailable",
        precautions = emptyList(), funFact = "No fun fact is available for this species.", emoji = "",
        isDemo = origin == "demo", providerId = providerId
    )
}

internal class PhotoCleanupException : Exception()

internal class DiscoveryRepository(
    context: Context,
    private val database: DiscoveryDatabase = Room.databaseBuilder(context.applicationContext, DiscoveryDatabase::class.java, "discoveries.db").addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4).build(),
    private val directory: File = File(context.applicationContext.filesDir, "discovery_photos")
) {
    companion object {
        // The repository retains only applicationContext, never an Activity.
        @SuppressLint("StaticFieldLeak")
        @Volatile private var instance: DiscoveryRepository? = null
        fun get(context: Context): DiscoveryRepository = instance ?: synchronized(this) {
            instance ?: DiscoveryRepository(context.applicationContext).also { instance = it }
        }
    }
    private val app = context.applicationContext
    private val dao = database.discoveries()
    private val mutex = Mutex()
    val records = dao.observe()

    suspend fun removePin(id: String) = mutex.withLock {
        withContext(Dispatchers.IO) { dao.clearPin(id); NearbyGeofences.remove(app, id) }
    }

    suspend fun pin(id: String) = mutex.withLock {
        withContext(Dispatchers.IO) { dao.pin(id) }
    }

    suspend fun placeManualPin(id: String, latitude: Double, longitude: Double) = mutex.withLock {
        require(latitude.isFinite() && latitude in -90.0..90.0 && longitude.isFinite() && longitude in -180.0..180.0)
        withContext(Dispatchers.IO) { dao.setManualPin(id, latitude, longitude, System.currentTimeMillis()) }
    }

    suspend fun setNearbyAlert(id: String, enabled: Boolean) = mutex.withLock {
        withContext(Dispatchers.IO) {
            val item = dao.get(id) ?: return@withContext
            require(!enabled || (item.saved && item.pinned && item.latitude != null && item.longitude != null))
            if (enabled) NearbyGeofences.register(app, item) else NearbyGeofences.remove(app, id)
            try { dao.setNearbyAlert(id, enabled) } catch (e: Exception) {
                if (enabled) NearbyGeofences.remove(app, id)
                throw e
            }
        }
    }

    suspend fun clearHistory(): Boolean = mutex.withLock {
        withContext(Dispatchers.IO) {
            val candidates = database.withTransaction {
                val photos = dao.removableHistoryPhotos().distinct()
                dao.deleteUnsavedHistory()
                dao.detachSavedHistory()
                photos
            }
            var cleanupFailed = false
            candidates.forEach { name ->
                try {
                    val file = ownedFile(name)
                    if (dao.photoReferences(name) == 0 && file != null && file.exists() && !file.delete()) cleanupFailed = true
                } catch (_: Exception) { cleanupFailed = true }
            }
            cleanupFailed
        }
    }

    suspend fun cleanAbandonedPhotos() = mutex.withLock {
        withContext(Dispatchers.IO) {
            val referenced = dao.photoNames().toSet()
            directory.listFiles()?.forEach { file ->
                if (file.isFile && (file.name.endsWith(".pending") ||
                        (file.name.endsWith(".jpg") && file.name !in referenced)) && !file.delete()) throw PhotoCleanupException()
            }
        }
    }

    // A deterministic filename and primary key make retries idempotent after recreation.
    suspend fun retain(item: Discovery, source: String?): Discovery = mutex.withLock {
        withContext(Dispatchers.IO) {
            dao.get(item.id)?.let { return@withContext it }
            var owned: File? = null
            try {
                if (source != null) {
                    require(directory.exists() || directory.mkdirs()) { "Cannot create photo directory" }
                    val target = File(directory, "${item.id}.jpg")
                    val tmp = File(directory, "${item.id}.pending")
                    val input = File(source)
                    require(input.isFile && input.length() > 0) { "Photo unavailable" }
                    input.inputStream().use { from -> tmp.outputStream().use { to -> from.copyTo(to); to.fd.sync() } }
                    require(decodePhoto(app, Uri.fromFile(tmp)) != null) { "Photo unreadable" }
                    require(tmp.renameTo(target)) { "Cannot store photo" }
                    owned = target
                }
                val retained = item.copy(photo = owned?.name)
                if (dao.insert(retained) == -1L) dao.get(item.id) ?: error("Discovery could not be saved")
                else retained
            } catch (e: Exception) {
                owned?.let { file ->
                    val mayBeReferenced = try { dao.photoReferences(file.name) > 0 } catch (_: Exception) { true }
                    if (!mayBeReferenced) file.delete()
                }
                File(directory, "${item.id}.pending").delete()
                throw e
            }
        }
    }

    suspend fun setSaved(item: Discovery, save: Boolean, source: String?): Discovery? = mutex.withLock {
        withContext(Dispatchers.IO) {
            val existing = dao.get(item.id)
            if (existing != null) {
                if (!save) NearbyGeofences.remove(app, existing.id)
                if (!save && !existing.inHistory) {
                    dao.delete(existing)
                    existing.photo?.let { filename ->
                        if (dao.photoReferences(filename) == 0) {
                            val file = ownedFile(filename)
                            if (file != null && file.exists() && !file.delete()) throw PhotoCleanupException()
                        }
                    }
                    null
                } else existing.copy(saved = save, savedAt = if (!save) null else if (existing.saved) existing.savedAt else System.currentTimeMillis(), pinned = if (save) existing.pinned else false, notifyNearby = if (save) existing.notifyNearby else false).also { dao.update(it) }
            } else null
        }
    } ?: if (save) retain(item.copy(saved = true, savedAt = System.currentTimeMillis()), source) else null

    fun ownedFile(name: String): File? {
        if (name != File(name).name || !name.endsWith(".jpg")) return null
        return File(directory, name)
    }
}
