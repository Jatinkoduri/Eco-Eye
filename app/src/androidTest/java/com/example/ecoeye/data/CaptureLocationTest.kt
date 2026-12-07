package com.example.ecoeye.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertEquals
import android.graphics.Bitmap
import java.io.File
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CaptureLocationTest {
    @Test fun photoLocationReflectsWrittenGpsMetadata() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val file = File.createTempFile("gps-test", ".jpg", context.cacheDir)
        try {
            Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888).also { bitmap ->
                file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) }
                bitmap.recycle()
            }
            assertNull(photoLocation(file))
            writePhotoLocation(file, LocationFix(37.42, -122.08, 10f, System.currentTimeMillis()))
            val saved = photoLocation(file)
            assertNotNull(saved)
            assertEquals(37.42, saved!!.latitude, 0.0001)
            assertEquals(-122.08, saved.longitude, 0.0001)
        } finally { file.delete() }
    }
    @Test fun deniedLocationDoesNotPreventContinuing() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assumeTrue(ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED)
        assumeTrue(ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED)
        assertNull(captureLocation(context))
    }
}
