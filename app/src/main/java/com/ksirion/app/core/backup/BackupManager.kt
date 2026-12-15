package com.ksirion.app.core.backup

import android.content.Context
import androidx.room.withTransaction
import com.ksirion.app.core.settings.AppSettings
import com.ksirion.app.core.settings.GrunnarSettings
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
 *
 * Поддерживается ровно один формат — версия $FORMAT_VERSION. Ранние форматы
 * (в том числе черновая версия 1, где встречи и истории хранились урезанно)
 * не содержат всех обязательных полей, поэтому сознательно отклоняются
 * с понятным сообщением, а не разбираются частично.
 *
 * Восстановление безопасно: файл сначала полностью разбирается и
 * проверяется, затем данные заменяются в одной транзакции Room — при любой
 * ошибке исходная база остаётся нетронутой.
 */
class BackupManager(
    private val context: Context,
    private val database: KsirionDatabase,
    private val settings: AppSettings
) {

    /** Разобранная и проверенная копия: готовые строки для вставки. */
    data class BackupContent(
        val characters: List<CharacterEntity>,
        val encounters: List<EncounterEntity>,
        val stories: List<StoryEntity>,
        val progress: List<ProgressEntity>,
        val grunnar: GrunnarSettings
    )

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
     * Безопасное восстановление: 1) файл полностью разбирается и проверяется
     * без изменения базы; 2) данные заменяются в одной транзакции — при
     * ошибке база откатывается к исходному состоянию; 3) настройки Груннара
     * сохраняются и возвращаются вызывающему коду для немедленного применения.
     * Возвращает число восстановленных записей.
     */
    suspend fun restoreFrom(file: File): Int {
        val content = parseBackup(file.readText())
        var count = 0
        withTransaction(database) {
            database.characterDao().clear()
            database.encounterDao().clear()
            database.storyDao().clear()
            database.progressDao().clear()

            if (content.characters.isNotEmpty()) database.characterDao().insertAll(content.characters)
            if (content.encounters.isNotEmpty()) database.encounterDao().insertAll(content.encounters)
            if (content.stories.isNotEmpty()) database.storyDao().insertAll(content.stories)
            content.progress.forEach { database.progressDao().upsert(it) }
            count = content.characters.size + content.encounters.size + content.stories.size
        }
        settings.save(content.grunnar)
        return count
    }

    // ---------- Разбор и проверка копии (не меняет базу) ----------

    internal fun parseBackup(json: String): BackupContent {
        val root = try {
            JSONObject(json)
        } catch (e: Exception) {
            throw IllegalArgumentException("Файл копии не является корректным JSON", e)
        }
        val formatVersion = root.optInt("version", 0)
        require(formatVersion == FORMAT_VERSION) {
            "Формат копии версии $formatVersion не поддерживается. " +
                "Поддерживается только версия $FORMAT_VERSION — полная копия, созданная текущей версией приложения. " +
                "Старые черновые копии (версия 1) не содержат всех обязательных полей и не могут быть восстановлены."
        }

        val characters = mutableListOf<CharacterEntity>()
        val charactersArray = reqArray(root, "characters")
        for (i in 0 until charactersArray.length()) {
            val o = charactersArray.getJSONObject(i)
            characters += CharacterEntity(
                id = reqLong(o, "id"),
                firstName = reqString(o, "firstName"),
                lastName = reqString(o, "lastName"),
                gender = reqString(o, "gender"),
                age = reqInt(o, "age"),
                raceId = reqString(o, "raceId"),
                raceName = reqString(o, "raceName"),
                birthplace = reqString(o, "birthplace"),
                appearance = reqString(o, "appearance"),
                clothing = reqString(o, "clothing"),
                profession = reqString(o, "profession"),
                personality = reqString(o, "personality"),
                habitsAndHobbies = reqString(o, "habitsAndHobbies"),
                maritalStatus = reqString(o, "maritalStatus"),
                skills = reqString(o, "skills"),
                preferences = reqString(o, "preferences"),
                abilityName = reqString(o, "abilityName"),
                abilityKnownToSelf = reqBool(o, "abilityKnownToSelf"),
                abilityCanDevelop = reqBool(o, "abilityCanDevelop"),
                abilityEaseOfUse = reqInt(o, "abilityEaseOfUse"),
                abilityManifestation = reqString(o, "abilityManifestation"),
                createdAt = reqLong(o, "createdAt")
            )
        }

        val encounters = mutableListOf<EncounterEntity>()
        val encountersArray = reqArray(root, "encounters")
        val characterIds = characters.map { it.id }.toSet()
        for (i in 0 until encountersArray.length()) {
            val o = encountersArray.getJSONObject(i)
            val characterId = reqLong(o, "characterId")
            require(characterIds.contains(characterId) || characterId == 0L) {
                "Встреча $i ссылается на отсутствующего персонажа $characterId"
            }
            encounters += EncounterEntity(
                id = reqLong(o, "id"),
                characterId = characterId,
                regionId = reqString(o, "regionId"),
                placeDescription = reqString(o, "placeDescription"),
                timeOfDay = reqString(o, "timeOfDay"),
                season = reqString(o, "season"),
                narrative = reqString(o, "narrative"),
                dialogueLog = reqString(o, "dialogueLog"),
                timestamp = reqLong(o, "timestamp")
            )
        }

        val stories = mutableListOf<StoryEntity>()
        val storiesArray = reqArray(root, "stories")
        for (i in 0 until storiesArray.length()) {
            val o = storiesArray.getJSONObject(i)
            stories += StoryEntity(
                id = reqLong(o, "id"),
                encounterId = reqLong(o, "encounterId"),
                title = reqString(o, "title"),
                body = reqString(o, "body"),
                timestamp = reqLong(o, "timestamp")
            )
        }

        val progress = mutableListOf<ProgressEntity>()
        val progressArray = reqArray(root, "progress")
        for (i in 0 until progressArray.length()) {
            val o = progressArray.getJSONObject(i)
            progress += ProgressEntity(reqString(o, "key"), reqString(o, "value"))
        }

        val settingsJson = root.optJSONObject("settings")
            ?: throw IllegalArgumentException("В копии отсутствуют настройки Груннара")
        val grunnar = GrunnarSettings(
            worldTone = reqString(settingsJson, "worldTone"),
            encounterFrequency = reqInt(settingsJson, "encounterFrequency")
        )
        require(grunnar.encounterFrequency in 1..5) { "Недопустимая частота встреч: ${grunnar.encounterFrequency}" }

        return BackupContent(characters, encounters, stories, progress, grunnar)
    }

    private fun reqArray(root: JSONObject, key: String): JSONArray {
        require(root.has(key) && root.get(key) is JSONArray) { "В копии отсутствует массив $key" }
        return root.getJSONArray(key)
    }

    private fun reqString(o: JSONObject, key: String): String {
        require(o.has(key) && !o.isNull(key)) { "Отсутствует поле $key" }
        return o.getString(key)
    }

    private fun reqLong(o: JSONObject, key: String): Long {
        require(o.has(key) && !o.isNull(key)) { "Отсутствует поле $key" }
        return o.getLong(key)
    }

    private fun reqInt(o: JSONObject, key: String): Int {
        require(o.has(key) && !o.isNull(key)) { "Отсутствует поле $key" }
        return o.getInt(key)
    }

    private fun reqBool(o: JSONObject, key: String): Boolean {
        require(o.has(key) && !o.isNull(key)) { "Отсутствует поле $key" }
        return o.getBoolean(key)
    }

    // ---------- Создание копии ----------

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
