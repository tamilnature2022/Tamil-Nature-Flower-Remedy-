package com.tamilnature.ephemeratest

/**
 * D30 Trimshamsa analysis.
 * Uses the already-calculated D30 longitudes supplied by MainActivity.
 * Traditional indicators are interpreted cautiously and in combination.
 */
object D30AnalysisEngine {
    fun buildD30TrimshamsaInterpretation(
        lagnaSign: Int,
        positions: Map<String, Double>,
        rasiNames: Array<String>,
        signIndex: (Double) -> Int,
        getHouseLord: (Int, Int) -> String,
        getVargaDignity: (String, Int) -> String,
        getGrahaAspectsFromHouse: (Int, String) -> List<Int>
    ): String {
        val houses = listOf(6, 8, 12, 1)
        val sb = StringBuilder()
        sb.append("\n\n==============================\n")
        sb.append("D30 Trimshamsa — சவால்கள், தடைகள் மற்றும் அவற்றை எதிர்கொள்ளும் அணுகுமுறை\n")
        sb.append("==============================\n")
        sb.append("D30-ஐ பாரம்பரிய ஜோதிடத்தில் சவால்கள் மற்றும் பாதிப்பு சார்ந்த குறியீடுகளுக்கான துணை வர்க்கமாகக் கருதுகின்றனர். இதை தனியாக வைத்து தீய நிகழ்வு அல்லது உறுதியான முடிவை அறிவிக்கக் கூடாது; D1 மற்றும் தொடர்புடைய வர்க்கங்களுடன் இணைத்தே வாசிக்க வேண்டும்.\n")
        sb.append("\nமுக்கிய பாவ ஆய்வு — கிரக இருப்பு, பெறும் பார்வை, அதிபதி நிலை மற்றும் dignity:\n")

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
                6 -> "6-ம் பாவம் — தடைகள், போட்டி மற்றும் ஒழுங்கான எதிர்கொள்ளல்"
                8 -> "8-ம் பாவம் — திடீர் மாற்றம், ஆழமான சவால்கள் மற்றும் மீளுருவாக்கம்"
                12 -> "12-ம் பாவம் — செலவு, விலகல் மற்றும் விடுவித்தல்"
                else -> "1-ம் பாவம் — சவால்களை எதிர்கொள்ளும் தனிப்பட்ட அணுகுமுறை"
            }
            sb.append("\n$title (${rasiNames[sign]}):\n")
            sb.append("கிரகங்கள்: ${if (occupants.isEmpty()) "இல்லை" else occupants.joinToString(", ")}\n")
            sb.append("பெறும் பார்வை: ${if (incoming.isEmpty()) "இல்லை" else incoming.joinToString(", ")}\n")
            sb.append("பாவ அதிபதி: $lord\n")
            sb.append("அதிபதி நிலை: ${if (lordLongitude == null) "நிலை கிடைக்கவில்லை" else "${rasiNames[signIndex(lordLongitude)]} ராசி, $lordHouse-ஆம் பாவம்; $dignity"}\n")
        }

        sb.append("\nமுக்கிய கிரகக் குறியீடுகள்:\n")
        for (planet in listOf("செவ்வாய்", "சனி", "சூரியன்", "ராகு", "கேது")) {
            val longitude = positions[planet] ?: continue
            val sign = signIndex(longitude)
            val house = ((sign - lagnaSign + 12) % 12) + 1
            val received = positions.mapNotNull { (source, sourceLongitude) ->
                if (source == planet) return@mapNotNull null
                val sourceHouse = ((signIndex(sourceLongitude) - lagnaSign + 12) % 12) + 1
                if (house in getGrahaAspectsFromHouse(sourceHouse, source)) source else null
            }
            sb.append("$planet: ${rasiNames[sign]}, $house-ஆம் பாவம்; ${getVargaDignity(planet, sign)}; பெறும் பார்வை: ${if (received.isEmpty()) "இல்லை" else received.joinToString(", ")}\n")
        }

        sb.append("\nபலன் வாசிக்கும் வழிகாட்டி:\n")
        sb.append("• 6-ம் பாவம் மற்றும் அதன் அதிபதி — சவால்கள், போட்டி, கடன்/நோய் சார்ந்த பாரம்பரிய குறியீடுகள்; நடைமுறை வாழ்க்கை முடிவுகளுக்கு தனி ஆதாரம் தேவை.\n")
        sb.append("• 8-ம் பாவம் — திடீர் மாற்றங்கள், மறைமுக அழுத்தங்கள் மற்றும் மாற்றத்திற்குப் பிந்தைய மீட்பு.\n")
        sb.append("• 12-ம் பாவம் — செலவு, தனிமை, ஓய்வு, விலகல் மற்றும் விடுவித்தல்.\n")
        sb.append("• லக்னம் — சவால்களை அணுகும் தனிப்பட்ட நடை மற்றும் தாங்கும் மனப்பாங்கு.\n")
        sb.append("• செவ்வாய், சனி, சூரியன், ராகு, கேது ஆகியவற்றை பாவ அதிபதிகள், பார்வை மற்றும் dignity உடன் ஒருங்கிணைத்து மதிப்பிடவும்.\n")
        sb.append("இவை பாரம்பரிய ஜோதிடக் குறியீடுகள் மட்டுமே; உடல்நலம், விபத்து அல்லது எதிர்கால நிகழ்வுகளுக்கான உறுதியான கணிப்பு அல்ல.\n")
        return sb.toString()
    }
}
