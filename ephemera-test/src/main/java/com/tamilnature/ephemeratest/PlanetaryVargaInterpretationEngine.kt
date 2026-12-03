package com.tamilnature.ephemeratest

/**
 * Phase 44: Planet-wise D1–D60 placement interpretation framework.
 * It organizes computed placements and dignity labels into a readable review.
 * It does not create event predictions or unsupported benefic/malefic judgments.
 */
object PlanetaryVargaInterpretationEngine {
    data class VargaPlanetData(
        val chartName: String,
        val signIndex: Int,
        val dignity: String
    )

    data class PlanetData(
        val planetName: String,
        val placements: List<VargaPlanetData>
    )

    fun buildReport(
        planets: List<PlanetData>,
        rasiNames: Array<String>
    ): String {
        val sb = StringBuilder()
        sb.append("\n\n==================================================\n")
        sb.append("PHASE 44 — PLANET-WISE VARGA INTERPRETATION\n")
        sb.append("==================================================\n")
        sb.append("ஒவ்வொரு கிரகத்தின் D1–D60 வர்க்க நிலைகளையும் தனித்தனியாக ஒழுங்குபடுத்தும் பகுதி.\n")
        sb.append("ராசி மற்றும் dignity தகவல்கள் கணக்கீட்டிலிருந்து பெறப்படுகின்றன; விளக்கக் குறிப்புகள் ஆய்வுக்கான வழிகாட்டுதல்கள் மட்டுமே.\n")

        if (planets.isEmpty()) {
            sb.append("கிரகத் தரவு கிடைக்கவில்லை.\n")
            return sb.toString()
        }

        planets.forEach { planet ->
            sb.append("\n----------------------------------------------\n")
            sb.append("${planet.planetName} — கிரக வாரியான வர்க்க நிலை\n")
            val valid = planet.placements
            if (valid.isEmpty()) {
                sb.append("வர்க்கத் தகவல் இல்லை.\n")
                return@forEach
            }

            valid.forEach { placement ->
                val sign = rasiNames.getOrNull(placement.signIndex)
                    ?: "ராசி ${placement.signIndex}"
                sb.append("• ${placement.chartName}: $sign | ${placement.dignity}\n")
            }

            val repeatedSigns = valid.groupBy { it.signIndex }
                .filterValues { it.size > 1 }
                .entries.sortedByDescending { it.value.size }

            if (repeatedSigns.isNotEmpty()) {
                sb.append("மீண்டும் வரும் ராசி நிலைகள்:\n")
                repeatedSigns.forEach { (signIndex, matches) ->
                    val sign = rasiNames.getOrNull(signIndex) ?: "ராசி $signIndex"
                    sb.append("  • $sign — ${matches.joinToString { it.chartName }}\n")
                }
            } else {
                sb.append("பல வர்க்கங்களில் ஒரே ராசி மீள்வு இல்லை.\n")
            }

            val dignityGroups = valid.groupBy { it.dignity.trim() }
                .filterKeys { it.isNotBlank() }
            if (dignityGroups.isNotEmpty()) {
                sb.append("Dignity வகை விநியோகம்:\n")
                dignityGroups.forEach { (dignity, matches) ->
                    sb.append("  • $dignity: ${matches.size} வர்க்கம்\n")
                }
            }

            sb.append("ஆய்வு குறிப்பு: இந்த கிரகத்தின் D1 நிலையை அடிப்படையாக வைத்து, தொடர்புடைய வர்க்கத்தின் பாவம், பாவ அதிபதி, பார்வை மற்றும் பலத்துடன் இணைத்துப் பொருள் கொள்ளவும்.\n")
        }

        sb.append("\nகுறிப்பு: ஒரே ராசி அல்லது dignity மீள்வு மட்டும் வைத்து வாழ்க்கை நிகழ்வு, காலம் அல்லது உறுதியான பலனைத் தீர்மானிக்க வேண்டாம்.\n")
        return sb.toString()
    }
}
