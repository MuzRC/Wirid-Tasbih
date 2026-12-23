package com.muz.wiridtasbih.qibla

import android.hardware.GeomagneticField
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Status kekuatan medan magnet sekitar (dalam microtesla, uT).
 * Medan magnet semula jadi Bumi lazimnya berada sekitar 25 hingga 65 uT.
 */
enum class MagneticFieldStatus(val label: String) {
    NORMAL("Normal"),
    WARNING("Gangguan Ringan"),
    INTERFERENCE("Gangguan Magnet Tinggi")
}

/**
 * Kalkulator arah kiblat tepat menggunakan formula Great-Circle ke koordinat Kaabah
 * serta pembetulan deklinasi magnetik (GeomagneticField) bagi menukar utara magnetik
 * kepada utara sebenar (True North).
 */
object QiblaCalculator {

    // Koordinat tepat Kaabah, Masjidil Haram, Mekah
    const val KAABA_LATITUDE = 21.422487
    const val KAABA_LONGITUDE = 39.826206

    private const val EARTH_RADIUS_KM = 6371.0088
    const val ALIGNMENT_TOLERANCE_DEG = 2.0f

    /**
     * Mengira bearing kiblat sebenar (0°..360° mengikut arah jam dari Utara Sebenar).
     */
    fun calculateQiblaBearing(latitude: Double, longitude: Double): Float {
        val phi1 = Math.toRadians(latitude)
        val phi2 = Math.toRadians(KAABA_LATITUDE)
        val deltaLambda = Math.toRadians(KAABA_LONGITUDE - longitude)

        val y = sin(deltaLambda) * cos(phi2)
        val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(deltaLambda)
        val bearingRad = atan2(y, x)
        val bearingDeg = (Math.toDegrees(bearingRad) + 360.0) % 360.0
        return bearingDeg.toFloat()
    }

    /**
     * Mengira jarak Great-Circle (formula Haversine) dari lokasi pengguna ke Kaabah dalam km.
     */
    fun calculateDistanceToKaabaKm(latitude: Double, longitude: Double): Double {
        val phi1 = Math.toRadians(latitude)
        val phi2 = Math.toRadians(KAABA_LATITUDE)
        val dPhi = Math.toRadians(KAABA_LATITUDE - latitude)
        val dLambda = Math.toRadians(KAABA_LONGITUDE - longitude)

        val sinDPhi = sin(dPhi / 2.0)
        val sinDLambda = sin(dLambda / 2.0)
        val a = sinDPhi * sinDPhi + cos(phi1) * cos(phi2) * sinDLambda * sinDLambda
        val c = 2.0 * asin(sqrt(a.coerceIn(0.0, 1.0)))
        return EARTH_RADIUS_KM * c
    }

    /**
     * Mendapatkan deklinasi magnetik (darjah) di lokasi dan masa semasa.
     * Utara Sebenar = Utara Magnetik + Deklinasi.
     */
    fun getMagneticDeclination(
        latitude: Double,
        longitude: Double,
        altitudeMeters: Double = 0.0,
        timeMillis: Long = System.currentTimeMillis()
    ): Float {
        return runCatching {
            GeomagneticField(
                latitude.toFloat(),
                longitude.toFloat(),
                altitudeMeters.toFloat(),
                timeMillis
            ).declination
        }.getOrDefault(0f)
    }

    /**
     * Menormalkan sudut kepada julat [0f, 360f).
     */
    fun normalizeDegrees(deg: Float): Float {
        var d = deg % 360f
        if (d < 0f) d += 360f
        return d
    }

    /**
     * Beza sudut bertanda terpendek dari [fromDeg] ke [toDeg] dalam julat [-180f, +180f].
     * Positif = pusing ke kanan (arah jam), Negatif = pusing ke kiri (lawan jam).
     */
    fun shortestAngleDelta(fromDeg: Float, toDeg: Float): Float {
        var delta = (toDeg - fromDeg) % 360f
        if (delta > 180f) delta -= 360f
        if (delta < -180f) delta += 360f
        return delta
    }

    /**
     * Penilaian kekuatan medan magnet sekitar bagi mengesan objek besi, pembesar suara,
     * atau sarung telefon bermagnet yang boleh memesongkan arah kompas.
     */
    fun evaluateMagneticField(microTesla: Float): MagneticFieldStatus {
        return when {
            microTesla <= 0f -> MagneticFieldStatus.NORMAL
            microTesla < 18f || microTesla > 75f -> MagneticFieldStatus.INTERFERENCE
            microTesla < 23f || microTesla > 67f -> MagneticFieldStatus.WARNING
            else -> MagneticFieldStatus.NORMAL
        }
    }

    /**
     * Menukar sudut darjah kepada nama mata angin ringkas Bahasa Melayu.
     */
    fun cardinalLabel(degrees: Float): String {
        val d = normalizeDegrees(degrees)
        return when {
            d < 22.5f || d >= 337.5f -> "Utara"
            d < 67.5f -> "Timur Laut"
            d < 112.5f -> "Timur"
            d < 157.5f -> "Tenggara"
            d < 202.5f -> "Selatan"
            d < 247.5f -> "Barat Daya"
            d < 292.5f -> "Barat"
            else -> "Barat Laut"
        }
    }
}
