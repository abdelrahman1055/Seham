package com.sihamalislam.quran.features.adhkar.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.sihamalislam.quran.core.data.search.ArabicTextNormalizer
import com.sihamalislam.quran.features.adhkar.domain.model.AdhkarCategoryType
import com.sihamalislam.quran.features.adhkar.domain.model.DhikrItem
import com.sihamalislam.quran.features.adhkar.domain.model.RawDhikr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

private val Context.adhkarDataStore: DataStore<Preferences> by preferencesDataStore(name = "siham_adhkar_prefs")

class AdhkarRepository(
    private val context: Context,
    private val json: Json = Json { ignoreUnknownKeys = true }
) {
    private val mutex = Mutex()
    private var rawListCache: List<RawDhikr>? = null

    // In-memory runtime counts (dhikrId -> count)
    private val countsState = MutableStateFlow<Map<String, Int>>(emptyMap())

    private object PrefKeys {
        val FAVORITE_IDS = stringSetPreferencesKey("adhkar_favorite_ids")
    }

    val favoritesFlow: Flow<Set<String>> = context.adhkarDataStore.data.map { prefs ->
        prefs[PrefKeys.FAVORITE_IDS] ?: emptySet()
    }

    suspend fun getRawList(): List<RawDhikr> = withContext(Dispatchers.IO) {
        mutex.withLock {
            rawListCache?.let { return@withLock it }
            val text = context.assets.open("adhkar/adhkar.json").bufferedReader().use { it.readText() }
            val parsed = json.decodeFromString<List<RawDhikr>>(text)
            rawListCache = parsed
            parsed
        }
    }

    fun observeAll(): Flow<List<DhikrItem>> {
        return combine(countsState, favoritesFlow) { counts, favorites ->
            val raw = getRawList()
            raw.map { item ->
                val current = counts[item.id] ?: 0
                val isCompleted = current >= item.count
                val isFav = favorites.contains(item.id)
                DhikrItem(
                    id = item.id,
                    categoryType = AdhkarCategoryType.fromKey(item.category),
                    text = item.text,
                    targetCount = item.count,
                    currentCount = current,
                    source = item.source,
                    fadl = item.fadl,
                    isCompleted = isCompleted,
                    isFavorite = isFav
                )
            }
        }.flowOn(Dispatchers.IO)
    }

    suspend fun incrementCount(dhikrId: String): Boolean {
        val raw = getRawList().firstOrNull { it.id == dhikrId } ?: return false
        var reachedTarget = false
        countsState.value = countsState.value.toMutableMap().apply {
            val curr = this[dhikrId] ?: 0
            val next = (curr + 1).coerceAtMost(raw.count)
            this[dhikrId] = next
            if (next == raw.count && curr < raw.count) {
                reachedTarget = true
            }
        }
        return reachedTarget
    }

    fun resetDhikr(dhikrId: String) {
        countsState.value = countsState.value.toMutableMap().apply {
            remove(dhikrId)
        }
    }

    suspend fun resetCategory(category: AdhkarCategoryType) {
        val idsToReset = getRawList()
            .filter { it.category.equals(category.key, ignoreCase = true) }
            .map { it.id }
            .toSet()

        countsState.value = countsState.value.toMutableMap().apply {
            idsToReset.forEach { remove(it) }
        }
    }

    suspend fun toggleFavorite(dhikrId: String) {
        context.adhkarDataStore.edit { prefs ->
            val current = prefs[PrefKeys.FAVORITE_IDS] ?: emptySet()
            if (current.contains(dhikrId)) {
                prefs[PrefKeys.FAVORITE_IDS] = current - dhikrId
            } else {
                prefs[PrefKeys.FAVORITE_IDS] = current + dhikrId
            }
        }
    }

    suspend fun searchAdhkar(query: String): List<DhikrItem> {
        val normalizedQuery = ArabicTextNormalizer.normalize(query.trim())
        if (normalizedQuery.isBlank()) return emptyList()

        val raw = getRawList()
        val counts = countsState.value
        val favorites = favoritesFlow

        return raw.filter { item ->
            val textNorm = ArabicTextNormalizer.normalize(item.text)
            val fadlNorm = ArabicTextNormalizer.normalize(item.fadl)
            val sourceNorm = ArabicTextNormalizer.normalize(item.source)
            textNorm.contains(normalizedQuery) || fadlNorm.contains(normalizedQuery) || sourceNorm.contains(normalizedQuery)
        }.map { item ->
            val current = counts[item.id] ?: 0
            DhikrItem(
                id = item.id,
                categoryType = AdhkarCategoryType.fromKey(item.category),
                text = item.text,
                targetCount = item.count,
                currentCount = current,
                source = item.source,
                fadl = item.fadl,
                isCompleted = current >= item.count,
                isFavorite = false
            )
        }
    }
}
