package com.tamilnature.ephemeratest

/**
 * Phase 48: Life-domain synthesis across D1 and the domain-specific Vargas.
 * This is a structured interpretive aid, not a deterministic prediction engine.
 */
object VargaLifeDomainPredictionEngine {
    data class HouseState(
        val chartName: String,
        val house: Int,
        val signIndex: Int,
        val occupants: List<String>,
        val lord: String,
        val lordHouse: Int,
        val lordDignity: String,
        val aspectingPlanets: List<String>
    )

    data class DomainState(
        val title: String,
        val tamilTitle: String,
        val focus: String,
        val chartName: String,
        val houses: List<HouseState>
    )

    fun buildReport(domains: List<DomainState>, rasiNames: List<String>): String {
        val sb = StringBuilder()
        sb.append("\n\n━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n")
        sb.append("PHASE 48 – LIFE DOMAIN PREDICTION SYNTHESIS\n")
        sb.append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n")
        sb.append("குறிப்பு: இது D1 மற்றும் தொடர்புடைய வர்க்கச் சக்கர வீட்டு அமைப்புகளை ஒருங்கிணைக்கும் ஆய்வு அறிக்கை. தனியாக நிகழ்வு உறுதி அல்லது கால நிர்ணயம் செய்யாது.\n")

        domains.forEach { domain ->
            sb.append("\n▶ ${domain.tamilTitle} (${domain.title})\n")
            sb.append("ஆதார வர்க்கம்: ${domain.chartName} | கவனம்: ${domain.focus}\n")
            domain.houses.forEach { h ->
                val sign = rasiNames.getOrNull(h.signIndex) ?: "ராசி ${h.signIndex + 1}"
                sb.append("  வீடு ${h.house}: $sign")
                sb.append(" | அதிபதி: ${h.lord} (${h.lordHouse}ம் வீட்டில்)")
                sb.append(" | அதிபதி நிலை: ${h.lordDignity}\n")
                sb.append("    கிரகங்கள்: ${h.occupants.ifEmpty { listOf("இல்லை") }.joinToString(", ")}\n")
                sb.append("    பார்வை தரும் கிரகங்கள்: ${h.aspectingPlanets.ifEmpty { listOf("குறிப்பிடத்தக்க பார்வை இல்லை") }.joinToString(", ")}\n")
            }
            val occupied = domain.houses.count { it.occupants.isNotEmpty() }
            val supported = domain.houses.count {
                it.lordDignity.contains("உச்ச") || it.lordDignity.contains("சுய") ||
                    it.lordDignity.contains("Own") || it.lordDignity.contains("Exalt")
            }
            sb.append("  ஒருங்கிணைந்த குறிப்பு: ${domain.houses.size} தொடர்புடைய வீடுகளில் ${occupied} வீடுகளில் கிரக இருப்பும், ${supported} அதிபதி நிலைகளில் வலுவான dignity குறியீடும் பதிவாகியுள்ளது. இதை D1 நிலை, கிரக பலம், தசா–புத்தி மற்றும் பிற காரணிகளுடன் சேர்த்தே பொருள் கொள்ள வேண்டும்.\n")
        }
        sb.append("\nமுடிவு: ஒரே வர்க்கத்தில் உள்ள ஒரு குறியீட்டை வைத்து பலன் தீர்மானிக்க வேண்டாம். D1 அடிப்படை, தொடர்புடைய வர்க்கம், அதிபதி, கிரக நிலை, பார்வை மற்றும் காலக் காரகங்களை இணைத்து மதிப்பிடவும்.\n")
        return sb.toString()
    }
}
