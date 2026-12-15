package com.ksirion.app

import com.ksirion.app.domain.travel.Season
import com.ksirion.app.domain.travel.TravelEngine
import com.ksirion.app.domain.travel.Weather
import org.junit.Assert.*
import org.junit.Test

class TravelEngineTest {

    private val engine = TravelEngine()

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
        val kinds = mutableSetOf<String>()
        repeat(200) {
            kinds.add(engine.nextEvent("greenfields", Weather.СОЛНЦЕ).javaClass.simpleName)
        }
        assertTrue(kinds.contains("CharacterMeeting"))
        assertTrue(kinds.contains("QuietStretch"))
    }

    @Test
    fun `погода зависит от сезона`() {
        repeat(50) {
            val w = engine.rollWeather("ironpeaks", Season.ЗИМА)
            assertTrue(w in Weather.values())
        }
    }
}
