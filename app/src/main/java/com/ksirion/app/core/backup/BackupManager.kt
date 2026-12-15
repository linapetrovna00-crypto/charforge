package com.ksirion.app.core.backup

import android.content.Context
import com.ksirion.app.core.settings.AppSettings
import com.ksirion.app.data.db.CharacterEntity
import com.ksirion.app.data.db.EncounterEntity
import com.ksirion.app.data.db.KsirionDatabase
import com.ksirion.app.data.db.ProgressEntity
import com.ksirion.app.data.db.StoryEntity
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Ежедневный бэкап базы и настроек в JSON-файл (ТЗ «Пункт 7»).
 * Копия содержит ВСЕ данные проекта: персонажей (все характеристики),
 * встречи, истории, прогресс и настройки «Груннара».
 * Восстановление: restoreFrom(file) очищает таблицы и возвращает данные из копии.
 */
class BackupManager(
    private val context: Context,
    private val database: KsirionDatabase,
    private val settings: AppSettings
) {

    companion object {
        const val MAX_COPIES = 7
        const val LAST_BACKUP_KEY = "last_backup_at"
        const val DAY_MS = 24 * 60 * 60 * 1000L
        const val FORMAT_VERSION = 2
    }

    suspend fun runDailyBackupIfNeeded(now: Long = System.currentTimeMillis()) {
        val last = lastBackupAt()
        if (last == null || now - last >= DAY_MS) {
            createBackup(now)
            saveLastBackupAt(now)
        }
    }

    /** Создаёт копию и возвращает файл. Вызывается также вручную из настроек. */
    suspend fun createBackup(now: Long = System.currentTimeMillis()): File {
        val dir = backupDir()
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.ROOT).format(Date(now))
        val file = File(dir, "ksirion_backup_$stamp.json")
        file.writeText(buildJson(now))
        pruneOldCopies(dir)
        return file
    }

    /** Список доступных копий, новые сверху. */
    fun listBackups(): List<File> =
        backupDir().listFiles { f -> f.name.startsWith("ksirion_backup_") }
            ?.sortedByDescending { it.name } ?: emptyList()

    /**
     * Восстановление из копии: очищает таблицы и возвращает персонажей,
     * встречи, истории, прогресс и настройки. Возвращает число восстановленных записей.
     */
    suspend fun restoreFrom(file: File): Int {
        val root = JSONObject(file.readText())
        require(root.optInt("version", 0) >= 1) { "Неизвестный формат копии" }

        database.characterDao().clear()
        database.encounterDao().clear()
        database.storyDao().clear()
        database.progressDao().clear()

        var count = 0

        val characters = root.optJSONArray("characters") ?: JSONArray()
        val characterRows = mutableListOf<CharacterEntity>()
        for (i in 0 until characters.length()) {
            val o = characters.getJSONObject(i)
            characterRows += CharacterEntity(
                id = o.getLong("id"),
                firstName = o.getString("firstName"),
                lastName = o.getString("lastName"),
                gender = o.getString("gender"),
                age = o.getInt("age"),
                raceId = o.getString("raceId"),
                raceName = o.getString("raceName"),
                birthplace = o.getString("birthplace"),
                appearance = o.getString("appearance"),
                clothing = o.getString("clothing"),
                profession = o.getString("profession"),
                personality = o.getString("personality"),
                habitsAndHobbies = o.getString("habitsAndHobbies"),
                maritalStatus = o.getString("maritalStatus"),
                skills = o.getString("skills"),
                preferences = o.getString("preferences"),
                abilityName = o.getString("abilityName"),
                abilityKnownToSelf = o.getBoolean("abilityKnownToSelf"),
                abilityCanDevelop = o.getBoolean("abilityCanDevelop"),
                abilityEaseOfUse = o.getInt("abilityEaseOfUse"),
                abilityManifestation = o.getString("abilityManifestation"),
                createdAt = o.optLong("createdAt", 0L)
            )
        }
        if (characterRows.isNotEmpty()) database.characterDao().insertAll(characterRows)
        count += characterRows.size

        // Карта старых id встреч не нужна: встречи ссылаются на персонажа по id.
        val idMap = characterRows.associate { it.id to it.id }

        val encounters = root.optJSONArray("encounters") ?: JSONArray()
        val encounterRows = mutableListOf<EncounterEntity>()
        for (i in 0 until encounters.length()) {
            val o = encounters.getJSONObject(i)
            encounterRows += EncounterEntity(
                id = o.getLong("id"),
                characterId = idMap[o.getLong("characterId")] ?: 0L,
                regionId = o.getString("regionId"),
                placeDescription = o.getString("placeDescription"),
                timeOfDay = o.getString("timeOfDay"),
                season = o.getString("season"),
                narrative = o.getString("narrative"),
                dialogueLog = o.getString("dialogueLog"),
                timestamp = o.getLong("timestamp")
            )
        }
        if (encounterRows.isNotEmpty()) database.encounterDao().insertAll(encounterRows)
        count += encounterRows.size

        val stories = root.optJSONArray("stories") ?: JSONArray()
        val storyRows = mutableListOf<StoryEntity>()
        for (i in 0 until stories.length()) {
            val o = stories.getJSONObject(i)
            storyRows += StoryEntity(
                id = o.getLong("id"),
                encounterId = o.getLong("encounterId"),
                title = o.getString("title"),
                body = o.getString("body"),
                timestamp = o.getLong("timestamp")
            )
        }
        if (storyRows.isNotEmpty()) database.storyDao().insertAll(storyRows)
        count += storyRows.size

        val progress = root.optJSONArray("progress") ?: JSONArray()
        for (i in 0 until progress.length()) {
            val o = progress.getJSONObject(i)
            database.progressDao().upsert(ProgressEntity(o.getString("key"), o.getString("value")))
        }

        // Настройки Груннара.
        root.optJSONObject("settings")?.let { s ->
            settings.save(
                com.ksirion.app.core.settings.GrunnarSettings(
                    worldTone = s.optString("worldTone", "спокойный"),
                    encounterFrequency = s.optInt("encounterFrequency", 3)
                )
            )
        }

        return count
    }

    private suspend fun buildJson(now: Long): String {
        val characters = JSONArray()
        database.characterDao().all().forEach { c ->
            characters.put(
                JSONObject()
                    .put("id", c.id)
                    .put("firstName", c.firstName)
                    .put("lastName", c.lastName)
                    .put("gender", c.gender)
                    .put("age", c.age)
                    .put("raceId", c.raceId)
                    .put("raceName", c.raceName)
                    .put("birthplace", c.birthplace)
                    .put("appearance", c.appearance)
                    .put("clothing", c.clothing)
                    .put("profession", c.profession)
                    .put("personality", c.personality)
                    .put("habitsAndHobbies", c.habitsAndHobbies)
                    .put("maritalStatus", c.maritalStatus)
                    .put("skills", c.skills)
                    .put("preferences", c.preferences)
                    .put("abilityName", c.abilityName)
                    .put("abilityKnownToSelf", c.abilityKnownToSelf)
                    .put("abilityCanDevelop", c.abilityCanDevelop)
                    .put("abilityEaseOfUse", c.abilityEaseOfUse)
                    .put("abilityManifestation", c.abilityManifestation)
                    .put("createdAt", c.createdAt)
            )
        }
        val encounters = JSONArray()
        database.encounterDao().snapshot().forEach { e: EncounterEntity ->
            encounters.put(
                JSONObject()
                    .put("id", e.id)
                    .put("characterId", e.characterId)
                    .put("regionId", e.regionId)
                    .put("placeDescription", e.placeDescription)
                    .put("timeOfDay", e.timeOfDay)
                    .put("season", e.season)
                    .put("narrative", e.narrative)
                    .put("dialogueLog", e.dialogueLog)
                    .put("timestamp", e.timestamp)
            )
        }
        val stories = JSONArray()
        database.storyDao().snapshot().forEach { s: StoryEntity ->
            stories.put(
                JSONObject()
                    .put("id", s.id)
                    .put("encounterId", s.encounterId)
                    .put("title", s.title)
                    .put("body", s.body)
                    .put("timestamp", s.timestamp)
            )
        }
        val progress = JSONArray()
        database.progressDao().all().forEach { p ->
            progress.put(JSONObject().put("key", p.key).put("value", p.value))
        }
        val grunnar = settings.read()
        return JSONObject()
            .put("version", FORMAT_VERSION)
            .put("createdAt", now)
            .put("characters", characters)
            .put("encounters", encounters)
            .put("stories", stories)
            .put("progress", progress)
            .put("settings", JSONObject()
                .put("worldTone", grunnar.worldTone)
                .put("encounterFrequency", grunnar.encounterFrequency))
            .toString(2)
    }

    private fun backupDir(): File =
        File(context.filesDir, KsirionDatabase.BACKUP_DIR).apply { mkdirs() }

    private fun pruneOldCopies(dir: File) {
        val copies = dir.listFiles { f -> f.name.startsWith("ksirion_backup_") }?.sortedBy { it.name } ?: return
        if (copies.size > MAX_COPIES) {
            copies.take(copies.size - MAX_COPIES).forEach { it.delete() }
        }
    }

    suspend fun lastBackupAt(): Long? {
        val row = database.progressDao().get(LAST_BACKUP_KEY) ?: return null
        return row.value.toLongOrNull()
    }

    private suspend fun saveLastBackupAt(now: Long) {
        database.progressDao().upsert(ProgressEntity(LAST_BACKUP_KEY, now.toString()))
    }
}
