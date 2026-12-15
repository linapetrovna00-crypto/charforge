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
import com.ksirion.app.data.db.StoryEntity

/** Дневник-книга: истории встреч (ТЗ «Пункт 6»). */
@Composable
fun StoriesScreen(app: KsirionApplication, onBack: () -> Unit) {
    var stories by remember { mutableStateOf<List<StoryEntity>>(emptyList()) }

    LaunchedEffect(Unit) {
        stories = app.errorHandler.soft("Не удалось загрузить истории") {
            app.database.storyDao().snapshot().take(30)
        } ?: emptyList()
    }

    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Дневник-книга", fontSize = 24.sp)
        LazyColumn(modifier = Modifier.weight(1f)) {
            items(stories) { s ->
                Card(Modifier.padding(vertical = 4.dp)) {
                    Column(Modifier.padding(12.dp)) {
                        Text(s.title, fontSize = 16.sp)
                        Text(s.body, fontSize = 12.sp, maxLines = 6)
                    }
                }
            }
        }
        Button(onClick = onBack) { Text("Назад") }
    }
}
