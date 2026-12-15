package com.ksirion.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ksirion.app.KsirionApplication
import com.ksirion.app.core.error.Severity
import com.ksirion.app.data.db.EncounterEntity

/** Список прошлых встреч героя (ТЗ «Пункт 6»). */
@Composable
fun EncountersScreen(app: KsirionApplication, onBack: () -> Unit) {
    var encounters by remember { mutableStateOf<List<EncounterEntity>>(emptyList()) }

    LaunchedEffect(Unit) {
        encounters = app.errorHandler.soft("Не удалось загрузить встречи") {
            app.journalService.recentEncounters(30)
        } ?: emptyList()
    }

    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Встречи", fontSize = 24.sp)
        LazyColumn(modifier = Modifier.weight(1f)) {
            items(encounters) { e ->
                Card(Modifier.padding(vertical = 4.dp)) {
                    Column(Modifier.padding(12.dp)) {
                        Text(e.placeDescription, fontSize = 15.sp)
                        Text(e.narrative, fontSize = 12.sp, maxLines = 4)
                    }
                }
            }
        }
        Button(onClick = onBack) { Text("Назад") }
    }
}
