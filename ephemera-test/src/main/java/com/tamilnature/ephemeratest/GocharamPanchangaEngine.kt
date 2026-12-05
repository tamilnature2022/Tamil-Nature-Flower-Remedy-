package com.tamilnature.ephemeratest

/**
 * Panchanga values for current Gocharam time.
 * Inputs are Lahiri sidereal longitudes in degrees.
 */
class GocharamPanchangaEngine {

    data class Result(
        val weekday: String,
        val nakshatra: String,
        val yoga: String,
        val karana: String
    )

    private val nakshatras = listOf(
        "அசுவினி", "பரணி", "கார்த்திகை", "ரோகிணி", "மிருகசீரிடம்",
        "திருவாதிரை", "புனர்பூசம்", "பூசம்", "ஆயில்யம்", "மகம்",
        "பூரம்", "உத்திரம்", "அஸ்தம்", "சித்திரை", "சுவாதி",
        "விசாகம்", "அனுஷம்", "கேட்டை", "மூலம்", "பூராடம்",
        "உத்திராடம்", "திருவோணம்", "அவிட்டம்", "சதயம்", "பூரட்டாதி",
        "உத்திரட்டாதி", "ரேவதி"
    )

    private val yogas = listOf(
        "விஷ்கம்பம்", "பிரீதி", "ஆயுஷ்மான்", "சௌபாக்கியம்", "சோபனம்",
        "அதிகண்டம்", "சுகர்மம்", "திருதி", "சூலம்", "கண்டம்",
        "விருத்தி", "துருவம்", "வியாகாதம்", "ஹர்ஷணம்", "வஜ்ரம்",
        "சித்தி", "வியதீபாதம்", "வரீயான்", "பரிகம்", "சிவம்",
        "சித்தம்", "சாத்தியம்", "சுபம்", "சுக்கிலம்", "பிரம்மம்",
        "இந்திரம்", "வைதிருதி"
    )

    private val weekdays = listOf(
        "ஞாயிற்றுக்கிழமை", "திங்கட்கிழமை", "செவ்வாய்க்கிழமை",
        "புதன்கிழமை", "வியாழக்கிழமை", "வெள்ளிக்கிழமை", "சனிக்கிழமை"
    )

    private val movingKaranas = listOf(
        "பவம்", "பாலவம்", "கௌலவம்", "தைதுலம்",
        "கரசை", "வணிசை", "பத்திரை"
    )

    private val fixedKaranas = listOf(
        "கிம்ஸ்துக்னம்", "சகுனி", "சதுஷ்பாதம்", "நாகவம்"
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
        val yogaIndex =
            (normalize(sun + moon) / (360.0 / 27.0)).toInt().coerceIn(0, 26)

        val phase = normalize(moon - sun)
        val karanaIndex = (phase / 6.0).toInt().coerceIn(0, 59)
        val karana = when (karanaIndex) {
            0 -> fixedKaranas[0]
            in 1..56 -> movingKaranas[(karanaIndex - 1) % 7]
            57 -> fixedKaranas[1]
            58 -> fixedKaranas[2]
            else -> fixedKaranas[3]
        }

        return Result(
            weekday = weekdays[weekdayIndex],
            nakshatra = nakshatras[nakshatraIndex],
            yoga = yogas[yogaIndex],
            karana = karana
        )
    }
}
