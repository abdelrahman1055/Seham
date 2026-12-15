package com.sihamalislam.quran.core.data.tafsir

import android.content.res.AssetManager
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import java.io.InputStream

sealed interface TafsirLookupResult {
    data class Found(val text: String) : TafsirLookupResult
    data object NotFound : TafsirLookupResult
    data class Error(val message: String) : TafsirLookupResult
}

interface TafsirAssetSource {
    fun openTafsirStream(): InputStream?
}

class AndroidTafsirAssetSource(
    private val assetManager: AssetManager,
    private val assetPaths: List<String> = listOf(PRIMARY_ASSET_PATH, FALLBACK_ASSET_PATH)
) : TafsirAssetSource {
    override fun openTafsirStream(): InputStream? {
        for (path in assetPaths) {
            val stream = runCatching { assetManager.open(path) }.getOrNull()
            if (stream != null) return stream
        }
        return null
    }

    companion object {
        const val PRIMARY_ASSET_PATH = "tafsir-muyassar.json"
        const val FALLBACK_ASSET_PATH = "tafsir/tafsir-muyassar.json"
    }
}

/**
 * Lazily loads `app/src/main/assets/tafsir-muyassar.json` once on first demand using
 * [Dispatchers.IO] and caches all entries in memory while preserving exact text and newlines.
 */
