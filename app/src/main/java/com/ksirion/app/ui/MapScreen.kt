package com.ksirion.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ksirion.app.domain.world.World

/** Карта — упрощение: список территорий с описаниями (графики нет). */
@Composable
fun MapScreen(onBack: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Карта мира", fontSize = 24.sp)
        World.regions.forEach { region ->
            Card {
                Column(Modifier.padding(12.dp)) {
                    Text(region.name, fontSize = 18.sp)
                    Text(region.description, fontSize = 13.sp)
                    Text("Климат: ${region.climate}", fontSize = 12.sp)
                }
            }
        }
        Button(onClick = onBack) { Text("Назад") }
    }
}
