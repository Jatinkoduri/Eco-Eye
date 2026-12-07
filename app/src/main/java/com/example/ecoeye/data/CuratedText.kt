package com.example.ecoeye.data

import androidx.annotation.ArrayRes
import androidx.annotation.StringRes
import com.example.ecoeye.R

// Localized display text for curated plants. SamplePlants.kt keeps the canonical English values used for
// stored records; CuratedTextTest checks that the English resources match them exactly. Keys are scientific names.
internal class CuratedText(
    @StringRes val name: Int,
    @StringRes val habitat: Int,
    @StringRes val description: Int,
    @StringRes val features: Int,
    @StringRes val safety: Int,
    @StringRes val pets: Int,
    @StringRes val people: Int,
    @StringRes val otherAnimals: Int?,
    @ArrayRes val precautions: Int,
    @StringRes val funFact: Int
)

internal val curatedText: Map<String, CuratedText> = mapOf(
    "Parthenocissus quinquefolia" to CuratedText(
        R.string.plant_virginia_creeper_name, R.string.plant_virginia_creeper_habitat,
        R.string.plant_virginia_creeper_description, R.string.plant_virginia_creeper_features,
        R.string.plant_virginia_creeper_safety, R.string.plant_virginia_creeper_pets,
        R.string.plant_virginia_creeper_people, null,
        R.array.plant_virginia_creeper_precautions, R.string.plant_virginia_creeper_fun_fact
    ),
    "Toxicodendron radicans" to CuratedText(
        R.string.plant_poison_ivy_name, R.string.plant_poison_ivy_habitat,
        R.string.plant_poison_ivy_description, R.string.plant_poison_ivy_features,
        R.string.plant_poison_ivy_safety, R.string.plant_poison_ivy_pets,
        R.string.plant_poison_ivy_people, R.string.plant_poison_ivy_other_animals,
        R.array.plant_poison_ivy_precautions, R.string.plant_poison_ivy_fun_fact
    ),
    "Acer negundo" to CuratedText(
        R.string.plant_box_elder_name, R.string.plant_box_elder_habitat,
        R.string.plant_box_elder_description, R.string.plant_box_elder_features,
        R.string.plant_box_elder_safety, R.string.plant_box_elder_pets,
        R.string.plant_box_elder_people, R.string.plant_box_elder_other_animals,
        R.array.plant_box_elder_precautions, R.string.plant_box_elder_fun_fact
    ),
    "Solanum dulcamara" to CuratedText(
        R.string.plant_nightshade_name, R.string.plant_nightshade_habitat,
        R.string.plant_nightshade_description, R.string.plant_nightshade_features,
        R.string.plant_nightshade_safety, R.string.plant_nightshade_pets,
        R.string.plant_nightshade_people, null,
        R.array.plant_nightshade_precautions, R.string.plant_nightshade_fun_fact
    ),
    "Convallaria majalis" to CuratedText(
        R.string.plant_lily_of_the_valley_name, R.string.plant_lily_of_the_valley_habitat,
        R.string.plant_lily_of_the_valley_description, R.string.plant_lily_of_the_valley_features,
        R.string.plant_lily_of_the_valley_safety, R.string.plant_lily_of_the_valley_pets,
        R.string.plant_lily_of_the_valley_people, R.string.plant_lily_of_the_valley_other_animals,
        R.array.plant_lily_of_the_valley_precautions, R.string.plant_lily_of_the_valley_fun_fact
    )
)
