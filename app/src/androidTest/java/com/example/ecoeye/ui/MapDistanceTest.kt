package com.example.ecoeye.ui.screens

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.ecoeye.data.Discovery
import com.example.ecoeye.data.LocationFix
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MapDistanceTest {
    @Test fun nearestPinSortsAheadOfFartherPin() {
        val fix = LocationFix(37.5, -122.1, 10f, 0L)
        val far = Discovery("far", 2, "demo", null, null, "Acer negundo", "Far", null, null, null, false, true, latitude = 37.42, longitude = -122.08, pinned = true)
        val near = far.copy(id = "near", common = "Near", latitude = 37.5, longitude = -122.1)
        assertTrue(distanceMeters(fix, near) < 1f)
        assertTrue(distanceMeters(fix, far) > 8000f)
        assertEquals(listOf("near", "far"), listOf(far, near).sortedBy { distanceMeters(fix, it) }.map { it.id })
    }
}
