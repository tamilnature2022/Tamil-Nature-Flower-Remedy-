package com.tamilnature.ephemeratest

/**
 * Traditional subject-wise Varga overview.
 * This layer labels chart domains and displays their key-house placements;
 * it does not change any divisional-chart calculation.
 */
object VargaDomainSynthesisEngine {
    data class DomainSnapshot(
        val chartName: String,
        val domainName: String,
        val lagnaSignName: String,
        val keyHouseSummary: List<String>,
        val planetSummary: List<String>
    )

    fun buildReport(snapshots: List<DomainSnapshot>): String {
        val sb = StringBuilder()
        sb.append("\n\n==============================================\n")
        sb.append("PHASE 41 — VARGA DOMAIN SYNTHESIS\n")
        sb.append("==============================================\n")
        if (snapshots.isEmpty()) {
            sb.append("Varga domain data கிடைக்கவில்லை.\n")
            return sb.toString()
        }

        sb.append("ஒவ்வொரு வர்க்கத்திற்கும் பாரம்பரியமாக தொடர்புபடுத்தப்படும் வாழ்க்கைத் துறை மற்றும் முக்கியக் குறியீடுகள் கீழே தொகுக்கப்பட்டுள்ளன.\n")
        sb.append("இவை chart-domain வழிகாட்டிகள் மட்டுமே; தனியாக இறுதி பலன் அல்ல.\n")

        snapshots.forEach { item ->
            sb.append("\n${item.chartName} — ${item.domainName}\n")
            sb.append("வர்க்க லக்னம்: ${item.lagnaSignName}\n")
            item.keyHouseSummary.forEach { sb.append("• $it\n") }
            if (item.planetSummary.isNotEmpty()) {
                sb.append("கிரகக் குறியீடுகள்:\n")
                item.planetSummary.forEach { sb.append("  - $it\n") }
            }
        }

        sb.append("\nஒருங்கிணைந்த வாசிப்பு விதிமுறை:\n")
        sb.append("• ஒவ்வொரு வர்க்கத்தையும் அதன் குறிப்பிட்ட வாழ்க்கைத் துறைக்குள் மட்டுமே முதலில் வாசிக்கவும்.\n")
        sb.append("• D1 ஆதரவு, தொடர்புடைய பாவம், பாவ அதிபதி, கிரக dignity மற்றும் பார்வைகளை இணைத்துப் பார்க்கவும்.\n")
        sb.append("• ஒரு வர்க்கத்தில் உள்ள தனி placement-ஐ வைத்து திருமணம், குழந்தை, தொழில், சொத்து அல்லது வேறு நிகழ்வை உறுதியாகக் கணிக்க வேண்டாம்.\n")
        sb.append("• பிறந்த நேரத் துல்லியம் மற்றும் பயன்படுத்தப்படும் ஜோதிட மரபு முடிவுகளைப் பாதிக்கலாம்.\n")
        return sb.toString()
    }
}
