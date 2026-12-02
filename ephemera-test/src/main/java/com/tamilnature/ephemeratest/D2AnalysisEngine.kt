package com.tamilnature.ephemeratest

/** D2 Hora interpretation extracted from the Phase19 baseline. */
object D2AnalysisEngine {
    fun buildD2HoraInterpretation(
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
        sb.append("D2 HORA — செல்வம் & பொருளாதார குறியீடுகள்\n")
        sb.append("==============================\n")
        sb.append("D2-ல் 2-ம் மற்றும் 11-ம் பாவங்கள் முதன்மையாகவும், 1-ம் பாவம் மற்றும் அவற்றின் அதிபதி நிலைகள் துணைக் குறியீடுகளாகவும் பார்க்கப்படுகின்றன.\n")
        for (h in listOf(1, 2, 11)) {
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
            val title = if (h == 1) "1-ம் பாவம் — அடிப்படை வளம்" else if (h == 2) "2-ம் பாவம் — சேமிப்பு/குடும்ப வளம்" else "11-ம் பாவம் — வருவாய்/லாபக் குறியீடு"
            sb.append("\n$title (${rasiNames[sign]}):\n")
            sb.append("கிரகங்கள்: ${if (occupants.isEmpty()) "இல்லை" else occupants.joinToString(", ")}\n")
            sb.append("பார்வை: ${if (aspects.isEmpty()) "இல்லை" else aspects.joinToString(", ")}\n")
            sb.append("பாவ அதிபதி: $lord\n")
            sb.append("அதிபதி நிலை: ${if (lordLon == null) "நிலை கிடைக்கவில்லை" else "${rasiNames[signIndex(lordLon)]} ராசி, $lordHouse-ஆம் பாவம்; $lordDignity"}\n")
        }
        sb.append("\nD2 ஒருங்கிணைந்த வாசிப்பு:\n")
        val secondLord = getHouseLord(2, lagnaSign)
        val eleventhLord = getHouseLord(11, lagnaSign)
        val secondLon = positions[secondLord]
        val eleventhLon = positions[eleventhLord]
        val secondHouse = secondLon?.let { ((signIndex(it) - lagnaSign + 12) % 12) + 1 }
        val eleventhHouse = eleventhLon?.let { ((signIndex(it) - lagnaSign + 12) % 12) + 1 }
        if (secondLon == null) sb.append("2-ம் பாவ அதிபதி நிலை கிடைக்கவில்லை; அதன் அடிப்படையிலான synthesis விடப்பட்டுள்ளது.\n")
        else sb.append("2-ம் பாவ அதிபதி $secondLord, ${rasiNames[signIndex(secondLon)]} ராசி, $secondHouse-ஆம் பாவத்தில் இருப்பதால் 2-ம் பாவக் குறியீடுகளை அதன் நிலை, dignity மற்றும் பார்வையுடன் இணைத்து வாசிக்கவும்.\n")
        if (eleventhLon == null) sb.append("11-ம் பாவ அதிபதி நிலை கிடைக்கவில்லை; அதன் அடிப்படையிலான synthesis விடப்பட்டுள்ளது.\n")
        else sb.append("11-ம் பாவ அதிபதி $eleventhLord, ${rasiNames[signIndex(eleventhLon)]} ராசி, $eleventhHouse-ஆம் பாவத்தில் இருப்பதால் வருவாய்/லாபக் குறியீடுகளை அதன் நிலை, dignity மற்றும் பார்வையுடன் இணைத்து வாசிக்கவும்.\n")
        sb.append("2-ம் மற்றும் 11-ம் அதிபதிகளின் நிலைகள், சேர்க்கைகள் மற்றும் பெறும் பார்வைகளை ஒரே நேரத்தில் பரிசீலிக்கவும்; தனிப்பட்ட ஒரு placement-ஐ மட்டும் வைத்து பொருளாதார முடிவை உறுதி செய்ய வேண்டாம்.\n")
        sb.append("குறிப்பு: D2 விளக்கம் பாரம்பரிய ஜோதிடக் குறியீடுகளை அடிப்படையாகக் கொண்டது; நிதி முடிவுகளுக்கான உறுதியான கணிப்பு அல்ல.\n")
        return sb.toString()
    
    }
}
