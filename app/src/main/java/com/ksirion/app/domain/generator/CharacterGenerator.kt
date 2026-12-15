package com.ksirion.app.domain.generator

import com.ksirion.app.domain.races.CharacterAbility
import com.ksirion.app.domain.races.RacesData
import com.ksirion.app.domain.world.World

/**
 * Взвешенный генератор персонажей (ТЗ «Пункт 2», «Пункт 4»).
 * - местные расы встречаются чаще;
 * - возраст не выходит за продолжительность жизни расы;
 * - при сходстве >= 0.5 с одним из последних пяти сохранённых делается вторая попытка.
 */
class CharacterGenerator(private val random: RandomSource = RandomSource()) {

    companion object {
        private const val MAX_ATTEMPTS = 2
    }

    private val similarity = SimilarityChecker()

    fun generate(
        context: EncounterContext,
        savedCharacters: List<KsirionCharacter>
    ): KsirionCharacter {
        var candidate = generateOnce(context)
        repeat(MAX_ATTEMPTS - 1) {
            if (similarity.isTooSimilar(candidate, savedCharacters)) {
                candidate = generateOnce(context)
            }
        }
        return candidate
    }

    private fun generateOnce(context: EncounterContext): KsirionCharacter {
        val region = World.regionById(context.regionId)
        val weights = World.raceWeights.getValue(region.id)
        val race = RacesData.byId(random.weighted(weights))

        val gender = if (random.nextInt(2) == 0) "мужской" else "женский"
        val firstName = if (gender == "мужской") random.choice(race.maleNames) else random.choice(race.femaleNames)
        val lastName = random.choice(race.surnames)

        val age = rollAge(race.lifespanYears)
        val appearance = rollAppearance(race, gender)
        val clothing = rollClothing(region.climate)
        val profession = random.choice(professions)
        val personality = rollPersonality()
        val hobbies = random.choice(hobbiesList)
        val marital = rollMarital(age)
        val skills = random.choice(skillsList)
        val preferences = random.choice(preferencesList)

        val abilityName = random.ability(race)
        val ability = CharacterAbility(
            name = abilityName,
            knownToSelf = random.nextInt(10) < 7,
            canDevelop = random.nextInt(10) < 4,
            easeOfUse = random.nextInt(0, 11),
            manifestation = random.choice(abilityManifestations)
        )

        return KsirionCharacter(
            id = 0,
            firstName = firstName,
            lastName = lastName,
            gender = gender,
            age = age,
            raceId = race.id,
            raceName = race.pluralName,
            birthplace = region.name,
            appearance = appearance,
            clothing = clothing,
            profession = profession,
            personality = personality,
            habitsAndHobbies = hobbies,
            maritalStatus = marital,
            skills = skills,
            preferences = preferences,
            ability = ability,
            regionId = region.id,
            placeDescription = context.placeDescription,
            timeOfDay = context.timeOfDay,
            season = context.season
        )
    }

    /**
     * Возраст по формуле ТЗ: смещение растёт квадратично, поэтому персонажи
     * чаще бывают зрелыми; результат не выходит за диапазон жизни расы.
     */
    private fun rollAge(lifespan: IntRange): Int {
        val maturityAge = lifespan.first
        val span = lifespan.last - lifespan.first
        val offset = (random.nextDouble().let { d -> d * d * span }).toInt()
        return (maturityAge + offset).coerceIn(maturityAge, lifespan.last)
    }

    private fun rollAppearance(race: com.ksirion.app.domain.races.Race, gender: String): String {
        val skin = random.choice(appearanceParts.getValue("skin"))
        val hair = if (gender == "мужской") random.choice(appearanceParts.getValue("hair")) + " волосы" else random.choice(appearanceParts.getValue("hair")) + " волосы"
        val eyes = random.choice(appearanceParts.getValue("eyes"))
        val build = random.choice(appearanceParts.getValue("build"))
        return "$build, $skin кожа, $hair, $eyes глаза"
    }

    private fun rollClothing(climate: String): String {
        val base = random.choice(clothingByClimate.getValue(climate))
        val detail = random.choice(clothingDetails)
        return "$base, $detail"
    }

    private fun rollPersonality(): String {
        val temperament = random.choice(temperaments)
        val trait = random.choice(traits)
        return "Темперамент — $temperament. Сильные стороны: $trait."
    }

    private fun rollMarital(age: Int): String =
        if (age < 25) random.choice(listOf("не женат", "не замужем"))
        else random.choice(maritalStates)

    private val professions = listOf(
        "кузнец", "гончар", "пекарь", "ткачиха", "сторож", "пастух", "рыбак",
        "травница", "плотник", "сапожник", "писарь", "трактирщик", "садовник",
        "мостовых дел мастер", "сборщица ягод", "портной", "мельник", "пасечник"
    )

    private val appearanceParts = mapOf(
        "skin" to listOf("светлая", "смуглая", "оливковая", "фарфоровая", "загорелая"),
        "hair" to listOf("русые", "тёмные", "рыжие", "пепельные", "серебристые", "каштановые"),
        "eyes" to listOf("зелёные", "карие", "серые", "голубые", "изумрудные", "янтарные"),
        "build" to listOf("высокий", "стройная", "крепкий", "худощавый", "широкоплечий")
    )

    private val clothingByClimate = mapOf(
        "умеренный" to listOf("льняная рубаха и жилет", "шерстяной плащ", "простое платье и фартук"),
        "мягкий" to listOf("лёгкий лесной наряд", "плащ из зелёного сукна", "туника с вышивкой листьев"),
        "холодный" to listOf("меховая куртка", "тёплый войлочный кафтан", "шерстяные штаны и накидка"),
        "сухой" to listOf("запылённый плащ", "легкая накидка от солнца", "кожаный безрукавка"),
        "влажный" to listOf("промасленный дождевик", "рыбацкий свитер", "штормовой плащ"),
        "переменчивый" to listOf("плащ-путешественник", "многослойное одеяние", "дорожный пыльник")
    )

    private val clothingDetails = listOf(
        "потёртые сапоги", "вязаные перчатки", "кожаный пояс с пряжкой", "шерстяной шарф",
        "маленькая сумка через плечо", "деревянный амулет на шее"
    )

    private val temperaments = listOf(
        "сангвиник", "флегматик", "холерик", "меланхолик"
    )

    private val traits = listOf(
        "доброжелательность", "трудолюбие", "терпение", "любознательность",
        "осторожность", "весёлость", "упрямство", "скромность"
    )

    private val hobbiesList = listOf(
        "резьба по дереву", "пение у костра", "рыбалка на рассвете", "выращивание трав",
        "коллекционирование камней", "рассказывание историй", "игра на свирели",
        "вязание", "кулинарные эксперименты", "наблюдение за птицами"
    )

    private val maritalStates = listOf(
        "женат", "замужем", "холост", "не замужем", "вдовец", "вдова", "помолвлен", "помолвлена"
    )

    private val skillsList = listOf(
        "кузнечное дело", "уход за животными", "знание трав", "стрельба из лука",
        "готовка", "плетение корзин", "починка механизмов", "грамотность и письмо",
        "навигация по звёздам", "плотницкое дело"
    )

    private val preferencesList = listOf(
        "чай", "ягодный морс", "тёплый хлеб с мёдом", "дождливые дни", "тихие вечера",
        "рассветы у реки", "зимние прогулки", "запах сена"
    )

    private val abilityManifestations = listOf(
        "проявляется в спокойные дни", "усиливается усталости ради", "случается в минуты радости",
        "просыпается под старые песни", "тихо мерцает на закате"
    )
}
