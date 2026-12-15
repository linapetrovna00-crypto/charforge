package com.ksirion.app.domain.dialogue

import com.ksirion.app.domain.generator.KsirionCharacter

/**
 * Движок диалогов (ТЗ «Пункт 5»):
 * - темы разговора;
 * - открытость зависит от характера персонажа;
 * - личные темы открываются по расположению и настроению;
 * - персонаж проявляет самостоятельную инициативу;
 * - реплики меняют настроение и расположение, личные темы раскрывают характеристики.
 */
data class DialogueTopic(
    val id: String,
    val title: String,
    /** Какая характеристика раскрывается при ответе. */
    val reveals: String?,
    val personal: Boolean
)

data class DialogueReply(
    val speaker: String,
    val text: String,
    val moodShift: Int = 0,
    val relationshipShift: Int = 0,
    val revealedKey: String? = null
)

class DialogueEngine {

    val topics = listOf(
        DialogueTopic("greeting", "Поприветствовать", null, false),
        DialogueTopic("occupation", "Спросить о занятии", "profession", false),
        DialogueTopic("homeland", "Спросить о родине", "birthplace", false),
        DialogueTopic("appearance_smalltalk", "Отметить внешность / местность", "appearance", false),
        DialogueTopic("clothing", "Спросить об одежде и традициях", "clothing", false),
        DialogueTopic("hobbies", "Спросить об увлечениях", "habitsAndHobbies", false),
        DialogueTopic("skills", "Спросить о мастерстве", "skills", false),
        DialogueTopic("family", "Спросить о семейном положении", "maritalStatus", true),
        DialogueTopic("age", "Осторожно спросить о возрасте", "age", true),
        DialogueTopic("ability", "Расспросить о необычном даре", "ability", true),
        DialogueTopic("farewell", "Попрощаться", null, false)
    )

    /** Доступные темы: личные темы появляются только при достаточной открытости. */
    fun availableTopics(character: KsirionCharacter, mood: Int, relationship: Int): List<DialogueTopic> {
        val openness = opennessOf(character)
        return topics.filter { !it.personal || (openness + relationship + mood) >= 1 }
    }

    /** Ответ персонажа на выбранную тему. */
    fun respond(
        character: KsirionCharacter,
        topic: DialogueTopic,
        mood: Int,
        relationship: Int
    ): DialogueReply {
        val openness = opennessOf(character)
        return when {
            topic.id == "greeting" -> DialogueReply(character.firstName, openingLine(character), 0, 1)
            topic.id == "farewell" -> DialogueReply(character.firstName, farewellLine(mood, relationship))
            // Условие полностью совпадает с availableTopics: тема недоступна — персонаж уклоняется.
            topic.personal && (openness + relationship + mood) < 1 -> DialogueReply(
                character.firstName,
                withholdLine(),
                moodShift = -1,
                relationshipShift = -1
            )
            else -> {
                val value = valueOf(character, topic.reveals)
                DialogueReply(
                    character.firstName,
                    "«$value»",
                    moodShift = 1,
                    relationshipShift = if (openness > 0) 1 else 0,
                    revealedKey = topic.reveals
                )
            }
        }
    }

    /** Самостоятельная инициатива персонажа (ТЗ «Пункт 5» п.5). */
    fun spontaneousRemark(character: KsirionCharacter, mood: Int): DialogueReply =
        if (opennessOf(character) > 0) {
            val value = valueOf(character, "habitsAndHobbies")
            DialogueReply(character.firstName, "«Кстати, вот что я люблю: $value»", 1, 1, "habitsAndHobbies")
        } else {
            DialogueReply(character.firstName, "«Хорошая погода сегодня, не правда ли?»", 0, 0)
        }

    /** Открытость определяется характером персонажа (ТЗ «Пункт 5» п.4). */
    fun opennessOf(character: KsirionCharacter): Int {
        val p = character.personality
        return when {
            p.contains("сангвиник") || p.contains("доброжелательность") || p.contains("любознательность") -> 2
            p.contains("флегматик") || p.contains("терпение") || p.contains("трудолюбие") -> 1
            p.contains("холерик") -> 0
            else -> -1
        }
    }

    private fun valueOf(character: KsirionCharacter, key: String?): String = when (key) {
        "profession" -> "я ${character.profession}"
        "birthplace" -> "я с ${character.birthplace}"
        "appearance" -> character.appearance
        "clothing" -> "на мне ${character.clothing}"
        "habitsAndHobbies" -> character.habitsAndHobbies
        "skills" -> "я умею: ${character.skills}"
        "maritalStatus" -> character.maritalStatus
        "age" -> "мне ${character.age}"
        "ability" -> character.ability.name
        else -> character.personality
    }

    private fun openingLine(character: KsirionCharacter): String =
        "«Здравствуй, путник. Я ${character.firstName}, ${character.profession}.»"

    private fun farewellLine(mood: Int, relationship: Int): String =
        if (mood + relationship >= 2) "«Заходи ещё, буду рада.»"
        else "«Удачи в дороге.»"

    private fun withholdLine(): String =
        "«Прости, я бы предпочёл(ла) об этом не говорить.»"
}
