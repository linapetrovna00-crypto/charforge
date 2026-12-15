package com.ksirion.app

import com.ksirion.app.domain.generator.KsirionCharacter
import com.ksirion.app.domain.generator.SimilarityChecker
import com.ksirion.app.domain.races.CharacterAbility
import org.junit.Assert.*
import org.junit.Test

class SimilarityCheckerTest {

    private val checker = SimilarityChecker()

    private fun character(
        id: Long,
        raceId: String = "human",
        gender: String = "мужской",
        profession: String = "кузнец",
        birthplace: String = "Королевский Мост",
        appearance: String = "высокий, светлая кожа, русые волосы, зелёные глаза",
        clothing: String = "рабочая одежда",
        personality: String = "флегматик, трудолюбие",
        hobbies: String = "резьба",
        marital: String = "холост",
        skills: String = "кузнечное дело",
        prefs: String = "чай",
        ability: String = "Упорство духа"
    ) = KsirionCharacter(
        id, "Иван", "Иванов", gender, 30, raceId, raceId, birthplace, appearance,
        clothing, profession, personality, hobbies, marital, skills, prefs,
        CharacterAbility(ability, true, false, 5, ""), regionId = "", placeDescription = ""
    )

    @Test
    fun `учитываются только последние пять персонажей`() {
        // Похожий профиль есть среди первых пятнадцати, но не среди последних пяти.
        val similar = (1L..15L).map { character(it, profession = "гончар") }
        val other = (16L..20L).map {
            character(it, raceId = "elf", gender = "женский", profession = "травница",
                birthplace = "Серебряный Лес", appearance = "стройная, фарфоровая кожа, серебристые волосы, изумрудные глаза",
                clothing = "лесной наряд", personality = "сангвиник, любознательность", hobbies = "пение",
                marital = "помолвлена", skills = "стрельба из лука", prefs = "ягодный морс", ability = "Обострённые чувства")
        }
        val candidate = character(100, profession = "гончар")
        assertFalse(checker.isTooSimilar(candidate, similar + other))
    }

    @Test
    fun `похожий на одного из последних пяти - слишком похож`() {
        val recent = (1L..5L).map { character(it, profession = "кузнец", prefs = "чай", marital = "холост") }
        val candidate = character(100, profession = "кузнец", prefs = "чай", marital = "холост")
        assertTrue(checker.isTooSimilar(candidate, recent))
    }

    @Test
    fun `отдельные совпадения допустимы`() {
        val recent = (1L..5L).map { character(it, profession = "кузнец") }
        val candidate = character(100, profession = "кузнец", raceId = "elf", gender = "женский",
            birthplace = "Серебряный Лес", appearance = "стройная, фарфоровая кожа, серебристые волосы, изумрудные глаза",
            clothing = "лесной наряд", personality = "сангвиник, любознательность", hobbies = "пение",
            marital = "помолвлена", skills = "стрельба из лука", prefs = "ягодный морс", ability = "Обострённые чувства")
        assertFalse(checker.overlap(candidate, recent[0]) >= 0.5)
    }
}
