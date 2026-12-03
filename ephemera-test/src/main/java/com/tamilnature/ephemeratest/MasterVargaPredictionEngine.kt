package com.tamilnature.ephemeratest

/**
 * D1–D60 master synthesis layer.
 * Receives already-calculated chart snapshots; it never changes Varga calculations.
 */
object MasterVargaPredictionEngine {
    data class VargaSnapshot(
        val chartName: String,
        val lagnaSign: Int,
        val planetSigns: Map<String, Int>,
        val planetDignities: Map<String, String>
    )

    fun buildReport(
        snapshots: List<VargaSnapshot>,
        rasiNames: Array<String>
    ): String {
        val sb = StringBuilder()
        sb.append("\n\n==============================================\n")
        sb.append("D1–D60 MASTER VARGA PREDICTION SYNTHESIS\n")
        sb.append("==============================================\n")

        if (snapshots.isEmpty()) {
            sb.append("Varga snapshot data இல்லை; Master report உருவாக்கப்படவில்லை.\n")
            return sb.toString()
        }

        val ordered = snapshots
        sb.append("கிடைத்துள்ள வர்க்கங்கள்: ${ordered.joinToString(", ") { it.chartName }}\n")
        sb.append("இந்த அறிக்கை ஒவ்வொரு வர்க்கத்திற்கும் ஏற்கனவே கணக்கிடப்பட்ட ராசி நிலைகளை ஒப்பிடுகிறது. இது புதிய கணக்கீட்டு விதிகளை மாற்றாது.\n")

        val planets = ordered.flatMap { it.planetSigns.keys }.distinct().sorted()
        sb.append("\n1. கிரக வாரியான D1–D60 நிலை ஒப்பீடு:\n")
        for (planet in planets) {
            sb.append("\n$planet:\n")
            for (snapshot in ordered) {
                val sign = snapshot.planetSigns[planet] ?: continue
                val dignity = snapshot.planetDignities[planet] ?: "நிலை இல்லை"
                sb.append("  ${snapshot.chartName}: ${rasiNames.getOrNull(sign) ?: "ராசி $sign"} | $dignity\n")
            }
        }

        sb.append("\n2. பல வர்க்கங்களில் மீண்டும் தோன்றும் ராசி நிலைகள்:\n")
        for (planet in planets) {
            val counts = ordered.mapNotNull { it.planetSigns[planet] }
                .groupingBy { it }.eachCount()
                .filterValues { it >= 2 }
                .entries.sortedByDescending { it.value }
            if (counts.isNotEmpty()) {
                sb.append("$planet: ")
                sb.append(counts.joinToString(", ") {
                    "${rasiNames.getOrNull(it.key) ?: "ராசி ${it.key}"} × ${it.value}"
                })
                sb.append("\n")
            }
        }

        sb.append("\n3. வர்க்க லக்ன ஒப்பீடு:\n")
        for (snapshot in ordered) {
            sb.append("${snapshot.chartName}: ${rasiNames.getOrNull(snapshot.lagnaSign) ?: "ராசி ${snapshot.lagnaSign}"}\n")
        }

        sb.append("\n4. ஒருங்கிணைந்த வாசிப்பு வழிகாட்டி:\n")
        sb.append("• D1 அடிப்படை ஜாதக அமைப்பைக் காட்டும் முதன்மைச் சட்டகமாகப் பயன்படுத்தப்பட வேண்டும்.\n")
        sb.append("• ஒவ்வொரு வர்க்கமும் அதன் தனிப்பட்ட வாழ்க்கைத் துறைக்குரிய பாவங்கள் மற்றும் அதிபதிகளுடன் தனித்தனியாகப் படிக்கப்பட வேண்டும்.\n")
        sb.append("• ஒரே கிரகத்தின் ராசி/தகுதி குறியீடுகள் பல வர்க்கங்களில் மீண்டும் வந்தால், அது பாரம்பரிய வாசிப்பில் கவனிக்க வேண்டிய ஒத்திசைவு signal மட்டுமே.\n")
        sb.append("• ஒரே ராசியில் இருப்பது மட்டும் பலம் அல்லது நல்ல பலன் என்பதை நிரூபிக்காது; பாவம், அதிபதி, dignity, பார்வை, சேர்க்கை மற்றும் chart-specific விதிகள் அவசியம்.\n")
        sb.append("• D60-ஐ மிகுந்த கவனத்துடன் வாசிக்கவும்; பிறந்த நேரத் துல்லியம் முக்கியம்.\n")
        sb.append("• இந்த matrix-இல் உள்ள மீள்நிகழ்வு எண்ணிக்கைகள் probability, score அல்லது உறுதியான நிகழ்வு கணிப்பு அல்ல.\n")
        sb.append("\nகுறிப்பு: இது பாரம்பரிய ஜோதிடக் குறியீடுகளின் descriptive synthesis மட்டுமே; உறுதியான நிகழ்வு கணிப்பாகவோ அறிவியல் உறுதிப்படுத்தலாகவோ எடுத்துக்கொள்ள வேண்டாம்.\n")
        return sb.toString()
    }
}
