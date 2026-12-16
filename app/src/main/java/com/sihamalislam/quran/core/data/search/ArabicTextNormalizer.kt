package com.sihamalislam.quran.core.data.search

/**
 * Normalizes Arabic & Uthmani Quranic text strictly for offline search matching.
 * Never mutates the displayed or stored Uthmani Quran text.
 */
object ArabicTextNormalizer {

    fun normalize(input: String, daggerAsAlif: Boolean = true): String {
        if (input.isEmpty()) return ""
        val sb = StringBuilder(input.length)
        var lastWasSpace = true

        for (ch in input) {
            when {
                // Skip Tatweel (kashida)
                ch == '\u0640' -> Unit

                // Superscript Alef (Dagger Alef): convert to 'ا' or strip depending on mode
                ch == '\u0670' -> {
                    if (daggerAsAlif) {
                        sb.append('ا')
                        lastWasSpace = false
                    }
                }

                // Skip Arabic harakat/diacritics & Quranic stop/annotation marks
                isArabicDiacriticOrWaqfMark(ch) -> Unit

                // Normalize all Alef forms (أ إ آ ٱ ا) -> ا
                ch == 'أ' || ch == 'إ' || ch == 'آ' || ch == '\u0671' || ch == 'ا' -> {
                    sb.append('ا')
                    lastWasSpace = false
                }

                // Normalize Hamza forms (ء ئ ؤ) -> ء
                ch == 'ء' || ch == 'ئ' || ch == 'ؤ' -> {
                    sb.append('ء')
                    lastWasSpace = false
                }

                // Ta Marbuta -> Ha
                ch == 'ة' -> {
                    sb.append('ه')
                    lastWasSpace = false
                }

                // Alef Maqsura -> Ya
                ch == 'ى' -> {
                    sb.append('ي')
                    lastWasSpace = false
                }

                ch.isWhitespace() -> {
                    if (!lastWasSpace) {
                        sb.append(' ')
                        lastWasSpace = true
                    }
                }

                else -> {
                    sb.append(ch)
                    lastWasSpace = false
                }
            }
        }
        return sb.toString().trim()
    }

    /**
     * Checks whether the normalized query matches either the dagger-as-alif or compact form,
     * including mixed multi-word phrases (e.g. "ذلك الكتاب") and partial word matches.
     */
    fun matches(
        normalizedWithAlif: String,
        normalizedCompact: String,
        rawQuery: String
    ): Boolean {
        val qWithAlif = normalize(rawQuery, daggerAsAlif = true)
        val qCompact = normalize(rawQuery, daggerAsAlif = false)
        if (qCompact.isEmpty()) return false

        if (normalizedWithAlif.contains(qWithAlif) || normalizedCompact.contains(qCompact)) {
            return true
        }

        // Support mixed Uthmani/Imlaei multi-word phrases word-by-word in exact order
        val queryWords = qCompact.split(' ').filter { it.isNotEmpty() }
        if (queryWords.size <= 1) return false

        val wordsA = normalizedWithAlif.split(' ')
        val wordsB = normalizedCompact.split(' ')
        if (wordsA.size != wordsB.size || wordsA.size < queryWords.size) return false

        for (start in 0..(wordsA.size - queryWords.size)) {
            var allMatched = true
            for (offset in queryWords.indices) {
                val qw = queryWords[offset]
                val wA = wordsA[start + offset]
                val wB = wordsB[start + offset]
                if (!wA.contains(qw) && !wB.contains(qw)) {
                    allMatched = false
                    break
                }
            }
            if (allMatched) return true
        }
        return false
    }

    fun extractSqlTokenForPreFilter(rawQuery: String): String {
        val compact = normalize(rawQuery, daggerAsAlif = false)
        val words = compact.split(' ').filter { it.isNotEmpty() }
        if (words.isEmpty()) return ""
        // Pick the longest word for narrowest SQL pre-filter, trimming any trailing 'ا' variant if needed
        return words.maxByOrNull { it.length }.orEmpty()
    }

    private fun isArabicDiacriticOrWaqfMark(ch: Char): Boolean {
        val code = ch.code
        return (code in 0x0610..0x061A) ||
            (code in 0x064B..0x065F) ||
            (code in 0x06D6..0x06ED)
    }
}
