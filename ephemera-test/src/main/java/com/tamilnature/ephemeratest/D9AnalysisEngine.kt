package com.tamilnature.ephemeratest

/** D9 Navamsa analysis extracted from the Phase19 multi-varga interpretation profile. */
object D9AnalysisEngine {
    fun buildD9NavamsaInterpretation(
        lagnaSign: Int,
        positions: Map<String, Double>,
        rasiNames: Array<String>,
        signIndex: (Double) -> Int,
        getHouseLord: (Int, Int) -> String,
        getVargaDignity: (String, Int) -> String,
        getGrahaAspectsFromHouse: (Int, String) -> List<Int>
    ): String {
        val houses = listOf(7, 9, 1)
        val sb = StringBuilder()
        sb.append("\n\n==============================\n")
        sb.append("D9 Navamsa — திருமணம், உறவு, தர்மம் மற்றும் கிரக நிலைத்தன்மை\n")
        sb.append("==============================\n")
        sb.append("7-ம் பாவம்/அதிபதி, 9-ம் பாவம் மற்றும் லக்னம் இணைத்து வாசிக்கப்படுகின்றன.\n")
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
                7 -> "7-ம் பாவம் — திருமணம்/உறவு"
                9 -> "9-ம் பாவம் — தர்மம்"
                else -> "1-ம் பாவம் — தன்மை"
            }
            sb.append("\n$title (${rasiNames[sign]}):\n")
            sb.append("கிரகங்கள்: ${if (occupants.isEmpty()) "இல்லை" else occupants.joinToString(", ")}\n")
            sb.append("பார்வை: ${if (incoming.isEmpty()) "இல்லை" else incoming.joinToString(", ")}\n")
            sb.append("பாவ அதிபதி: $lord\n")
            sb.append("அதிபதி நிலை: ${if (lordLon == null) "நிலை கிடைக்கவில்லை" else "${rasiNames[signIndex(lordLon)]} ராசி, $lordHouse-ஆம் பாவம்; $lordDignity"}\n")
        }
        sb.append("\nPlanet-specific supporting indicators:\n")
        for (planet in listOf("சுக்கிரன்", "குரு")) {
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
        sb.append("\nIntegrated reading guidance: 7-ம் பாவம்/அதிபதி, 9-ம் பாவம் மற்றும் லக்னத்தை முதன்மையாக இணைத்து வாசிக்கவும். சுக்கிரன்/குரு நிலை, dignity, occupancy மற்றும் incoming Drishti ஆகியவற்றைத் துணைக் குறியீடுகளாகப் பார்க்கவும். இவை பாரம்பரிய ஜோதிடக் குறியீடுகள்; உறுதியான prediction அல்ல.\n")
        return sb.toString()
    }
}
