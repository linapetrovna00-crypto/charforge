package com.vibe.charforge.generator

import kotlin.random.Random

object Generator {

    private fun <T> pick(list: List<T>): T = list[Random.nextInt(list.size)]

    private fun <T> pickN(list: List<T>, n: Int): List<T> =
        list.shuffled().take(n.coerceAtMost(list.size))

    val fieldOrder = listOf(
        "gender", "age", "race", "name",
        "region", "climate", "family", "culture", "originNote",
        "face", "hair", "eyes", "skin", "figure", "height", "marks",
        "outfit", "accessories",
        "traits", "virtues", "flaws", "habits", "behavior", "likes",
        "temperament", "worldview",
        "contradiction", "hiddenDesire", "attachment", "stress", "triggers", "expression"
    )

    val extendedFields = setOf(
        "contradiction", "hiddenDesire", "attachment", "stress", "triggers", "expression"
    )

    data class Category(val title: String, val fields: List<String>)

    val categories = listOf(
        Category("Имя и основное", listOf("name", "gender", "age")),
        Category("Раса", listOf("race")),
        Category("Происхождение", listOf("region", "climate", "family", "culture", "originNote")),
        Category("Внешность", listOf("face", "hair", "eyes", "skin", "figure", "height", "marks")),
        Category("Одежда", listOf("outfit", "accessories")),
        Category("Характер", listOf("traits", "virtues", "flaws", "habits", "behavior", "likes")),
        Category("Психология", listOf("temperament", "worldview", "contradiction", "hiddenDesire", "attachment", "stress", "triggers", "expression"))
    )

    fun isExtended(key: String): Boolean = key in extendedFields

    data class Ctx(
        val race: RaceDef,
        val region: RegionDef,
        val gender: String
    )

    fun resolveRace(fields: Map<String, String>, customRaces: List<RaceDef>): RaceDef {
        val raceName = fields["race"] ?: return raceDefs(customRaces).first()
        return raceDefs(customRaces).firstOrNull { it.name == raceName }
            ?: customRaces.firstOrNull { it.name == raceName }
            ?: raceDefs(customRaces).first()
    }

    fun resolveRegion(fields: Map<String, String>): RegionDef {
        val regionName = fields["region"] ?: return Library.regions.first()
        return Library.regions.firstOrNull { it.name == regionName } ?: Library.regions.first()
    }

    private fun ctxFor(fields: Map<String, String>, customRaces: List<RaceDef>): Ctx {
        return Ctx(
            race = resolveRace(fields, customRaces),
            region = resolveRegion(fields),
            gender = fields["gender"] ?: "женский"
        )
    }

    fun generateField(key: String, fields: Map<String, String>, customRaces: List<RaceDef>): String {
        val ctx = ctxFor(fields, customRaces)
        val race = ctx.race
        val region = ctx.region
        return when (key) {
            "gender" -> pick(listOf("женский", "мужской"))
            "age" -> pick(listOf("17 лет", "19 лет", "20 лет", "22 года", "24 года", "26 лет", "28 лет", "30 лет", "34 года", "около 40 лет", "выглядит на 20, а на деле далеко за сотню"))
            "race" -> pick(raceDefs(customRaces)).name
            "name" -> {
                val first = if (ctx.gender == "мужской") pick(race.namesM) else pick(race.namesF)
                val pattern = pick(listOf("{name} {surname}", "{name}", "{name} {surname}, прозванный {nickname}"))
                pattern
                    .replace("{name}", first)
                    .replace("{surname}", pick(race.surnames))
                    .replace("{nickname}", pick(Library.nicknames))
            }
            "region" -> compatibleRegions(race).let { pick(it).name }
            "climate" -> region.climate
            "family" -> "Семья: " + pick(Library.families) + ". " + pick(Library.originNotes).let { "Родился(лась) так: $it" }
            "culture" -> "${region.cultureName}: " + pick(region.cultureFacts) + ", " + pick(region.cultureFacts)
            "originNote" -> pick(Library.originNotes)
            "face" -> pick(Library.faceShapes) + ", " + pick(Library.faceDetails)
            "hair" -> pick(race.hairColors) + " волосы; " + pick(Library.hairStyles)
            "eyes" -> pick(race.eyeColors) + ", " + pick(Library.eyeShapes)
            "skin" -> pick(race.skinTones)
            "figure" -> pick(race.bodyNote) + "; " + pick(Library.figures)
            "height" -> {
                val base = Random.nextInt(race.heightRange.first, race.heightRange.last + 1)
                "$base см"
            }
            "marks" -> pick(race.specialFeatures) + "; " + pick(Library.postures)
            "outfit" -> pick(region.outfitStyle) + ". Одежда по климату (" + region.climate + " регион " + region.name + ")"
            "accessories" -> {
                val two = pickN(Library.outfitAccessories, 2)
                two.joinToString(" и ")
            }
            "traits" -> pickN(Library.traits, 3).joinToString(", ")
            "virtues" -> pickN(Library.virtues, 2).joinToString("; ")
            "flaws" -> pickN(Library.flaws, 2).joinToString("; ")
            "habits" -> pickN(Library.habits, 3).joinToString("; ")
            "behavior" -> pickN(Library.behaviors, 2).joinToString("; ")
            "likes" -> pickN(Library.likes, 2).joinToString("; ")
            "temperament" -> pick(Library.temperaments)
            "worldview" -> pick(Library.worldviews)
            "contradiction" -> pick(Library.contradictions)
            "hiddenDesire" -> pick(Library.hiddenDesires)
            "attachment" -> pick(Library.attachments)
            "stress" -> pick(Library.stressReactions)
            "triggers" -> pick(Library.triggers)
            "expression" -> pick(Library.emotionExpressions)
            else -> ""
        }
    }

