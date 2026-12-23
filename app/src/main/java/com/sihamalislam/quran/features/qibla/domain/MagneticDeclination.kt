package com.sihamalislam.quran.features.qibla.domain

import android.hardware.GeomagneticField

/**
 * تصحيح الانحراف المغناطيسي (Magnetic Declination).
 *
 * البوصلة تقيس الشمال المغناطيسي، ودرجة القبلة محسوبة عن الشمال الحقيقي، والفرق بينهما
 * هو الانحراف المغناطيسي في مكان المستخدم. نأخذ القيمة من نموذج المجال المغناطيسي
 * العالمي (WMM) المضمّن في نظام أندرويد نفسه عبر [GeomagneticField]، فلا نحتاج ملف
 * بيانات ولا تحديثًا يدويًا، ودقته في حدود درجة واحدة.
 */
object MagneticDeclination {

    fun forLocation(
        latitude: Double,
        longitude: Double,
        altitudeMeters: Double = 0.0,
        epochMillis: Long = System.currentTimeMillis()
    ): Double {
        if (latitude.isNaN() || longitude.isNaN()) return 0.0
        return runCatching {
            GeomagneticField(
                latitude.toFloat(),
                longitude.toFloat(),
                altitudeMeters.toFloat(),
                epochMillis
            ).declination.toDouble()
        }.getOrDefault(0.0)
    }
}
