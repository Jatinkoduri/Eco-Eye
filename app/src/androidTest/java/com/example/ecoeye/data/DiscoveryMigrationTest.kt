package com.example.ecoeye.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class DiscoveryMigrationTest {
    @Test fun versionOneRecordsSurviveWithoutLocation() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "migration-${UUID.randomUUID()}.db"
        try {
            context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null).use { db ->
                db.execSQL("CREATE TABLE discoveries (id TEXT NOT NULL PRIMARY KEY, identifiedAt INTEGER NOT NULL, origin TEXT NOT NULL, provider TEXT, providerId TEXT, scientific TEXT NOT NULL, common TEXT, family TEXT, score REAL, photo TEXT, inHistory INTEGER NOT NULL, saved INTEGER NOT NULL)")
                db.execSQL("INSERT INTO discoveries (id, identifiedAt, origin, scientific, inHistory, saved) VALUES ('old', 42, 'demo', 'Acer negundo', 1, 1)")
                db.version = 1
            }
            val migrated = Room.databaseBuilder(context, DiscoveryDatabase::class.java, name).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4).build()
            try {
                val record = migrated.discoveries().get("old")!!
                assertEquals("Acer negundo", record.scientific)
                assertTrue(record.saved)
                assertTrue(record.inHistory)
                assertNull(record.latitude)
                assertNull(record.longitude)
                assertFalse(record.notifyNearby)
                assertFalse(record.pinned)
            } finally { migrated.close() }
        } finally { context.deleteDatabase(name) }
    }
    @Test fun versionTwoLocatedSavedPlantSurvivesMigration() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "migration-${UUID.randomUUID()}.db"
        try {
            context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null).use { db ->
                db.execSQL("CREATE TABLE discoveries (id TEXT NOT NULL PRIMARY KEY, identifiedAt INTEGER NOT NULL, origin TEXT NOT NULL, provider TEXT, providerId TEXT, scientific TEXT NOT NULL, common TEXT, family TEXT, score REAL, photo TEXT, inHistory INTEGER NOT NULL, saved INTEGER NOT NULL, latitude REAL, longitude REAL, locationAccuracy REAL, locationAt INTEGER, locationSource TEXT, notifyNearby INTEGER NOT NULL DEFAULT 0)")
                db.execSQL("INSERT INTO discoveries (id, identifiedAt, origin, scientific, inHistory, saved, latitude, longitude) VALUES ('old', 42, 'live', 'Oak', 1, 1, 39.1, -75.2)")
                db.version = 2
            }
            val migrated = Room.databaseBuilder(context, DiscoveryDatabase::class.java, name).addMigrations(MIGRATION_2_3, MIGRATION_3_4).build()
            try {
                val record = migrated.discoveries().get("old")!!
                assertTrue(record.inHistory); assertTrue(record.saved); assertTrue(record.pinned)
                assertEquals(39.1, record.latitude!!, 0.0); assertEquals(-75.2, record.longitude!!, 0.0)
            } finally { migrated.close() }
        } finally { context.deleteDatabase(name) }
    }

}
