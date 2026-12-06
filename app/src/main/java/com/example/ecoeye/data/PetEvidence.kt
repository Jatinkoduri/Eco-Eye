package com.example.ecoeye.data

import com.example.ecoeye.data.model.ContentSource

internal enum class PetEvidenceStatus { UNKNOWN, INGESTION_TOXIC, CONTACT_CAUTION }

internal data class PetEvidence(val status: PetEvidenceStatus, val source: ContentSource? = null)

private val lilySource = ContentSource("ASPCA: Lily of the Valley", "https://www.aspca.org/pet-care/aspca-poison-control/toxic-and-non-toxic-plants/lily-valley", "2026-12-06")
private val ivySource = ContentSource("ASPCA: Poison Ivy", "https://www.aspca.org/pet-care/aspca-poison-control/toxic-and-non-toxic-plants/poison-ivy", "2026-12-06")

private val evidence = mapOf(
    ("Convallaria majalis" to PetType.DOG) to PetEvidence(PetEvidenceStatus.INGESTION_TOXIC, lilySource),
    ("Convallaria majalis" to PetType.CAT) to PetEvidence(PetEvidenceStatus.INGESTION_TOXIC, lilySource),
    ("Toxicodendron radicans" to PetType.DOG) to PetEvidence(PetEvidenceStatus.CONTACT_CAUTION, ivySource),
    ("Toxicodendron radicans" to PetType.CAT) to PetEvidence(PetEvidenceStatus.CONTACT_CAUTION, ivySource)
)

internal fun petEvidence(providerId: String?, scientificName: String?, pet: PetType): PetEvidence =
    evidence[matchCuratedSpecies(providerId, scientificName) to pet] ?: PetEvidence(PetEvidenceStatus.UNKNOWN)
