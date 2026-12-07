package com.example.ecoeye.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

internal sealed interface PlantInfoState {
    data object Loading : PlantInfoState
    data object Unavailable : PlantInfoState
    data object Quota : PlantInfoState
    data class Found(val description: String?, val family: String?, val type: String?, val cycle: String?, val source: String) : PlantInfoState
}

internal suspend fun loadPlantInfo(base: String, scientific: String): PlantInfoState = withContext(Dispatchers.IO) {
    if (base.isBlank()) return@withContext PlantInfoState.Unavailable
    var connection: HttpURLConnection? = null
    try {
        val query = URLEncoder.encode(scientific, "UTF-8")
        connection = (URL("${base.trimEnd('/')}/plant-info?scientific_name=$query").openConnection() as HttpURLConnection).apply {
            connectTimeout = 10000
            readTimeout = 30000
        }
        val status = connection.responseCode
        if (status == 429) return@withContext PlantInfoState.Quota
        if (status !in 200..299) return@withContext PlantInfoState.Unavailable
        val body = connection.inputStream.bufferedReader().use { it.readText() }
        val json = JSONObject(body).optJSONObject("plant") ?: return@withContext PlantInfoState.Unavailable
        if (!json.optString("scientific_name").equals(scientific.trim(), ignoreCase = true)) return@withContext PlantInfoState.Unavailable
        val source = json.optString("source_url")
        if (!source.matches(Regex("https://perenual\\.com/plant-species-database-search-finder/species/[0-9]+"))) return@withContext PlantInfoState.Unavailable
        fun field(name: String) = json.optString(name).takeUnless { it.isBlank() || it == "null" }
        PlantInfoState.Found(field("description"), field("family"), field("type"), field("cycle"), source)
    } catch (cancel: CancellationException) {
        throw cancel
    } catch (_: Exception) {
        PlantInfoState.Unavailable
    } finally { connection?.disconnect() }
}
