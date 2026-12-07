package com.example.ecoeye.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SpeciesMatchingTest {
    @Test fun exactCanonicalNamesAndKnownIdsMatch() {
        assertEquals("Parthenocissus quinquefolia", matchCuratedSpecies("3039194", "Parthenocissus quinquefolia"))
        assertEquals("Toxicodendron radicans", matchCuratedSpecies("3190628", "  TOXICODENDRON  RADICANS "))
        assertEquals("Acer negundo", matchCuratedSpecies("3189866", "Acer negundo"))
        assertEquals("Convallaria majalis", matchCuratedSpecies("7459480", "Convallaria majalis"))
        assertEquals("Solanum dulcamara", matchCuratedSpecies("2932737", "Solanum dulcamara"))
    }

    @Test fun explicitSynonymsMatchOnlyTheirSpecies() {
        assertEquals("Toxicodendron radicans", matchCuratedSpecies(null, "Rhus radicans"))
        assertEquals("Toxicodendron radicans", matchCuratedSpecies("6427274", "Rhus radicans"))
        assertEquals("Acer negundo", matchCuratedSpecies(null, "Negundo aceroides"))
        assertEquals("Acer negundo", matchCuratedSpecies("6359242", "Negundo aceroides"))
    }

    @Test fun missingNamesAndFallbackIdentifiersAreHandled() {
        assertEquals("Acer negundo", matchCuratedSpecies("3189866", null))
        assertEquals("Acer negundo", matchCuratedSpecies("Acer negundo", "acer negundo"))
        assertNull(matchCuratedSpecies(null, null))
        assertNull(matchCuratedSpecies("", ""))
    }

    @Test fun unrelatedAmbiguousAndConflictingSpeciesNeverMatch() {
        assertNull(matchCuratedSpecies(null, "Virginia Creeper"))
        assertNull(matchCuratedSpecies(null, "Convallaria pseudomajalis"))
        assertNull(matchCuratedSpecies(null, "Solanum nigrum"))
        assertNull(matchCuratedSpecies("2932737", "Solanum nigrum"))
        assertNull(matchCuratedSpecies(null, "Toxicodendron pubescens"))
        assertNull(matchCuratedSpecies("99999999", "Acer negundo"))
        assertNull(matchCuratedSpecies("3189866", "Toxicodendron radicans"))
        assertNull(matchCuratedSpecies("other-provider-id", "Acer negundo"))
    }
}
