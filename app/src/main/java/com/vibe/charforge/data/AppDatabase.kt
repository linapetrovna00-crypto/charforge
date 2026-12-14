package com.vibe.charforge.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import androidx.room.withTransaction
import com.vibe.charforge.generator.RaceDef
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class FieldsMap(val map: Map<String, String> = emptyMap())

@Entity(tableName = "characters")
data class CharacterRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val race: String,
    val fieldsJson: String,
    val imagePath: String? = null,
    val folder: String? = null,
    val tags: String = "",
    val favorite: Boolean = false,
    val extendedPsych: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun fields(): Map<String, String> =
        try { Json.decodeFromString<FieldsMap>(fieldsJson).map } catch (e: Exception) { emptyMap() }

    companion object {
        fun encode(fields: Map<String, String>): String = Json.encodeToString(FieldsMap(fields))
    }
}

@Serializable
@Entity(tableName = "history")
data class HistoryRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val fieldsJson: String,
    val extendedPsych: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun fields(): Map<String, String> =
        try { Json.decodeFromString<FieldsMap>(fieldsJson).map } catch (e: Exception) { emptyMap() }
}

@Serializable
@Entity(tableName = "custom_races")
data class CustomRaceRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val skinTones: String = "",
    val hairColors: String = "",
    val eyeColors: String = "",
    val specialFeatures: String = "",
    val names: String = "",
    val climate: String = "любой"
) {
    fun toRaceDef(): RaceDef {
        fun list(s: String) = s.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        val allNames = list(names).ifEmpty { listOf("Айра", "Кор", "Вэл", "Мира", "Сет") }
        return RaceDef(
            name = name,
            skinTones = list(skinTones).ifEmpty { listOf("необычная кожа этого народа") },
            hairColors = list(hairColors).ifEmpty { listOf("тёмные") },
            eyeColors = list(eyeColors).ifEmpty { listOf("яркие, незнакомого оттенка") },
            specialFeatures = list(specialFeatures).ifEmpty { listOf("черты, выдающие редкий народ") },
            heightRange = 150..200,
            bodyNote = listOf("телосложение этого народа сложно с чем-то спутать"),
            namesAny = allNames,
            namesM = allNames,
            namesF = allNames,
            surnames = listOf("из рода ${name}", "Пепельный", "Тихий"),
            climates = if (climate == "любой") listOf("холодный", "умеренный", "жаркий") else listOf(climate)
        )
    }
}

@Dao
interface CharacterDao {
    @Query("SELECT * FROM characters ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<CharacterRecord>>

    @Query("SELECT * FROM characters WHERE id = :id")
    suspend fun byId(id: Long): CharacterRecord?

    @Query("SELECT * FROM characters WHERE name LIKE '%' || :q || '%' OR race LIKE '%' || :q || '%' OR tags LIKE '%' || :q || '%' ORDER BY updatedAt DESC")
    suspend fun search(q: String): List<CharacterRecord>

    @Insert
    suspend fun insert(record: CharacterRecord): Long

    @Update
    suspend fun update(record: CharacterRecord)

    @Delete
    suspend fun delete(record: CharacterRecord)

    @Query("SELECT COUNT(*) FROM characters")
    suspend fun count(): Int

    @Query("SELECT * FROM characters")
    suspend fun all(): List<CharacterRecord>

    @Query("DELETE FROM characters")
    suspend fun clear()
}

@Dao
interface HistoryDao {
    @Query("SELECT * FROM history ORDER BY createdAt DESC LIMIT 20")
    fun observeRecent(): Flow<List<HistoryRecord>>

    @Insert
    suspend fun insert(record: HistoryRecord): Long

    @Query("DELETE FROM history WHERE id NOT IN (SELECT id FROM history ORDER BY createdAt DESC LIMIT 20)")
    suspend fun trim()

    @Query("SELECT * FROM history WHERE id = :id")
    suspend fun byId(id: Long): HistoryRecord?

    @Query("SELECT * FROM history ORDER BY createdAt DESC")
    suspend fun all(): List<HistoryRecord>

    @Delete
    suspend fun delete(record: HistoryRecord)

    @Query("DELETE FROM history")
    suspend fun clear()
}

@Dao
interface CustomRaceDao {
    @Query("SELECT * FROM custom_races ORDER BY name")
    fun observeAll(): Flow<List<CustomRaceRecord>>

    @Query("SELECT * FROM custom_races")
    suspend fun all(): List<CustomRaceRecord>

    @Query("DELETE FROM custom_races")
    suspend fun clear()

    @Insert
    suspend fun insert(record: CustomRaceRecord): Long

    @Update
    suspend fun update(record: CustomRaceRecord)

    @Delete
    suspend fun delete(record: CustomRaceRecord)
}

@Database(
    entities = [CharacterRecord::class, HistoryRecord::class, CustomRaceRecord::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun characterDao(): CharacterDao
    abstract fun historyDao(): HistoryDao
    abstract fun customRaceDao(): CustomRaceDao

    companion object {
        @Volatile private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "charforge.db"
                ).fallbackToDestructiveMigrationOnDowngrade().build().also { instance = it }
            }
    }
}

object Repository {
    private lateinit var db: AppDatabase

    fun init(context: Context) { db = AppDatabase.get(context) }

    val characters get() = db.characterDao()
    val history get() = db.historyDao()
    val customRaces get() = db.customRaceDao()

    suspend fun allRaces(): List<RaceDef> =
        com.vibe.charforge.generator.Library.raceDefs(db.customRaceDao().all().map { it.toRaceDef() })

    suspend fun <R> withTransaction(block: suspend () -> R): R = db.withTransaction { block() }
}
