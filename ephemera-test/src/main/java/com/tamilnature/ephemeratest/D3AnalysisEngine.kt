package com.tamilnature.ephemeratest

/** D3 Drekkana interpretation extracted from the Phase19-based D2-success source. */
object D3AnalysisEngine {
    fun buildD3DrekkanaInterpretation(
        lagnaSign: Int,
        positions: Map<String, Double>,
        rasiNames: Array<String>,
        signIndex: (Double) -> Int,
        getHouseLord: (Int, Int) -> String,
        getVargaDignity: (String, Int) -> String,
        getGrahaAspectsFromHouse: (Int, String) -> List<Int>
    ): String {
        val sb = StringBuilder()
        sb.append("\n==============================\n")
        sb.append("D3 DREKKANA — முயற்சி, தைரியம் & சகோதர உறவுக் குறியீடுகள்\n")
        sb.append("==============================\n")
        sb.append("D3-ல் 3-ம் பாவம் மற்றும் அதன் அதிபதி முதன்மையாகவும், 11-ம் பாவம், 6-ம் பாவம் மற்றும் செவ்வாய் தொடர்பான குறியீடுகள் துணையாகவும் பாரம்பரியமாக ஆய்வு செய்யப்படுகின்றன.\n")
        for (h in listOf(3, 6, 11)) {
            val sign = (lagnaSign + h - 1) % 12
            val occupants = positions.filter { signIndex(it.value) == sign }.keys
            val lord = getHouseLord(h, lagnaSign)
            val lordLon = positions[lord]
            val lordHouse = lordLon?.let { ((signIndex(it) - lagnaSign + 12) % 12) + 1 }
            val lordDignity = lordLon?.let { getVargaDignity(lord, signIndex(it)) } ?: "நிலை கிடைக்கவில்லை"
            val aspects = positions.mapNotNull { (planet, lon) ->
                val sourceHouse = ((signIndex(lon) - lagnaSign + 12) % 12) + 1
                if (h in getGrahaAspectsFromHouse(sourceHouse, planet)) planet else null
            }
            val title = when (h) {
                3 -> "3-ம் பாவம் — முயற்சி, தைரியம், சகோதரர்/சகோதரி"
                6 -> "6-ம் பாவம் — போட்டி, தடைகளை எதிர்கொள்ளும் குறியீடுகள்"
                else -> "11-ம் பாவம் — முயற்சியின் விளைவுகள், ஆதரவு மற்றும் இலக்குகள்"
            }
            sb.append("\n$title (${rasiNames[sign]}):\n")
            sb.append("கிரகங்கள்: ${if (occupants.isEmpty()) "இல்லை" else occupants.joinToString(", ")}\n")
            sb.append("பார்வை: ${if (aspects.isEmpty()) "இல்லை" else aspects.joinToString(", ")}\n")
            sb.append("பாவ அதிபதி: $lord\n")
            sb.append("அதிபதி நிலை: ${if (lordLon == null) "நிலை கிடைக்கவில்லை" else "${rasiNames[signIndex(lordLon)]} ராசி, $lordHouse-ஆம் பாவம்; $lordDignity"}\n")
        }
        val marsLon = positions["செவ்வாய்"]
        sb.append("\nசெவ்வாய் குறியீடு: ${if (marsLon == null) "செவ்வாய் நிலை கிடைக்கவில்லை" else "${rasiNames[signIndex(marsLon)]} ராசி, ${((signIndex(marsLon)-lagnaSign+12)%12)+1}-ஆம் பாவம்; ${getVargaDignity("செவ்வாய்", signIndex(marsLon))}"}\n")
        sb.append("\nD3 ஒருங்கிணைந்த வாசிப்பு: 3-ம் பாவம்/அதிபதி, 6-ம் மற்றும் 11-ம் பாவக் குறியீடுகள், செவ்வாய் நிலை, dignity, சேர்க்கை மற்றும் பார்வைகளை ஒன்றாகப் பரிசீலிக்கவும். இந்த output chart indicators-ஐ தொகுக்கிறது; உறுதியான நிகழ்வு கணிப்பாகக் கருத வேண்டாம்.\n")
        return sb.toString()
    
    }
}
