package com.tamilnature.ephemeratest

/**
 * Phase 47: Cross-varga discrepancy and corroboration review.
 * Reports agreements and differences against D1 without automatically resolving them.
 */
object VargaConflictReviewEngine {
    data class PlanetState(
        val planet: String,
        val signIndex: Int,
        val dignity: String
    )

    data class ChartState(
        val chartName: String,
        val domainName: String,
        val planets: List<PlanetState>
    )

    fun buildReport(charts: List<ChartState>, rasiNames: Array<String>): String {
        val sb = StringBuilder()
        sb.append("\n\n==================================================\n")
        sb.append("PHASE 47 — CROSS-VARGA CONFLICT REVIEW\n")
        sb.append("==================================================\n")
        sb.append("D1 அடிப்படையுடன் தொடர்புடைய வர்க்க நிலைகளை ஒப்பிட்டு ஒத்துப்போகும் மற்றும் மாறுபடும் குறியீடுகளைப் பதிவு செய்கிறது.\n")
        sb.append("மாறுபாடுகளை தானாக நல்லது/கெட்டது எனத் தீர்மானிக்காது; அவை மேலாய்வுக்கான குறிப்புகள்.\n")

        val d1 = charts.firstOrNull { it.chartName == "D1 RASI" }
        if (d1 == null) {
            sb.append("D1 அடிப்படைத் தரவு கிடைக்கவில்லை; ஒப்பீடு செய்ய இயலவில்லை.\n")
            return sb.toString()
        }

        val d1ByPlanet = d1.planets.associateBy { it.planet }
        charts.filter { it.chartName != "D1 RASI" }.forEach { chart ->
            sb.append("\n---------------- ${chart.chartName} — ${chart.domainName} ----------------\n")
            var agreementCount = 0
            var differenceCount = 0
            var unavailableCount = 0

            chart.planets.forEach { state ->
                val base = d1ByPlanet[state.planet]
                if (base == null) {
                    unavailableCount++
                    sb.append("• ${state.planet}: D1 ஒப்பீட்டுத் தகவல் இல்லை; ${state.dignity}\n")
                } else {
                    val sameSign = base.signIndex == state.signIndex
                    val sameDignity = base.dignity == state.dignity
                    if (sameSign || sameDignity) agreementCount++ else differenceCount++

                    val d1Sign = rasiNames.getOrNull(base.signIndex) ?: "ராசி ${base.signIndex}"
                    val vargaSign = rasiNames.getOrNull(state.signIndex) ?: "ராசி ${state.signIndex}"
                    val comparison = when {
                        sameSign && sameDignity -> "ராசி மற்றும் dignity ஒத்துள்ளது"
                        sameSign -> "ராசி ஒத்துள்ளது; dignity மாறுபடுகிறது"
                        sameDignity -> "dignity label ஒத்துள்ளது; ராசி மாறுபடுகிறது"
                        else -> "ராசி மற்றும் dignity இரண்டும் மாறுபடுகின்றன"
                    }
                    sb.append("• ${state.planet}: D1 $d1Sign (${base.dignity}) ↔ ${chart.chartName} $vargaSign (${state.dignity}) — $comparison\n")
                }
            }

            sb.append("ஒப்பீட்டு சுருக்கம்: ஒத்த குறியீடுகள் $agreementCount; மாறுபாடுகள் $differenceCount; D1 தகவல் இல்லாதவை $unavailableCount.\n")
            sb.append("ஆய்வு குறிப்பு: ${chart.domainName} துறைக்கு இந்த வர்க்கத்தின் பொருத்தத்தை உறுதிசெய்து, பாவம்/அதிபதி/பார்வை/யோகத் தகவல்களுடன் இணைத்துப் பார்க்கவும்.\n")
        }

        sb.append("\nமுரண்பாடு ஆய்வு நடைமுறை:\n")
        sb.append("1. முதலில் கணக்கீட்டு உள்ளீடு, பிறந்த நேரம், அயனாம்சம் மற்றும் வர்க்கத் தேர்வைச் சரிபார்க்கவும்.\n")
        sb.append("2. D1-ஐ அடிப்படை வரைபடமாக வைத்துக் கொண்டு, குறிப்பிட்ட வாழ்க்கைத் துறைக்கான வர்க்கத்தைத் தனியாக மதிப்பிடவும்.\n")
        sb.append("3. ராசி வேறுபாடு மட்டும் முரண்பாடு என்று கருத வேண்டாம்; dignity, பாவம், அதிபதி, பார்வை மற்றும் யோக அமைப்புகளையும் சேர்த்துப் பார்க்கவும்.\n")
        sb.append("4. ஆதரவும் சவாலும் இரண்டும் இருந்தால் இரண்டையும் இறுதி அறிக்கையில் வெளிப்படையாகக் குறிப்பிடவும்.\n")
        sb.append("5. D60 உள்ளிட்ட நுண்ணிய வர்க்கங்களைப் பயன்படுத்தும் முன் பிறந்த நேரத் துல்லியத்தை உறுதிப்படுத்தவும்.\n")
        sb.append("\nகுறிப்பு: இது தரவு ஒப்பீட்டு கருவி; தானியங்கி முரண்பாடு தீர்வு அல்லது உறுதியான பலன் கணிப்பு அல்ல.\n")
        return sb.toString()
    }
}
