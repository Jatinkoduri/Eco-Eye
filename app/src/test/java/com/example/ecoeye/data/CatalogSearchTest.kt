package com.example.ecoeye.data

import com.example.ecoeye.data.model.Risk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogSearchTest {
    @Test fun normalizesCommonAndScientificNames() {
        assertEquals("Poison Ivy", searchCatalog(plants, "  pOiSoN iVy  ", "All").single().name)
        assertEquals("Box Elder", searchCatalog(plants, "  ACER NEGuNDO ", "All").single().name)
        assertTrue(searchCatalog(plants, "unrelated", "All").isEmpty())
        assertTrue(searchCatalog(emptyList(), "", "All").isEmpty())
    }
    @Test fun localizedNamesMatchWhileResultsAndFilterKeysStayCanonical() {
        val spanish = mapOf("Toxicodendron radicans" to "Hiedra venenosa")
        val result = searchCatalog(plants, "hiedra", "Hazardous") { spanish[it.scientific] }.single()
        assertEquals("Poison Ivy", result.name)
        assertEquals("Poison Ivy", searchCatalog(plants, "poison ivy", "All") { spanish[it.scientific] }.single().name)
        assertTrue(searchCatalog(plants, "hiedra", "Caution") { spanish[it.scientific] }.isEmpty())
    }
    @Test fun queryAndRiskFiltersCombineWithoutClassifyingUnknownAsSafe() {
        assertEquals("Poison Ivy", searchCatalog(plants, "toxicodendron", "Hazardous").single().name)
        assertTrue(searchCatalog(plants, "toxicodendron", "Caution").isEmpty())
        val unknown = plants.first().copy(risk = Risk.UNKNOWN)
        assertTrue(searchCatalog(listOf(unknown), "", "Caution").isEmpty())
        assertTrue(searchCatalog(listOf(unknown), "", "Hazardous").isEmpty())
        assertEquals(unknown, searchCatalog(listOf(unknown), "", "All").single())
    }
}
