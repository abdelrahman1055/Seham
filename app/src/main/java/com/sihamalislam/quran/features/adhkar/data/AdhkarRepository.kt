package com.sihamalislam.quran.features.adhkar.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.sihamalislam.quran.core.data.search.ArabicTextNormalizer
import com.sihamalislam.quran.features.adhkar.domain.model.AdhkarCategoryType
import com.sihamalislam.quran.features.adhkar.domain.model.DhikrItem
import com.sihamalislam.quran.features.adhkar.domain.model.RawDhikr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import java.time.LocalDate

private val Context.adhkarDataStore: DataStore<Preferences> by preferencesDataStore(name = "siham_adhkar_prefs")

class AdhkarRepository(
    private val context: Context,
    private val json: Json = Json { ignoreUnknownKeys = true },
    private val todayEpochDayProvider: () -> Long = { LocalDate.now().toEpochDay() }
) {
    private val mutex = Mutex()
    private var rawListCache: List<RawDhikr>? = null

    private object PrefKeys {
        val FAVORITE_IDS = stringSetPreferencesKey("adhkar_favorite_ids")
        val COUNTS_MAP = stringPreferencesKey("adhkar_counts_map")
        val LAST_RESET_EPOCH_DAY = longPreferencesKey("adhkar_last_reset_epoch_day")
    }

    private val countsSerializer = MapSerializer(String.serializer(), Int.serializer())

    val favoritesFlow: Flow<Set<String>> = context.adhkarDataStore.data.map { prefs ->
        prefs[PrefKeys.FAVORITE_IDS] ?: emptySet()
    }

    val countsFlow: Flow<Map<String, Int>> = context.adhkarDataStore.data.map { prefs ->
        extractEffectiveCounts(prefs)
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
        return context.adhkarDataStore.data.map { prefs ->
            val raw = getRawList()
            val counts = extractEffectiveCounts(prefs)
            val favorites = prefs[PrefKeys.FAVORITE_IDS] ?: emptySet()
            raw.map { item ->
                val current = (counts[item.id] ?: 0).coerceIn(0, item.count)
                DhikrItem(
                    id = item.id,
                    categoryType = AdhkarCategoryType.fromKey(item.category),
                    text = item.text,
                    targetCount = item.count,
                    currentCount = current,
                    source = item.source,
                    fadl = item.fadl,
                    isCompleted = current >= item.count,
                    isFavorite = favorites.contains(item.id)
                )
            }
        }.flowOn(Dispatchers.IO)
    }

    /**
     * يتحقق من تغيّر اليوم المحلي؛ إذا بدأ يوم جديد يُصفّر عدادات الأذكار تلقائياً
     * مع الحفاظ على المفضلة كما هي.
     */
    suspend fun syncDailyResetIfNeeded() {
        val today = todayEpochDayProvider()
        context.adhkarDataStore.edit { prefs ->
            rolloverDailyCountsIfNeeded(prefs, today)
        }
    }

    suspend fun incrementCount(dhikrId: String): Boolean {
        val raw = getRawList().firstOrNull { it.id == dhikrId } ?: return false
        val today = todayEpochDayProvider()
        var reachedTarget = false
        context.adhkarDataStore.edit { prefs ->
            rolloverDailyCountsIfNeeded(prefs, today)
            val counts = decodeCounts(prefs[PrefKeys.COUNTS_MAP]).toMutableMap()
            val curr = (counts[dhikrId] ?: 0).coerceIn(0, raw.count)
            val next = (curr + 1).coerceAtMost(raw.count)
            counts[dhikrId] = next
            if (next == raw.count && curr < raw.count) {
                reachedTarget = true
            }
            prefs[PrefKeys.COUNTS_MAP] = encodeCounts(counts)
            prefs[PrefKeys.LAST_RESET_EPOCH_DAY] = today
        }
        return reachedTarget
    }

    suspend fun resetDhikr(dhikrId: String) {
        val today = todayEpochDayProvider()
        context.adhkarDataStore.edit { prefs ->
            rolloverDailyCountsIfNeeded(prefs, today)
            val counts = decodeCounts(prefs[PrefKeys.COUNTS_MAP]).toMutableMap()
            if (counts.remove(dhikrId) != null) {
                prefs[PrefKeys.COUNTS_MAP] = encodeCounts(counts)
            }
            prefs[PrefKeys.LAST_RESET_EPOCH_DAY] = today
        }
    }

    suspend fun resetCategory(category: AdhkarCategoryType) {
        val idsToReset = getRawList()
            .filter { it.category.equals(category.key, ignoreCase = true) }
            .map { it.id }
            .toSet()

        val today = todayEpochDayProvider()
        context.adhkarDataStore.edit { prefs ->
            rolloverDailyCountsIfNeeded(prefs, today)
            val counts = decodeCounts(prefs[PrefKeys.COUNTS_MAP]).toMutableMap()
            idsToReset.forEach { counts.remove(it) }
            prefs[PrefKeys.COUNTS_MAP] = encodeCounts(counts)
            prefs[PrefKeys.LAST_RESET_EPOCH_DAY] = today
        }
    }

    suspend fun resetAllCounters() {
        val today = todayEpochDayProvider()
        context.adhkarDataStore.edit { prefs ->
            prefs.remove(PrefKeys.COUNTS_MAP)
            prefs[PrefKeys.LAST_RESET_EPOCH_DAY] = today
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
        val prefs = context.adhkarDataStore.data.first()
        val counts = extractEffectiveCounts(prefs)
        val favorites = prefs[PrefKeys.FAVORITE_IDS] ?: emptySet()

        return raw.filter { item ->
            val textNorm = ArabicTextNormalizer.normalize(item.text)
            val fadlNorm = ArabicTextNormalizer.normalize(item.fadl)
            val sourceNorm = ArabicTextNormalizer.normalize(item.source)
            textNorm.contains(normalizedQuery) ||
                fadlNorm.contains(normalizedQuery) ||
                sourceNorm.contains(normalizedQuery)
        }.map { item ->
            val current = (counts[item.id] ?: 0).coerceIn(0, item.count)
            DhikrItem(
                id = item.id,
                categoryType = AdhkarCategoryType.fromKey(item.category),
                text = item.text,
                targetCount = item.count,
                currentCount = current,
                source = item.source,
                fadl = item.fadl,
                isCompleted = current >= item.count,
                isFavorite = favorites.contains(item.id)
            )
        }
    }

    private fun extractEffectiveCounts(prefs: Preferences): Map<String, Int> {
        val today = todayEpochDayProvider()
        val storedDay = prefs[PrefKeys.LAST_RESET_EPOCH_DAY] ?: 0L
        if (storedDay > 0L && storedDay != today) {
            return emptyMap()
        }
        return decodeCounts(prefs[PrefKeys.COUNTS_MAP])
    }

    private fun rolloverDailyCountsIfNeeded(prefs: MutablePreferences, todayEpochDay: Long) {
        val storedDay = prefs[PrefKeys.LAST_RESET_EPOCH_DAY] ?: 0L
        if (storedDay == todayEpochDay) return
        if (storedDay > 0L) {
            prefs.remove(PrefKeys.COUNTS_MAP)
        }
        prefs[PrefKeys.LAST_RESET_EPOCH_DAY] = todayEpochDay
    }

    private fun decodeCounts(raw: String?): Map<String, Int> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            json.decodeFromString(countsSerializer, raw)
                .filterValues { it > 0 }
        }.getOrDefault(emptyMap())
    }

    private fun encodeCounts(counts: Map<String, Int>): String {
        val filtered = counts.filterValues { it > 0 }
        return json.encodeToString(countsSerializer, filtered)
    }
}
