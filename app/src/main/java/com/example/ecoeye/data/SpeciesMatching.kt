package com.example.ecoeye.data

import java.util.Locale

// GBIF backbone keys and explicitly reviewed synonyms only; never match common names.
private val identities = listOf(
    SpeciesIdentity("Parthenocissus quinquefolia", setOf("3039194"), setOf("parthenocissus quinquefolia")),
    SpeciesIdentity("Toxicodendron radicans", setOf("3190628", "6427274"), setOf("toxicodendron radicans", "rhus radicans")),
    SpeciesIdentity("Acer negundo", setOf("3189866", "6359242"), setOf("acer negundo", "negundo aceroides")),
    SpeciesIdentity("Convallaria majalis", setOf("7459480"), setOf("convallaria majalis")),
    SpeciesIdentity("Solanum dulcamara", setOf("2932737"), setOf("solanum dulcamara"))
)

private data class SpeciesIdentity(val canonical: String, val gbifIds: Set<String>, val names: Set<String>)

private fun normalizeName(value: String?): String =
    value.orEmpty().trim().replace(Regex("\\s+"), " ").lowercase(Locale.ROOT)

internal fun matchCuratedSpecies(providerId: String?, scientificName: String?): String? {
    val name = normalizeName(scientificName)
    val id = providerId?.trim().orEmpty()
    val byName = identities.firstOrNull { name in it.names }
    if (id.isEmpty()) return byName?.canonical
    if (id.all { it.isDigit() }) {
        val byId = identities.firstOrNull { id in it.gbifIds } ?: return null
        return byId.canonical.takeIf { name.isEmpty() || byName == byId }
    }
    // The proxy uses the scientific name itself when no GBIF identifier is available.
    return byName?.canonical?.takeIf { normalizeName(id) == name }
}
