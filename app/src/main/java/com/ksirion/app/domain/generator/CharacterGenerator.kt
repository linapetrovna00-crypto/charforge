package com.ksirion.app.domain.generator

import com.ksirion.app.domain.races.CharacterAbility
import com.ksirion.app.domain.races.RacesData
import com.ksirion.app.domain.world.World

/**
 * Взвешенный генератор персонажей (ТЗ «Пункт 2», «Пункт 4»).
 * - местные расы встречаются чаще;
 * - возраст смещён к зрелым годам и не выходит за продолжительность жизни расы;
 * - при сходстве >= 0.5 с одним из последних пяти сохранённых делается вторая попытка.
 */
open class CharacterGenerator(private val random: RandomSource = RandomSource()) {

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

    /** Одна попытка генерации. open/internal — чтобы тесты могли подменять результат. */
    internal open fun generateOnce(context: EncounterContext): KsirionCharacter {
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
        val marital = rollMarital(age, gender)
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
     * Возраст: случайная доля d преобразуется в w = 1 - d*d, что смещает
     * результат к верхней половине диапазона жизни — зрелые персонажи
     * встречаются заметно чаще молодых (ТЗ «Пункт 2» п.2).
     */
    private fun rollAge(lifespan: IntRange): Int {
        val maturityAge = lifespan.first
        val span = lifespan.last - lifespan.first
        val d = random.nextDouble()
        val offset = ((1 - d * d) * span).toInt()
        return (maturityAge + offset).coerceIn(maturityAge, lifespan.last)
    }

    /**
     * Внешность с расовыми особенностями и влиянием пола (ТЗ «Пункт 2» п.5).
     * У каждой расы свой набор оттенков кожи, волос и глаз, а также особая примета.
     */
    private fun rollAppearance(race: com.ksirion.app.domain.races.Race, gender: String): String {
        val features = raceFeatures[race.id] ?: raceFeatures.getValue("human")
        val skin = random.choice(features.skin)
        val hair = random.choice(features.hair)
        val eyes = random.choice(features.eyes)
        val build = random.choice(if (gender == "мужской") features.buildMale else features.buildFemale)
        val detail = random.choice(features.special)
        val genderTrait = when {
            gender == "мужской" && race.id in beardedRaces -> "густая борода"
            gender == "мужской" -> random.choice(maleTraits)
            else -> random.choice(femaleTraits)
        }
        return "$build, $skin, $hair, $eyes глаза, $detail, $genderTrait"
    }

    private data class RaceFeatures(
        val skin: List<String>,
        val hair: List<String>,
        val eyes: List<String>,
        val buildMale: List<String>,
        val buildFemale: List<String>,
        val special: List<String>
    )

    private val beardedRaces = setOf("dwarf", "goliath", "half_orc")

    private val maleTraits = listOf("короткая стрижка", "аккуратные усы", "собранные волосы", "растрёпанные волосы")
    private val femaleTraits = listOf("длинная коса", "распущенные волосы", "собранные в пучок волосы", "лента в волосах")

    private val raceFeatures = mapOf(
        "human" to RaceFeatures(
            listOf("светлая кожа", "смуглая кожа", "оливковая кожа", "загорелая кожа"),
            listOf("русые волосы", "тёмные волосы", "рыжие волосы", "каштановые волосы"),
            listOf("зелёные", "карие", "серые", "голубые"),
            listOf("высокий", "крепкий", "широкоплечий"),
            listOf("стройная", "изящная", "высокая"),
            listOf("шрам на ладони", "веснушки", "родинка на щеке")
        ),
        "elf" to RaceFeatures(
            listOf("фарфоровая кожа", "светящаяся бледная кожа", "светлая кожа"),
            listOf("серебристые волосы", "пепельные волосы", "белоснежные волосы", "тёмные с синим отливом волосы"),
            listOf("изумрудные", "серебристо-серые", "янтарные"),
            listOf("высокий и тонкий", "грациозный"),
            listOf("высокая и тонкая", "грациозная"),
            listOf("остроконечные уши", "тонкие черты лица", "бесшумная походка")
        ),
        "high_elf" to RaceFeatures(
            listOf("жемчужная кожа", "фарфоровая кожа"),
            listOf("золотистые волосы", "платиновые волосы", "белоснежные волосы"),
            listOf("лазурные", "фиолетовые", "серебристо-серые"),
            listOf("высокий и статный"),
            listOf("высокая и статная"),
            listOf("остроконечные уши", "врождённая осанка", "лёгкое свечение зрачков")
        ),
        "dwarf" to RaceFeatures(
            listOf("смуглая кожа", "кожа цвета охры", "красноватая кожа"),
            listOf("рыжие волосы", "тёмные волосы", "пепельные волосы"),
            listOf("карие", "серые", "тёмно-медовые"),
            listOf("коренастый", "мощный, широкий в плечах"),
            listOf("коренастая", "крепкая"),
            listOf("борода с плетением", "мозолистые руки", "знание камня на ощупь")
        ),
        "halfling" to RaceFeatures(
            listOf("светлая кожа", "загорелая кожа", "румящая кожа"),
            listOf("каштановые волосы", "рыжие волосы", "светлые кудри"),
            listOf("зелёные", "карие", "голубые"),
            listOf("невысокий и упитанный", "невысокий и ловкий"),
            listOf("невысокая и упитанная", "невысокая и ловкая"),
            listOf("лысые ступни", "тёплая улыбка", "вечно мерзнущие руки в перчатках")
        ),
        "gnome" to RaceFeatures(
            listOf("смуглая кожа", "светлая кожа"),
            listOf("белые волосы", "светло-зелёные волосы", "взъерошенные рыжие волосы"),
            listOf("зелёные", "голубые", "янтарные"),
            listOf("миниатюрный и живой"),
            listOf("миниатюрная и живая"),
            listOf("большой любопытный нос", "очки-самоделки", "пальцы в чернилах")
        ),
        "half_orc" to RaceFeatures(
            listOf("серо-зелёная кожа", "оливково-зелёная кожа", "зеленоватая кожа"),
            listOf("чёрные волосы", "тёмные волосы", "выбритые виски"),
            listOf("жёлтые", "тёмно-карие", "красноватые"),
            listOf("огромный и мускулистый"),
            listOf("высокая и мускулистая"),
            listOf("нижние клыки", "шрамы через бровь", "тяжёлая челюсть")
        ),
        "tiefling" to RaceFeatures(
            listOf("пепельно-красная кожа", "тёмно-бордовая кожа", "фиолетово-серая кожа"),
            listOf("чёрные волосы", "тёмно-красные волосы", "белые волосы"),
            listOf("золотые", "алые", "чёрные с огоньком"),
            listOf("худощавый и высокий"),
            listOf("худощавая и высокая"),
            listOf("изогнутые рога", "длинный хвост", "остроконечные зубы")
        ),
        "dragonborn" to RaceFeatures(
            listOf("медная чешуя", "серебристая чешуя", "зелёная чешуя", "красная чешуя"),
            listOf("гребень вместо волос", "роговые пластины вместо волос"),
            listOf("золотые", "оранжевые", "жёлтые"),
            listOf("высокий и массивный"),
            listOf("высокая и массивная"),
            listOf("чешуя на скулах", "хвост с шипами", "дыхание предков в громком голосе")
        ),
        "half_elf" to RaceFeatures(
            listOf("светлая кожа", "оливковая кожа", "смуглая кожа"),
            listOf("русые волосы", "тёмные волосы", "каштановые с медным отливом волосы"),
            listOf("зелёные", "серые", "голубые", "янтарные"),
            listOf("высокий", "стройный"),
            listOf("стройная", "изящная"),
            listOf("чуть заострённые уши", "черты двух кровей", "мягкая улыбка")
        ),
        "goliath" to RaceFeatures(
            listOf("кожа цвета гранита", "светло-серая кожа", "серая кожа"),
            listOf("лысина с тёмными пятнами", "чёрные волосы", "выбритая голова"),
            listOf("тёмно-карие", "серые"),
            listOf("огромный, под два метра", "могучий"),
            listOf("огромная, под два метра", "могучая"),
            listOf("тёмные узоры на коже", "шрамы от восхождения", "каменное спокойствие")
        ),
        "tabaxi" to RaceFeatures(
            listOf("пятнистая жёлтая шерсть", "полосатая рыжая шерсть", "кремовая шерсть"),
            listOf("густая грива", "мягкая шерсть на голове"),
            listOf("зелёные кошачьи", "жёлтые кошачьи", "гетерохромия"),
            listOf("гибкий и жилистый"),
            listOf("гибкая и жилистая"),
            listOf("кошачьи зрачки", "шерстяные уши", "мягкие подушечки на лапах")
        ),
        "aasimar" to RaceFeatures(
            listOf("светящаяся бледная кожа", "золотистая кожа", "фарфоровая кожа"),
            listOf("золотые волосы", "белоснежные волосы", "светлые до свечения волосы"),
            listOf("светло-золотые", "серебристые", "белые"),
            listOf("высокий и лучистый"),
            listOf("высокая и лучистая"),
            listOf("лёгкое свечение кожи", "отметина в форме крыльев", "тихий звон в тишине")
        ),
        "forest_gnome" to RaceFeatures(
            listOf("смуглая кожа", "кожа цвета коры"),
            listOf("тёмно-зелёные волосы", "коричневые волосы с мхом"),
            listOf("зелёные", "карие"),
            listOf("крошечный и ловкий"),
            listOf("крошечная и ловкая"),
            listOf("длинный нос", "вечно зелёные пятна на пальцах", "дружба с птицами")
        )
    )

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

    /**
     * Семейное положение разделяется по полу и зависит от возраста:
     * молодые персонажи не бывают женаты/замужем или вдовцами.
     */
    private fun rollMarital(age: Int, gender: String): String = when {
        age < 25 && gender == "мужской" -> random.choice(youngMaleMarital)
        age < 25 -> random.choice(youngFemaleMarital)
        gender == "мужской" -> random.choice(maleMarital)
        else -> random.choice(femaleMarital)
    }

    private val youngMaleMarital = listOf("холост", "помолвлен")
    private val youngFemaleMarital = listOf("не замужем", "помолвлена")
    private val maleMarital = listOf("женат", "холост", "вдовец", "помолвлен")
    private val femaleMarital = listOf("замужем", "не замужем", "вдова", "помолвлена")

    private val professions = listOf(
        "кузнец", "гончар", "пекарь", "ткачиха", "сторож", "пастух", "рыбак",
        "травница", "плотник", "сапожник", "писарь", "трактирщик", "садовник",
        "мостовых дел мастер", "сборщица ягод", "портной", "мельник", "пасечник"
    )

    private val clothingByClimate = mapOf(
        "умеренный" to listOf("льняная рубаха и жилет", "шерстяной плащ", "простое платье и фартук"),
        "мягкий" to listOf("лёгкий лесной наряд", "плащ из зелёного сукна", "туника с вышивкой листьев"),
        "холодный" to listOf("меховая куртка", "тёплый войлочный кафтан", "шерстяные штаны и накидка"),
        "сухой" to listOf("запылённый плащ", "лёгкая накидка от солнца", "кожаный безрукавный кафтан"),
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
