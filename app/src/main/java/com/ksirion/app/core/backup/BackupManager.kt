package com.ksirion.app.core.backup

import android.content.Context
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
 * Ежедневный бэкап базы в JSON-файл (ТЗ «Пункт 7»).
 * Копии хранятся в каталоге files/backups, максимум 7 последних.
 */
class BackupManager(
    private val context: Context,
    private val database: KsirionDatabase
) {

    companion object {
        const val MAX_COPIES = 7
        const val LAST_BACKUP_KEY = "last_backup_at"
        const val DAY_MS = 24 * 60 * 60 * 1000L
    }

    suspend fun runDailyBackupIfNeeded(now: Long = System.currentTimeMillis()) {
        val last = lastBackupAt()
        if (last == null || now - last >= DAY_MS) {
            createBackup(now)
            saveLastBackupAt(now)
        }
    }

    suspend fun createBackup(now: Long = System.currentTimeMillis()): File {
        val dir = File(context.filesDir, KsirionDatabase.BACKUP_DIR).apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.ROOT).format(Date(now))
        val file = File(dir, "ksirion_backup_$stamp.json")
        file.writeText(buildJson())
        pruneOldCopies(dir)
        return file
    }

    private suspend fun buildJson(): String {
        val characters = JSONArray()
        database.characterDao().all().forEach { c ->
            characters.put(JSONObject().put("name", "${c.firstName} ${c.lastName}").put("race", c.raceName))
        }
        val encounters = JSONArray()
        database.encounterDao().snapshot().forEach { e: EncounterEntity ->
            encounters.put(JSONObject().put("narrative", e.narrative).put("at", e.timestamp))
        }
        val stories = JSONArray()
        database.storyDao().snapshot().forEach { s: StoryEntity ->
            stories.put(JSONObject().put("title", s.title).put("body", s.body))
        }
        return JSONObject()
            .put("version", 1)
            .put("characters", characters)
            .put("encounters", encounters)
            .put("stories", stories)
            .toString(2)
    }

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
