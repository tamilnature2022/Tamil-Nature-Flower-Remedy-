package com.tamilnature.ephemeratest

/** D4 Chaturthamsa interpretation extracted from the successful Phase23 MainActivity source. */
object D4AnalysisEngine {
    fun buildD4ChaturthamsaInterpretation(
        lagnaSign: Int,
        positions: Map<String, Double>,
        rasiNames: Array<String>,
        signIndex: (Double) -> Int,
        getHouseLord: (Int, Int) -> String,
        getVargaDignity: (String, Int) -> String,
        getGrahaAspectsFromHouse: (Int, String) -> List<Int>
    ): String {
        val houses = listOf(4, 9, 1)
        val sb = StringBuilder()
        sb.append("\n\n==============================\n")
        sb.append("D4 CHaturthamsa — வீடு, நிலம், சொத்து, குடியிருப்பு, உள்ளார்ந்த நிலைத்தன்மை\n")
        sb.append("==============================\n")
        sb.append("4-ம் பாவம்/அதிபதி முதன்மை; 1-ம் மற்றும் 9-ம் பாவங்கள் துணைச் சூழலாகப் பார்க்கப்படுகின்றன.\n")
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
                4 -> "4-ம் பாவம் — வீடு/சொத்து"
                9 -> "9-ம் பாவம் — ஆதரவு/பாக்கியச் சூழல்"
                else -> "1-ம் பாவம் — அடிப்படை நிலை"
            }
            sb.append("\n$title (${rasiNames[sign]}):\n")
            sb.append("கிரகங்கள்: ${if (occupants.isEmpty()) "இல்லை" else occupants.joinToString(", ")}\n")
            sb.append("பார்வை: ${if (incoming.isEmpty()) "இல்லை" else incoming.joinToString(", ")}\n")
            sb.append("பாவ அதிபதி: $lord\n")
            sb.append("அதிபதி நிலை: ${if (lordLon == null) "நிலை கிடைக்கவில்லை" else "${rasiNames[signIndex(lordLon)]} ராசி, $lordHouse-ஆம் பாவம்; $lordDignity"}\n")
        }
        sb.append("\nPlanet-specific supporting indicators:\n")
        for (planet in listOf("சந்திரன்", "செவ்வாய்", "சுக்கிரன்")) {
            val lon = positions[planet] ?: continue
            val sign = signIndex(lon)
            val house = ((sign - lagnaSign + 12) % 12) + 1
            val received = positions.mapNotNull { (source, sourceLon) ->
                if (source == planet) return@mapNotNull null
                val sourceHouse = ((signIndex(sourceLon) - lagnaSign + 12) % 12) + 1
                if (house in getGrahaAspectsFromHouse(sourceHouse, source)) source else null
            }
            sb.append("$planet: ${rasiNames[sign]}, $house-ஆம் பாவம்; ${getVargaDignity(planet, sign)}; பெறும் பார்வை: ${if (received.isEmpty()) "இல்லை" else received.joinToString(", ")}\n")
        }
        sb.append("\nIntegrated reading guidance: 4-ம் பாவம் மற்றும் அதன் அதிபதியின் நிலையை முதன்மையாகவும், 1-ம் மற்றும் 9-ம் பாவங்கள், dignity, occupancy, incoming Drishti மற்றும் சந்திரன்/செவ்வாய்/சுக்கிரன் குறியீடுகளைத் துணையாகவும் ஒருங்கிணைத்து வாசிக்கவும். இவை பாரம்பரிய ஜோதிடக் குறியீடுகள்; உறுதியான prediction அல்ல.\n")
        return sb.toString()
    }
}
