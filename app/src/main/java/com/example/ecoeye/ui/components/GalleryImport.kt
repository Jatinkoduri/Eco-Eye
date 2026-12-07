package com.example.ecoeye.ui.components

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.coroutineContext

internal suspend fun importGalleryPhoto(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
    var destination: File? = null
    var complete = false
    try {
        val directory = File(context.cacheDir, "imports")
        if (!directory.exists() && !directory.mkdirs()) error("Cannot create import directory")
        destination = File.createTempFile("import_", ".image", directory)
        val input = context.contentResolver.openInputStream(uri) ?: error("Cannot open photo")
        input.use { source ->
            destination.outputStream().use { target ->
                val buffer = ByteArray(32 * 1024)
                while (true) {
                    coroutineContext.ensureActive()
                    val count = source.read(buffer)
                    if (count < 0) break
                    target.write(buffer, 0, count)
                }
            }
        }
        coroutineContext.ensureActive()
        if (destination.length() == 0L || decodePhoto(context, Uri.fromFile(destination)) == null) {
            error("Unsupported or unreadable image")
        }
        coroutineContext.ensureActive()
        complete = true
        destination.absolutePath
    } catch (cancel: kotlinx.coroutines.CancellationException) {
        throw cancel
    } catch (_: Exception) {
        null
    } finally {
        if (!complete) destination?.delete()
    }
}
