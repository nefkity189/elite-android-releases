package com.elite.sch.app.service

import java.text.Normalizer
import java.util.Locale

/** Match the literal call sign or its Portuguese spelled-out pronunciation. */
internal fun containsQap(text: String): Boolean {
    val words = Normalizer.normalize(text, Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "")
        .lowercase(Locale.ROOT)
        .replace(Regex("[^a-z0-9]+"), " ")
        .trim()
        .split(Regex("\\s+"))
    return words.any { it == "qap" } || words.windowed(3).any {
        it[0] in setOf("q", "que") && it[1] in setOf("a", "ah") && it[2] in setOf("p", "pe")
    }
}
