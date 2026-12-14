package com.vibe.charforge.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.vibe.charforge.data.CharacterRecord
import com.vibe.charforge.data.Repository
import com.vibe.charforge.generator.TextBuilder
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditScreen(nav: NavController, characterId: Long) {
    val scope = rememberCoroutineScope()
    val values = remember { mutableStateMapOf<String, String>() }
    var extendedPsych by remember { mutableStateOf(true) }
    var loaded by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }

    LaunchedEffect(characterId) {
        val rec = Repository.characters.byId(characterId)
        if (rec == null) { nav.popBackStack(); return@LaunchedEffect }
        rec.fields().forEach { (k, v) -> values[k] = v }
        extendedPsych = rec.extendedPsych
        name = rec.name
        loaded = true
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Редактирование") },
                navigationIcon = {
                    IconButton(onClick = { nav.popBackStack() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад") }
                }
            )
        }
    ) { padding ->
        if (!loaded) return@Scaffold
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    values["name"] = it
                },
                label = { Text("Имя персонажа") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            for (section in TextBuilder.sections(values.toMap(), extendedPsych)) {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(section.title, style = MaterialTheme.typography.titleMedium)
                        for (line in section.items) {
                            if (line.key == "name") continue
                            OutlinedTextField(
                                value = values[line.key] ?: line.value,
                                onValueChange = { values[line.key] = it },
                                label = { Text(line.label) },
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 2
                            )
                        }
                    }
                }
            }

            Button(
                onClick = {
                    scope.launch {
                        val rec = Repository.characters.byId(characterId) ?: return@launch
                        Repository.characters.update(
                            rec.copy(
                                name = values["name"] ?: rec.name,
                                race = values["race"] ?: rec.race,
                                fieldsJson = CharacterRecord.encode(values.toMap()),
                                updatedAt = System.currentTimeMillis()
                            )
                        )
                        nav.popBackStack()
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Сохранить изменения") }
        }
    }
}
