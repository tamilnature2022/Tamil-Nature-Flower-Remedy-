package com.tamilnature.ephemeratest

/**
 * D45 Akshavedamsa interpretation engine.
 * Uses the D45 placements calculated by the existing Varga pipeline.
 * Does not recalculate or modify planetary longitudes.
 */
object D45AnalysisEngine {
    fun buildD45AkshavedamsaInterpretation(
        lagnaSign: Int,
        positions: Map<String, Double>,
        rasiNames: Array<String>,
        signIndex: (Double) -> Int,
        getHouseLord: (Int, Int) -> String,
        getVargaDignity: (String, Int) -> String,
        getGrahaAspectsFromHouse: (Int, String) -> List<Int>
    ): String {
        val focusHouses = listOf(1, 9, 10)
        val sb = StringBuilder()
        sb.append("\\n\\n====================================\\n")
        sb.append("D45 Akshavedamsa — குணநிலை, நெறி மற்றும் மரபு சார்ந்த ஆய்வு\\n")
        sb.append("====================================\\n")
        sb.append("D45 பாரம்பரிய ஜோதிடத்தில் குணநிலை, நடத்தை, நெறி மற்றும் தந்தைவழி மரபு சார்ந்த குறியீடுகளை ஆராயப் பயன்படுத்தப்படுகிறது. இதை D1, D9 மற்றும் பிற தொடர்புடைய வர்க்கங்களுடன் இணைத்தே வாசிக்க வேண்டும்.\\n")
        sb.append("\\nமுக்கிய பாவ ஆய்வு (1, 9, 10):\\n")

        for (house in focusHouses) {
            val sign = (lagnaSign + house - 1) % 12
            val occupants = positions.filter { signIndex(it.value) == sign }.keys
            val lord = getHouseLord(house, lagnaSign)
            val lordLongitude = positions[lord]
            val lordSign = lordLongitude?.let { signIndex(it) }
            val lordHouse = lordSign?.let { ((it - lagnaSign + 12) % 12) + 1 }
            val dignity = lordSign?.let { getVargaDignity(lord, it) } ?: "நிலை கிடைக்கவில்லை"
            val incoming = positions.mapNotNull { (planet, longitude) ->
                val sourceHouse = ((signIndex(longitude) - lagnaSign + 12) % 12) + 1
                if (house in getGrahaAspectsFromHouse(sourceHouse, planet)) planet else null
            }
            val description = when (house) {
                1 -> "லக்னம் — தனிப்பட்ட குணநிலை, அணுகுமுறை மற்றும் வெளிப்பாடு"
                9 -> "9-ம் பாவம் — தர்மம், நெறி, வழிகாட்டுதல் மற்றும் தந்தைவழி மரபுக் குறியீடுகள்"
                else -> "10-ம் பாவம் — செயல், பொறுப்பு, ஒழுக்கம் மற்றும் சமூக நடத்தை"
            }
            sb.append("\\n$description (${rasiNames[sign]}):\\n")
            sb.append("கிரக இருப்பு: ${if (occupants.isEmpty()) "இல்லை" else occupants.joinToString(", ")}\\n")
            sb.append("பெறும் பார்வை: ${if (incoming.isEmpty()) "இல்லை" else incoming.joinToString(", ")}\\n")
            sb.append("பாவ அதிபதி: $lord\\n")
            sb.append("அதிபதி நிலை: ${if (lordSign == null) "நிலை கிடைக்கவில்லை" else "${rasiNames[lordSign]} ராசி, $lordHouse-ஆம் பாவம்; $dignity"}\\n")
        }

        sb.append("\\nகிரக வாரியான D45 நிலை:\\n")
        for ((planet, longitude) in positions) {
            val sign = signIndex(longitude)
            val house = ((sign - lagnaSign + 12) % 12) + 1
            val received = positions.mapNotNull { (sourcePlanet, sourceLongitude) ->
                if (sourcePlanet == planet) return@mapNotNull null
                val sourceHouse = ((signIndex(sourceLongitude) - lagnaSign + 12) % 12) + 1
                if (house in getGrahaAspectsFromHouse(sourceHouse, sourcePlanet)) sourcePlanet else null
            }
            sb.append("$planet: ${rasiNames[sign]}, $house-ஆம் பாவம்; ${getVargaDignity(planet, sign)}; பெறும் பார்வை: ${if (received.isEmpty()) "இல்லை" else received.joinToString(", ")}\\n")
        }

        sb.append("\\nபலன் ஒருங்கிணைப்பு:\\n")
        sb.append("• லக்னம் குணநிலை மற்றும் தனிப்பட்ட வெளிப்பாட்டைக் காட்டும் முக்கியக் குறியீடாக வாசிக்கப்படுகிறது.\\n")
        sb.append("• 9-ம் பாவம்/அதிபதி தர்மம், நெறி, வழிகாட்டுதல் மற்றும் மரபு சார்ந்த சூழலைக் காட்டும் துணைக் குறியீடுகள்.\\n")
        sb.append("• 10-ம் பாவம்/அதிபதி செயல் முறை, பொறுப்பு மற்றும் சமூக நடத்தை தொடர்பான குறியீடுகள்.\\n")
        sb.append("• பாவம், அதிபதி, கிரக பலம், பார்வை ஆகியவற்றை ஒருங்கிணைத்து வாசிக்கவும்; தனி placement அடிப்படையில் முடிவு செய்ய வேண்டாம்.\\n")
        sb.append("• D45 முடிவுகளை D1 மற்றும் D9 உடன் ஒப்பிட்டு, பிறப்பு நேரத் துல்லியத்தையும் கணக்கீட்டு மரபையும் கருத்தில் கொள்ளவும்.\\n")
        sb.append("இவை பாரம்பரிய ஜோதிட விளக்கக் குறியீடுகள்; உறுதியான நிகழ்வு கணிப்பாக எடுத்துக்கொள்ள வேண்டாம்.\\n")
        return sb.toString()
    }
}
