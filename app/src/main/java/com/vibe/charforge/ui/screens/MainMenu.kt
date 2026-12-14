package com.vibe.charforge.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.vibe.charforge.ui.Routes

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainMenuScreen(nav: NavController) {
    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Кузница Персонажей") })
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            BigMenuButton("Создать персонажа") { nav.navigate(Routes.CREATE) }
            BigMenuButton("Моя библиотека") { nav.navigate(Routes.LIBRARY) }
            BigMenuButton("История генераций") { nav.navigate(Routes.HISTORY) }
            BigMenuButton("Настройки") { nav.navigate(Routes.SETTINGS) }
            BigMenuButton("Резервная копия") { nav.navigate(Routes.BACKUP) }
            Spacer(Modifier.height(8.dp))
            Text(
                "Локальный генератор фэнтези- и аниме-персонажей.\nБез интернета, ИИ и серверов.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun BigMenuButton(label: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
    ) { Text(label, style = MaterialTheme.typography.titleMedium) }
}
