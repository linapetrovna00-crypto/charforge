package com.ksirion.app

import com.ksirion.app.domain.dialogue.DialogueEngine
import com.ksirion.app.domain.generator.KsirionCharacter
import com.ksirion.app.domain.races.CharacterAbility
import org.junit.Assert.*
import org.junit.Test

class DialogueEngineTest {

    private val engine = DialogueEngine()

    private fun character(personality: String) = KsirionCharacter(
        0, "Илона", "Тихая Роща", "женский", 120, "elf", "Эльфы", "Серебряный Лес",
        "внешность", "одежда", "травница", personality, "увлечения", "не замужем",
        "знание трав", "чай",
        CharacterAbility("Обострённые чувства", true, false, 7, ""), regionId = "", placeDescription = ""
    )

    @Test
    fun `открытый персонаж отвечает на личные темы`() {
        val open = character("Темперамент — сангвиник. Сильные стороны: доброжелательность.")
        val family = engine.topics.first { it.id == "family" }
        val reply = engine.respond(open, family, mood = 0, relationship = 0)
        assertEquals("maritalStatus", reply.revealedKey)
    }

    @Test
    fun `закрытый персонаж уклоняется от личных тем`() {
        val closed = character("Темперамент — меланхолик. Недостатки: мнительность.")
        val family = engine.topics.first { it.id == "family" }
        val reply = engine.respond(closed, family, mood = 0, relationship = 0)
        assertNull(reply.revealedKey)
        assertTrue(reply.text.contains("не говорить"))
    }

    @Test
    fun `личные темы недоступны при низком расположении`() {
        val closed = character("Темперамент — меланхолик. Недостатки: мнительность.")
        val topics = engine.availableTopics(closed, mood = -1, relationship = -1)
        assertTrue(topics.none { it.personal })
    }

    @Test
    fun `условия availableTopics и respond совпадают`() {
        val neutral = character("Темперамент — холерик.")
        val family = engine.topics.first { it.id == "family" }
        val available = engine.availableTopics(neutral, mood = 1, relationship = 0)
        assertTrue(available.any { it.personal })
        val reply = engine.respond(neutral, family, mood = 1, relationship = 0)
        assertEquals("maritalStatus", reply.revealedKey)
        val unavailable = engine.availableTopics(neutral, mood = -1, relationship = -1)
        assertTrue(unavailable.none { it.personal })
        val refusal = engine.respond(neutral, family, mood = -1, relationship = -1)
        assertNull(refusal.revealedKey)
    }

    @Test
    fun `персонаж проявляет самостоятельную инициативу`() {
        val open = character("Темперамент — сангвиник. Сильные стороны: доброжелательность.")
        val remark = engine.spontaneousRemark(open, mood = 1)
        assertTrue(remark.text.isNotBlank())
        assertEquals("habitsAndHobbies", remark.revealedKey)
    }
}
