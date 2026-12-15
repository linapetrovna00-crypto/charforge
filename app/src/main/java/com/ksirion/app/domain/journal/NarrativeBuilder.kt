package com.ksirion.app.domain.journal

import com.ksirion.app.domain.dialogue.DialogueReply
import com.ksirion.app.domain.generator.KsirionCharacter

/**
 * Построение текстов дневника-книги (ТЗ «Пункт 6»): повествование
 * с датой и местом, лог диалогов. Чистые функции — легко тестировать.
 */
object NarrativeBuilder {

    fun buildNarrative(character: KsirionCharacter, placeDescription: String, dateText: String): String {
        val abilityNote = if (character.ability.knownToSelf) {
            " ${character.firstName} знает о своём даре «${character.ability.name}»."
        } else {
            " Сам ${character.firstName} пока не догадывается о даре «${character.ability.name}»."
        }
        return "$dateText, $placeDescription, герой встретил ${character.firstName} ${character.lastName}, " +
            "${character.raceName.lowercase()}, ${character.profession}. " +
            "${character.firstName} выглядел(а) так: ${character.appearance}. " +
            "На нём(ней) было: ${character.clothing}.$abilityNote"
    }

    fun buildDialogueLog(replies: List<DialogueReply>): String =
        replies.joinToString("\n") { "${it.speaker}: ${it.text}" }

    fun inGameDate(day: Int, season: String, year: Int): String =
        "На $day-й день $season $year года"
}
