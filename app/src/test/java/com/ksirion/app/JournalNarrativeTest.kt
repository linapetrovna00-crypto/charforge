package com.ksirion.app

import com.ksirion.app.domain.dialogue.DialogueReply
import com.ksirion.app.domain.generator.KsirionCharacter
import com.ksirion.app.domain.journal.NarrativeBuilder
import com.ksirion.app.domain.races.CharacterAbility
import org.junit.Assert.*
import org.junit.Test

class JournalNarrativeTest {

    private fun character() = KsirionCharacter(
        0, "Элизия", "Серебролист", "женский", 180, "elf", "Эльфы", "Серебряный Лес",
        "внешность", "одежда", "сборщица ягод", "характер", "привычки", "не замужем",
        "навыки", "предпочтения",
        CharacterAbility("Обострённые чувства", true, false, 7, ""), regionId = "", placeDescription = ""
    )

    @Test
    fun `повествование вплетает дату и место`() {
        val text = NarrativeBuilder.buildNarrative(character(), "возле торговой площади", "На 18-й день осени 742 года")
        assertTrue(text.contains("18-й день осени 742 года"))
        assertTrue(text.contains("торговой площади"))
        assertTrue(text.contains("Элизия"))
    }

    @Test
    fun `лог диалога отделяет реплики`() {
        val log = NarrativeBuilder.buildDialogueLog(listOf(
            DialogueReply("Герой", "Кто ты?"),
            DialogueReply("Элизия", "«Я сборщица ягод.»")
        ))
        assertTrue(log.contains("Герой: Кто ты?"))
        assertTrue(log.contains("Элизия: «Я сборщица ягод.»"))
    }

    @Test
    fun `внутриигровая дата формируется корректно`() {
        assertEquals("На 3-й день весны 741 года", NarrativeBuilder.inGameDate(3, "весны", 741))
    }
}
