package com.example.ecoeye.data

import com.example.ecoeye.data.model.*

internal val plants = listOf(
    Plant(
        "Virginia Creeper", "Parthenocissus quinquefolia", "Vitaceae",
        "Woodlands, fences, walls",
        "A climbing native vine recognized by its five leaflets and brilliant red fall color.",
        "Berries and leaves may cause illness if eaten. Keep pets and children from chewing the plant.",
        Risk.CAUTION, "Mild stomach upset", "Berries are toxic if eaten",
        listOf("Do not eat berries or leaves", "Wash hands after handling", "Keep pets and children away"),
        "Its adhesive tendrils help it climb walls and tree trunks without twining around them.", "🌿"
    ),
    Plant(
        "Poison Ivy", "Toxicodendron radicans", "Anacardiaceae",
        "Forest edges, trails, yards",
        "A common native plant with leaflets arranged in groups of three.",
        "Contains urushiol oil, which can cause an itchy allergic skin reaction. Avoid touching or burning it.",
        Risk.HAZARDOUS, "Oil can transfer on fur", "Itchy, blistering rash",
        listOf("Do not touch", "Wash skin with soap and water", "Never burn the plant or its debris"),
        "The familiar reminder is: 'Leaves of three, let it be.'", "🍃"
    ),
    Plant(
        "Box Elder", "Acer negundo", "Sapindaceae",
        "Riverbanks, wet soils",
        "A fast-growing maple tree with compound leaves, often found near waterways.",
        "Not generally considered a major human contact hazard. Avoid letting pets consume large amounts of plant material.",
        Risk.SAFE, "Low concern", "Low concern",
        listOf("Enjoy from a distance", "Avoid letting pets eat large amounts", "Wash hands after handling"),
        "It is one of the few maples with compound leaves.", "🌳"
    ),
    Plant(
        "Lily of the Valley", "Convallaria majalis", "Asparagaceae",
        "Shaded gardens, woodland floors",
        "A small flowering plant known for its white, bell-shaped flowers.",
        "All parts of this plant are poisonous if ingested and can be dangerous to pets. Seek professional help after ingestion.",
        Risk.TOXIC, "Can be dangerous if eaten", "Poisonous if ingested",
        listOf("Do not eat any part", "Keep away from pets and children", "Wash hands after touching"),
        "Despite its delicate appearance, every part of the plant contains cardiac glycosides.", "🌱"
    )
)
