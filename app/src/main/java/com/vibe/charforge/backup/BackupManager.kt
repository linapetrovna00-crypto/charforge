package com.vibe.charforge.backup

import android.content.Context
import com.vibe.charforge.data.CharacterRecord
import com.vibe.charforge.data.CustomRaceRecord
import com.vibe.charforge.data.HistoryRecord
import com.vibe.charforge.data.Repository
import com.vibe.charforge.export.ImageStore
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

@Serializable
data class BackupMeta(val version: Int = 1, val createdAt: Long = 0)

@Serializable
data class BackupData(
    val characters: List<CharacterBackup> = emptyList(),
    val customRaces: List<CustomRaceRecord> = emptyList(),
    val history: List<HistoryRecord> = emptyList()
)

@Serializable
data class CharacterBackup(
    val name: String,
    val race: String,
    val fieldsJson: String,
    val imageFileName: String?,
    val folder: String?,
    val tags: String,
    val favorite: Boolean,
    val extendedPsych: Boolean,
    val createdAt: Long,
    val updatedAt: Long
)

object BackupManager {

    private val json = Json { ignoreUnknownKeys = true; prettyPrint = true }

    private val safeImageName = Regex("^[A-Za-z0-9._-]+$")

    private fun isSafeEntryName(name: String): Boolean {
        if (name.contains("\\") || name.contains("\u0000")) return false
        val normalized = name.replace('\\\\', '/')
        if (normalized.startsWith("/") || normalized.contains("../") || normalized == "..") return false
        if (normalized == "meta.json" || normalized == "data.json") return true
        if (normalized.startsWith("images/")) {
            val fileName = normalized.removePrefix("images/")
            return fileName.isNotEmpty() && safeImageName.matches(fileName)
        }
        return false
    }

    suspend fun create(context: Context): File {
        val characters = Repository.characters.all().map {
            CharacterBackup(
                it.name, it.race, it.fieldsJson, it.imagePath, it.folder,
                it.tags, it.favorite, it.extendedPsych, it.createdAt, it.updatedAt
            )
        }
        val races = Repository.customRaces.all()
        val history = Repository.history.all()
        val data = BackupData(characters, races, history)

        val dir = File(context.getExternalFilesDir(null) ?: context.filesDir, "backup")
        dir.mkdirs()
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.ROOT).format(Date())
        val file = File(dir, "charforge_backup_$stamp.zip")

        ZipOutputStream(file.outputStream()).use { zip ->
            zip.putNextEntry(ZipEntry("meta.json"))
            zip.write(json.encodeToString(BackupMeta(createdAt = System.currentTimeMillis())).toByteArray(Charsets.UTF_8))
            zip.closeEntry()
            zip.putNextEntry(ZipEntry("data.json"))
            zip.write(json.encodeToString(data).toByteArray(Charsets.UTF_8))
            zip.closeEntry()
            for (imageFile in ImageStore.imageDir(context).listFiles().orEmpty()) {
                if (!imageFile.isFile) continue
                zip.putNextEntry(ZipEntry("images/${imageFile.name}"))
                imageFile.inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
            }
        }
        return file
    }

    suspend fun restore(context: Context, archive: File, replaceExisting: Boolean): Result<Int> {
        var zip: ZipFile? = null
        return try {
            zip = ZipFile(archive)
            val unsafe = zip.entries().toList().map { it.name }.filterNot { isSafeEntryName(it) }
            if (unsafe.isNotEmpty()) {
                return Result.failure(IllegalArgumentException("Архив содержит недопустимые пути: ${unsafe.take(3)}"))
            }
            val dataEntry = zip.getEntry("data.json")
                ?: return Result.failure(IllegalArgumentException("Файл не является резервной копией приложения"))
            val data = try {
                json.decodeFromString<BackupData>(zip.getInputStream(dataEntry).readBytes().toString(Charsets.UTF_8))
            } catch (e: Exception) {
                return Result.failure(IllegalArgumentException("Данные копии повреждены или имеют неверный формат", e))
            }

            val restoredImageNames = mutableMapOf<String, String>()
            for (cb in data.characters) {
                if (cb.imageFileName == null) continue
                val entry = zip.getEntry("images/${cb.imageFileName}") ?: continue
                val target = File(ImageStore.imageDir(context), cb.imageFileName)
                zip.getInputStream(entry).use { input -> target.outputStream().use { input.copyTo(it) } }
                restoredImageNames[cb.imageFileName] = cb.imageFileName
            }

            val oldImages = if (replaceExisting) {
                Repository.characters.all().mapNotNull { it.imagePath }.toSet()
            } else emptySet()

            var restored = 0
            Repository.withTransaction {
                if (replaceExisting) {
                    Repository.characters.clear()
                    Repository.customRaces.clear()
                    Repository.history.clear()
                }
                for (cb in data.characters) {
                    Repository.characters.insert(
                        CharacterRecord(
                            name = cb.name, race = cb.race, fieldsJson = cb.fieldsJson,
                            imagePath = restoredImageNames[cb.imageFileName], folder = cb.folder,
                            tags = cb.tags, favorite = cb.favorite, extendedPsych = cb.extendedPsych,
                            createdAt = cb.createdAt, updatedAt = cb.updatedAt
                        )
                    )
                    restored++
                }
                for (race in data.customRaces) {
                    Repository.customRaces.insert(race.copy(id = 0))
                }
                for (h in data.history) {
                    Repository.history.insert(h.copy(id = 0))
                }
                Repository.history.trim()
            }

            if (replaceExisting) {
                for (name in oldImages) {
                    if (!restoredImageNames.containsKey(name)) ImageStore.deleteIn(context, name)
                }
            }
            Result.success(restored)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            try { zip?.close() } catch (_: Exception) {}
        }
    }
}
