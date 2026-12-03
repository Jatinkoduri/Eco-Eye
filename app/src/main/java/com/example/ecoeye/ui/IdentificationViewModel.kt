package com.example.ecoeye.ui

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ecoeye.data.model.Plant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.coroutineContext

data class Candidate(val id: String, val scientific: String, val common: String?, val family: String?, val score: Double?)

internal sealed interface IdentificationState {
    data object Idle : IdentificationState
    data object Loading : IdentificationState
    data class Results(val candidates: List<Candidate>, val demo: Boolean) : IdentificationState
    data class Error(val message: String) : IdentificationState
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
            state = IdentificationState.Error("The reviewed photo is no longer available. Choose another photo.")
            return
        }
        if (baseUrl.isBlank()) {
            state = IdentificationState.Error("Identification service is not configured.")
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
            ?: return IdentificationState.Error("The photo cannot be read. Choose another photo.")
        val mime = when {
            signature.size >= 3 && signature[0] == 0xff.toByte() && signature[1] == 0xd8.toByte() && signature[2] == 0xff.toByte() -> "image/jpeg"
            signature.contentEquals(byteArrayOf(0x89.toByte(), 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a)) -> "image/png"
            else -> return IdentificationState.Error("Choose a JPEG or PNG image for identification.")
        }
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
            val input = context.contentResolver.openInputStream(uri) ?: throw IOException("Photo unavailable")
            input.use { source ->
                val buffer = ByteArray(32768)
                var total = 0L
                while (true) {
                    coroutineContext.ensureActive()
                    val count = source.read(buffer)
                    if (count < 0) break
                    total += count
                    if (total > 10 * 1024 * 1024) throw IOException("Photo exceeds the 10 MB limit.")
                    out.write(buffer, 0, count)
                }
            }
            out.write("\r\n--$boundary--\r\n".toByteArray())
        }
        val status = connection.responseCode
        val body = (if (status in 200..299) connection.inputStream else connection.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
        coroutineContext.ensureActive()
        if (status in 200..299) IdentificationState.Results(parseCandidates(body), false)
        else IdentificationState.Error(try { JSONObject(body).optString("error").ifBlank { "Identification failed. Try again." } } catch (_: Exception) { "Identification failed. Try again." })
    } catch (cancel: kotlinx.coroutines.CancellationException) {
        throw cancel
    } catch (e: IOException) {
        IdentificationState.Error(if (e.message == "Photo exceeds the 10 MB limit.") e.message!! else "Could not reach the identification service. Check the connection and try again.")
    } catch (_: Exception) {
        IdentificationState.Error("Could not read identification results. Try again.")
    } finally {
        connection?.disconnect()
    }
}
