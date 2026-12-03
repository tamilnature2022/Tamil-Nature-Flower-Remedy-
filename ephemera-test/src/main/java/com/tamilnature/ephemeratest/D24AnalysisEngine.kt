package com.tamilnature.ephemeratest

/** D24 Chaturvimshamsa interpretation module. */
object D24AnalysisEngine {
    fun buildD24ChaturvimshamsaInterpretation(
        lagnaSign: Int,
        positions: Map<String, Double>,
        rasiNames: Array<String>,
        signIndex: (Double) -> Int,
        getHouseLord: (Int, Int) -> String,
        getVargaDignity: (String, Int) -> String,
        getGrahaAspectsFromHouse: (Int, String) -> List<Int>
    ): String {
        val houses = listOf(2, 4, 5, 9)
        val sb = StringBuilder()
        sb.append("\\n\\n==============================\\n")
        sb.append("D24 Chaturvimshamsa — கல்வி, அறிவு, கற்றல், திறன் மற்றும் கல்வி ஆதரவு\\n")
        sb.append("==============================\\n")
        sb.append("4, 5 மற்றும் 9-ம் பாவங்கள் முதன்மை; 2-ம் பாவம் அறிவு வெளிப்பாடு/ஆதரவு சூழலாகப் பார்க்கப்படுகிறது.\\n")
        sb.append("\\nமுக்கிய பாவங்களின் ஆய்வு (occupancy, incoming Drishti, lord placement & dignity):\\n")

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
                2 -> "2-ம் பாவம் — அறிவு வெளிப்பாடு/ஆதரவு"
                4 -> "4-ம் பாவம் — கற்றல் அடித்தளம்"
                5 -> "5-ம் பாவம் — புரிதல்/பயிற்சி"
                else -> "9-ம் பாவம் — உயர்கல்வி/ஆசிரியர்"
            }
            sb.append("\\n$title (${rasiNames[sign]}):\\n")
            sb.append("கிரகங்கள்: ${if (occupants.isEmpty()) "இல்லை" else occupants.joinToString(", ")}\\n")
            sb.append("பார்வை: ${if (incoming.isEmpty()) "இல்லை" else incoming.joinToString(", ")}\\n")
            sb.append("பாவ அதிபதி: $lord\\n")
            sb.append("அதிபதி நிலை: ${if (lordLon == null) "நிலை கிடைக்கவில்லை" else "${rasiNames[signIndex(lordLon)]} ராசி, $lordHouse-ஆம் பாவம்; $lordDignity"}\\n")
        }

        sb.append("\\nPlanet-specific supporting indicators:\\n")
        for (planet in listOf("புதன்", "குரு")) {
            val lon = positions[planet] ?: continue
            val sign = signIndex(lon)
            val house = ((sign - lagnaSign + 12) % 12) + 1
            val received = positions.mapNotNull { (source, sourceLon) ->
                if (source == planet) return@mapNotNull null
                val sourceHouse = ((signIndex(sourceLon) - lagnaSign + 12) % 12) + 1
                if (house in getGrahaAspectsFromHouse(sourceHouse, source)) source else null
            }
            sb.append("$planet: ${rasiNames[sign]}, $house-ஆம் பாவம்; ${getVargaDignity(planet, sign)}; பெறும் பார்வை: ${if (received.isEmpty()) "இல்லை" else received.joinToString(", ")}\\n")
        }

        sb.append("\\nIntegrated reading guidance: 4, 5 மற்றும் 9-ம் பாவங்களின் நிலையை முதன்மையாகவும், 2-ம் பாவத்தை அறிவு வெளிப்பாடு மற்றும் ஆதரவு சூழலாகவும் வாசிக்கவும். பாவ அதிபதிகள், புதன், குரு, கிரகங்களின் dignity, occupancy மற்றும் பார்வைகளை ஒருங்கிணைக்கவும். இவை பாரம்பரிய ஜோதிடக் குறியீடுகள்; உறுதியான prediction அல்ல.\\n")
        return sb.toString()
    }
}
