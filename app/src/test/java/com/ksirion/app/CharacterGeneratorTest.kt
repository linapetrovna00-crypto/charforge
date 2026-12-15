package com.ksirion.app

import com.ksirion.app.domain.generator.CharacterGenerator
import com.ksirion.app.domain.generator.EncounterContext
import com.ksirion.app.domain.generator.KsirionCharacter
import com.ksirion.app.domain.generator.RandomSource
import com.ksirion.app.domain.races.RacesData
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class CharacterGeneratorTest {

    // Фиксированное зерно: детерминированные проверки вместо «голой» случайности.
    private val seed = 20261215L
    private fun seeded() = CharacterGenerator(RandomSource(Random(seed)))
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
    fun `распределение возраста смещено к зрелым годам`() {
        // Теория для w = 1 - d^2: ~71% персонажей старше середины диапазона,
        // ~5% моложе нижней десятой части. Пороги 55% и 20% взяты с большим запасом,
        // зерно фиксировано, поэтому тест детерминирован.
        val gen = seeded()
        var upperHalf = 0
        var lowerDecile = 0
        val total = 500
        repeat(total) {
            val c = gen.generate(context, emptyList())
            val race = RacesData.byId(c.raceId)
            val span = race.lifespanYears.last - race.lifespanYears.first
            if (c.age >= race.lifespanYears.first + span / 2) upperHalf++
            if (c.age < race.lifespanYears.first + 0.1 * span) lowerDecile++
        }
        assertTrue("Ожидалось более 55% зрелых персонажей, получено ${upperHalf * 100 / total}%",
            upperHalf * 100 / total > 55)
        assertTrue("Ожидалось менее 20% совсем молодых персонажей, получено ${lowerDecile * 100 / total}%",
            lowerDecile * 100 / total < 20)
    }

    @Test
    fun `семейное положение соответствует полу и возрасту`() {
        val gen = seeded()
        val maleAll = setOf("женат", "холост", "вдовец", "помолвлен")
        val femaleAll = setOf("замужем", "не замужем", "вдова", "помолвлена")
        val youngMale = setOf("холост", "помолвлен")
        val youngFemale = setOf("не замужем", "помолвлена")
        var sawMale = false
        var sawFemale = false
        var sawYoung = false
        repeat(300) {
            val c = gen.generate(context, emptyList())
            if (c.gender == "мужской") {
                sawMale = true
                assertTrue("${c.maritalStatus} недопустимо для мужчины", c.maritalStatus in maleAll)
                if (c.age < 25) {
                    sawYoung = true
                    assertTrue(c.maritalStatus in youngMale)
                }
            } else {
                sawFemale = true
                assertTrue("${c.maritalStatus} недопустимо для женщины", c.maritalStatus in femaleAll)
                if (c.age < 25) {
                    sawYoung = true
                    assertTrue(c.maritalStatus in youngFemale)
                }
            }
        }
        assertTrue("Должны встречаться оба пола", sawMale && sawFemale)
        assertTrue("Должны встречаться молодые персонажи", sawYoung)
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
        // Вес эльфа 9 против веса гнома 1; на 200 бросках при фиксированном зерне
        // перевес эльфов детерминирован и устойчив (теория: ~56 эльфов против ~6 гномов).
        val gen = seeded()
        val counts = mutableMapOf<String, Int>()
        repeat(200) {
            val c = gen.generate(context, emptyList())
            counts[c.raceId] = (counts[c.raceId] ?: 0) + 1
        }
        assertTrue("Эльфы должны преобладать в Серебряном Лесу",
            counts.getOrDefault("elf", 0) > counts.getOrDefault("dwarf", 0))
    }

    @Test
    fun `генератор детерминирован при фиксированном зерне`() {
        val a = CharacterGenerator(RandomSource(Random(42))).generate(context, emptyList())
        val b = CharacterGenerator(RandomSource(Random(42))).generate(context, emptyList())
        assertEquals(a, b)
    }

    @Test
    fun `при сходстве делается вторая попытка генерации`() {
        // Подменный генератор: первая попытка даёт персонажа, похожего на сохранённого,
        // вторая — другого. Детерминировано, без опоры на случайные совпадения.
        val saved = fixedCharacter(3, "кузнец")
        val firstAttempt = fixedCharacter(1, "кузнец")     // совпадает с сохранённым
        val secondAttempt = fixedCharacter(2, "гончар")    // отличается профессией
        val gen = object : CharacterGenerator() {
            private var calls = 0
            override fun generateOnce(context: EncounterContext): KsirionCharacter {
                calls++
                return if (calls == 1) firstAttempt else secondAttempt
            }
        }
        val result = gen.generate(context, listOf(saved))
        assertEquals(secondAttempt, result)
    }

    @Test
    fun `одна попытка не запускается повторно без похожести`() {
        val saved = fixedCharacter(3, "травница")
        val distinct = fixedCharacter(1, "кузнец")
        var calls = 0
        val gen = object : CharacterGenerator() {
            override fun generateOnce(context: EncounterContext): KsirionCharacter {
                calls++
                return distinct
            }
        }
        val result = gen.generate(context, listOf(saved))
        assertEquals(distinct, result)
        assertEquals(1, calls)
    }

    private fun fixedCharacter(id: Long, profession: String) = KsirionCharacter(
        id, "Иван", "Кузнецов", "мужской", 40, "human", "Люди", "Зелёные Поля",
        "высокий, светлая кожа, русые волосы, зелёные глаза",
        "льняная рубаха и жилет, потёртые сапоги", profession,
        "Темперамент — флегматик. Сильные стороны: трудолюбие.",
        "резьба по дереву", "женат", "кузнечное дело", "чай",
        com.ksirion.app.domain.races.CharacterAbility("Упорство духа", true, false, 5, ""),
        regionId = "greenfields", placeDescription = "у дороги"
    )

    @Test
    fun `навыки не содержат магии`() {
        repeat(20) {
            val c = generator.generate(context, emptyList())
            assertFalse(c.skills.contains("маг", ignoreCase = true))
        }
    }

    @Test
    fun `внешность отражает расу и пол`() {
        // Фиксированное зерно: результат детерминирован. Борода у мужчин-гномов
        // гарантирована конструкцией генератора, у женщин исключена.
        val gen = seeded()
        val mine = EncounterContext("ironpeaks", "у рудника")
        var maleDwarfBeard = false
        var femaleNoBeard = true
        repeat(200) {
            val c = gen.generate(mine, emptyList())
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
        // В Серебряном Лесу вес эльфа 9 из 32; на 100 бросках с фиксированным
        // зерном хотя бы один эльф выпадает с вероятностью, практически равной 1.
        val gen = seeded()
        val forest = EncounterContext("silverwood", "на тропе")
        var elfTrait = false
        repeat(100) {
            val c = gen.generate(forest, emptyList())
            if (c.raceId == "elf") elfTrait = elfTrait || c.appearance.contains("остроконечные уши")
        }
        assertTrue(elfTrait)
    }
}
