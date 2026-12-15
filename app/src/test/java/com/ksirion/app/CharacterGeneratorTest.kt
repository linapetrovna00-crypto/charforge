package com.ksirion.app

import com.ksirion.app.domain.generator.CharacterGenerator
import com.ksirion.app.domain.generator.EncounterContext
import com.ksirion.app.domain.races.RacesData
import org.junit.Assert.*
import org.junit.Test

class CharacterGeneratorTest {

    private val generator = CharacterGenerator()
    private val context = EncounterContext("silverwood", "на лесной тропе")

    @Test
    fun `персонаж содержит все обязательные характеристики`() {
        val c = generator.generate(context, emptyList())
        assertTrue(c.fullName.isNotBlank())
        assertTrue(c.gender in listOf("мужской", "женский"))
        assertTrue(c.age > 0)
        assertTrue(c.appearance.isNotBlank())
        assertTrue(c.clothing.isNotBlank())
        assertTrue(c.profession.isNotBlank())
        assertTrue(c.personality.isNotBlank())
        assertTrue(c.habitsAndHobbies.isNotBlank())
        assertTrue(c.maritalStatus.isNotBlank())
        assertTrue(c.skills.isNotBlank())
        assertTrue(c.preferences.isNotBlank())
    }

    @Test
    fun `возраст соответствует продолжительности жизни расы`() {
        repeat(30) {
            val c = generator.generate(context, emptyList())
            val race = RacesData.byId(c.raceId)
            assertTrue("Возраст ${c.age} вне диапазона ${race.lifespanYears}",
                c.age in race.lifespanYears.first..race.lifespanYears.last)
        }
    }

    @Test
    fun `у персонажа ровно одна способность из списка расы`() {
        repeat(30) {
            val c = generator.generate(context, emptyList())
            val race = RacesData.byId(c.raceId)
            assertTrue(race.abilities.containsKey(c.ability.name))
        }
    }

    @Test
    fun `местные расы встречаются чаще в лесном регионе`() {
        val counts = mutableMapOf<String, Int>()
        repeat(200) {
            val c = generator.generate(context, emptyList())
            counts[c.raceId] = (counts[c.raceId] ?: 0) + 1
        }
        assertTrue("Эльфы должны преобладать в Серебряном Лесу",
            counts.getOrDefault("elf", 0) > counts.getOrDefault("dwarf", 0))
    }

    @Test
    fun `генератор учитывает сохранённых персонажей - две попытки`() {
        val first = generator.generate(context, emptyList())
        val second = generator.generate(context, listOf(first))
        val identical = first.fullName == second.fullName &&
            first.profession == second.profession &&
            first.personality == second.personality
        assertFalse(identical)
    }

    @Test
    fun `навыки не содержат магии`() {
        repeat(20) {
            val c = generator.generate(context, emptyList())
            assertFalse(c.skills.contains("маг", ignoreCase = true))
        }
    }

    @Test
    fun `внешность отражает расу и пол`() {
        val mine = EncounterContext("ironpeaks", "у рудника")
        var maleDwarfBeard = false
        var femaleNoBeard = true
        repeat(200) {
            val c = generator.generate(mine, emptyList())
            if (c.raceId == "dwarf" && c.gender == "мужской") {
                maleDwarfBeard = maleDwarfBeard || c.appearance.contains("борода")
            }
            if (c.gender == "женский") {
                femaleNoBeard = femaleNoBeard && !c.appearance.contains("борода")
            }
        }
        assertTrue("Мужчины-гномы должны носить бороду", maleDwarfBeard)
        assertTrue("У женских персонажей бороды быть не должно", femaleNoBeard)
    }

    @Test
    fun `расовые особенности попадают во внешность`() {
        val forest = EncounterContext("silverwood", "на тропе")
        var elfTrait = false
        repeat(100) {
            val c = generator.generate(forest, emptyList())
            if (c.raceId == "elf") elfTrait = elfTrait || c.appearance.contains("остроконечные уши")
        }
        assertTrue(elfTrait)
    }
}
