package com.ksirion.app.domain.world

/**
 * Мир «Ксирион»: пять состояний жизни, семь территорий, карта соседства
 * и веса рас по территориям (ТЗ «Пункт 2», «Пункт 3»).
 */

enum class LifeState {
    ЗРЕЛЫЙ_ВОЗРАСТ,
    СТАРОСТЬ,
    УХОД_ИЗ_ЖИЗНИ,
    НОВОЕ_ПОКОЛЕНИЕ,
    ПАМЯТЬ
}

data class Region(
    val id: String,
    val name: String,
    val description: String,
    val climate: String
)

object World {

    val regions = listOf(
        Region("greenfields", "Зелёные Поля", "Ровные луга, хлеба и пастбища, тихие деревни.", "умеренный"),
        Region("kingsbridge", "Королевский Мост", "Торговый город у великого моста через реку.", "умеренный"),
        Region("silverwood", "Серебряный Лес", "Древний лес, где живут эльфы и лесные народы.", "мягкий"),
        Region("ironpeaks", "Железные Пики", "Суровые горы, рудники и крепости гномов.", "холодный"),
        Region("ashlands", "Пепельные Земли", "Выжженные равнины на границе старых войн.", "сухой"),
        Region("mistcoast", "Туманный Берег", "Рыбацкие деревни, туманы и солёный ветер.", "влажный"),
        Region("ruins_of_vael", "Руины Ваэл", "Забытый город древней цивилизации среди развалин.", "переменчивый")
    )

    /** Веса рас: местные расы встречаются чаще (ТЗ «Пункт 2» п.6). */
    val raceWeights: Map<String, Map<String, Int>> = mapOf(
        "greenfields" to mapOf(
            "human" to 8, "halfling" to 4, "half_orc" to 1, "gnome" to 1,
            "elf" to 1, "dwarf" to 1, "tiefling" to 1, "dragonborn" to 1,
            "half_elf" to 2, "goliath" to 1, "tabaxi" to 1, "aasimar" to 1,
            "forest_gnome" to 1, "high_elf" to 1
        ),
        "kingsbridge" to mapOf(
            "human" to 7, "halfling" to 2, "half_orc" to 1, "gnome" to 3,
            "elf" to 2, "dwarf" to 3, "tiefling" to 2, "dragonborn" to 1,
            "half_elf" to 3, "goliath" to 1, "tabaxi" to 2, "aasimar" to 1,
            "forest_gnome" to 1, "high_elf" to 2
        ),
        "silverwood" to mapOf(
            "elf" to 9, "half_elf" to 4, "forest_gnome" to 3, "high_elf" to 4,
            "human" to 2, "halfling" to 1, "gnome" to 1, "dwarf" to 1,
            "half_orc" to 1, "tiefling" to 1, "dragonborn" to 1, "goliath" to 1,
            "tabaxi" to 2, "aasimar" to 1
        ),
        "ironpeaks" to mapOf(
            "dwarf" to 9, "goliath" to 4, "human" to 3, "gnome" to 3,
            "halfling" to 1, "half_orc" to 2, "elf" to 1, "tiefling" to 1,
            "dragonborn" to 2, "half_elf" to 1, "tabaxi" to 1, "aasimar" to 1,
            "forest_gnome" to 1, "high_elf" to 1
        ),
        "ashlands" to mapOf(
            "half_orc" to 6, "dragonborn" to 5, "tiefling" to 4, "goliath" to 3,
            "human" to 4, "dwarf" to 2, "halfling" to 1, "gnome" to 1,
            "elf" to 1, "half_elf" to 1, "tabaxi" to 1, "aasimar" to 1,
            "forest_gnome" to 1, "high_elf" to 1
        ),
        "mistcoast" to mapOf(
            "human" to 7, "halfling" to 4, "half_elf" to 3, "tabaxi" to 2,
            "gnome" to 2, "dwarf" to 2, "half_orc" to 2, "elf" to 2,
            "tiefling" to 1, "dragonborn" to 1, "goliath" to 1, "aasimar" to 1,
            "forest_gnome" to 1, "high_elf" to 1
        ),
        "ruins_of_vael" to mapOf(
            "aasimar" to 4, "tiefling" to 4, "human" to 4, "half_elf" to 3,
            "high_elf" to 3, "dragonborn" to 2, "tabaxi" to 2, "gnome" to 2,
            "halfling" to 1, "half_orc" to 1, "elf" to 2, "dwarf" to 1,
            "goliath" to 1, "forest_gnome" to 1
        )
    )

    /** Карта соседства: путешествовать можно только между соседними территориями. */
    val adjacency: Map<String, Set<String>> = mapOf(
        "greenfields" to setOf("kingsbridge", "silverwood", "ashlands"),
        "kingsbridge" to setOf("greenfields", "silverwood", "ironpeaks", "mistcoast"),
        "silverwood" to setOf("greenfields", "kingsbridge", "mistcoast"),
        "ironpeaks" to setOf("kingsbridge", "ashlands"),
        "ashlands" to setOf("greenfields", "ironpeaks", "ruins_of_vael"),
        "mistcoast" to setOf("kingsbridge", "silverwood", "ruins_of_vael"),
        "ruins_of_vael" to setOf("ashlands", "mistcoast")
    )

    fun regionById(id: String): Region = regions.first { it.id == id }
}
