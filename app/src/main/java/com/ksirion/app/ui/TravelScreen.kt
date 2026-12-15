package com.ksirion.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ksirion.app.KsirionApplication
import com.ksirion.app.core.error.Severity
import com.ksirion.app.domain.generator.CharacterGenerator
import com.ksirion.app.domain.generator.EncounterContext
import com.ksirion.app.domain.generator.KsirionCharacter
import com.ksirion.app.domain.journal.NarrativeBuilder
import com.ksirion.app.domain.travel.Season
import com.ksirion.app.domain.travel.TimeOfDay
import com.ksirion.app.domain.travel.TravelEvent
import com.ksirion.app.domain.travel.Weather
import kotlinx.coroutines.launch

/**
 * Экран путешествия (ТЗ «Пункт 3»): выбор маршрута, погода, события.
 * При встрече персонаж генерируется на месте с проверкой на похожесть.
 */
@Composable
fun TravelScreen(
    app: KsirionApplication,
    onMeetCharacter: (KsirionCharacter) -> Unit,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val engine = app.travelEngine
    val generator = remember { CharacterGenerator() }

    var currentRegion by remember { mutableStateOf("greenfields") }
    var season by remember { mutableStateOf(Season.ОСЕНЬ) }
    var timeOfDay by remember { mutableStateOf(TimeOfDay.ДЕНЬ) }
    var weather by remember { mutableStateOf(Weather.СОЛНЦЕ) }
    var log by remember { mutableStateOf(listOf<String>()) }
    var meetingPending by remember { mutableStateOf(false) }

    fun append(line: String) {
        log = log + line
    }

    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Путешествие", fontSize = 24.sp)
        Text("Место: ${regionName(currentRegion)}  ·  ${season.name.lowercase()}  ·  ${timeOfDay.name.lowercase()}  ·  погода: ${weather.name.lowercase()}", fontSize = 13.sp)

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                weather = engine.rollWeather(currentRegion, season)
                append("Погода изменилась: ${weather.name.lowercase()}.")
            }) { Text("Небо") }
            Button(onClick = {
                timeOfDay = TimeOfDay.values()[(timeOfDay.ordinal + 1) % TimeOfDay.values().size]
            }) { Text("Время") }
        }

        Text("Куда идти:", fontSize = 16.sp)
        LazyColumn(modifier = Modifier.weight(1f)) {
            items(engine.routesFrom(currentRegion)) { route ->
                val blocked = engine.isRouteImpassable(route.toRegionId, weather)
                Card(Modifier.padding(vertical = 4.dp)) {
                    Column(Modifier.padding(12.dp)) {
                        Text("${regionName(route.toRegionId)}${if (blocked) " — путь закрыт (снегопад)" else ""}", fontSize = 15.sp)
                        if (!blocked) {
                            Button(onClick = {
                                currentRegion = route.toRegionId
                                append("Герой пришёл в ${regionName(currentRegion)}.")
                                weather = engine.rollWeather(currentRegion, season)
                                when (val event = engine.nextEvent(currentRegion, weather)) {
                                    is TravelEvent.CharacterMeeting -> {
                                        append("Кто-то приближается по тропе...")
                                        meetingPending = true
                                    }
                                    is TravelEvent.WeatherEvent -> append(event.description)
                                    is TravelEvent.Finding -> append("Находка: ${event.description}")
                                    is TravelEvent.Incident -> append(event.description)
                                    is TravelEvent.RestStop -> append(event.description)
                                    is TravelEvent.QuietStretch -> append("Тропа идёт тихо и спокойно.")
                                }
                            }) { Text("Идти") }
                        }
                    }
                }
            }
        }

        if (meetingPending) {
            Button(onClick = {
                meetingPending = false
                scope.launch {
                    val saved = app.errorHandler.soft(
                        "Не удалось прочитать прошлые встречи",
                    ) { app.journalService.lastSaved(5) } ?: emptyList()
                    val context = EncounterContext(
                        regionId = currentRegion,
                        placeDescription = "у ${regionName(currentRegion)}",
                        timeOfDay = timeOfDay.name.lowercase(),
                        season = season.name.lowercase()
                    )
                    val character = generator.generate(context, saved)
                    onMeetCharacter(character)
                }
            }) { Text("Подойти и познакомиться") }
        }

        LazyColumn(modifier = Modifier.weight(1f)) {
            items(log.asReversed()) { line -> Text(line, fontSize = 13.sp) }
        }

        Button(onClick = onBack) { Text("Назад") }
    }
}

fun regionName(id: String): String = try {
    com.ksirion.app.domain.world.World.regionById(id).name
} catch (e: Exception) {
    id
}
