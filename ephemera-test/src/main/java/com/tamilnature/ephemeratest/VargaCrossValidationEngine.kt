package com.tamilnature.ephemeratest

/**
 * Phase 42: Cross-varga corroboration and variation review.
 * Reports repeated placements and differences as review signals, not certainty.
 */
object VargaCrossValidationEngine {
    data class ChartSnapshot(
        val chartName: String,
        val domainName: String,
        val lagnaSign: Int,
        val planetSigns: Map<String, Int>,
        val planetDignities: Map<String, String>
    )

    fun buildReport(charts: List<ChartSnapshot>, rasiNames: Array<String>): String {
        val sb = StringBuilder()
        sb.append("\n\n==============================================\n")
        sb.append("PHASE 42 — CROSS-VARGA VALIDATION\n")
        sb.append("==============================================\n")
        if (charts.isEmpty()) {
            sb.append("Cross-varga தகவல்கள் கிடைக்கவில்லை.\n")
            return sb.toString()
        }

        sb.append("இந்த பகுதி பல வர்க்கங்களில் மீண்டும் வரும் குறியீடுகளையும் மாறுபாடுகளையும் ஒப்பிடுகிறது.\n")
        sb.append("மீளும் அமைப்பு ஆதரவு குறியீடு மட்டுமே; தனியாக உறுதியான பலன் அல்லது நிகழ்வு அல்ல.\n")

        val planetNames = charts.flatMap { it.planetSigns.keys }.distinct()
        sb.append("\nகிரகம் வாரியான வர்க்க ஒப்பீடு:\n")
        planetNames.forEach { planet ->
            val entries = charts.mapNotNull { chart ->
                val sign = chart.planetSigns[planet] ?: return@mapNotNull null
                val dignity = chart.planetDignities[planet] ?: "தகவல் இல்லை"
                Triple(chart.chartName, sign, dignity)
            }
            val repeated = entries.groupBy { it.second }
                .filterValues { it.size >= 2 }
                .entries.sortedByDescending { it.value.size }

            sb.append("\n$planet\n")
            entries.forEach { (chart, sign, dignity) ->
                val signName = rasiNames.getOrNull(sign) ?: "ராசி $sign"
                sb.append("• $chart: $signName — $dignity\n")
            }
            if (repeated.isNotEmpty()) {
                sb.append("மீண்டும் வரும் ராசி அமைப்புகள்:\n")
                repeated.forEach { (sign, matches) ->
                    val signName = rasiNames.getOrNull(sign) ?: "ராசி $sign"
                    sb.append("  - $signName: ${matches.joinToString { it.first }}\n")
                }
            } else {
                sb.append("பல வர்க்கங்களில் ஒரே ராசி மீள்வு தெளிவாக இல்லை.\n")
            }
        }

        sb.append("\nவர்க்க லக்ன ஒப்பீடு:\n")
        charts.forEach { chart ->
            val signName = rasiNames.getOrNull(chart.lagnaSign) ?: "ராசி ${chart.lagnaSign}"
            sb.append("• ${chart.chartName} (${chart.domainName}): $signName\n")
        }

        sb.append("\nஆய்வு வழிகாட்டி:\n")
        sb.append("• முதலில் D1-இல் அந்த வாழ்க்கைத் துறைக்கான அடிப்படை ஆதரவைப் பார்க்கவும்.\n")
        sb.append("• பின்னர் அதற்குரிய வர்க்கத்தில் பாவம், பாவ அதிபதி, கிரக நிலை மற்றும் பார்வைகளைச் சரிபார்க்கவும்.\n")
        sb.append("• பல வர்க்கங்களில் ஒத்த குறியீடுகள் இருந்தால் அதை corroboration ஆகக் கருதவும்; வேறுபாடுகள் இருந்தால் chart நோக்கத்தையும் கணக்கீட்டு முறையையும் மீண்டும் சரிபார்க்கவும்.\n")
        sb.append("• D60 போன்ற நுண்ணிய வர்க்கங்களைப் பிறந்த நேரத் துல்லியம் உறுதிப்படுத்திய பிறகே பயன்படுத்தவும்.\n")
        return sb.toString()
    }
}
