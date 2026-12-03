package com.tamilnature.ephemeratest

/**
 * Phase 45: House + house lord + occupants + aspects synthesis.
 * Uses computed chart facts and presents a structured traditional review.
 */
object VargaHouseLordAspectEngine {
    data class HouseRecord(
        val chartName: String,
        val house: Int,
        val signName: String,
        val occupants: List<String>,
        val lord: String,
        val lordHouse: Int?,
        val lordDignity: String,
        val aspectingPlanets: List<String>
    )

    fun buildReport(records: List<HouseRecord>): String {
        val sb = StringBuilder()
        sb.append("\n\n==================================================\n")
        sb.append("PHASE 45 — HOUSE, LORD & ASPECT SYNTHESIS\n")
        sb.append("==================================================\n")
        sb.append("ஒவ்வொரு வர்க்கத்திலும் பாவம், பாவ அதிபதி, கிரக இருப்பு மற்றும் பார்வை ஆகியவை ஒரே இடத்தில் தொகுக்கப்படுகின்றன.\n")

        if (records.isEmpty()) {
            sb.append("பாவத் தகவல்கள் கிடைக்கவில்லை.\n")
            return sb.toString()
        }

        records.groupBy { it.chartName }.forEach { (chart, chartRecords) ->
            sb.append("\n---------------- $chart ----------------\n")
            chartRecords.sortedBy { it.house }.forEach { record ->
                sb.append("\n${record.house}ஆம் பாவம் — ${record.signName}\n")
                sb.append("• பாவத்தில் உள்ள கிரகங்கள்: ${record.occupants.ifEmpty { listOf("இல்லை") }.joinToString(", ")}\n")
                sb.append("• பாவ அதிபதி: ${record.lord}\n")
                sb.append("• அதிபதி இருக்கும் பாவம்: ${record.lordHouse?.let { "${it}ஆம் பாவம்" } ?: "தரவு இல்லை"}\n")
                sb.append("• அதிபதியின் dignity: ${record.lordDignity}\n")
                sb.append("• பார்வை தரும் கிரகங்கள்: ${record.aspectingPlanets.ifEmpty { listOf("இல்லை") }.joinToString(", ")}\n")

                val evidenceCount = (if (record.occupants.isNotEmpty()) 1 else 0) +
                    (if (record.lordHouse != null) 1 else 0) +
                    (if (record.aspectingPlanets.isNotEmpty()) 1 else 0)
                sb.append("• கிடைத்த ஆய்வு கூறுகள்: $evidenceCount/3\n")
            }
        }

        sb.append("\nவிளக்க வழிமுறை:\n")
        sb.append("1. பாவத்தின் இயல்பையும் அந்த வர்க்கத்தின் நோக்கத்தையும் முதலில் கருத்தில் கொள்ளவும்.\n")
        sb.append("2. பாவ அதிபதியின் இருப்பிடம் மற்றும் dignity-ஐ இணைத்துப் பார்க்கவும்.\n")
        sb.append("3. பாவத்தில் உள்ள கிரகங்களையும் பார்வை தரும் கிரகங்களையும் தனித்தனியாக மதிப்பிடவும்.\n")
        sb.append("4. இந்தத் தகவல்களை D1 மற்றும் தொடர்புடைய வர்க்கத்தின் மற்ற ஆய்வு முடிவுகளுடன் ஒப்பிடவும்.\n")
        sb.append("5. பார்வை எண்ணிக்கை அல்லது கிரக இருப்பு மட்டும் வைத்து சுப/பாப முடிவை தானாக வழங்க வேண்டாம்.\n")
        sb.append("\nகுறிப்பு: இது கட்டமைக்கப்பட்ட ஜோதிட ஆய்வு அறிக்கை; உறுதியான நிகழ்வு அல்லது காலக் கணிப்பு அல்ல.\n")
        return sb.toString()
    }
}
