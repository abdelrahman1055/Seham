package com.sihamalislam.quran.features.audio.data

import com.sihamalislam.quran.core.domain.model.Reciter

object RecitersCatalog {
    val reciters: List<Reciter> = listOf(
        Reciter(
            id = "Alafasy_128kbps",
            nameArabic = "مشاري راشد العفاسي",
            styleArabic = "مرتل • ١٢٨ ك.بت/ث",
            baseUrl = "https://everyayah.com/data/Alafasy_128kbps"
        ),
        Reciter(
            id = "Husary_128kbps",
            nameArabic = "محمود خليل الحصري",
            styleArabic = "مرتل • ١٢٨ ك.بت/ث",
            baseUrl = "https://everyayah.com/data/Husary_128kbps"
        ),
        Reciter(
            id = "Minshawy_Murattal_128kbps",
            nameArabic = "محمد صديق المنشاوي",
            styleArabic = "مرتل • ١٢٨ ك.بت/ث",
            baseUrl = "https://everyayah.com/data/Minshawy_Murattal_128kbps"
        ),
        Reciter(
            id = "Abdul_Basit_Murattal_192kbps",
            nameArabic = "عبد الباسط عبد الصمد",
            styleArabic = "مرتل • ١٩٢ ك.بت/ث",
            baseUrl = "https://everyayah.com/data/Abdul_Basit_Murattal_192kbps"
        )
    )

    fun findById(id: String): Reciter =
        reciters.firstOrNull { it.id == id } ?: reciters.first()

    fun buildAyahUrl(reciterId: String, surahNumber: Int, ayahNumber: Int): String {
        val reciter = findById(reciterId)
        val surahStr = surahNumber.toString().padStart(3, '0')
        val ayahStr = ayahNumber.toString().padStart(3, '0')
        return "${reciter.baseUrl}/$surahStr$ayahStr.mp3"
    }
}
