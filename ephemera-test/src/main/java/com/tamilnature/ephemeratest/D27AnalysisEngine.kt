package com.tamilnature.ephemeratest

/** D27 Bhamsa analysis: traditional indicators of inner strength, stamina and resilience. */
object D27AnalysisEngine {
    fun buildD27BhamsaInterpretation(
        lagnaSign: Int,
        positions: Map<String, Double>,
        rasiNames: Array<String>,
        signIndex: (Double) -> Int,
        getHouseLord: (Int, Int) -> String,
        getVargaDignity: (String, Int) -> String,
        getGrahaAspectsFromHouse: (Int, String) -> List<Int>
    ): String {
        val houses = listOf(1, 3, 6, 10)
        val sb = StringBuilder()
        sb.append("\\n\\n==============================\\n")
        sb.append("D27 Bhamsa — உட்பலம், மனத்திடம், முயற்சி, எதிர்கொள்ளும் திறன் மற்றும் செயல்திறன்\\n")
        sb.append("==============================\\n")
        sb.append("D27-ஐ பாரம்பரியமாக உடல்/மன உறுதி மற்றும் பலம்–பலவீனக் குறியீடுகளுக்கான துணை வர்க்கமாகப் பார்க்கின்றனர். லக்னம், 3, 6, 10-ம் பாவங்கள் மற்றும் அவற்றின் அதிபதிகளை ஒருங்கிணைக்கவும்.\\n")
        sb.append("\\nமுக்கிய பாவ ஆய்வு — கிரக இருப்பு, பெறும் பார்வை, அதிபதி நிலை மற்றும் dignity:\\n")

        for (house in houses) {
            val sign = (lagnaSign + house - 1) % 12
            val occupants = positions.filter { signIndex(it.value) == sign }.keys
            val lord = getHouseLord(house, lagnaSign)
            val lordLongitude = positions[lord]
            val lordHouse = lordLongitude?.let { ((signIndex(it) - lagnaSign + 12) % 12) + 1 }
            val dignity = lordLongitude?.let { getVargaDignity(lord, signIndex(it)) } ?: "நிலை கிடைக்கவில்லை"
            val incoming = positions.mapNotNull { (planet, longitude) ->
                val sourceHouse = ((signIndex(longitude) - lagnaSign + 12) % 12) + 1
                if (house in getGrahaAspectsFromHouse(sourceHouse, planet)) planet else null
            }
            val title = when (house) {
                1 -> "1-ம் பாவம் — அடிப்படை உட்பலம் மற்றும் தாங்கும் திறன்"
                3 -> "3-ம் பாவம் — துணிவு, முயற்சி மற்றும் மன உறுதி"
                6 -> "6-ம் பாவம் — சவால்களை எதிர்கொள்ளும் திறன் மற்றும் ஒழுக்கம்"
                else -> "10-ம் பாவம் — செயல் திறன், பொறுப்பு மற்றும் செயல்பாட்டு உறுதி"
            }
            sb.append("\\n$title (${rasiNames[sign]}):\\n")
            sb.append("கிரகங்கள்: ${if (occupants.isEmpty()) "இல்லை" else occupants.joinToString(", ")}\\n")
            sb.append("பெறும் பார்வை: ${if (incoming.isEmpty()) "இல்லை" else incoming.joinToString(", ")}\\n")
            sb.append("பாவ அதிபதி: $lord\\n")
            sb.append("அதிபதி நிலை: ${if (lordLongitude == null) "நிலை கிடைக்கவில்லை" else "${rasiNames[signIndex(lordLongitude)]} ராசி, $lordHouse-ஆம் பாவம்; $dignity"}\\n")
        }

        sb.append("\\nமுக்கிய கிரகக் குறியீடுகள்:\\n")
        for (planet in listOf("செவ்வாய்", "சூரியன்", "சனி")) {
            val longitude = positions[planet] ?: continue
            val sign = signIndex(longitude)
            val house = ((sign - lagnaSign + 12) % 12) + 1
            val received = positions.mapNotNull { (source, sourceLongitude) ->
                if (source == planet) return@mapNotNull null
                val sourceHouse = ((signIndex(sourceLongitude) - lagnaSign + 12) % 12) + 1
                if (house in getGrahaAspectsFromHouse(sourceHouse, source)) source else null
            }
            sb.append("$planet: ${rasiNames[sign]}, $house-ஆம் பாவம்; ${getVargaDignity(planet, sign)}; பெறும் பார்வை: ${if (received.isEmpty()) "இல்லை" else received.joinToString(", ")}\\n")
        }

        sb.append("\\nபலன் வாசிக்கும் வழிகாட்டி:\\n")
        sb.append("• 1-ம் பாவம் மற்றும் அதன் அதிபதி — அடிப்படை உடல்/மனத் தாங்கும் திறனுக்கான குறியீடு.\\n")
        sb.append("• 3-ம் பாவம் — முயற்சி, துணிவு, தொடர்ச்சியான செயல்பாடு.\\n")
        sb.append("• 6-ம் பாவம் — அழுத்தம் அல்லது தடைகளை ஒழுங்காகச் சமாளிக்கும் திறன்.\\n")
        sb.append("• 10-ம் பாவம் — பொறுப்பை ஏற்று செயல்படுத்தும் திறன்.\\n")
        sb.append("• செவ்வாய், சூரியன், சனி ஆகியவற்றின் நிலை, dignity மற்றும் பார்வைகளை தனித்தனியாக அல்லாமல் பாவ அதிபதிகளுடன் இணைத்து மதிப்பிடவும்.\\n")
        sb.append("இவை பாரம்பரிய ஜோதிடக் குறியீடுகள் மட்டுமே; உடல்நலம் அல்லது வாழ்க்கை நிகழ்வுகளுக்கான உறுதியான கணிப்பு அல்ல. D27 முடிவை D1 மற்றும் பிற தொடர்புடைய வர்க்கங்களுடன் இணைத்தே வாசிக்க வேண்டும்.\\n")
        return sb.toString()
    }
}
