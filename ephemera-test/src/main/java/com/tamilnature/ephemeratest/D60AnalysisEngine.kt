package com.tamilnature.ephemeratest

/**
 * D60 Shashtiamsa interpretation engine.
 * Consumes existing D60 chart placements; calculation rules remain in MainActivity.
 */
object D60AnalysisEngine {
    fun buildD60ShashtiamsaInterpretation(
        lagnaSign: Int,
        positions: Map<String, Double>,
        rasiNames: Array<String>,
        signIndex: (Double) -> Int,
        getHouseLord: (Int, Int) -> String,
        getVargaDignity: (String, Int) -> String,
        getGrahaAspectsFromHouse: (Int, String) -> List<Int>
    ): String {
        val focusHouses = listOf(1, 5, 9, 12)
        val sb = StringBuilder()
        sb.append("\n\n====================================\n")
        sb.append("D60 Shashtiamsa — நுண்ணிய கர்ம/வாழ்க்கைச் சூழல் ஆய்வு\n")
        sb.append("====================================\n")
        sb.append("D60 மிகவும் நுண்ணிய வர்க்கமாகக் கருதப்படுகிறது. பிறந்த நேரத்தில் சிறிய வேறுபாடும் D60 நிலைகளை மாற்றக்கூடும்; எனவே துல்லியமான பிறந்த நேரம் உறுதி செய்யப்பட்ட பிறகே இதன் விளக்கத்தைப் பயன்படுத்தவும். D1, D9 மற்றும் பிற வர்க்கங்களுடன் இணைத்தே வாசிக்க வேண்டும்.\n")
        sb.append("\nமுக்கிய பாவ ஆய்வு (1, 5, 9, 12):\n")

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
            val meaning = when (house) {
                1 -> "லக்னம் — உடல்/மனம் சார்ந்த அடிப்படை வெளிப்பாடு மற்றும் வாழ்க்கை அணுகுமுறை"
                5 -> "5-ம் பாவம் — புத்தி, பூர்வ புண்ணியம் எனப்படும் பாரம்பரிய குறியீடு, படைப்பாற்றல்"
                9 -> "9-ம் பாவம் — தர்மம், குரு/ஆசிரியர் வழிகாட்டுதல், நற்பண்பு மற்றும் பாக்கியச் சூழல்"
                else -> "12-ம் பாவம் — துறவு, செலவு, தனிமை, ஆன்மிகப் பயிற்சி மற்றும் விடுதலை நோக்கு"
            }
            sb.append("\n$meaning (${rasiNames[sign]}):\n")
            sb.append("கிரக இருப்பு: ${if (occupants.isEmpty()) "இல்லை" else occupants.joinToString(", ")}\n")
            sb.append("பெறும் பார்வை: ${if (incoming.isEmpty()) "இல்லை" else incoming.joinToString(", ")}\n")
            sb.append("பாவ அதிபதி: $lord\n")
            sb.append("அதிபதி நிலை: ${if (lordSign == null) "நிலை கிடைக்கவில்லை" else "${rasiNames[lordSign]} ராசி, $lordHouse-ஆம் பாவம்; $dignity"}\n")
        }

        sb.append("\nகிரக வாரியான D60 நிலை:\n")
        for ((planet, longitude) in positions) {
            val sign = signIndex(longitude)
            val house = ((sign - lagnaSign + 12) % 12) + 1
            val incoming = positions.mapNotNull { (sourcePlanet, sourceLongitude) ->
                if (sourcePlanet == planet) return@mapNotNull null
                val sourceHouse = ((signIndex(sourceLongitude) - lagnaSign + 12) % 12) + 1
                if (house in getGrahaAspectsFromHouse(sourceHouse, sourcePlanet)) sourcePlanet else null
            }
            sb.append("$planet: ${rasiNames[sign]}, $house-ஆம் பாவம்; ${getVargaDignity(planet, sign)}; பெறும் பார்வை: ${if (incoming.isEmpty()) "இல்லை" else incoming.joinToString(", ")}\n")
        }

        sb.append("\nபலன் ஒருங்கிணைப்பு:\n")
        sb.append("• D60 லக்னம் மற்றும் அதன் அதிபதி நுண்ணிய தனிப்பட்ட வாழ்க்கைச் சூழலுக்கான பாரம்பரியக் குறியீடுகளாக வாசிக்கப்படுகின்றன.\n")
        sb.append("• 5 மற்றும் 9-ம் பாவங்கள் பூர்வ புண்ணியம், தர்மம், கற்றல் மற்றும் வழிகாட்டுதல் சார்ந்த குறியீடுகளாக இணைத்து ஆராயப்படுகின்றன.\n")
        sb.append("• 12-ம் பாவம் துறவு, ஆன்மிகப் பயிற்சி, செலவு மற்றும் விடுதலை நோக்கைச் சுட்டும் துணைக் குறியீடாகப் பார்க்கப்படுகிறது.\n")
        sb.append("• பாவம், அதிபதி, கிரக dignity, பார்வை மற்றும் D1/D9 ஆதரவு ஆகியவற்றை ஒருங்கிணைத்தே முடிவு செய்ய வேண்டும்.\n")
        sb.append("• D60 மட்டும் வைத்து நிகழ்வு, பாவம்/புண்ணியம் அல்லது ஒருவரின் குணத்தைத் தீர்மானிக்க வேண்டாம்.\n")
        sb.append("இவை பாரம்பரிய ஜோதிட விளக்கக் குறியீடுகள்; உறுதியான நிகழ்வு கணிப்பாக எடுத்துக்கொள்ள வேண்டாம்.\n")
        return sb.toString()
    }
}
