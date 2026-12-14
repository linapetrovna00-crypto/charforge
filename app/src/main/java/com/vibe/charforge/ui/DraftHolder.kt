package com.vibe.charforge.ui

import com.vibe.charforge.generator.Generator

object DraftHolder {
    var fields: MutableMap<String, String> = mutableMapOf()
    var locks: MutableSet<String> = mutableSetOf()
    var extendedPsych: Boolean = true
    var pendingImage: String? = null

    fun hasDraft(): Boolean = fields.containsKey("name")

    fun generateFull(customRaces: List<com.vibe.charforge.generator.RaceDef>) {
        fields = Generator.fullGeneration(extendedPsych, customRaces, locks, fields)
    }

    fun reset() {
        fields = mutableMapOf()
        locks = mutableSetOf()
        pendingImage = null
    }
}
