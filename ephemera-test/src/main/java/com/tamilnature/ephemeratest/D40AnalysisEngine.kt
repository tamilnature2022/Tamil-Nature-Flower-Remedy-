package com.tamilnature.ephemeratest

/**
 * D40 Khavedamsa interpretation engine.
 * Reads the D40 positions already calculated by the app; it does not recalculate
 * planetary longitudes or modify the Varga calculation pipeline.
 */
object D40AnalysisEngine {
    fun buildD40KhavedamsaInterpretation(
        lagnaSign: Int,
        positions: Map<String, Double>,
        rasiNames: Array<String>,
        signIndex: (Double) -> Int,
        getHouseLord: (Int, Int) -> String,
        getVargaDignity: (String, Int) -> String,
        getGrahaAspectsFromHouse: (Int, String) -> List<Int>
    ): String {
        val focusHouses = listOf(1, 4, 9, 10, 12)
        val sb = StringBuilder()
        sb.append("\n\n====================================\n")
        sb.append("D40 Khavedamsa — சுப/அசுப பலன்களின் பாரம்பரிய ஆய்வு\n")
        sb.append("====================================\n")
        sb.append("D40 பாரம்பரிய ஜோதிடத்தில் சுபம்–அசுபம் சார்ந்த நுண்ணிய பலன்களை ஆராயும் துணை வர்க்கமாகப் பயன்படுத்தப்படுகிறது. இதை D1 மற்றும் பிற வர்க்கங்களுடன் இணைத்தே மதிப்பிட வேண்டும்.\n")
        sb.append("\nமுக்கிய பாவ ஆய்வு:\n")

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
                1 -> "லக்னம் — தனிப்பட்ட வெளிப்பாடு மற்றும் வாழ்க்கை அணுகுமுறை"
                4 -> "4-ம் பாவம் — மனநிறைவு, வீடு மற்றும் அடிப்படை ஆதரவு"
                9 -> "9-ம் பாவம் — தர்மம், வழிகாட்டுதல் மற்றும் பாக்கியச் சூழல்"
                10 -> "10-ம் பாவம் — செயல், பொறுப்பு மற்றும் சமூக வெளிப்பாடு"
                else -> "12-ம் பாவம் — செலவு, ஓய்வு மற்றும் விடுவித்தல்"
            }
            sb.append("\n$description (${rasiNames[sign]}):\n")
            sb.append("கிரக இருப்பு: ${if (occupants.isEmpty()) "இல்லை" else occupants.joinToString(", ")}\n")
            sb.append("பெறும் பார்வை: ${if (incoming.isEmpty()) "இல்லை" else incoming.joinToString(", ")}\n")
            sb.append("பாவ அதிபதி: $lord\n")
            sb.append("அதிபதி நிலை: ${if (lordSign == null) "நிலை கிடைக்கவில்லை" else "${rasiNames[lordSign]} ராசி, $lordHouse-ஆம் பாவம்; $dignity"}\n")
        }

        sb.append("\nகிரக வாரியான D40 நிலை:\n")
        for ((planet, longitude) in positions) {
            val sign = signIndex(longitude)
            val house = ((sign - lagnaSign + 12) % 12) + 1
            val received = positions.mapNotNull { (sourcePlanet, sourceLongitude) ->
                if (sourcePlanet == planet) return@mapNotNull null
                val sourceHouse = ((signIndex(sourceLongitude) - lagnaSign + 12) % 12) + 1
                if (house in getGrahaAspectsFromHouse(sourceHouse, sourcePlanet)) sourcePlanet else null
            }
            sb.append("$planet: ${rasiNames[sign]}, $house-ஆம் பாவம்; ${getVargaDignity(planet, sign)}; பெறும் பார்வை: ${if (received.isEmpty()) "இல்லை" else received.joinToString(", ")}\n")
        }

        sb.append("\nபலன் ஒருங்கிணைப்பு:\n")
        sb.append("• பாவத்தில் உள்ள கிரகங்கள், அந்தப் பாவத்தின் அதிபதி, அதிபதியின் D40 நிலை மற்றும் பெறும் பார்வை ஆகியவற்றை ஒன்றாகப் பார்க்கவும்.\n")
        sb.append("• சுப/அசுப முடிவை ஒரே கிரகம் அல்லது ஒரே பாவத்தின் அடிப்படையில் தீர்மானிக்க வேண்டாம்.\n")
        sb.append("• D40 முடிவுகளை D1, D9 மற்றும் தொடர்புடைய பாவ/கிரக வலிமையுடன் ஒப்பிட்டு உறுதிப்படுத்தவும்.\n")
        sb.append("• பிறப்பு நேரத் துல்லியம் மற்றும் பயன்படுத்தப்படும் கணக்கீட்டு மரபு முடிவுகளைப் பாதிக்கலாம்.\n")
        sb.append("இவை பாரம்பரிய ஜோதிட விளக்கக் குறியீடுகள்; உறுதியான நிகழ்வு கணிப்பாக எடுத்துக்கொள்ள வேண்டாம்.\n")
        return sb.toString()
    }
}
