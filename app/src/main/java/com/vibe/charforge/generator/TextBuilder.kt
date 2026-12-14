package com.vibe.charforge.generator

object TextBuilder {

    data class FieldLine(val key: String, val label: String, val value: String)

    data class Section(val title: String, val items: List<FieldLine>)

    private val labelOf = mapOf(
        "name" to "Имя",
        "race" to "Раса",
        "gender" to "Пол",
        "age" to "Возраст",
        "region" to "Родина",
        "climate" to "Климат",
        "family" to "Семья",
        "culture" to "Культура",
        "originNote" to "Особенности происхождения",
        "face" to "Лицо",
        "hair" to "Волосы",
        "eyes" to "Глаза",
        "skin" to "Кожа",
        "figure" to "Фигура",
        "height" to "Рост",
        "marks" to "Особые приметы",
        "outfit" to "Одежда",
        "accessories" to "Аксессуары",
        "traits" to "Черты характера",
        "virtues" to "Достоинства",
        "flaws" to "Недостатки",
        "habits" to "Привычки",
        "behavior" to "Поведение",
        "likes" to "Предпочтения",
        "temperament" to "Темперамент",
        "worldview" to "Мировоззрение",
        "contradiction" to "Внутренние противоречия",
        "hiddenDesire" to "Скрытые желания",
        "attachment" to "Привязанности",
        "stress" to "Реакция на стресс",
        "triggers" to "Эмоциональные триггеры",
        "expression" to "Выражение чувств"
    )

    fun label(key: String): String = labelOf[key] ?: key

    fun sections(fields: Map<String, String>, extendedPsych: Boolean): List<Section> {
        fun group(title: String, keys: List<String>): Section = Section(
            title,
            keys.mapNotNull { k -> fields[k]?.takeIf { it.isNotBlank() }?.let { FieldLine(k, label(k), it) } }
        )
        val s = mutableListOf<Section>()
        s.add(group("Общие сведения", listOf("name", "race", "gender", "age")))
        s.add(group("Происхождение", listOf("region", "climate", "family", "culture", "originNote")))
        s.add(group("Внешность", listOf("face", "hair", "eyes", "skin", "figure", "height", "marks")))
        s.add(group("Одежда и аксессуары", listOf("outfit", "accessories")))
        s.add(group("Характер", listOf("traits", "virtues", "flaws", "habits", "behavior", "likes")))
        val psychKeys = if (extendedPsych)
            listOf("temperament", "worldview", "contradiction", "hiddenDesire", "attachment", "stress", "triggers", "expression")
        else
            listOf("temperament", "worldview")
        s.add(group("Психология", psychKeys))
        return s.filter { it.items.isNotEmpty() }
    }

    fun fullText(name: String, fields: Map<String, String>, extendedPsych: Boolean): String {
        val sb = StringBuilder()
        sb.append("ПАСПОРТ ПЕРСОНАЖА: ").append(name).append("\n")
        for (section in sections(fields, extendedPsych)) {
            sb.append("\n== ").append(section.title).append(" ==\n")
            for (line in section.items) {
                sb.append(line.label).append(": ").append(line.value).append("\n")
            }
        }
        return sb.toString()
    }

    fun fieldTexts(fields: Map<String, String>, extendedPsych: Boolean): List<Pair<String, List<Pair<String, String>>>> {
        return sections(fields, extendedPsych).map { it.title to it.items.map { l -> l.label to l.value } }
    }
}
