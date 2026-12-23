package com.sihamalislam.quran.features.qibla.domain

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

object QiblaCalculator {

    // Sacred Kaaba coordinates in Makkah Al-Mukarramah
    const val KAABA_LATITUDE = 21.422487
    const val KAABA_LONGITUDE = 39.826206

    private const val EARTH_RADIUS_KM = 6371.0
    private const val RAD = Math.PI / 180.0
    private const val DEG = 180.0 / Math.PI

    /**
     * Calculates the forward azimuth bearing (in degrees, 0..360 from true North)
     * pointing towards the Holy Kaaba from any location on Earth.
     */
    fun calculateQiblaBearing(latitude: Double, longitude: Double): Double {
        val phi1 = latitude * RAD
        val phi2 = KAABA_LATITUDE * RAD
        val deltaLambda = (KAABA_LONGITUDE - longitude) * RAD

        val y = sin(deltaLambda) * cos(phi2)
        val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(deltaLambda)

        val initialBearing = atan2(y, x) * DEG
        return (initialBearing + 360.0) % 360.0
    }

    /**
     * Computes the signed angle difference from the device heading to the Qibla.
     * Returns a value between -180 and +180 degrees.
     * Negative means Qibla is to the left/counter-clockwise, positive means to the right.
     */
    /**
     * يحوّل اتجاه البوصلة (شمال مغناطيسي) إلى شمال حقيقي بإضافة الانحراف المغناطيسي،
     * لأن درجة القبلة محسوبة عن الشمال الحقيقي.
     */
    fun applyDeclination(magneticHeading: Double, declinationDegrees: Double): Double {
        val value = (magneticHeading + declinationDegrees) % 360.0
        return if (value < 0) value + 360.0 else value
    }

    fun calculateDeviation(qiblaBearing: Double, currentHeading: Double): Double {
        var diff = (qiblaBearing - currentHeading + 360.0) % 360.0
        if (diff > 180.0) {
            diff -= 360.0
        }
        return diff
    }

    /**
     * Checks if the device is pointing directly at the Qibla within acceptable tolerance.
     */
    fun isFacingQibla(deviation: Double, toleranceDegrees: Double = 3.0): Boolean {
        return kotlin.math.abs(deviation) <= toleranceDegrees
    }

    /**
     * Great-Circle distance to the Kaaba in kilometers.
     */
    fun distanceToKaabaKm(latitude: Double, longitude: Double): Double {
        val dLat = (KAABA_LATITUDE - latitude) * RAD
        val dLon = (KAABA_LONGITUDE - longitude) * RAD
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(latitude * RAD) * cos(KAABA_LATITUDE * RAD) *
            sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return EARTH_RADIUS_KM * c
    }
}
