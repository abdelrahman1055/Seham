package com.sihamalislam.quran.features.prayer.data

import com.sihamalislam.quran.features.prayer.domain.model.City

/**
 * قائمة المدن والمحافظات المصرية في المقدمة، تليها كبرى المدن العربية والعالمية
 * مع إحداثياتها الدقيقة ومعرّف المنطقة الزمنية (IANA) لحساب المواقيت والتوقيت الصيفي تلقائياً.
 */
object EgyptianCitiesCatalog {

    private const val CAIRO_TIME_ZONE = "Africa/Cairo"

    /** المدينة الافتراضية عند أول تشغيل، وهي القاهرة. */
    val defaultCity: City = City(
        id = "cairo",
        arabicName = "القاهرة",
        country = "مصر",
        latitude = 30.0444,
        longitude = 31.2357,
        timeZoneId = CAIRO_TIME_ZONE
    )

    /** كل المدن مرتبة: المحافظات المصرية أولاً، ثم المدن العربية، ثم العالمية. */
    val cities: List<City> = listOf(
        // المحافظات والمدن المصرية
        defaultCity,
        City("giza", "الجيزة", "مصر", 30.0131, 31.2089, CAIRO_TIME_ZONE),
        City("alexandria", "الإسكندرية", "مصر", 31.2001, 29.9187, CAIRO_TIME_ZONE),
        City("port_said", "بورسعيد", "مصر", 31.2653, 32.3019, CAIRO_TIME_ZONE),
        City("suez", "السويس", "مصر", 29.9668, 32.5498, CAIRO_TIME_ZONE),
        City("ismailia", "الإسماعيلية", "مصر", 30.5965, 32.2715, CAIRO_TIME_ZONE),
        City("damietta", "دمياط", "مصر", 31.4165, 31.8133, CAIRO_TIME_ZONE),
        City("mansoura", "المنصورة", "مصر", 31.0409, 31.3785, CAIRO_TIME_ZONE),
        City("tanta", "طنطا", "مصر", 30.7885, 31.0019, CAIRO_TIME_ZONE),
        City("zagazig", "الزقازيق", "مصر", 30.5877, 31.5020, CAIRO_TIME_ZONE),
        City("banha", "بنها", "مصر", 30.4596, 31.1837, CAIRO_TIME_ZONE),
        City("kafr_el_sheikh", "كفر الشيخ", "مصر", 31.1107, 30.9388, CAIRO_TIME_ZONE),
        City("damanhour", "دمنهور", "مصر", 31.0341, 30.4682, CAIRO_TIME_ZONE),
        City("fayoum", "الفيوم", "مصر", 29.3084, 30.8428, CAIRO_TIME_ZONE),
        City("beni_suef", "بني سويف", "مصر", 29.0661, 31.0994, CAIRO_TIME_ZONE),
        City("minya", "المنيا", "مصر", 28.1099, 30.7503, CAIRO_TIME_ZONE),
        City("asyut", "أسيوط", "مصر", 27.1809, 31.1837, CAIRO_TIME_ZONE),
        City("sohag", "سوهاج", "مصر", 26.5591, 31.6957, CAIRO_TIME_ZONE),
        City("qena", "قنا", "مصر", 26.1551, 32.7160, CAIRO_TIME_ZONE),
        City("luxor", "الأقصر", "مصر", 25.6872, 32.6396, CAIRO_TIME_ZONE),
        City("aswan", "أسوان", "مصر", 24.0889, 32.8998, CAIRO_TIME_ZONE),
        City("hurghada", "الغردقة", "مصر", 27.2579, 33.8116, CAIRO_TIME_ZONE),
        City("sharm_el_sheikh", "شرم الشيخ", "مصر", 27.9158, 34.3300, CAIRO_TIME_ZONE),
        City("marsa_matrouh", "مرسى مطروح", "مصر", 31.3543, 27.2373, CAIRO_TIME_ZONE),

        // الحرمان الشريفان والمدن العربية الكبرى
        City("makkah", "مكة المكرمة", "السعودية", 21.3891, 39.8579, "Asia/Riyadh"),
        City("madinah", "المدينة المنورة", "السعودية", 24.5247, 39.5692, "Asia/Riyadh"),
        City("riyadh", "الرياض", "السعودية", 24.7136, 46.6753, "Asia/Riyadh"),
        City("jeddah", "جدة", "السعودية", 21.4858, 39.1925, "Asia/Riyadh"),
        City("dammam", "الدمام", "السعودية", 26.4207, 50.0888, "Asia/Riyadh"),
        City("jerusalem", "القدس الشريف", "فلسطين", 31.7683, 35.2137, "Asia/Jerusalem"),
        City("dubai", "دبي", "الإمارات", 25.2048, 55.2708, "Asia/Dubai"),
        City("abu_dhabi", "أبوظبي", "الإمارات", 24.4539, 54.3773, "Asia/Dubai"),
        City("doha", "الدوحة", "قطر", 25.2854, 51.5310, "Asia/Qatar"),
        City("kuwait_city", "مدينة الكويت", "الكويت", 29.3759, 47.9774, "Asia/Kuwait"),
        City("manama", "المنامة", "البحرين", 26.2285, 50.5860, "Asia/Bahrain"),
        City("muscat", "مسقط", "عُمان", 23.5880, 58.3829, "Asia/Muscat"),
        City("amman", "عمّان", "الأردن", 31.9454, 35.9284, "Asia/Amman"),
        City("damascus", "دمشق", "سوريا", 33.5138, 36.2765, "Asia/Damascus"),
        City("beirut", "بيروت", "لبنان", 33.8938, 35.5018, "Asia/Beirut"),
        City("baghdad", "بغداد", "العراق", 33.3152, 44.3661, "Asia/Baghdad"),
        City("sanaa", "صنعاء", "اليمن", 15.3694, 44.1910, "Asia/Aden"),
        City("khartoum", "الخرطوم", "السودان", 15.5007, 32.5599, "Africa/Khartoum"),
        City("tripoli", "طرابلس", "ليبيا", 32.8872, 13.1913, "Africa/Tripoli"),
        City("tunis", "تونس", "تونس", 36.8065, 10.1815, "Africa/Tunis"),
        City("algiers", "الجزائر", "الجزائر", 36.7538, 3.0588, "Africa/Algiers"),
        City("rabat", "الرباط", "المغرب", 34.0209, -6.8416, "Africa/Casablanca"),
        City("casablanca", "الدار البيضاء", "المغرب", 33.5731, -7.5898, "Africa/Casablanca"),

        // المدن العالمية الكبرى
        City("istanbul", "إسطنبول", "تركيا", 41.0082, 28.9784, "Europe/Istanbul"),
        City("ankara", "أنقرة", "تركيا", 39.9334, 32.8597, "Europe/Istanbul"),
        City("london", "لندن", "المملكة المتحدة", 51.5072, -0.1276, "Europe/London"),
        City("paris", "باريس", "فرنسا", 48.8566, 2.3522, "Europe/Paris"),
        City("berlin", "برلين", "ألمانيا", 52.5200, 13.4050, "Europe/Berlin"),
        City("amsterdam", "أمستردام", "هولندا", 52.3676, 4.9041, "Europe/Amsterdam"),
        City("brussels", "بروكسل", "بلجيكا", 50.8503, 4.3517, "Europe/Brussels"),
        City("madrid", "مدريد", "إسبانيا", 40.4168, -3.7038, "Europe/Madrid"),
        City("rome", "روما", "إيطاليا", 41.9028, 12.4964, "Europe/Rome"),
        City("vienna", "فيينا", "النمسا", 48.2082, 16.3738, "Europe/Vienna"),
        City("moscow", "موسكو", "روسيا", 55.7558, 37.6173, "Europe/Moscow"),
        City("new_york", "نيويورك", "الولايات المتحدة", 40.7128, -74.0060, "America/New_York"),
        City("chicago", "شيكاغو", "الولايات المتحدة", 41.8781, -87.6298, "America/Chicago"),
        City("los_angeles", "لوس أنجلوس", "الولايات المتحدة", 34.0522, -118.2437, "America/Los_Angeles"),
        City("toronto", "تورونتو", "كندا", 43.6532, -79.3832, "America/Toronto"),
        City("kuala_lumpur", "كوالالمبور", "ماليزيا", 3.1390, 101.6869, "Asia/Kuala_Lumpur"),
        City("jakarta", "جاكرتا", "إندونيسيا", -6.2088, 106.8456, "Asia/Jakarta"),
        City("singapore", "سنغافورة", "سنغافورة", 1.3521, 103.8198, "Asia/Singapore"),
        City("tokyo", "طوكيو", "اليابان", 35.6762, 139.6503, "Asia/Tokyo"),
        City("sydney", "سيدني", "أستراليا", -33.8688, 151.2093, "Australia/Sydney")
    )

    /** يرجع المدينة المطلوبة، أو القاهرة إن كان المعرّف غير معروف. */
    fun findCityById(cityId: String): City =
        cities.firstOrNull { it.id == cityId } ?: defaultCity
}
