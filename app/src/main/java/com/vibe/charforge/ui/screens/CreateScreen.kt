package com.vibe.charforge.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.vibe.charforge.data.CharacterRecord
import com.vibe.charforge.data.Repository
import com.vibe.charforge.generator.Generator
import com.vibe.charforge.ui.DraftHolder
import com.vibe.charforge.ui.Routes
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateScreen(nav: NavController) {
    val scope = rememberCoroutineScope()
    var extendedPsych by remember { mutableStateOf(DraftHolder.extendedPsych) }
    var raceCount by remember { mutableStateOf(0) }

    LaunchedEffect(Unit) {
        raceCount = Repository.allRaces().size
    }

    fun startGeneration(category: Generator.Category? = null) {
        scope.launch {
            val races = Repository.allRaces()
            DraftHolder.extendedPsych = extendedPsych
            if (category == null) {
                DraftHolder.generateFull(races)
                Repository.history.insert(
                    com.vibe.charforge.data.HistoryRecord(
                        name = DraftHolder.fields["name"] ?: "Безымянный",
                        fieldsJson = CharacterRecord.encode(DraftHolder.fields.toMap()),
                        extendedPsych = extendedPsych
                    )
                )
                Repository.history.trim()
            } else {
                for (key in category.fields) {
                    if (Generator.isExtended(key) && !extendedPsych) continue
                    if (key in DraftHolder.locks) continue
                    DraftHolder.fields[key] = Generator.generateField(key, DraftHolder.fields, races)
                }
            }
            nav.navigate(Routes.DRAFT)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Создание персонажа") },
                navigationIcon = {
                    IconButton(onClick = { nav.popBackStack() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад") }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(Modifier.fillMaxWidth()) {
                Row(
                    Modifier.padding(12.dp).fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Расширенная психология", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Противоречия, скрытые желания, триггеры и реакции на стресс",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = extendedPsych, onCheckedChange = { extendedPsych = it })
                }
            }

            Button(
                onClick = { startGeneration() },
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
            ) { Text("Полная генерация персонажа", style = MaterialTheme.typography.titleMedium) }

            Text(
                "Или сгенерируйте только отдельные категории:",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            for (category in Generator.categories) {
                if (category.title == "Психология" && !extendedPsych) {
                    OutlinedButton(
                        onClick = { startGeneration(category) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("${category.title} (обычный режим)") }
                } else {
                    OutlinedButton(
                        onClick = { startGeneration(category) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(category.title) }
                }
            }

            Text(
                "Всего $raceCount рас в базе. Совместимость расы, региона, климата, культуры и одежды проверяется автоматически.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
