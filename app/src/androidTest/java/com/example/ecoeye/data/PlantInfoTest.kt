package com.example.ecoeye.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.net.InetAddress
import java.net.ServerSocket

@RunWith(AndroidJUnit4::class)
class PlantInfoTest {
    private fun lookup(body: String, status: Int = 200): PlantInfoState = runBlocking {
        ServerSocket(0, 1, InetAddress.getByName("127.0.0.1")).use { server ->
            server.soTimeout = 10000
            val responder = async(Dispatchers.IO) {
                server.accept().use { socket ->
                    val reader = socket.getInputStream().bufferedReader()
                    while (!reader.readLine().isNullOrEmpty()) { }
                    val bytes = body.toByteArray(Charsets.UTF_8)
                    socket.getOutputStream().apply {
                        write("HTTP/1.1 $status Test\r\nContent-Type: application/json\r\nContent-Length: ${bytes.size}\r\nConnection: close\r\n\r\n".toByteArray())
                        write(bytes)
                        flush()
                    }
                }
            }
            val result = loadPlantInfo("http://127.0.0.1:${server.localPort}", "Solanum dulcamara")
            responder.await()
            result
        }
    }

    @Test fun displaysOnlyMatchingProviderSpecies() {
        val exact = """{"plant":{"scientific_name":"Solanum dulcamara","description":"A vine","source_url":"https://perenual.com/plant-species-database-search-finder/species/1"}}"""
        assertTrue(lookup(exact) is PlantInfoState.Found)
        assertEquals(PlantInfoState.Unavailable, lookup(exact.replace("Solanum dulcamara", "Solanum nigrum")))
        assertEquals(PlantInfoState.Unavailable, lookup("""{"plant":null}"""))
        assertEquals(PlantInfoState.Quota, lookup("{}", 429))
    }
}
