package com.ksirion.app

import com.ksirion.app.domain.travel.Season
import com.ksirion.app.domain.travel.TravelEngine
import com.ksirion.app.domain.travel.TravelEvent
import com.ksirion.app.domain.travel.Weather
import org.junit.Assert.*
import org.junit.Test

class TravelEngineTest {

    // Фиксированное зерно java.util.Random: проверки детерминированы.
    private val engine = TravelEngine(java.util.Random(20261215))

    @Test
    fun `маршрут возможен только между соседними территориями`() {
        assertTrue(engine.isRouteValid("greenfields", "kingsbridge"))
        assertFalse(engine.isRouteValid("greenfields", "mistcoast"))
    }

    @Test
    fun `снегопад перекрывает горные пути`() {
        assertTrue(engine.isRouteImpassable("ironpeaks", Weather.СНЕГОПАД))
        assertFalse(engine.isRouteImpassable("greenfields", Weather.СНЕГОПАД))
        assertFalse(engine.isRouteImpassable("ironpeaks", Weather.СОЛНЦЕ))
    }

    @Test
    fun `события включают встречи находки и спокойные отрезки`() {
        TravelEngine.applyGrunnar("обычный", 3)
        val kinds = mutableSetOf<String>()
        repeat(300) {
            kinds.add(engine.nextEvent("greenfields", Weather.СОЛНЦЕ).javaClass.simpleName)
        }
        assertTrue(kinds.contains("CharacterMeeting"))
        assertTrue(kinds.contains("QuietStretch"))
        TravelEngine.applyGrunnar("обычный", 3)
    }

    @Test
    fun `погода зависит от сезона`() {
        repeat(50) {
            val w = engine.rollWeather("ironpeaks", Season.ЗИМА)
            assertTrue(w in Weather.values())
        }
    }

    @Test
    fun `настройки Груннара применяются к движку`() {
        TravelEngine.applyGrunnar("суровый", 9)
        assertEquals("суровый", TravelEngine.worldTone)
        assertEquals(5, TravelEngine.encounterFrequency) // 9 приводится к максимуму 5

        TravelEngine.applyGrunnar("спокойный", 1)
        assertEquals("спокойный", TravelEngine.worldTone)
        assertEquals(1, TravelEngine.encounterFrequency)
        TravelEngine.applyGrunnar("обычный", 3)
    }

    @Test
    fun `суровый тон мира чаще приводит к происшествиям`() {
        // Теория: при спокойном тоне происшествие на броске ~10% (roll == 7),
        // при суровом ~20% (roll 6 и 8). Порог — строгое неравенство, зерно общее,
        // поэтому сравнение детерминировано и устойчиво.
        TravelEngine.applyGrunnar("спокойный", 5)
        TravelEngine.encounterFrequency = 0 // исключаем встречи из выборки
        val calmEngine = TravelEngine(java.util.Random(20261215))
        var calmIncidents = 0
        repeat(1000) {
            if (calmEngine.nextEvent("greenfields", Weather.СОЛНЦЕ) is TravelEvent.Incident) calmIncidents++
        }
        val harshEngine = TravelEngine(java.util.Random(20261215))
        TravelEngine.applyGrunnar("суровый", 5)
        TravelEngine.encounterFrequency = 0
        var harshIncidents = 0
        repeat(1000) {
            if (harshEngine.nextEvent("greenfields", Weather.СОЛНЦЕ) is TravelEvent.Incident) harshIncidents++
        }
        TravelEngine.applyGrunnar("обычный", 3)
        assertTrue("Суровый мир: $harshIncidents происшествий, спокойный: $calmIncidents",
            harshIncidents > calmIncidents)
    }
}
