package com.ksirion.app.core.settings

import android.content.Context

/**
 * Настройки «Груннара» (ТЗ «Пункт 7»): сложность мира и частота встреч.
 * Хранятся в SharedPreferences, приложению интернет не нужен.
 */
data class GrunnarSettings(
    val worldTone: String = "спокойный",
    val encounterFrequency: Int = 3
)

class AppSettings(context: Context) {

    private val prefs = context.getSharedPreferences("ksirion_settings", Context.MODE_PRIVATE)

    companion object {
        const val KEY_WORLD_TONE = "world_tone"
        const val KEY_ENCOUNTER_FREQUENCY = "encounter_frequency"
        val WORLD_TONES = listOf("спокойный", "обычный", "суровый")
    }

    fun read(): GrunnarSettings = GrunnarSettings(
        worldTone = prefs.getString(KEY_WORLD_TONE, "спокойный") ?: "спокойный",
        encounterFrequency = prefs.getInt(KEY_ENCOUNTER_FREQUENCY, 3).coerceIn(1, 5)
    )

    fun save(settings: GrunnarSettings) {
        prefs.edit()
            .putString(KEY_WORLD_TONE, settings.worldTone)
            .putInt(KEY_ENCOUNTER_FREQUENCY, settings.encounterFrequency)
            .apply()
    }
}
