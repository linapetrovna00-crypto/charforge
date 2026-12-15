package com.ksirion.app.domain.generator

import com.ksirion.app.domain.races.Race
import kotlin.random.Random

/** Детерминируемый источник случайности для тестируемости генератора. */
class RandomSource(private val random: Random = Random.Default) {

    fun nextInt(until: Int): Int = random.nextInt(until)

    fun nextInt(from: Int, until: Int): Int = from + random.nextInt(until - from)

    fun nextDouble(): Double = random.nextDouble()

    fun <T> choice(list: List<T>): T = list[random.nextInt(list.size)]

    /** Взвешенный выбор по карте (значение = вес). */
    fun <T> weighted(map: Map<T, Int>): T {
        val total = map.values.sum()
        var roll = random.nextInt(total)
        for ((item, weight) in map) {
            roll -= weight
            if (roll < 0) return item
        }
        return map.keys.last()
    }

    /** Взвешенный выбор способности расы. */
    fun ability(race: Race): String = weighted(race.abilities)
}
