package com.ksirion.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ksirion.app.KsirionApplication
import com.ksirion.app.core.settings.GrunnarSettings

/** Настройки «Груннара» (ТЗ «Пункт 7»): тон мира и частота встреч. */
@Composable
fun SettingsScreen(
    app: KsirionApplication,
    onBack: () -> Unit,
    onFrequencyChanged: (Int) -> Unit
) {
    val current = remember { app.settings.read() }
    var worldTone by remember { mutableStateOf(current.worldTone) }
    var frequency by remember { mutableFloatStateOf(current.encounterFrequency.toFloat()) }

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
            onFrequencyChanged(settings.encounterFrequency)
            onBack()
        }) { Text("Сохранить") }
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
