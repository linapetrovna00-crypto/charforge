package com.ksirion.app.domain.travel

import com.ksirion.app.domain.world.World

/**
 * Движок путешествий (ТЗ «Пункт 3»):
 * - маршруты только между соседними территориями;
 * - погода зависит от сезона и местности;
 * - снегопад перекрывает горные пути;
 * - события: встречи с персонажами, находки, происшествия, привалы и спокойные отрезки.
 */
data class TravelRoute(val fromRegionId: String, val toRegionId: String)

enum class TimeOfDay { УТРО, ДЕНЬ, ВЕЧЕР, НОЧЬ }
enum class Season { ВЕСНА, ЛЕТО, ОСЕНЬ, ЗИМА }
enum class Weather { СОЛНЦЕ, ДОЖДЬ, ГРОЗА, СНЕГОПАД, ТУМАН, ВЕТЕР }

sealed class TravelEvent {
    object CharacterMeeting : TravelEvent()
    data class WeatherEvent(val weather: Weather, val description: String) : TravelEvent()
    data class Finding(val description: String) : TravelEvent()
    data class Incident(val description: String) : TravelEvent()
    data class RestStop(val description: String) : TravelEvent()
    object QuietStretch : TravelEvent()
}

class TravelEngine(private val random: java.util.Random = java.util.Random()) {

    companion object {
        /** Насколько часто встречаются персонажи (настраивается в «Груннаре»). */
        var encounterFrequency: Int = 3 // 1 = редко, 5 = очень часто
        /** Тон мира из «Груннара»: спокойный / обычный / суровый. */
        var worldTone: String = "обычный"

        /**
         * Единая точка применения настроек Груннара: вызывается при старте
         * приложения и сразу после восстановления резервной копии.
         */
        fun applyGrunnar(worldTone: String, encounterFrequency: Int) {
            Companion.worldTone = worldTone
            Companion.encounterFrequency = encounterFrequency.coerceIn(1, 5)
        }
    }

    private val routes: List<TravelRoute> by lazy {
        World.adjacency.flatMap { (from, tos) -> tos.map { TravelRoute(from, it) } }
    }

    fun routesFrom(regionId: String): List<TravelRoute> =
        routes.filter { it.fromRegionId == regionId }

    fun isRouteValid(fromRegionId: String, toRegionId: String): Boolean =
        World.adjacency[fromRegionId]?.contains(toRegionId) == true

    fun isRouteImpassable(toRegionId: String, weather: Weather): Boolean {
        val region = World.regionById(toRegionId)
        return weather == Weather.СНЕГОПАД && region.climate == "холодный"
    }

    fun rollWeather(regionId: String, season: Season): Weather {
        val region = World.regionById(regionId)
        val table = when {
            season == Season.ЗИМА && region.climate == "холодный" ->
                listOf(Weather.СНЕГОПАД, Weather.СНЕГОПАД, Weather.ВЕТЕР, Weather.ТУМАН)
            season == Season.ЗИМА ->
                listOf(Weather.ДОЖДЬ, Weather.ВЕТЕР, Weather.СОЛНЦЕ, Weather.ТУМАН, Weather.СНЕГОПАД)
            season == Season.ЛЕТО && region.climate == "сухой" ->
                listOf(Weather.СОЛНЦЕ, Weather.СОЛНЦЕ, Weather.ВЕТЕР)
            season == Season.ЛЕТО ->
                listOf(Weather.СОЛНЦЕ, Weather.СОЛНЦЕ, Weather.ДОЖДЬ, Weather.ГРОЗА)
            season == Season.ОСЕНЬ ->
                listOf(Weather.ДОЖДЬ, Weather.ТУМАН, Weather.ВЕТЕР, Weather.СОЛНЦЕ)
            else -> // весна
                listOf(Weather.СОЛНЦЕ, Weather.ДОЖДЬ, Weather.ВЕТЕР, Weather.ТУМАН)
        }
        val weather = table[random.nextInt(table.size)]
        // Суровый тон мира Груннара делает ненастье вероятнее.
        return if (worldTone == "суровый" && weather == Weather.СОЛНЦЕ && random.nextInt(3) == 0) {
            if (region.climate == "холодный") Weather.СНЕГОПАД else Weather.ГРОЗА
        } else weather
    }

    fun nextEvent(regionId: String, weather: Weather): TravelEvent {
        val roll = random.nextInt(10)
        val incidentRoll = when (worldTone) {
            "суровый" -> listOf(6, 7, 8)
            "спокойный" -> listOf(7)
            else -> listOf(7, 8)
        }
        return when {
            roll < encounterFrequency -> TravelEvent.CharacterMeeting
            weather == Weather.ГРОЗА -> TravelEvent.WeatherEvent(weather, "Раскалывается гром, дорожники торопятся укрыться.")
            weather == Weather.ТУМАН -> TravelEvent.WeatherEvent(weather, "Туман ложится на тропы так густо, что путники теряют счёт шагам.")
            roll in incidentRoll.take(1) -> TravelEvent.Finding(findings[random.nextInt(findings.size)])
            roll in incidentRoll.drop(1) -> TravelEvent.Incident(incidents[random.nextInt(incidents.size)])
            roll == 9 && worldTone != "суровый" -> TravelEvent.RestStop(restStops[random.nextInt(restStops.size)])
            else -> TravelEvent.QuietStretch
        }
    }

    private val findings = listOf(
        "Старый путевой камень с полустёртой надписью.",
        "Связка сушёных ягод, оставленная кем-то на пне.",
        "Резная ложка, забытая на привале.",
        "Родник с удивительно сладкой водой."
    )

    private val incidents = listOf(
        "Переправа через ручей оказалась скользкой, но все перебрались.",
        "Стая ворон с шумом провожала путников до опушки.",
        "Мостик через овраг скрипел, но выдержал."
    )

    private val restStops = listOf(
        "Тихая поляна, идеальная для короткого сна.",
        "Укрытый от ветра выступ скалы.",
        "Заброшенная сторожка с лавкой у входа."
    )
}
