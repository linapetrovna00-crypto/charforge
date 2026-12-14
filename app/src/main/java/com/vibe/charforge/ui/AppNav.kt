package com.vibe.charforge.ui

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.NavType
import com.vibe.charforge.ui.screens.BackupScreen
import com.vibe.charforge.ui.screens.CardScreen
import com.vibe.charforge.ui.screens.CreateScreen
import com.vibe.charforge.ui.screens.EditScreen
import com.vibe.charforge.ui.screens.HistoryScreen
import com.vibe.charforge.ui.screens.LibraryScreen
import com.vibe.charforge.ui.screens.MainMenuScreen
import com.vibe.charforge.ui.screens.SettingsScreen

object Routes {
    const val MAIN = "main"
    const val CREATE = "create"
    const val DRAFT = "draft"
    const val CARD = "card/{id}"
    const val EDIT = "edit/{id}"
    const val LIBRARY = "library"
    const val HISTORY = "history"
    const val SETTINGS = "settings"
    const val BACKUP = "backup"

    fun card(id: Long) = "card/$id"
    fun edit(id: Long) = "edit/$id"
}

@Composable
fun AppNav() {
    val nav = rememberNavController()
    NavHost(navController = nav, startDestination = Routes.MAIN) {
        composable(Routes.MAIN) { MainMenuScreen(nav) }
        composable(Routes.CREATE) { CreateScreen(nav) }
        composable(Routes.DRAFT) { CardScreen(nav, characterId = -1L) }
        composable(
            Routes.CARD,
            arguments = listOf(navArgument("id") { type = NavType.LongType })
        ) { entry ->
            CardScreen(nav, characterId = entry.arguments?.getLong("id") ?: -1L)
        }
        composable(
            Routes.EDIT,
            arguments = listOf(navArgument("id") { type = NavType.LongType })
        ) { entry ->
            EditScreen(nav, characterId = entry.arguments?.getLong("id") ?: -1L)
        }
        composable(Routes.LIBRARY) { LibraryScreen(nav) }
        composable(Routes.HISTORY) { HistoryScreen(nav) }
        composable(Routes.SETTINGS) { SettingsScreen(nav) }
        composable(Routes.BACKUP) { BackupScreen(nav) }
    }
}
