package com.sihamalislam.quran.features.prayer.data

import com.sihamalislam.quran.features.prayer.domain.model.City

/**
 * قائمة المدن والمحافظات المصرية مع إحداثياتها.
 *
 * كل المدن في نطاق توقيت واحد (Africa/Cairo)، ومعرّف المنطقة الزمنية يُستخدم عند تحويل
 * مواقيت الصلاة حتى يُحسب التوقيت الصيفي المصري تلقائياً.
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

    /** كل المدن مرتبة، والقاهرة أولاً. */
    val cities: List<City> = listOf(
        defaultCity,
        City(
            id = "giza",
            arabicName = "الجيزة",
            country = "مصر",
            latitude = 30.0131,
            longitude = 31.2089,
            timeZoneId = CAIRO_TIME_ZONE
        ),
        City(
            id = "alexandria",
            arabicName = "الإسكندرية",
            country = "مصر",
            latitude = 31.2001,
            longitude = 29.9187,
            timeZoneId = CAIRO_TIME_ZONE
        ),
        City(
            id = "port_said",
            arabicName = "بورسعيد",
            country = "مصر",
            latitude = 31.2653,
            longitude = 32.3019,
            timeZoneId = CAIRO_TIME_ZONE
        ),
        City(
            id = "suez",
            arabicName = "السويس",
            country = "مصر",
            latitude = 29.9668,
            longitude = 32.5498,
            timeZoneId = CAIRO_TIME_ZONE
        ),
        City(
            id = "ismailia",
            arabicName = "الإسماعيلية",
            country = "مصر",
            latitude = 30.5965,
            longitude = 32.2715,
            timeZoneId = CAIRO_TIME_ZONE
        ),
        City(
            id = "damietta",
            arabicName = "دمياط",
            country = "مصر",
            latitude = 31.4165,
            longitude = 31.8133,
            timeZoneId = CAIRO_TIME_ZONE
        ),
        City(
            id = "mansoura",
            arabicName = "المنصورة",
            country = "مصر",
            latitude = 31.0409,
            longitude = 31.3785,
            timeZoneId = CAIRO_TIME_ZONE
        ),
        City(
            id = "tanta",
            arabicName = "طنطا",
            country = "مصر",
            latitude = 30.7885,
            longitude = 31.0019,
            timeZoneId = CAIRO_TIME_ZONE
        ),
        City(
            id = "zagazig",
            arabicName = "الزقازيق",
            country = "مصر",
            latitude = 30.5877,
            longitude = 31.5020,
            timeZoneId = CAIRO_TIME_ZONE
        ),
        City(
            id = "banha",
            arabicName = "بنها",
            country = "مصر",
            latitude = 30.4596,
            longitude = 31.1837,
            timeZoneId = CAIRO_TIME_ZONE
        ),
        City(
            id = "kafr_el_sheikh",
            arabicName = "كفر الشيخ",
            country = "مصر",
            latitude = 31.1107,
            longitude = 30.9388,
            timeZoneId = CAIRO_TIME_ZONE
        ),
        City(
            id = "damanhour",
            arabicName = "دمنهور",
            country = "مصر",
            latitude = 31.0341,
            longitude = 30.4682,
            timeZoneId = CAIRO_TIME_ZONE
        ),
        City(
            id = "fayoum",
            arabicName = "الفيوم",
            country = "مصر",
            latitude = 29.3084,
            longitude = 30.8428,
            timeZoneId = CAIRO_TIME_ZONE
        ),
        City(
            id = "beni_suef",
            arabicName = "بني سويف",
            country = "مصر",
            latitude = 29.0661,
            longitude = 31.0994,
            timeZoneId = CAIRO_TIME_ZONE
        ),
        City(
            id = "minya",
            arabicName = "المنيا",
            country = "مصر",
            latitude = 28.1099,
            longitude = 30.7503,
            timeZoneId = CAIRO_TIME_ZONE
        ),
        City(
            id = "asyut",
            arabicName = "أسيوط",
            country = "مصر",
            latitude = 27.1809,
            longitude = 31.1837,
            timeZoneId = CAIRO_TIME_ZONE
        ),
        City(
            id = "sohag",
            arabicName = "سوهاج",
            country = "مصر",
            latitude = 26.5591,
            longitude = 31.6957,
            timeZoneId = CAIRO_TIME_ZONE
        ),
        City(
            id = "qena",
            arabicName = "قنا",
            country = "مصر",
            latitude = 26.1551,
            longitude = 32.7160,
            timeZoneId = CAIRO_TIME_ZONE
        ),
        City(
            id = "luxor",
            arabicName = "الأقصر",
            country = "مصر",
            latitude = 25.6872,
            longitude = 32.6396,
            timeZoneId = CAIRO_TIME_ZONE
        ),
        City(
            id = "aswan",
            arabicName = "أسوان",
            country = "مصر",
            latitude = 24.0889,
            longitude = 32.8998,
            timeZoneId = CAIRO_TIME_ZONE
        ),
        City(
            id = "hurghada",
            arabicName = "الغردقة",
            country = "مصر",
            latitude = 27.2579,
            longitude = 33.8116,
            timeZoneId = CAIRO_TIME_ZONE
        ),
        City(
            id = "sharm_el_sheikh",
            arabicName = "شرم الشيخ",
            country = "مصر",
            latitude = 27.9158,
            longitude = 34.3300,
            timeZoneId = CAIRO_TIME_ZONE
        ),
        City(
            id = "marsa_matrouh",
            arabicName = "مرسى مطروح",
            country = "مصر",
            latitude = 31.3543,
            longitude = 27.2373,
            timeZoneId = CAIRO_TIME_ZONE
        )
    )

    /** يرجع المدينة المطلوبة، أو القاهرة إن كان المعرّف غير معروف. */
    fun findCityById(cityId: String): City =
        cities.firstOrNull { it.id == cityId } ?: defaultCity
}
