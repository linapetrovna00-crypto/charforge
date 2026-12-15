package com.ksirion.app.domain.generator

/**
 * Проверка на похожесть (ТЗ «Пункт 4»): новый персонаж сравнивается с
 * последними пятью сохранёнными. Порог полного сходства = 0.5.
 */
class SimilarityChecker {

    companion object {
        const val THRESHOLD = 0.5
        const val MAX_RECENT = 5
    }

    private val recent: ArrayDeque<KsirionCharacter> = ArrayDeque()

    /** Учитывает только последние пять сохранённых персонажей. */
    fun remember(saved: List<KsirionCharacter>) {
        recent.clear()
        saved.takeLast(MAX_RECENT).forEach { recent.addLast(it) }
    }

    /** Доля совпавших характеристик (0.0 .. 1.0). */
    fun overlap(a: KsirionCharacter, b: KsirionCharacter): Double {
        val checks = listOf(
            a.raceId == b.raceId,
            a.gender == b.gender,
            a.profession == b.profession,
            a.birthplace == b.birthplace,
            sameAppearanceWords(a.appearance, b.appearance),
            a.clothing == b.clothing,
            a.personality == b.personality,
            a.habitsAndHobbies == b.habitsAndHobbies,
            a.maritalStatus == b.maritalStatus,
            a.skills == b.skills,
            a.preferences == b.preferences,
            a.ability.name == b.ability.name
        )
        return checks.count { it } / checks.size.toDouble()
    }

    /** Персонаж «слишком похож», если похожесть с любым из последних пяти >= порога. */
    fun isTooSimilar(candidate: KsirionCharacter, saved: List<KsirionCharacter>): Boolean {
        val pool = if (saved.size > MAX_RECENT) saved.takeLast(MAX_RECENT) else saved
        return pool.any { overlap(candidate, it) >= THRESHOLD }
    }

    private fun sameAppearanceWords(a: String, b: String): Boolean {
        val wa = a.split(Regex("[,\\s]+")).filter { it.length > 3 }.toSet()
        val wb = b.split(Regex("[,\\s]+")).filter { it.length > 3 }.toSet()
        return wa.intersect(wb).size >= 3
    }
}
