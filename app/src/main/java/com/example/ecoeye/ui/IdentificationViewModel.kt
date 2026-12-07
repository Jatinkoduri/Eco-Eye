package com.example.ecoeye.ui

import android.content.Context
import android.net.Uri
import android.graphics.Bitmap
import androidx.annotation.StringRes
import com.example.ecoeye.R
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ecoeye.data.model.Plant
import com.example.ecoeye.ui.components.decodePhoto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.coroutineContext

data class Candidate(val id: String, val scientific: String, val common: String?, val family: String?, val score: Double?)

internal sealed interface IdentificationState {
    data object Idle : IdentificationState
    data object Loading : IdentificationState
    data class Results(val candidates: List<Candidate>, val demo: Boolean) : IdentificationState
    data class Error(@StringRes val message: Int) : IdentificationState
}

// The local proxy (backend/main.py) returns English `error` text; map it to localized messages,
// falling back on the HTTP status so no raw English reaches the UI.
private val backendErrors = mapOf(
    "This development service only accepts local connections." to R.string.error_service_local_only,
    "Identification service is not configured." to R.string.error_service_not_configured,
    "Upload one JPEG or PNG image." to R.string.error_image_invalid,
    "Upload exactly one image." to R.string.error_image_invalid,
    "Image exceeds the 10 MB limit." to R.string.error_photo_too_large,
    "Only JPEG and PNG images are supported." to R.string.error_choose_jpeg_png,
    "Image type does not match its content." to R.string.error_image_invalid,
    "The image is invalid or cannot be read." to R.string.error_image_invalid,
    "Identification service authentication failed." to R.string.error_service_auth,
    "Identification quota exhausted. Try again later." to R.string.error_quota,
    "Identification service is unavailable. Try again." to R.string.error_service_unavailable,
    "Identification timed out. Try again." to R.string.error_timeout
)

@StringRes
internal fun backendErrorMessage(status: Int, message: String?): Int =
    backendErrors[message?.trim()] ?: when (status) {
        400 -> R.string.error_image_invalid
        413 -> R.string.error_photo_too_large
        415 -> R.string.error_choose_jpeg_png
        429 -> R.string.error_quota
        503 -> R.string.error_service_not_configured
        504 -> R.string.error_timeout
        else -> R.string.error_identification_failed
    }

private class PhotoTooLargeException : IOException()

// Re-encode pixels, not metadata: GPS and embedded XMP never leave the device.
internal fun sanitizedPhoto(context: Context, uri: Uri, mime: String): ByteArray {
    val bitmap = decodePhoto(context, uri, maxDimension = 2048) ?: throw IOException("Photo unavailable")
    return try {
        val output = ByteArrayOutputStream()
        val format = if (mime == "image/png") Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
        if (!bitmap.compress(format, 95, output)) throw IOException("Photo encoding failed")
        output.toByteArray().also { if (it.size > 10 * 1024 * 1024) throw PhotoTooLargeException() }
    } finally { bitmap.recycle() }
}

internal fun parseCandidates(json: String): List<Candidate> {
    val list = JSONObject(json).getJSONArray("candidates")
    return (0 until minOf(list.length(), 3)).map { i ->
        val item = list.getJSONObject(i)
        val score = item.getDouble("score")
        require(score in 0.0..1.0)
        val scientific = item.getString("scientific_name").trim()
        require(scientific.isNotEmpty())
        Candidate(item.getString("id"), scientific,
            item.optString("common_name").takeUnless { it.isBlank() || it == "null" },
            item.optString("family").takeUnless { it.isBlank() || it == "null" }, score)
    }
}

internal class IdentificationViewModel : ViewModel() {
    var state by mutableStateOf<IdentificationState>(IdentificationState.Idle)
        private set
    private var job: Job? = null
    private var generation = 0

    fun cancel() {
        generation++
        job?.cancel()
        job = null
        state = IdentificationState.Idle
    }

    fun demo(plants: List<Plant>) {
        cancel()
        state = IdentificationState.Results(plants.take(3).map {
            Candidate(it.scientific, it.scientific, it.name, it.family, null)
        }, true)
    }

    fun start(context: Context, uri: Uri?, baseUrl: String) {
        if (state is IdentificationState.Loading) return
        cancel()
        if (uri == null) {
            state = IdentificationState.Error(R.string.error_reviewed_photo_missing)
            return
        }
        if (baseUrl.isBlank()) {
            state = IdentificationState.Error(R.string.error_service_not_configured)
            return
        }
        val requestGeneration = generation
        state = IdentificationState.Loading
        job = viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { upload(context.applicationContext, uri, baseUrl) }
            if (generation == requestGeneration) state = result
        }
    }
}

private suspend fun upload(context: Context, uri: Uri, baseUrl: String): IdentificationState {
    var connection: HttpURLConnection? = null
    return try {
        val signature = ByteArray(8)
        context.contentResolver.openInputStream(uri)?.use { java.io.DataInputStream(it).readFully(signature) }
            ?: return IdentificationState.Error(R.string.error_photo_unreadable)
        val mime = when {
            signature.size >= 3 && signature[0] == 0xff.toByte() && signature[1] == 0xd8.toByte() && signature[2] == 0xff.toByte() -> "image/jpeg"
            signature.contentEquals(byteArrayOf(0x89.toByte(), 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a)) -> "image/png"
            else -> return IdentificationState.Error(R.string.error_choose_jpeg_png)
        }
        context.contentResolver.openInputStream(uri)?.use { source ->
            val buffer = ByteArray(32768)
            var total = 0L
            while (true) {
                coroutineContext.ensureActive()
                val count = source.read(buffer)
                if (count < 0) break
                total += count
                if (total > 10 * 1024 * 1024) throw PhotoTooLargeException()
            }
        } ?: throw IOException("Photo unavailable")
        val image = sanitizedPhoto(context, uri, mime)
        coroutineContext.ensureActive()
        val boundary = "EcoEyeBoundary${System.nanoTime()}"
        connection = (URL("${baseUrl.trimEnd('/')}/identify").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 10000
            readTimeout = 40000
            doOutput = true
            setChunkedStreamingMode(32768)
            setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
        }
        connection.outputStream.use { out ->
            out.write("--$boundary\r\nContent-Disposition: form-data; name=\"image\"; filename=\"photo\"\r\nContent-Type: $mime\r\n\r\n".toByteArray())
            out.write(image)
            out.write("\r\n--$boundary--\r\n".toByteArray())
        }
        val status = connection.responseCode
        val body = (if (status in 200..299) connection.inputStream else connection.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
        coroutineContext.ensureActive()
        if (status in 200..299) IdentificationState.Results(parseCandidates(body), false)
        else IdentificationState.Error(backendErrorMessage(status, try { JSONObject(body).optString("error") } catch (_: Exception) { null }))
    } catch (cancel: kotlinx.coroutines.CancellationException) {
        throw cancel
    } catch (_: PhotoTooLargeException) {
        IdentificationState.Error(R.string.error_photo_too_large)
    } catch (_: IOException) {
        IdentificationState.Error(R.string.error_connection)
    } catch (_: Exception) {
        IdentificationState.Error(R.string.error_results_unreadable)
    } finally {
        connection?.disconnect()
    }
}
