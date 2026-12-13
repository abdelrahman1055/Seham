package com.sihamalislam.quran.features.memorization.domain

import com.sihamalislam.quran.core.domain.model.AyahHideLevel

object AyahHidingFormatter {

    private val PAUSE_ONLY_REGEX = Regex("^[\u06D6-\u06DC\u06DE]+$")

    fun format(textUthmani: String, hideLevel: AyahHideLevel): String {
        val trimmed = textUthmani.trim()
        if (trimmed.isEmpty()) return trimmed

        return when (hideLevel) {
            AyahHideLevel.FULL -> trimmed
            AyahHideLevel.HIDDEN_WORDS -> {
                val words = trimmed.split(Regex("\\s+")).filter { it.isNotEmpty() }
                if (words.size <= 1) {
                    "____"
                } else {
                    words.mapIndexed { index, token ->
                        when {
                            PAUSE_ONLY_REGEX.matches(token) -> token
                            index == 0 -> token
                            words.size == 2 && index == 1 -> "____"
                            index % 3 == 0 && index != words.lastIndex -> token
                            else -> "____"
                        }
                    }.joinToString(" ")
                }
            }
            AyahHideLevel.FIRST_WORD_ONLY -> {
                val words = trimmed.split(Regex("\\s+")).filter { it.isNotEmpty() }
                val first = words.firstOrNull().orEmpty()
                if (words.size <= 1) first else "$first ..."
            }
            AyahHideLevel.COMPLETELY_HIDDEN -> "••••  ••••  ••••"
        }
    }

    fun firstWord(textUthmani: String): String {
        return textUthmani.trim()
            .split(Regex("\\s+"))
            .firstOrNull { it.isNotEmpty() }
            .orEmpty()
    }
}
