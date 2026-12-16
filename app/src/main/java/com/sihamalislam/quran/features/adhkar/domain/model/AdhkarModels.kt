package com.sihamalislam.quran.features.adhkar.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class RawDhikr(
    val id: String,
    val category: String,
    val text: String,
    val count: Int,
    val source: String,
    val fadl: String
)

enum class AdhkarCategoryType(
    val key: String,
    val titleArabic: String,
    val subtitleArabic: String
) {
    MORNING("morning", "أذكار الصباح", "حفظ وبركة لبداية يومك"),
    EVENING("evening", "أذكار المساء", "حصن ووقاية لليلتك"),
    AFTER_PRAYER("after_prayer", "أذكار بعد الصلاة", "الأذكار المسنونة دبر المكتوبة"),
    SLEEP("sleep", "أذكار النوم", "حفظ وراحة حتى تصبح"),
    WAKING("waking", "أذكار الاستيقاظ", "حمد وشكر عند تجدد الحياة"),
    MISC("misc", "جوامع الدعاء وأذكار متنوعة", "أدعية نبوية مأثورة");

    companion object {
        fun fromKey(key: String): AdhkarCategoryType =
            entries.find { it.key.equals(key, ignoreCase = true) } ?: MISC
    }
}

data class DhikrItem(
    val id: String,
    val categoryType: AdhkarCategoryType,
    val text: String,
    val targetCount: Int,
    val currentCount: Int,
    val source: String,
    val fadl: String,
    val isCompleted: Boolean,
    val isFavorite: Boolean
)
