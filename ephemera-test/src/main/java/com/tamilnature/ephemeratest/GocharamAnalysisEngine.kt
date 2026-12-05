package com.tamilnature.ephemeratest

/**
 * Gocharam analysis rules extracted from:
 * MainActivity_Phase32_D27_Integrated.kt — STEP 19 and STEP 20.
 *
 * Keeps the source table/counting rules. Tithi Sunya table is marked as
 * a research prototype; Mudakku is marked experimental in the source.
 */
object GocharamAnalysisEngine {

    data class Result(
        val tithiNumber: Int,
        val tithiWithinPaksha: Int,
        val tithiName: String,
        val paksha: String,
        val tithiSunyaSigns: Set<String>,
        val tithiSunyaPlanets: List<String>,
        val planetsInTithiSunyaSigns: List<String>,
        val mudakkuSign: String,
        val mudakkuSignLord: String,
        val planetsInMudakkuSign: List<String>,
        val mudakkuLordSign: String?
    )

    private val rasiNames = listOf(
        "மேஷம்", "ரிஷபம்", "மிதுனம்", "கடகம்",
        "சிம்மம்", "கன்னி", "துலாம்", "விருச்சிகம்",
        "தனுசு", "மகரம்", "கும்பம்", "மீனம்"
    )

    // Exact STEP 19 Tithi Sunya table from the source file.
    private val sunyaTable = mapOf(
        1 to (listOf("மகரம்", "துலாம்") to listOf("சனி", "சுக்கிரன்")),
        2 to (listOf("தனுசு", "மீனம்") to listOf("குரு")),
        3 to (listOf("மகரம்", "சிம்மம்") to listOf("சனி", "சூரியன்")),
        4 to (listOf("கும்பம்", "ரிஷபம்") to listOf("சனி", "சுக்கிரன்")),
        5 to (listOf("மிதுனம்", "கன்னி") to listOf("புதன்")),
        6 to (listOf("மேஷம்", "சிம்மம்") to listOf("செவ்வாய்", "சூரியன்")),
        7 to (listOf("தனுசு", "கடகம்") to listOf("குரு", "சந்திரன்")),
        8 to (listOf("மிதுனம்", "கன்னி") to listOf("புதன்")),
        9 to (listOf("சிம்மம்", "விருச்சிகம்") to listOf("சூரியன்", "செவ்வாய்")),
        10 to (listOf("சிம்மம்", "விருச்சிகம்") to listOf("சூரியன்", "செவ்வாய்")),
        11 to (listOf("தனுசு", "மீனம்") to listOf("குரு")),
        12 to (listOf("மகரம்", "துலாம்") to listOf("சனி", "சுக்கிரன்")),
        13 to (listOf("ரிஷபம்", "சிம்மம்") to listOf("சுக்கிரன்", "சூரியன்")),
        14 to (listOf("மிதுனம்", "கன்னி", "தனுசு", "மீனம்") to listOf("புதன்", "குரு"))
    )

    private fun normalize(value: Double): Double =
        ((value % 360.0) + 360.0) % 360.0

    private fun signIndex(longitude: Double): Int =
        (normalize(longitude) / 30.0).toInt().coerceIn(0, 11)

    private fun signLord(sign: Int): String = when (sign) {
        0, 7 -> "செவ்வாய்"
        1, 6 -> "சுக்கிரன்"
        2, 5 -> "புதன்"
        3 -> "சந்திரன்"
        4 -> "சூரியன்"
        8, 11 -> "குரு"
        9, 10 -> "சனி"
        else -> ""
    }

    /**
     * Pass Lahiri sidereal longitudes in degrees for current transit planets.
     * Keys must use the Tamil planet names used by the source engine.
     */
    fun calculate(planetPositions: Map<String, Double>): Result {
        val sun = planetPositions["சூரியன்"]
            ?: throw IllegalArgumentException("சூரியன் longitude கிடைக்கவில்லை")
        val moon = planetPositions["சந்திரன்"]
            ?: throw IllegalArgumentException("சந்திரன் longitude கிடைக்கவில்லை")

        // STEP 19 — same Moon-Sun phase calculation and table lookup.
        val phaseAngle = normalize(moon - sun)
        val tithiNumber = ((phaseAngle / 12.0).toInt() + 1).coerceIn(1, 30)
        val paksha = if (tithiNumber <= 15)
            "வளர்பிறை (Shukla Paksha)"
        else
            "தேய்பிறை (Krishna Paksha)"
        val tithiWithinPaksha =
            if (tithiNumber <= 15) tithiNumber else tithiNumber - 15

        val tithiNames = listOf(
            "", "பிரதமை", "துவிதியை", "திரிதியை", "சதுர்த்தி",
            "பஞ்சமி", "ஷஷ்டி", "சப்தமி", "அஷ்டமி", "நவமி",
            "தசமி", "ஏகாதசி", "துவாதசி", "திரயோதசி", "சதுர்த்தசி",
            "பௌர்ணமி"
        )
        val tithiName = when (tithiNumber) {
            15 -> "பௌர்ணமி"
            30 -> "அமாவாசை"
            else -> tithiNames[tithiWithinPaksha]
        }

        // Source table deliberately has no entry for Purnima/Amavasya.
        val sunyaEntry = if (tithiWithinPaksha in 1..14)
            sunyaTable[tithiWithinPaksha] else null
        val sunyaSigns = sunyaEntry?.first.orEmpty().toSet()
        val sunyaPlanets = sunyaEntry?.second.orEmpty()
        val planetsInSunya = planetPositions.filter { (_, longitude) ->
            rasiNames[signIndex(longitude)] in sunyaSigns
        }.keys.toList()

        // STEP 20 — exact source's inclusive count from Sun sign to Sagittarius.
        val sunSignIndex = signIndex(sun)
        val sagittariusIndex = 8
        val countFromSunToSagittarius =
            ((sagittariusIndex - sunSignIndex + 12) % 12) + 1
        val mudakkuSignIndex =
            (sagittariusIndex + countFromSunToSagittarius - 1) % 12
        val mudakkuSign = rasiNames[mudakkuSignIndex]
        val mudakkuLord = signLord(mudakkuSignIndex)
        val planetsInMudakku = planetPositions.filter { (_, longitude) ->
            signIndex(longitude) == mudakkuSignIndex
        }.keys.toList()
        val mudakkuLordLongitude = planetPositions[mudakkuLord]
        val mudakkuLordSign = mudakkuLordLongitude?.let {
            rasiNames[signIndex(it)]
        }

        return Result(
            tithiNumber = tithiNumber,
            tithiWithinPaksha = tithiWithinPaksha,
            tithiName = tithiName,
            paksha = paksha,
            tithiSunyaSigns = sunyaSigns,
            tithiSunyaPlanets = sunyaPlanets,
            planetsInTithiSunyaSigns = planetsInSunya,
            mudakkuSign = mudakkuSign,
            mudakkuSignLord = mudakkuLord,
            planetsInMudakkuSign = planetsInMudakku,
            mudakkuLordSign = mudakkuLordSign
        )
    }
}
