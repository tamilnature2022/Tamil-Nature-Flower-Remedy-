package com.tamilnature.ephemeratest

/**
 * Cross-varga Bhava and Bhava-lord comparison.
 * Uses the host app's calculated placements and house-lord mapping.
 */
object VargaBhavaSynthesisEngine {
    data class BhavaRecord(
        val chartName: String,
        val house: Int,
        val signName: String,
        val occupants: List<String>,
        val lord: String,
        val lordHouse: Int?,
        val lordDignity: String,
        val aspectingPlanets: List<String>
    )

    fun buildReport(records: List<BhavaRecord>): String {
        val sb = StringBuilder()
        sb.append("\n\n==============================================\n")
        sb.append("PHASE 40 — VARGA BHAVA & BHAVA-LORD SYNTHESIS\n")
        sb.append("==============================================\n")
        if (records.isEmpty()) {
            sb.append("Bhava data கிடைக்கவில்லை.\n")
            return sb.toString()
        }

        sb.append("D1–D60 வர்க்கங்களில் 12 பாவங்களின் இருப்பு, அதிபதி நிலை மற்றும் பார்வைத் தகவல்களின் ஒப்பீடு.\n")
        sb.append("இது தரவு ஒழுங்குபடுத்தும் synthesis; பாவ பலம் குறித்த இறுதி தீர்ப்பு அல்ல.\n")

        sb.append("\n1. ஒவ்வொரு வர்க்கத்திலும் 12 பாவங்கள்:\n")
        records.groupBy { it.chartName }.forEach { (chart, rows) ->
            sb.append("\n$chart:\n")
            rows.sortedBy { it.house }.forEach { r ->
                sb.append(
                    "${r.house}-ம் பாவம் (${r.signName}) | இருப்பு: ${r.occupants.ifEmpty { listOf("இல்லை") }.joinToString(", ")}" +
                    " | அதிபதி: ${r.lord}" +
                    " | அதிபதி இருக்கும் பாவம்: ${r.lordHouse?.toString() ?: "தகவல் இல்லை"}" +
                    " | அதிபதி dignity: ${r.lordDignity}" +
                    " | பார்வை: ${r.aspectingPlanets.ifEmpty { listOf("இல்லை") }.joinToString(", ")}\n"
                )
            }
        }

        sb.append("\n2. பல வர்க்கங்களில் அதே பாவ அதிபதி மீண்டும் வலியுறுத்தப்படுகிறதா?\n")
        records.groupBy { it.house }.toSortedMap().forEach { (house, rows) ->
            val lordCounts = rows.groupingBy { it.lord }.eachCount().entries.sortedByDescending { it.value }
            val top = lordCounts.firstOrNull()
            if (top != null) {
                sb.append("$house-ம் பாவம்: ${top.key} — ${top.value} வர்க்கங்களில் அதிபதியாக வருகிறது\n")
            }
        }

        sb.append("\n3. ஒரே பாவத்திற்கு மீண்டும் வரும் பார்வை கிரகங்கள்:\n")
        records.groupBy { it.house }.toSortedMap().forEach { (house, rows) ->
            val counts = rows.flatMap { it.aspectingPlanets }.groupingBy { it }.eachCount()
                .filterValues { it >= 2 }.entries.sortedByDescending { it.value }
            if (counts.isNotEmpty()) {
                sb.append("$house-ம் பாவம்: ${counts.joinToString(", ") { "${it.key} (${it.value})" }}\n")
            }
        }

        sb.append("\n4. விளக்க வழிகாட்டி:\n")
        sb.append("• பாவத்தின் ராசி, பாவத்தில் உள்ள கிரகங்கள், பாவ அதிபதியின் நிலை மற்றும் அந்தப் பாவத்திற்கு வரும் பார்வைகள் அனைத்தையும் சேர்த்துப் பார்க்கவும்.\n")
        sb.append("• பாவ அதிபதி வேறு பாவத்தில் இருப்பதன் பொருள் அந்த வர்க்கத்தின் தனிப்பட்ட நோக்கத்துடன் இணைத்தே விளக்கப்பட வேண்டும்.\n")
        sb.append("• பல வர்க்கங்களில் ஒரே மாதிரியான குறியீடுகள் திரும்புவது ஒப்பீட்டு கவனிக்க வேண்டிய அம்சம் மட்டுமே.\n")
        sb.append("• பார்வை இருப்பது மட்டும் சுபம்/பாபம் அல்லது நல்லது/கெட்டது என முடிவு செய்யாது.\n")
        sb.append("• D1 அடிப்படைச் சட்டகமாகவும், ஒவ்வொரு வர்க்கமும் அதன் தனிப்பட்ட காரகத்திற்கேற்பவும் வாசிக்கப்பட வேண்டும்.\n")
        sb.append("இந்த அறிக்கை பாரம்பரிய ஜோதிடத் தரவுகளின் விளக்க உதவி மட்டுமே; உறுதியான நிகழ்வு கணிப்பு அல்ல.\n")
        return sb.toString()
    }
}
