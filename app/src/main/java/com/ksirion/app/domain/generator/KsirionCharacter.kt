package com.ksirion.app.domain.generator

import com.ksirion.app.domain.races.CharacterAbility

/**
 * Модель персонажа (ТЗ «Пункт 2» п.1-11).
 * Поля «биография» и «отношение к магии» сознательно отсутствуют (п.12).
 */
data class KsirionCharacter(
    val id: Long,
    val firstName: String,
    val lastName: String,
    val gender: String,                 // "мужской" / "женский"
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
    val skills: String,                 // обычные практические навыки (без магии)
    val preferences: String,
    val ability: CharacterAbility,      // ровно одна способность расы
    val regionId: String,
    val placeDescription: String,
    val timeOfDay: String = "день",
    val season: String = "осень",
    val revealed: Set<String> = emptySet()
) {
    val fullName: String get() = "$firstName $lastName"
}

/** Контекст встречи: территория и описание места. */
data class EncounterContext(
    val regionId: String,
    val placeDescription: String,
    val timeOfDay: String = "день",
    val season: String = "осень"
)