class TafsirRepository(
    private val assetSource: TafsirAssetSource,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val loadMutex = Mutex()

    @Volatile
    private var cachedIndex: Map<Long, String>? = null

    val isLoadedInMemory: Boolean
        get() = cachedIndex != null

    suspend fun getTafsir(surahNumber: Int, ayahNumber: Int): TafsirLookupResult {
        if (surahNumber !in 1..114 || ayahNumber < 1) {
            return TafsirLookupResult.NotFound
        }

        val index = cachedIndex ?: when (val loadOutcome = ensureLoaded()) {
            is LoadOutcome.Success -> loadOutcome.index
            is LoadOutcome.Failure -> return TafsirLookupResult.Error(loadOutcome.reason)
        }

        val text = index[packKey(surahNumber, ayahNumber)]
        return if (!text.isNullOrEmpty()) {
            TafsirLookupResult.Found(text)
        } else {
            TafsirLookupResult.NotFound
        }
    }

    private sealed interface LoadOutcome {
        data class Success(val index: Map<Long, String>) : LoadOutcome
        data class Failure(val reason: String) : LoadOutcome
    }

    private suspend fun ensureLoaded(): LoadOutcome {
        cachedIndex?.let { return LoadOutcome.Success(it) }

        return loadMutex.withLock {
            cachedIndex?.let { return@withLock LoadOutcome.Success(it) }

            val outcome = withContext(ioDispatcher) {
                loadFromAsset()
            }
            if (outcome is LoadOutcome.Success) {
                cachedIndex = outcome.index
            }
            outcome
        }
    }

    private fun loadFromAsset(): LoadOutcome {
        val rawJson = runCatching {
            assetSource.openTafsirStream()?.use { stream ->
                stream.bufferedReader(Charsets.UTF_8).readText()
            }
        }.getOrElse { err ->
            return LoadOutcome.Failure(err.localizedMessage ?: "تعذّر فتح ملف التفسير")
        }

        if (rawJson.isNullOrBlank()) {
            return LoadOutcome.Failure("ملف التفسير غير موجود أو فارغ")
        }

        val cleanJson = rawJson.removePrefix("\uFEFF")
        val root = runCatching { json.parseToJsonElement(cleanJson) }.getOrElse { err ->
            return LoadOutcome.Failure(err.localizedMessage ?: "تعذّر قراءة ملف التفسير")
        }

        val result = HashMap<Long, String>(6236)
        extractEntries(root, fallbackSurah = null, out = result)
        return if (result.isEmpty()) {
            LoadOutcome.Failure("لم يتم العثور على نصوص تفسير صالحة")
        } else {
            LoadOutcome.Success(result)
        }
    }

    private fun extractEntries(
        element: JsonElement,
        fallbackSurah: Int?,
        out: MutableMap<Long, String>
    ) {
        when (element) {
            is JsonArray -> {
                for ((idx, item) in element.withIndex()) {
                    when (item) {
                        is JsonObject -> extractObjectEntry(item, fallbackSurah, idx + 1, out)
                        is JsonPrimitive -> {
                            val surah = fallbackSurah
                            val text = preserveExactText(item.contentOrNull)
                            if (surah != null && text != null) {
                                out[packKey(surah, idx + 1)] = text
                            }
                        }
                        else -> Unit
                    }
                }
            }

            is JsonObject -> {
                val wrapperKey = WRAPPER_KEYS.firstOrNull { element[it] != null }
                if (wrapperKey != null) {
                    element[wrapperKey]?.let { extractEntries(it, fallbackSurah, out) }
                    return
                }

                if (looksLikeAyahRecord(element)) {
                    extractObjectEntry(element, fallbackSurah, fallbackAyah = null, out = out)
                    return
                }

                for ((key, value) in element) {
                    val colonMatch = parseSurahAyahKey(key)
                    if (colonMatch != null) {
                        val text = extractTextFromValue(value)
                        if (text != null) {
                            out[packKey(colonMatch.first, colonMatch.second)] = text
                        }
                        continue
                    }

                    val numericKey = key.trim().toIntOrNull()
                    if (numericKey != null) {
                        if (fallbackSurah == null && (value is JsonObject || value is JsonArray)) {
                            extractEntries(value, fallbackSurah = numericKey, out = out)
                        } else if (fallbackSurah != null) {
                            val text = extractTextFromValue(value)
                            if (text != null) {
                                out[packKey(fallbackSurah, numericKey)] = text
                            }
                        }
                    }
                }
            }

            else -> Unit
        }
    }

    private fun extractObjectEntry(
        obj: JsonObject,
        fallbackSurah: Int?,
        fallbackAyah: Int?,
        out: MutableMap<Long, String>
    ) {
        val nestedListKey = NESTED_VERSE_LIST_KEYS.firstOrNull { obj[it] is JsonArray || obj[it] is JsonObject }
        if (nestedListKey != null) {
            val surahNum = readIntField(obj, SURAH_KEYS) ?: fallbackSurah
            if (surahNum != null) {
                obj[nestedListKey]?.let { extractEntries(it, fallbackSurah = surahNum, out = out) }
            }
            return
        }

        val keyPair = VERSE_KEY_FIELDS.firstNotNullOfOrNull { field ->
            (obj[field] as? JsonPrimitive)?.contentOrNull?.let(::parseSurahAyahKey)
        }
        val surahNum = keyPair?.first ?: readIntField(obj, SURAH_KEYS) ?: fallbackSurah
        val ayahNum = keyPair?.second ?: readIntField(obj, AYAH_KEYS) ?: fallbackAyah
        val text = extractTextFromObject(obj)

        if (surahNum != null && surahNum in 1..114 && ayahNum != null && ayahNum >= 1 && text != null) {
            out[packKey(surahNum, ayahNum)] = text
        }
    }

    private fun looksLikeAyahRecord(obj: JsonObject): Boolean {
        val hasText = TEXT_KEYS.any { obj[it] is JsonPrimitive }
        val hasVerseRef = VERSE_KEY_FIELDS.any { obj[it] is JsonPrimitive } ||
            AYAH_KEYS.any { obj[it] is JsonPrimitive }
        return hasText && hasVerseRef
    }

    private fun extractTextFromValue(value: JsonElement): String? = when (value) {
        is JsonPrimitive -> preserveExactText(value.contentOrNull)
        is JsonObject -> extractTextFromObject(value)
        else -> null
    }

    private fun extractTextFromObject(obj: JsonObject): String? {
        for (key in TEXT_KEYS) {
            val prim = obj[key] as? JsonPrimitive ?: continue
            val exact = preserveExactText(prim.contentOrNull)
            if (exact != null) return exact
        }
        return null
    }

    private fun readIntField(obj: JsonObject, keys: List<String>): Int? {
        for (key in keys) {
            val prim = obj[key] as? JsonPrimitive ?: continue
            prim.intOrNull?.let { return it }
            prim.contentOrNull?.trim()?.toIntOrNull()?.let { return it }
        }
        return null
    }

    private fun parseSurahAyahKey(raw: String): Pair<Int, Int>? {
        val trimmed = raw.trim()
        val sepIndex = trimmed.indexOf(':').takeIf { it > 0 }
            ?: trimmed.indexOf('_').takeIf { it > 0 }
            ?: return null
        val surah = trimmed.substring(0, sepIndex).trim().toIntOrNull() ?: return null
        val ayah = trimmed.substring(sepIndex + 1).trim().toIntOrNull() ?: return null
        return if (surah in 1..114 && ayah >= 1) surah to ayah else null
    }

    private fun preserveExactText(raw: String?): String? {
        if (raw == null || raw.isBlank()) return null
        return raw
    }

    private fun packKey(surahNumber: Int, ayahNumber: Int): Long =
        (surahNumber.toLong() shl 16) or (ayahNumber.toLong() and 0xFFFFL)

    companion object {
        private val WRAPPER_KEYS = listOf("tafsirs", "ayahs", "verses", "surahs", "chapters", "data", "items")
        private val NESTED_VERSE_LIST_KEYS = listOf("ayahs", "verses", "tafsirs")
        private val SURAH_KEYS = listOf("surah", "sura", "surah_number", "sura_id", "chapter", "chapter_id", "surahId", "number")
        private val AYAH_KEYS = listOf("ayah", "aya", "ayah_number", "aya_number", "verse", "verse_number", "numberInSurah", "ayahId", "number")
        private val VERSE_KEY_FIELDS = listOf("verse_key", "ayah_key", "key")
        private val TEXT_KEYS = listOf("text", "tafsir", "tafseer", "muyassar", "content", "body", "ar")
    }
}
