package com.example.ecoeye.data

import kotlin.math.*

internal data class LocationFix(val latitude: Double, val longitude: Double, val accuracyMeters: Float, val atMillis: Long) : java.io.Serializable
internal data class AlertPin(val id: String, val fix: LocationFix, val manual: Boolean, val reviewedToxic: Boolean, val enabled: Boolean)

private fun LocationFix.valid(): Boolean = latitude.isFinite() && latitude in -90.0..90.0 &&
    longitude.isFinite() && longitude in -180.0..180.0 && accuracyMeters.isFinite() && accuracyMeters in 0f..10f && atMillis > 0

internal fun AlertPin.eligible(): Boolean = !manual && reviewedToxic && fix.valid()

// Explicitly reviewed toxicity or poisonous-contact evidence for these exact species; see CONTENT_SOURCES.md.
private val reviewedToxicSpecies = setOf("Parthenocissus quinquefolia", "Toxicodendron radicans", "Acer negundo", "Convallaria majalis", "Solanum dulcamara")

// Demo identifications are illustrative and must never trigger real-world alerts.
internal fun Discovery.alertPin(): AlertPin? {
    val lat = latitude ?: return null
    val lon = longitude ?: return null
    val accuracy = locationAccuracy ?: return null
    val time = locationAt ?: return null
    val matched = matchCuratedSpecies(providerId, scientific)
    val reviewed = plants.firstOrNull { it.scientific == matched }
    return AlertPin(
        id, LocationFix(lat, lon, accuracy, time), locationSource != "CAMERA",
        origin != "demo" && reviewed != null && reviewed.scientific in reviewedToxicSpecies && reviewed.safetySources.isNotEmpty(),
        notifyNearby
    )
}

private fun distanceMeters(a: LocationFix, b: LocationFix): Double {
    val lat1 = Math.toRadians(a.latitude)
    val lat2 = Math.toRadians(b.latitude)
    val dLat = lat2 - lat1
    val dLon = Math.toRadians(b.longitude - a.longitude)
    val h = sin(dLat / 2).pow(2) + cos(lat1) * cos(lat2) * sin(dLon / 2).pow(2)
    return 2 * 6371000.0 * asin(sqrt(h.coerceIn(0.0, 1.0)))
}

internal class ApproachTracker {
    private val inside = mutableSetOf<String>()
    fun reset() = inside.clear()

    fun update(pins: List<AlertPin>, current: LocationFix, nowMillis: Long): List<String> {
        val active = pins.filter { it.enabled && it.eligible() }
        inside.retainAll(active.map { it.id }.toSet())
        if (!current.valid() || nowMillis - current.atMillis !in 0..120_000) return emptyList()
        val alerts = mutableListOf<String>()
        active.forEach { pin ->
            val distance = distanceMeters(pin.fix, current)
            val uncertainty = pin.fix.accuracyMeters + current.accuracyMeters
            if (pin.id in inside) {
                if (distance - uncertainty > 30.0) inside.remove(pin.id)
            } else if (distance + uncertainty <= 20.0) {
                inside.add(pin.id)
                alerts.add(pin.id)
            }
        }
        return alerts
    }
}
