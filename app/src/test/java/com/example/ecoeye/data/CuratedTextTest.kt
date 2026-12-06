package com.example.ecoeye.data

import com.example.ecoeye.R
import com.example.ecoeye.ui.StringResources
import org.junit.Assert.assertEquals
import org.junit.Test

class CuratedTextTest {
    private val english = StringResources.load("values")
    private val stringNames = R.string::class.java.fields.associate { it.getInt(null) to it.name }
    private val arrayNames = R.array::class.java.fields.associate { it.getInt(null) to it.name }

    private fun text(id: Int) = english.strings.getValue(stringNames.getValue(id))

    @Test fun everyCuratedPlantHasLocalizedTextKeyedByScientificName() {
        assertEquals(plants.map { it.scientific }.toSet(), curatedText.keys)
    }

    @Test fun englishResourcesMatchCanonicalCuratedContent() {
        plants.forEach { plant ->
            val res = curatedText.getValue(plant.scientific)
            assertEquals(plant.name, text(res.name))
            assertEquals(plant.habitat, text(res.habitat))
            assertEquals(plant.description, text(res.description))
            assertEquals(plant.identifyingFeatures, text(res.features))
            assertEquals(plant.safety, text(res.safety))
            assertEquals(plant.pets, text(res.pets))
            assertEquals(plant.people, text(res.people))
            assertEquals(plant.otherAnimals, res.otherAnimals?.let(::text))
            assertEquals(plant.funFact, text(res.funFact))
            assertEquals(plant.precautions, english.arrays.getValue(arrayNames.getValue(res.precautions)))
        }
    }
}
