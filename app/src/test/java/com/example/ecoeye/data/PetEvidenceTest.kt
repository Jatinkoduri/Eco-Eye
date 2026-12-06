package com.example.ecoeye.data

import org.junit.Assert.*
import org.junit.Test

class PetEvidenceTest {
    @Test fun allCuratedPetCombinationsHaveIndependentStatuses() {
        val expected = mapOf(
            "Parthenocissus quinquefolia" to listOf(PetEvidenceStatus.UNKNOWN, PetEvidenceStatus.UNKNOWN, PetEvidenceStatus.UNKNOWN),
            "Toxicodendron radicans" to listOf(PetEvidenceStatus.CONTACT_CAUTION, PetEvidenceStatus.CONTACT_CAUTION, PetEvidenceStatus.UNKNOWN),
            "Acer negundo" to listOf(PetEvidenceStatus.UNKNOWN, PetEvidenceStatus.UNKNOWN, PetEvidenceStatus.UNKNOWN),
            "Convallaria majalis" to listOf(PetEvidenceStatus.INGESTION_TOXIC, PetEvidenceStatus.INGESTION_TOXIC, PetEvidenceStatus.UNKNOWN)
        )
        expected.forEach { (plant, statuses) ->
            PetType.entries.zip(statuses).forEach { (pet, status) ->
                val result = petEvidence(null, plant, pet)
                assertEquals("$plant / $pet", status, result.status)
                if (status == PetEvidenceStatus.UNKNOWN) assertNull(result.source)
                else { assertNotNull(result.source); assertEquals("2026-12-06", result.source!!.reviewedOn) }
            }
        }
    }
    @Test fun eachPetUsesItsOwnEvidence() {
        assertEquals(PetEvidenceStatus.CONTACT_CAUTION, petEvidence(null, "Toxicodendron radicans", PetType.DOG).status)
        assertEquals(PetEvidenceStatus.CONTACT_CAUTION, petEvidence(null, "Toxicodendron radicans", PetType.CAT).status)
        assertEquals(PetEvidenceStatus.UNKNOWN, petEvidence(null, "Toxicodendron radicans", PetType.RABBIT).status)
        assertEquals(PetEvidenceStatus.UNKNOWN, petEvidence(null, "Convallaria majalis", PetType.RABBIT).status)
        assertEquals(PetEvidenceStatus.INGESTION_TOXIC, petEvidence(null, "Convallaria majalis", PetType.CAT).status)
    }

    @Test fun missingAndConflictingEvidenceRemainsUnknown() {
        for (pet in PetType.entries) {
            assertEquals(PetEvidenceStatus.UNKNOWN, petEvidence(null, "Acer negundo", pet).status)
            assertEquals(PetEvidenceStatus.UNKNOWN, petEvidence(null, "Parthenocissus quinquefolia", pet).status)
            assertEquals(PetEvidenceStatus.UNKNOWN, petEvidence(null, "Solanum dulcamara", pet).status)
            assertEquals(PetEvidenceStatus.UNKNOWN, petEvidence(null, "Convallaria pseudomajalis", pet).status)
            assertEquals(PetEvidenceStatus.UNKNOWN, petEvidence("3189866", "Convallaria majalis", pet).status)
        }
    }
}
