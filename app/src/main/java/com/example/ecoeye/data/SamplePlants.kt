package com.example.ecoeye.data

import com.example.ecoeye.R
import com.example.ecoeye.data.model.*

private const val REVIEWED = "2026-12-03"
private const val CC0 = "https://creativecommons.org/publicdomain/zero/1.0/"

private fun source(title: String, url: String) = ContentSource(title, url, REVIEWED)

internal val plants = listOf(
    Plant(
        name = "Virginia Creeper", scientific = "Parthenocissus quinquefolia", family = "Vitaceae",
        habitat = "Woodlands and forest edges; climbs trees and structures or trails along the ground.",
        description = "A woody, deciduous vine native to eastern and central North America.",
        identifyingFeatures = "Usually five saw-toothed leaflets radiate from one point. Tendrils have adhesive disks; berries ripen blue-black.",
        safety = "Leaves and berries can irritate the mouth if chewed. The berries can cause serious harm if eaten.",
        risk = Risk.CAUTION,
        pets = "Pet-specific effects are not established here; contact a veterinarian after ingestion.",
        people = "Chewing leaves or berries may cause mouth irritation; swallowing may cause vomiting or diarrhea.",
        precautions = listOf("Do not eat the plant or its berries", "Keep children and pets away", "Wear gloves when handling"),
        funFact = "Its tendrils end in adhesive disks that help it cling to surfaces.", emoji = "🌿",
        detailSources = listOf(source("NC State Extension: Virginia creeper", "https://plants.ces.ncsu.edu/plants/parthenocissus-quinquefolia/")),
        safetySources = listOf(
            source("Poison Control: Virginia creeper", "https://www.poison.org/articles/virginia-creeper-and-wisteria-toxicity-192"),
            source("NC State Extension: Virginia creeper", "https://plants.ces.ncsu.edu/plants/parthenocissus-quinquefolia/")
        ),
        referencePhoto = ReferencePhoto(R.drawable.virginia_creeper, "AnRo0002",
            "https://commons.wikimedia.org/wiki/File:20150513Parthenocissus_quinquefolia1.jpg", "CC0 1.0", CC0)
    ),
    Plant(
        name = "Poison Ivy", scientific = "Toxicodendron radicans", family = "Anacardiaceae",
        habitat = "Woodlands, thickets, clearings, roadsides and fence rows.",
        description = "An eastern North American woody vine or shrub; climbing stems may develop aerial rootlets.",
        identifyingFeatures = "Leaves usually have three leaflets, but their shape varies. Do not rely on leaf count alone.",
        safety = "Urushiol oil can cause allergic skin reactions. Oil on objects, animal coats or smoke can also expose people.",
        risk = Risk.HAZARDOUS,
        pets = "Pets can carry the oil on their coats and expose people; contact a veterinarian about an exposed pet.",
        people = "Contact may cause an itchy, blistering rash. Smoke from burning plants can harm the lungs.",
        otherAnimals = "Livestock can carry urushiol on their coats or skin and transfer it to people.",
        precautions = listOf("Avoid touching or burning the plant", "Rinse exposed skin promptly with soap and plenty of water", "Wash contaminated clothing and tools"),
        funFact = "Poison ivy can grow as a climbing vine, a trailing plant or a shrub.", emoji = "🍃",
        detailSources = listOf(source("NC State Extension: eastern poison ivy", "https://plants.ces.ncsu.edu/plants/toxicodendron-radicans/common-name/eastern-poison-ivy/")),
        safetySources = listOf(
            source("CDC: poisonous plants and work", "https://www.cdc.gov/niosh/outdoor-workers/about/poisonous-plants.html"),
            source("ASPCA: poison ivy and pets", "https://www.aspca.org/pet-care/aspca-poison-control/toxic-and-non-toxic-plants/poison-ivy")
        ),
        referencePhoto = ReferencePhoto(R.drawable.poison_ivy, "Broly0",
            "https://commons.wikimedia.org/wiki/File:Toxicodendron_radicans_Foliage.JPG", "CC0 1.0", CC0)
    ),
    Plant(
        name = "Box Elder", scientific = "Acer negundo", family = "Sapindaceae",
        habitat = "Moist woodlands, floodplains, and areas along lakes, streams and rivers.",
        description = "A fast-growing deciduous maple tree native to much of North America.",
        identifyingFeatures = "Opposite, compound leaves commonly have three to five leaflets; winged fruits grow in pairs.",
        safety = "Boxelder seeds contain hypoglycin A and can cause a serious, sometimes fatal muscle disease in horses.",
        risk = Risk.CAUTION,
        pets = "Dog and cat toxicity information is unavailable here; ask a veterinarian about exposure.",
        people = "Human toxicity information is unavailable here; do not eat unfamiliar plants.",
        otherAnimals = "Horses that eat boxelder seeds can develop seasonal pasture myopathy; contact a veterinarian promptly after suspected exposure.",
        precautions = listOf("Keep horses away from boxelder seeds", "Ask a veterinarian about pasture risks", "Do not eat unfamiliar plant material"),
        funFact = "Unlike many maples, boxelder has compound leaves rather than single, lobed leaves.", emoji = "🌳",
        detailSources = listOf(source("NC State Extension: boxelder", "https://plants.ces.ncsu.edu/plants/acer-negundo/common-name/boxelder/")),
        safetySources = listOf(
            source("Cornell Veterinary Medicine: seasonal pasture myopathy", "https://www.vet.cornell.edu/about-us/news/20191205/seasonal-pasture-myopathy-adult-miniature-horse-mare"),
            source("University of Minnesota Extension: boxelder and horses", "https://extension.umn.edu/agriculture/animals-and-livestock/horse/seasonal-pasture-myopathy")
        ),
        referencePhoto = ReferencePhoto(R.drawable.box_elder, "AnRo0002",
            "https://commons.wikimedia.org/wiki/File:20160826Acer_negundo1.jpg", "CC0 1.0", CC0)
    ),
    Plant(
        name = "Lily of the Valley", scientific = "Convallaria majalis", family = "Asparagaceae",
        habitat = "Shaded woodlands and gardens, especially moist soils rich in organic matter.",
        description = "A Eurasian perennial groundcover that spreads by underground rhizomes.",
        identifyingFeatures = "Paired broad basal leaves surround a one-sided cluster of small, fragrant white bells; red berries may form.",
        safety = "All parts contain cardiac glycosides. Ingestion can cause serious poisoning; seek prompt professional advice.",
        risk = Risk.TOXIC,
        pets = "Toxic to dogs and cats; ingestion can affect the heart. Contact a veterinarian promptly.",
        people = "Ingestion can cause stomach symptoms and an irregular or slow heartbeat.",
        otherAnimals = "Toxic to horses if eaten; contact a veterinarian after suspected ingestion.",
        precautions = listOf("Do not eat any part of the plant", "Keep children and animals away", "Contact poison control or a veterinarian after suspected ingestion"),
        funFact = "This plant can spread underground through rhizomes.", emoji = "🌱",
        detailSources = listOf(source("NC State Extension: lily-of-the-valley", "https://plants.ces.ncsu.edu/plants/convallaria-majalis/common-name/lily-of-the-valley/")),
        safetySources = listOf(
            source("ASPCA: lily of the valley", "https://www.aspca.org/pet-care/aspca-poison-control/toxic-and-non-toxic-plants/lily-valley"),
            source("NC State Extension: lily-of-the-valley", "https://plants.ces.ncsu.edu/plants/convallaria-majalis/common-name/lily-of-the-valley/")
        ),
        referencePhoto = ReferencePhoto(R.drawable.lily_valley, "Tobias Schönberg",
            "https://commons.wikimedia.org/wiki/File:Convallaria_majalis_195895356.jpg", "CC0 1.0", CC0)
    ),
    Plant(
        name = "Climbing Nightshade", scientific = "Solanum dulcamara", family = "Solanaceae",
        habitat = "Wetlands and disturbed areas, often climbing over other vegetation.",
        description = "A perennial vine or scrambling shrub with purple flowers and red berries.",
        identifyingFeatures = "Purple flowers have five petals and yellow stamens; ripe berries are red.",
        safety = "All parts are toxic to humans; contact may irritate skin.", risk = Risk.TOXIC,
        pets = "Species-specific pet safety information is unavailable.",
        people = "All parts are toxic if eaten; contact may irritate skin.",
        precautions = listOf("Do not eat any part of the plant", "Avoid contact and wear protective gloves", "Keep children away"),
        funFact = "Its flowers attract bumblebees.", emoji = "🌿",
        detailSources = listOf(ContentSource("NC State Extension: bittersweet nightshade", "https://plants.ces.ncsu.edu/plants/solanum-dulcamara/", "2026-12-06")),
        safetySources = listOf(ContentSource("NC State Extension: bittersweet nightshade", "https://plants.ces.ncsu.edu/plants/solanum-dulcamara/", "2026-12-06"))
    )
)
