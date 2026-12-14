package com.vibe.charforge.backup

import android.content.Context
import com.vibe.charforge.data.CharacterRecord
import com.vibe.charforge.data.CustomRaceRecord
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
data class BackupMeta(val version: Int = 1, val createdAt: Long)

@Serializable
data class BackupData(
    val characters: List<CharacterBackup> = emptyList(),
    val customRaces: List<CustomRaceRecord> = emptyList()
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

    suspend fun create(context: Context): File {
        val characters = Repository.characters.all().map {
            CharacterBackup(
                it.name, it.race, it.fieldsJson, it.imagePath, it.folder,
                it.tags, it.favorite, it.extendedPsych, it.createdAt, it.updatedAt
            )
        }
        val races = Repository.customRaces.all()
        val data = BackupData(characters, races)

        val dir = File(context.getExternalFilesDir(null) ?: context.filesDir, "backup")
        dir.mkdirs()
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.ROOT).format(Date())
        val file = File(dir, "charforge_backup_$stamp.zip")

        ZipOutputStream(file.outputStream()).use { zip ->
            zip.putNextEntry(ZipEntry("meta.json"))
            zip.write(json.encodeToString(BackupMeta()).toByteArray(Charsets.UTF_8))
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
        return try {
            val zip = ZipFile(archive)
            val dataEntry = zip.getEntry("data.json") ?: run {
                zip.close(); return Result.failure(IllegalArgumentException("Файл не является резервной копией приложения"))
            }
            val data = json.decodeFromString<BackupData>(zip.getInputStream(dataEntry).readBytes().toString(Charsets.UTF_8))

            if (replaceExisting) {
                val existing = Repository.characters.all()
                for (record in existing) ImageStore.deleteIn(context, record.imagePath)
                Repository.characters.clear()
            }

            var restored = 0
            for (cb in data.characters) {
                var imageFileName: String? = null
                if (cb.imageFileName != null) {
                    val entry = zip.getEntry("images/${cb.imageFileName}")
                    if (entry != null) {
                        val target = File(ImageStore.imageDir(context), cb.imageFileName)
                        zip.getInputStream(entry).use { input -> target.outputStream().use { input.copyTo(it) } }
                        imageFileName = cb.imageFileName
                    }
                }
                Repository.characters.insert(
                    CharacterRecord(
                        name = cb.name, race = cb.race, fieldsJson = cb.fieldsJson,
                        imagePath = imageFileName, folder = cb.folder, tags = cb.tags,
                        favorite = cb.favorite, extendedPsych = cb.extendedPsych,
                        createdAt = cb.createdAt, updatedAt = cb.updatedAt
                    )
                )
                restored++
            }
            for (race in data.customRaces) {
                Repository.customRaces.insert(race.copy(id = 0))
            }
            zip.close()
            Result.success(restored)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
