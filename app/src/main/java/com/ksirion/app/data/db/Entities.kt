package com.ksirion.app.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Сохранённый персонаж (ТЗ «Пункт 2» п.1-11, без биографии и отношения к магии). */
@Entity(tableName = "characters")
data class CharacterEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val firstName: String,
    val lastName: String,
    val gender: String,
    val age: Int,
    val raceId: String,
    val raceName: String,
    val birthplace: String,
    val appearance: String,
    val clothing: String,
    val profession: String,
    val personality: String,
    val habitsAndHobbies: String,
    val maritalStatus: String,
    val skills: String,
    val preferences: String,
    val abilityName: String,
    val abilityKnownToSelf: Boolean,
    val abilityCanDevelop: Boolean,
    val abilityEaseOfUse: Int,
    val abilityManifestation: String,
    val createdAt: Long = System.currentTimeMillis()
)

/** Встреча героя с персонажем. */
@Entity(tableName = "encounters")
data class EncounterEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val characterId: Long,
    val regionId: String,
    val placeDescription: String,
    val timeOfDay: String,
    val season: String,
    val narrative: String,
    val dialogueLog: String,
    val timestamp: Long
)

/** История (страница дневника-книги). */
@Entity(tableName = "stories")
data class StoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val encounterId: Long,
    val title: String,
    val body: String,
    val timestamp: Long
)

/** Общий прогресс: текущее место героя, счётчик дней, последняя копия. */
@Entity(tableName = "progress")
data class ProgressEntity(
    @PrimaryKey val key: String,
    val value: String
)
