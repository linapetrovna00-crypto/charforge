package com.ksirion.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun HomeScreen(
    onOpenMap: () -> Unit,
    onOpenTravel: () -> Unit,
    onOpenEncounters: () -> Unit,
    onOpenStories: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Ксирион", fontSize = 32.sp)
        Text("Офлайн-мир живых персонажей", fontSize = 14.sp)
        Button(onClick = onOpenTravel) { Text("Путешествие") }
        Button(onClick = onOpenMap) { Text("Карта") }
        Button(onClick = onOpenEncounters) { Text("Встречи") }
        Button(onClick = onOpenStories) { Text("Истории") }
        Button(onClick = onOpenSettings) { Text("Настройки Груннара") }
    }
}
