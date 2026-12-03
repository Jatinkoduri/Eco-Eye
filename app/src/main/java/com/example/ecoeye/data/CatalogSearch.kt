package com.example.ecoeye.data

import com.example.ecoeye.data.model.Plant
import com.example.ecoeye.data.model.Risk

internal fun searchCatalog(catalog: List<Plant>, query: String, filter: String): List<Plant> {
    val term = query.trim()
    return catalog.filter { plant ->
        (plant.name.contains(term, ignoreCase = true) || plant.scientific.contains(term, ignoreCase = true)) &&
            when (filter) {
                "Caution" -> plant.risk == Risk.CAUTION
                "Hazardous" -> plant.risk == Risk.HAZARDOUS || plant.risk == Risk.TOXIC
                else -> true
            }
    }
}
