package com.example.ecoeye.data

import com.example.ecoeye.data.model.Plant
import com.example.ecoeye.data.model.Risk

// `filter` is a stable internal key ("All", "Caution", "Hazardous"), never a translated label.
// `localizedName` lets users search by the displayed (translated) name as well as the canonical English and scientific names.
internal fun searchCatalog(catalog: List<Plant>, query: String, filter: String, localizedName: (Plant) -> String? = { null }): List<Plant> {
    val term = query.trim()
    return catalog.filter { plant ->
        (plant.name.contains(term, ignoreCase = true) || plant.scientific.contains(term, ignoreCase = true) ||
            localizedName(plant)?.contains(term, ignoreCase = true) == true) &&
            when (filter) {
                "Caution" -> plant.risk == Risk.CAUTION
                "Hazardous" -> plant.risk == Risk.HAZARDOUS || plant.risk == Risk.TOXIC
                else -> true
            }
    }
}
