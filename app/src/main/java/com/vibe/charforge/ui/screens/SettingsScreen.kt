package com.vibe.charforge.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.vibe.charforge.data.CustomRaceRecord
import com.vibe.charforge.data.Repository
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(nav: NavController) {
    val scope = rememberCoroutineScope()
    val races by Repository.customRaces.observeAll().collectAsState(initial = emptyList())
    var editing by remember { mutableStateOf<CustomRaceRecord?>(null) }
    var creating by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<CustomRaceRecord?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Свои расы") },
                navigationIcon = {
                    IconButton(onClick = { nav.popBackStack() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад") }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { creating = true }) {
                Icon(Icons.Filled.Add, "Добавить расу")
            }
        }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                "Свои расы участвуют в генерации наравне со встроенными. Через запятую можно задать тона кожи, цвета волос и глаз, особые черты и имена.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (races.isEmpty()) {
                Text("Пока нет своих рас. Нажмите «+», чтобы добавить.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(races, key = { it.id }) { race ->
                    Card(Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(12.dp)) {
                            Column(Modifier.weight(1f)) {
                                Text(race.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Климат: ${race.climate}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                TextButton(onClick = { editing = race }) { Text("Изменить") }
                            }
                            IconButton(onClick = { pendingDelete = race }) {
                                Icon(Icons.Filled.Delete, "Удалить расу")
                            }
                        }
                    }
                }
            }
        }
    }

    if (creating || editing != null) {
        RaceEditDialog(
            initial = editing,
            onDismiss = { creating = false; editing = null },
            onSave = { record ->
                scope.launch {
                    if (record.id == 0L) Repository.customRaces.insert(record)
                    else Repository.customRaces.update(record)
                    creating = false
                    editing = null
                }
            }
        )
    }

    pendingDelete?.let { race ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Удалить расу?") },
            text = { Text("Раса «${race.name}» больше не будет встречаться при генерации.") },
            confirmButton = {
                TextButton(onClick = {
                    pendingDelete = null
                    scope.launch { Repository.customRaces.delete(race) }
                }) { Text("Удалить") }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Отмена") } }
        )
    }
}

@Composable
private fun RaceEditDialog(
    initial: CustomRaceRecord?,
    onDismiss: () -> Unit,
    onSave: (CustomRaceRecord) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var skin by remember { mutableStateOf(initial?.skinTones ?: "") }
    var hair by remember { mutableStateOf(initial?.hairColors ?: "") }
    var eyes by remember { mutableStateOf(initial?.eyeColors ?: "") }
    var special by remember { mutableStateOf(initial?.specialFeatures ?: "") }
    var names by remember { mutableStateOf(initial?.names ?: "") }
    var climate by remember { mutableStateOf(initial?.climate ?: "любой") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Новая раса" else "Изменить расу") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Название расы") }, singleLine = true)
                OutlinedTextField(value = skin, onValueChange = { skin = it }, label = { Text("Тоны кожи (через запятую)") }, minLines = 1)
                OutlinedTextField(value = hair, onValueChange = { hair = it }, label = { Text("Цвета волос (через запятую)") }, minLines = 1)
                OutlinedTextField(value = eyes, onValueChange = { eyes = it }, label = { Text("Цвета глаз (через запятую)") }, minLines = 1)
                OutlinedTextField(value = special, onValueChange = { special = it }, label = { Text("Особые черты (через запятую)") }, minLines = 1)
                OutlinedTextField(value = names, onValueChange = { names = it }, label = { Text("Имена (через запятую)") }, minLines = 1)
                OutlinedTextField(value = climate, onValueChange = { climate = it }, label = { Text("Климат: любой / холодный / умеренный / жаркий") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(
                            CustomRaceRecord(
                                id = initial?.id ?: 0,
                                name = name.trim(),
                                skinTones = skin, hairColors = hair, eyeColors = eyes,
                                specialFeatures = special, names = names, climate = climate.trim().lowercase()
                            )
                        )
                    }
                }
            ) { Text("Сохранить") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
    )
}
