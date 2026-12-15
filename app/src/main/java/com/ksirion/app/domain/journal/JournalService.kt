package com.ksirion.app.domain.journal

import com.ksirion.app.data.db.CharacterEntity
import com.ksirion.app.data.db.EncounterEntity
import com.ksirion.app.data.db.StoryEntity
import com.ksirion.app.data.db.CharacterDao
import com.ksirion.app.data.db.EncounterDao
import com.ksirion.app.data.db.StoryDao
import com.ksirion.app.domain.dialogue.DialogueReply
import com.ksirion.app.domain.generator.KsirionCharacter

/**
 * Сервис дневника: сохраняет встречи и истории, отдаёт последние записи
 * и недавних персонажей для проверки на похожесть (ТЗ «Пункт 4», «Пункт 6»).
 */
class JournalService(
    private val characterDao: CharacterDao,
    private val encounterDao: EncounterDao,
    private val storyDao: StoryDao
) {

    suspend fun saveEncounter(character: KsirionCharacter, narrative: String, dialogueLog: String) {
        val characterId = characterDao.insert(
            CharacterEntity(
                firstName = character.firstName,
                lastName = character.lastName,
                gender = character.gender,
                age = character.age,
                raceId = character.raceId,
                raceName = character.raceName,
                birthplace = character.birthplace,
                appearance = character.appearance,
                clothing = character.clothing,
                profession = character.profession,
                personality = character.personality,
                habitsAndHobbies = character.habitsAndHobbies,
                maritalStatus = character.maritalStatus,
                skills = character.skills,
                preferences = character.preferences,
                abilityName = character.ability.name,
                abilityKnownToSelf = character.ability.knownToSelf,
                abilityCanDevelop = character.ability.canDevelop,
                abilityEaseOfUse = character.ability.easeOfUse,
                abilityManifestation = character.ability.manifestation
            )
        )
        val encounterId = encounterDao.insert(
            EncounterEntity(
                characterId = characterId,
                regionId = character.regionId,
                placeDescription = character.placeDescription,
                timeOfDay = character.timeOfDay,
                season = character.season,
                narrative = narrative,
                dialogueLog = dialogueLog,
                timestamp = System.currentTimeMillis()
            )
        )
        storyDao.upsert(
            StoryEntity(
                encounterId = encounterId,
                title = "Встреча с ${character.firstName} ${character.lastName}",
                body = narrative,
                timestamp = System.currentTimeMillis()
            )
        )
    }

    suspend fun lastSaved(limit: Int = 5): List<KsirionCharacter> =
        characterDao.lastN(limit).map { it.toDomain() }

    suspend fun recentEncounters(limit: Int = 20): List<EncounterEntity> =
        encounterDao.snapshot().takeLast(limit).reversed()
}

fun CharacterEntity.toDomain(): KsirionCharacter = KsirionCharacter(
    id = id,
    firstName = firstName,
    lastName = lastName,
    gender = gender,
    age = age,
    raceId = raceId,
    raceName = raceName,
    birthplace = birthplace,
    appearance = appearance,
    clothing = clothing,
    profession = profession,
    personality = personality,
    habitsAndHobbies = habitsAndHobbies,
    maritalStatus = maritalStatus,
    skills = skills,
    preferences = preferences,
    ability = com.ksirion.app.domain.races.CharacterAbility(
        name = abilityName,
        knownToSelf = abilityKnownToSelf,
        canDevelop = abilityCanDevelop,
        easeOfUse = abilityEaseOfUse,
        manifestation = abilityManifestation
    ),
    regionId = "",
    placeDescription = ""
)

fun List<DialogueReply>.toLog(): String = joinToString("\n") { "${it.speaker}: ${it.text}" }
