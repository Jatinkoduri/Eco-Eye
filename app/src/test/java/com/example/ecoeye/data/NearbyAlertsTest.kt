package com.example.ecoeye.data

import org.junit.Assert.*
import org.junit.Test

class NearbyAlertsTest {
    private val now = 1_000_000L
    private fun fix(northMeters: Double, accuracy: Float = 2f, time: Long = now) =
        LocationFix(northMeters / 111195.0, 0.0, accuracy, time)
    private fun pin() = AlertPin("one", fix(0.0), manual = false, reviewedToxic = true, enabled = true)

    @Test fun alertsOnceAndRearmsOnlyAfterClearExit() {
        val tracker = ApproachTracker()
        assertEquals(listOf("one"), tracker.update(listOf(pin()), fix(10.0), now))
        assertTrue(tracker.update(listOf(pin()), fix(21.0), now).isEmpty())
        assertTrue(tracker.update(listOf(pin()), fix(10.0), now).isEmpty())
        assertTrue(tracker.update(listOf(pin()), fix(35.0), now).isEmpty())
        assertEquals(listOf("one"), tracker.update(listOf(pin()), fix(10.0), now))
    }

    @Test fun uncertaintyStalenessAndEligibilityFailClosed() {
        val tracker = ApproachTracker()
        assertTrue(tracker.update(listOf(pin()), fix(17.0), now).isEmpty())
        assertTrue(tracker.update(listOf(pin()), fix(0.0, 11f), now).isEmpty())
        assertTrue(tracker.update(listOf(pin()), fix(0.0, time = now - 120_001), now).isEmpty())
        assertTrue(tracker.update(listOf(pin().copy(manual = true)), fix(0.0), now).isEmpty())
        assertTrue(tracker.update(listOf(pin().copy(reviewedToxic = false)), fix(0.0), now).isEmpty())
        assertTrue(tracker.update(listOf(pin().copy(enabled = false)), fix(0.0), now).isEmpty())
    }

    @Test fun removalAndDisablingClearApproachState() {
        val tracker = ApproachTracker()
        assertEquals(listOf("one"), tracker.update(listOf(pin()), fix(0.0), now))
        assertTrue(tracker.update(emptyList(), fix(0.0), now).isEmpty())
        assertEquals(listOf("one"), tracker.update(listOf(pin()), fix(0.0), now))
        assertTrue(tracker.update(listOf(pin().copy(enabled = false)), fix(0.0), now).isEmpty())
        assertEquals(listOf("one"), tracker.update(listOf(pin()), fix(0.0), now))
    }

    @Test fun onlyRealExactReviewedSpeciesWithCameraLocationAreEligible() {
        val item = Discovery("one", now, "live", "Pl@ntNet", "2932737", "Solanum dulcamara",
            "Nightshade", null, null, null, true, false, 0.0, 0.0, 2f, now, "CAMERA")
        assertTrue(item.alertPin()!!.eligible())
        assertFalse(item.copy(origin = "demo").alertPin()!!.eligible())
        assertFalse(item.copy(locationSource = "MANUAL").alertPin()!!.eligible())
        assertFalse(item.copy(scientific = "Solanum nigrum").alertPin()!!.eligible())
        assertFalse(item.copy(providerId = "unknown").alertPin()!!.eligible())
        assertNull(item.copy(locationAccuracy = null).alertPin())
        assertTrue(item.copy(providerId = "3039194", scientific = "Parthenocissus quinquefolia").alertPin()!!.eligible())
    }
}
