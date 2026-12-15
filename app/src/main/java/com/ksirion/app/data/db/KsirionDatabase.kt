package com.ksirion.app.data.db

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Upsert

@Dao
interface CharacterDao {
    @Insert
    suspend fun insert(character: CharacterEntity): Long

    @Query("SELECT * FROM characters ORDER BY createdAt DESC LIMIT :n")
    suspend fun lastN(n: Int): List<CharacterEntity>

    @Query("SELECT * FROM characters ORDER BY createdAt DESC")
    suspend fun all(): List<CharacterEntity>

    @Query("SELECT COUNT(*) FROM characters")
    suspend fun count(): Int
}

@Dao
interface EncounterDao {
    @Insert
    suspend fun insert(encounter: EncounterEntity): Long

    @Query("SELECT * FROM encounters ORDER BY timestamp ASC")
    suspend fun snapshot(): List<EncounterEntity>
}

@Dao
interface StoryDao {
    @Upsert
    suspend fun upsert(story: StoryEntity): Long

    @Query("SELECT * FROM stories ORDER BY timestamp DESC")
    suspend fun snapshot(): List<StoryEntity>
}

@Dao
interface ProgressDao {
    @Upsert
    suspend fun upsert(progress: ProgressEntity)

    @Query("SELECT * FROM progress WHERE `key` = :key")
    suspend fun get(key: String): ProgressEntity?
}

@Database(
    entities = [CharacterEntity::class, EncounterEntity::class, StoryEntity::class, ProgressEntity::class],
    version = 1,
    exportSchema = false
)
abstract class KsirionDatabase : RoomDatabase() {
    abstract fun characterDao(): CharacterDao
    abstract fun encounterDao(): EncounterDao
    abstract fun storyDao(): StoryDao
    abstract fun progressDao(): ProgressDao

    companion object {
        const val NAME = "ksirion.db"
        const val BACKUP_DIR = "backups"
    }
}
