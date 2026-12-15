package com.ksirion.app.domain.races

/**
 * Раса и её способность (ТЗ «Пункт 2»: расы, имена, одна способность на персонажа).
 */

data class CharacterAbility(
    val name: String,
    /** Персонаж знает о своей способности. */
    val knownToSelf: Boolean,
    /** Способность может развиваться со временем. */
    val canDevelop: Boolean,
    /** Насколько легко используется (0 = сильные трудности, 10 = легко). */
    val easeOfUse: Int,
    /** Индивидуальное проявление (уникальная деталь для персонажа). */
    val manifestation: String
)

data class Race(
    val id: String,
    val name: String,
    val pluralName: String,
    /** Продолжительность жизни в годах, [мин, макс]. */
    val lifespanYears: IntRange,
    /** Вес способности: чем больше, тем чаще встречается (ТЗ «Пункт 2» п.7). */
    val abilities: Map<String, Int>,
    val maleNames: List<String>,
    val femaleNames: List<String>,
    val surnames: List<String>
)