    private fun compatibleRegions(race: RaceDef): List<RegionDef> {
        val preferred = Library.regions.filter { it.climate in race.climates }
        return preferred.ifEmpty { Library.regions }
    }

    fun fullGeneration(
        extendedPsych: Boolean,
        customRaces: List<RaceDef>,
        locks: Set<String>,
        base: Map<String, String> = emptyMap()
    ): MutableMap<String, String> {
        val fields = base.toMutableMap()
        val ordered = fieldOrder.filter { extendedPsych || !isExtended(it) }
        for (key in ordered) {
            if (key in locks) continue
            fields[key] = generateField(key, fields, customRaces)
        }
        for (key in ordered) {
            if (key !in fields || fields[key].isNullOrBlank()) fields[key] = generateField(key, fields, customRaces)
        }
        return fields
    }

    fun regenerateOne(
        key: String,
        fields: MutableMap<String, String>,
        customRaces: List<RaceDef>,
        extendedPsych: Boolean,
        locks: Set<String> = emptySet()
    ): MutableMap<String, String> {
        if (key in extendedFields && !extendedPsych) return fields
        fields[key] = generateField(key, fields, customRaces)
        when (key) {
            "race" -> {
                val race = resolveRace(fields, customRaces)
                val wanted = compatibleRegions(race).map { it.name }
                if (fields["region"] !in wanted && "region" !in locks) {
                    fields["region"] = generateField("region", fields, customRaces)
                    fields["climate"] = resolveRegion(fields).climate
                }
                if ("skin" !in locks) fields["skin"] = generateField("skin", fields, customRaces)
                if ("eyes" !in locks) fields["eyes"] = generateField("eyes", fields, customRaces)
                if ("hair" !in locks) fields["hair"] = generateField("hair", fields, customRaces)
                if ("marks" !in locks) fields["marks"] = generateField("marks", fields, customRaces)
                if ("height" !in locks) fields["height"] = generateField("height", fields, customRaces)
                if ("figure" !in locks) fields["figure"] = generateField("figure", fields, customRaces)
            }
            "region" -> {
                fields["climate"] = resolveRegion(fields).climate
                if ("outfit" !in locks) fields["outfit"] = generateField("outfit", fields, customRaces)
                if ("culture" !in locks) fields["culture"] = generateField("culture", fields, customRaces)
                if ("family" !in locks) fields["family"] = generateField("family", fields, customRaces)
            }
            "gender" -> {
                if ("name" !in locks) fields["name"] = generateField("name", fields, customRaces)
            }
        }
        return fields
    }

    fun categoryOf(key: String): Category = categories.first { key in it.fields }
}
