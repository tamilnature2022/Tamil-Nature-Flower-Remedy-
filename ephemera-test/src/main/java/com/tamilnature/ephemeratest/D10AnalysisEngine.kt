package com.tamilnature.ephemeratest

/** D10 Dasamsa analysis extracted from the Phase19 D10-specific interpretation profile. */
object D10AnalysisEngine {
    fun buildD10DasamsaInterpretation(
        lagnaSign: Int,
        positions: Map<String, Double>,
        rasiNames: Array<String>,
        signIndex: (Double) -> Int,
        getHouseLord: (Int, Int) -> String,
        getVargaDignity: (String, Int) -> String,
        getGrahaAspectsFromHouse: (Int, String) -> List<Int>
    ): String {
        val houses = listOf(10, 6, 2, 11)
        val sb = StringBuilder()
        sb.append("\n\n==============================\n")
        sb.append("D10 Dasamsa — தொழில், பணி, பொறுப்பு, சேவை மற்றும் வருவாய் தொடர்பான career indicators\n")
        sb.append("==============================\n")
        sb.append("10-ம் பாவம்/அதிபதி முதன்மை; 6, 2 மற்றும் 11-ம் பாவங்கள் தொழில் சூழலுக்கான துணைக் குறியீடுகள்.\n")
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
                10 -> "10-ம் பாவம் — தொழில்"
                6 -> "6-ம் பாவம் — சேவை/பணி"
                2 -> "2-ம் பாவம் — வளங்கள்"
                else -> "11-ம் பாவம் — லாபம்/தொடர்பு"
            }
            sb.append("\n$title (${rasiNames[sign]}):\n")
            sb.append("கிரகங்கள்: ${if (occupants.isEmpty()) "இல்லை" else occupants.joinToString(", ")}\n")
            sb.append("பார்வை: ${if (incoming.isEmpty()) "இல்லை" else incoming.joinToString(", ")}\n")
            sb.append("பாவ அதிபதி: $lord\n")
            sb.append("அதிபதி நிலை: ${if (lordLon == null) "நிலை கிடைக்கவில்லை" else "${rasiNames[signIndex(lordLon)]} ராசி, $lordHouse-ஆம் பாவம்; $lordDignity"}\n")
        }
        sb.append("\nPlanet-specific supporting indicators:\n")
        for (planet in listOf("சூரியன்", "சனி", "புதன்", "செவ்வாய்")) {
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
        sb.append("\nIntegrated reading guidance: 10-ம் பாவம் மற்றும் அதன் அதிபதியை முதன்மையாகவும், 6, 2 மற்றும் 11-ம் பாவங்களின் நிலையை தொழில் சூழலுக்கான துணைக் குறியீடுகளாகவும் வாசிக்கவும். சூரியன், சனி, புதன் மற்றும் செவ்வாய் ஆகியவற்றின் நிலை, dignity, occupancy மற்றும் incoming Drishti-யையும் ஒருங்கிணைக்கவும். இவை பாரம்பரிய ஜோதிடக் குறியீடுகள்; உறுதியான prediction அல்ல.\n")
        return sb.toString()
    }
}
