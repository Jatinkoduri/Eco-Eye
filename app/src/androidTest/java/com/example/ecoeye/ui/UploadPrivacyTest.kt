package com.example.ecoeye.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayInputStream
import java.io.File
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class UploadPrivacyTest {
    @Test fun uploadRemovesGpsAndKeepsPhotoOrientation() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val file = File(context.cacheDir, "upload-${UUID.randomUUID()}.jpg")
        try {
            val bitmap = Bitmap.createBitmap(8, 4, Bitmap.Config.ARGB_8888)
            file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) }
            bitmap.recycle()
            ExifInterface(file).apply {
                setLatLong(42.0, -71.0)
                setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_ROTATE_90.toString())
                saveAttributes()
            }
            assertNotNull(ExifInterface(file).latLong)
            val result = sanitizedPhoto(context, Uri.fromFile(file), "image/jpeg")
            assertNull(ExifInterface(ByteArrayInputStream(result)).latLong)
            val decoded = BitmapFactory.decodeByteArray(result, 0, result.size)
            assertEquals(4, decoded.width)
            assertEquals(8, decoded.height)
            decoded.recycle()
            assertNotNull(ExifInterface(file).latLong)
        } finally { file.delete() }
    }
}
