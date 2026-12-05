package com.tamilnature.ephemeratest

/**
 * Panchanga values for Gocharam / Prasannam.
 * Inputs are Lahiri sidereal longitudes in degrees.
 *
 * NKV nakshatra, karana, yoga, yogi and avayogi mappings are used.
 * Tithi lord is intentionally not included yet.
 */
class GocharamPanchangaEngine {

    data class Result(
        val weekday: String,
        val nakshatra: String,
        val nakshatraLord: String,
        val yoga: String,
        val yogiNakshatra: String,
        val yogiPlanet: String,
        val avayogiNakshatra: String,
        val avayogiPlanet: String,
        val karana: String,
        val karanaLord: String
    )

    private data class KaranaInfo(
        val name: String,
        val lord: String
    )

    private val nakshatras = listOf(
        "அஸ்வினி", "பரணி", "கார்த்திகை", "ரோகிணி", "மிருகசீரிடம்",
        "திருவாதிரை", "புனர்பூசம்", "பூசம்", "ஆயில்யம்", "மகம்",
        "பூரம்", "உத்திரம்", "அஸ்தம்", "சித்திரை", "சுவாதி",
        "விசாகம்", "அனுஷம்", "கேட்டை", "மூலம்", "பூராடம்",
        "உத்திராடம்", "திருவோணம்", "அவிட்டம்", "சதயம்", "பூரட்டாதி",
        "உத்திரட்டாதி", "ரேவதி"
    )

    // User-provided NKV 27 Nakshatra lord sequence.
    private val nakshatraLords = listOf(
        "கேது", "சுக்கிரன்", "சூரியன்", "சந்திரன்", "செவ்வாய்",
        "ராகு", "குரு", "சனி", "புதன்", "கேது",
        "சுக்கிரன்", "சூரியன்", "சந்திரன்", "செவ்வாய்", "ராகு",
        "குரு", "சனி", "புதன்", "கேது", "சுக்கிரன்",
        "சூரியன்", "சந்திரன்", "செவ்வாய்", "ராகு", "குரு",
        "சனி", "புதன்"
    )

    private val weekdays = listOf(
        "ஞாயிற்றுக்கிழமை", "திங்கட்கிழமை", "செவ்வாய்க்கிழமை",
        "புதன்கிழமை", "வியாழக்கிழமை", "வெள்ளிக்கிழமை", "சனிக்கிழமை"
    )

    // NKV Karana lord mapping supplied by the user.
    private val movingKaranas = listOf(
        KaranaInfo("பவம்", "செவ்வாய்"),
        KaranaInfo("பாலவம்", "ராகு"),
        KaranaInfo("கௌலவம்", "சனி"),
        KaranaInfo("தைத்துளை", "சுக்கிரன்"),
        KaranaInfo("கரசை", "சந்திரன்"),
        KaranaInfo("வணிசை", "சூரியன்"),
        KaranaInfo("பத்திரை", "கேது")
    )

    private val fixedKaranas = listOf(
        KaranaInfo("கிம்ஸ்துக்னம்", "புதன்"),
        KaranaInfo("சகுனி", "சனி"),
        KaranaInfo("சதுஷ்பாதம்", "குரு"),
        KaranaInfo("நாகவம்", "ராகு")
    )

    private fun normalize(value: Double): Double =
        ((value % 360.0) + 360.0) % 360.0

    fun calculate(
        sunLongitude: Double,
        moonLongitude: Double,
        calculationTimeMillis: Long
    ): Result {
        require(sunLongitude.isFinite() && moonLongitude.isFinite()) {
            "Sun/Moon longitude invalid"
        }

        val calendar = java.util.Calendar.getInstance().apply {
            timeInMillis = calculationTimeMillis
        }
        val weekdayIndex =
            (calendar.get(java.util.Calendar.DAY_OF_WEEK) - java.util.Calendar.SUNDAY)
                .coerceIn(0, 6)

        val sun = normalize(sunLongitude)
        val moon = normalize(moonLongitude)

        val nakshatraIndex =
            (moon / (360.0 / 27.0)).toInt().coerceIn(0, 26)

        // NKV table order is the 27 Nithya Yoga order.
        val yogaIndex =
            (normalize(sun + moon) / (360.0 / 27.0)).toInt().coerceIn(0, 26)
        val yogaInfo = GocharamNkvYogaTable.all[yogaIndex]

        val phase = normalize(moon - sun)
        val karanaIndex = (phase / 6.0).toInt().coerceIn(0, 59)
        val karanaInfo = when (karanaIndex) {
            0 -> fixedKaranas[0]
            in 1..56 -> movingKaranas[(karanaIndex - 1) % 7]
            57 -> fixedKaranas[1]
            58 -> fixedKaranas[2]
            else -> fixedKaranas[3]
        }

        return Result(
            weekday = weekdays[weekdayIndex],
            nakshatra = nakshatras[nakshatraIndex],
            nakshatraLord = nakshatraLords[nakshatraIndex],
            yoga = yogaInfo.yoga,
            yogiNakshatra = yogaInfo.yogiNakshatra,
            yogiPlanet = yogaInfo.yogiPlanet,
            avayogiNakshatra = yogaInfo.avayogiNakshatra,
            avayogiPlanet = yogaInfo.avayogiPlanet,
            karana = karanaInfo.name,
            karanaLord = karanaInfo.lord
        )
    }
}
