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
        ),
        Reciter(
            id = "MaherAlMuaiqly128kbps",
            nameArabic = "ماهر المعيقلي",
            styleArabic = "مرتل • ١٢٨ ك.بت/ث",
            baseUrl = "https://everyayah.com/data/MaherAlMuaiqly128kbps"
        ),
        Reciter(
            id = "Ghamadi_40kbps",
            nameArabic = "سعد الغامدي",
            styleArabic = "مرتل • ٤٠ ك.بت/ث",
            baseUrl = "https://everyayah.com/data/Ghamadi_40kbps"
        ),
        Reciter(
            id = "Abdurrahmaan_As-Sudais_192kbps",
            nameArabic = "عبد الرحمن السديس",
            styleArabic = "مرتل • ١٩٢ ك.بت/ث",
            baseUrl = "https://everyayah.com/data/Abdurrahmaan_As-Sudais_192kbps"
        ),
        Reciter(
            id = "Saood_ash-Shuraym_128kbps",
            nameArabic = "سعود الشريم",
            styleArabic = "مرتل • ١٢٨ ك.بت/ث",
            baseUrl = "https://everyayah.com/data/Saood_ash-Shuraym_128kbps"
        ),
        Reciter(
            id = "Yasser_Ad-Dussary_128kbps",
            nameArabic = "ياسر الدوسري",
            styleArabic = "مرتل • ١٢٨ ك.بت/ث",
            baseUrl = "https://everyayah.com/data/Yasser_Ad-Dussary_128kbps"
        ),
        Reciter(
            id = "Nasser_Alqatami_128kbps",
            nameArabic = "ناصر القطامي",
            styleArabic = "مرتل • ١٢٨ ك.بت/ث",
            baseUrl = "https://everyayah.com/data/Nasser_Alqatami_128kbps"
        ),
        Reciter(
            id = "Hudhaify_128kbps",
            nameArabic = "علي الحذيفي",
            styleArabic = "مرتل • ١٢٨ ك.بت/ث",
            baseUrl = "https://everyayah.com/data/Hudhaify_128kbps"
        ),
        Reciter(
            id = "Abu_Bakr_Ash-Shaatree_128kbps",
            nameArabic = "أبو بكر الشاطري",
            styleArabic = "مرتل • ١٢٨ ك.بت/ث",
            baseUrl = "https://everyayah.com/data/Abu_Bakr_Ash-Shaatree_128kbps"
        ),
        Reciter(
            id = "Muhammad_Jibreel_128kbps",
            nameArabic = "محمد جبريل",
            styleArabic = "مرتل • ١٢٨ ك.بت/ث",
            baseUrl = "https://everyayah.com/data/Muhammad_Jibreel_128kbps"
        ),
        Reciter(
            id = "Ahmed_ibn_Ali_al-Ajamy_128kbps_ketaballah.net",
            nameArabic = "أحمد بن علي العجمي",
            styleArabic = "مرتل • ١٢٨ ك.بت/ث",
            baseUrl = "https://everyayah.com/data/Ahmed_ibn_Ali_al-Ajamy_128kbps_ketaballah.net"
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
