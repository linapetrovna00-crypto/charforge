package com.ksirion.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ksirion.app.KsirionApplication
import com.ksirion.app.core.settings.GrunnarSettings
import com.ksirion.app.domain.travel.TravelEngine
import kotlinx.coroutines.launch

/** Настройки «Груннара» (ТЗ «Пункт 7»): тон мира, частота встреч, копии и восстановление. */
@Composable
fun SettingsScreen(
    app: KsirionApplication,
    onBack: () -> Unit,
    onSettingsChanged: (GrunnarSettings) -> Unit
) {
    val scope = rememberCoroutineScope()
    val current = remember { app.settings.read() }
    var worldTone by remember { mutableStateOf(current.worldTone) }
    var frequency by remember { mutableFloatStateOf(current.encounterFrequency.toFloat()) }
    var status by remember { mutableStateOf("") }
    var confirmRestore by remember { mutableStateOf(false) }

    fun applyAndReport(settings: GrunnarSettings) {
        // Настройки применяются к движку сразу, а не только сохраняются.
        TravelEngine.applyGrunnar(settings.worldTone, settings.encounterFrequency)
        onSettingsChanged(settings)
    }

    Column(
        Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Настройки Груннара", fontSize = 24.sp)

        Text("Тон мира: $worldTone", fontSize = 16.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            com.ksirion.app.core.settings.AppSettings.WORLD_TONES.forEach { tone ->
                Button(onClick = { worldTone = tone }) { Text(tone) }
            }
        }

        LabeledSlider(
            label = "Частота встреч: ${frequency.toInt()}",
            value = frequency,
            onValueChange = { frequency = it }
        )

        Button(onClick = {
            val settings = GrunnarSettings(worldTone, frequency.toInt())
            app.settings.save(settings)
            applyAndReport(settings)
            status = "Настройки сохранены и применены"
        }) { Text("Сохранить настройки") }

        Text("Резервные копии", fontSize = 18.sp)
        Button(onClick = {
            scope.launch {
                val file = app.errorHandler.persistent("Не удалось создать копию") {
                    app.backupManager.createBackup()
                }
                status = if (file != null) "Копия создана: ${file?.name}" else "Не удалось создать копию"
            }
        }) { Text("Создать копию сейчас") }

        Button(onClick = {
            if (app.backupManager.listBackups().isNotEmpty()) confirmRestore = true
            else status = "Копий пока нет"
        }) { Text("Восстановить последнюю копию") }

        if (confirmRestore) {
            AlertDialog(
                onDismissRequest = { confirmRestore = false },
                title = { Text("Восстановить копию?") },
                text = { Text("Текущие персонажи, встречи, истории и настройки будут заменены данными из последней копии. Отменить это будет нельзя.") },
                confirmButton = {
                    TextButton(onClick = {
                        confirmRestore = false
                        scope.launch {
                            val latest = app.backupManager.listBackups().firstOrNull()
                            if (latest == null) {
                                status = "Копий пока нет"
                            } else {
                                val restored = app.errorHandler.persistent("Не удалось восстановить копию") {
                                    app.backupManager.restoreFrom(latest)
                                }
                                if (restored != null) {
                                    // Настройки из копии применяются к движку сразу.
                                    val s = app.settings.read()
                                    applyAndReport(s)
                                    status = "Восстановлено записей: $restored. Настройки Груннара применены."
                                } else {
                                    status = "Восстановление не удалось, база не изменена"
                                }
                            }
                        }
                    }) { Text("Восстановить") }
                },
                dismissButton = {
                    TextButton(onClick = { confirmRestore = false }) { Text("Отмена") }
                }
            )
        }

        if (status.isNotBlank()) Text(status, fontSize = 13.sp)

        Button(onClick = onBack) { Text("Назад") }
    }
}

@Composable
private fun LabeledSlider(label: String, value: Float, onValueChange: (Float) -> Unit) {
    Column {
        Text(label, fontSize = 14.sp)
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = 1f..5f,
            steps = 3
        )
    }
}
