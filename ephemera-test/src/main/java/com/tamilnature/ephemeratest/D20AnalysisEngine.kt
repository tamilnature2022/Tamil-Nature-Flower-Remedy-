package com.tamilnature.ephemeratest

/** D20 Vimshamsa module using the D20 profile defined in the Phase19 interpretation matrix. */
object D20AnalysisEngine {
    fun buildD20VimshamsaInterpretation(
        lagnaSign: Int,
        positions: Map<String, Double>,
        rasiNames: Array<String>,
        signIndex: (Double) -> Int,
        getHouseLord: (Int, Int) -> String,
        getVargaDignity: (String, Int) -> String,
        getGrahaAspectsFromHouse: (Int, String) -> List<Int>
    ): String {
        val houses = listOf(5, 9, 12, 1)
        val sb = StringBuilder()
        sb.append("\n\n==============================\n")
        sb.append("D20 Vimshamsa — ஆன்மிகம், வழிபாடு, பயிற்சி மற்றும் ஆன்மிகப் பயணம்\n")
        sb.append("==============================\n")
        sb.append("5, 9 மற்றும் 12-ம் பாவங்கள்; லக்னம் மற்றும் அவற்றின் அதிபதிகள் இணைத்து வாசிக்கப்படுகின்றன.\n")
        sb.append("\nமுக்கிய பாவங்களின் ஆய்வு (occupancy, incoming Drishti, lord placement & dignity):\n")
        for (h in houses) {
            val sign = (lagnaSign + h - 1) % 12
            val occupants = positions.filter { signIndex(it.value) == sign }.keys
            val lord = getHouseLord(h, lagnaSign)
            val lordLon = positions[lord]
            val lordHouse = lordLon?.let { ((signIndex(it) - lagnaSign + 12) % 12) + 1 }
            val lordDignity = lordLon?.let { getVargaDignity(lord, signIndex(it)) } ?: "நிலை கிடைக்கவில்லை"
            val incoming = positions.mapNotNull { (planet, lon) ->
                val sourceHouse = ((signIndex(lon) - lagnaSign + 12) % 12) + 1
                if (h in getGrahaAspectsFromHouse(sourceHouse, planet)) planet else null
            }
            val title = when (h) {
                5 -> "5-ம் பாவம் — பயிற்சி/உள்ளுணர்வு"
                9 -> "9-ம் பாவம் — ஆன்மிக வழி"
                12 -> "12-ம் பாவம் — தியான/விலகல்"
                else -> "1-ம் பாவம் — ஆன்மிக தன்மை"
            }
            sb.append("\n$title (${rasiNames[sign]}):\n")
            sb.append("கிரகங்கள்: ${if (occupants.isEmpty()) "இல்லை" else occupants.joinToString(", ")}\n")
            sb.append("பார்வை: ${if (incoming.isEmpty()) "இல்லை" else incoming.joinToString(", ")}\n")
            sb.append("பாவ அதிபதி: $lord\n")
            sb.append("அதிபதி நிலை: ${if (lordLon == null) "நிலை கிடைக்கவில்லை" else "${rasiNames[signIndex(lordLon)]} ராசி, $lordHouse-ஆம் பாவம்; $lordDignity"}\n")
        }
        sb.append("\nPlanet-specific supporting indicators:\n")
        for (planet in listOf("குரு", "சனி", "கேது")) {
            val lon = positions[planet] ?: continue
            val sign = signIndex(lon)
            val house = ((sign - lagnaSign + 12) % 12) + 1
            val received = positions.mapNotNull { (source, sourceLon) ->
                if (source == planet) return@mapNotNull null
                val sourceHouse = ((signIndex(sourceLon) - lagnaSign + 12) % 12) + 1
                if (house in getGrahaAspectsFromHouse(sourceHouse, source)) source else null
            }
            sb.append("$planet: ${rasiNames[sign]}, $house-ஆம் பாவம்; ${getVargaDignity(planet, sign)}; பெறும் பார்வை: ${if(received.isEmpty()) "இல்லை" else received.joinToString(", ")}\n")
        }
        sb.append("\nIntegrated reading guidance: 5, 9 மற்றும் 12-ம் பாவங்களின் நிலை, அவற்றின் அதிபதிகள், லக்னம், குரு, சனி மற்றும் கேது ஆகியவற்றின் dignity, occupancy மற்றும் பார்வைகளை ஒருங்கிணைத்து வாசிக்கவும். இவை பாரம்பரிய ஜோதிடக் குறியீடுகள்; உறுதியான prediction அல்ல.\n")
        return sb.toString()
    }
}
