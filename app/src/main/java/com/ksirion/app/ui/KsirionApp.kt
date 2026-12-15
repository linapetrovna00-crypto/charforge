package com.ksirion.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.ksirion.app.KsirionApplication
import com.ksirion.app.domain.generator.KsirionCharacter
import com.ksirion.app.domain.travel.Season
import com.ksirion.app.domain.travel.TravelEngine

/** Навигация приложения: список экранов вместо графа (простая офлайн-схема). */
sealed class Screen {
    object Home : Screen()
    object Map : Screen()
    object Travel : Screen()
    data class Dialogue(val character: KsirionCharacter) : Screen()
    object Encounters : Screen()
    object Stories : Screen()
    object Settings : Screen()
}

@Composable
fun KsirionApp(app: KsirionApplication) {
    var screen by remember { mutableStateOf<Screen>(Screen.Home) }

    when (val s = screen) {
        is Screen.Home -> HomeScreen(
            onOpenMap = { screen = Screen.Map },
            onOpenTravel = { screen = Screen.Travel },
            onOpenEncounters = { screen = Screen.Encounters },
            onOpenStories = { screen = Screen.Stories },
            onOpenSettings = { screen = Screen.Settings }
        )
        is Screen.Map -> MapScreen(onBack = { screen = Screen.Home })
        is Screen.Travel -> TravelScreen(
            app = app,
            onMeetCharacter = { character -> screen = Screen.Dialogue(character) },
            onBack = { screen = Screen.Home }
        )
        is Screen.Dialogue -> DialogueScreen(
            app = app,
            character = s.character,
            onFinished = { screen = Screen.Encounters }
        )
        is Screen.Encounters -> EncountersScreen(
            app = app,
            onBack = { screen = Screen.Home }
        )
        is Screen.Stories -> StoriesScreen(app = app, onBack = { screen = Screen.Home })
        is Screen.Settings -> SettingsScreen(
            app = app,
            onBack = { screen = Screen.Home },
            onSettingsChanged = { settings ->
                TravelEngine.encounterFrequency = settings.encounterFrequency
                TravelEngine.worldTone = settings.worldTone
            }
        )
    }
}
