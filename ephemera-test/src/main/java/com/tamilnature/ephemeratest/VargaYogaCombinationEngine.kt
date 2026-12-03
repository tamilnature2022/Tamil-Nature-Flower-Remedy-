package com.tamilnature.ephemeratest

/**
 * Phase 46: Varga yoga and planetary-combination review.
 * Detects structural links only; it does not claim complete classical yoga validation.
 */
object VargaYogaCombinationEngine {
    data class PlanetPlacement(
        val planet: String,
        val sign: Int,
        val house: Int
    )

    data class YogaSignal(
        val chartName: String,
        val yogaName: String,
        val planets: List<String>,
        val evidence: String
    )

    data class ChartData(
        val chartName: String,
        val placements: List<PlanetPlacement>,
        val signals: List<YogaSignal>
    )

    fun buildReport(charts: List<ChartData>, rasiNames: Array<String>): String {
        val sb = StringBuilder()
        sb.append("\n\n==================================================\n")
        sb.append("PHASE 46 — VARGA YOGA & PLANETARY COMBINATIONS\n")
        sb.append("==================================================\n")
        sb.append("கிரகச் சேர்க்கை, கேந்திர–திரிகோண அதிபதி தொடர்பு மற்றும் வர்க்க வாரியான அமைப்புகள் தொகுக்கப்படுகின்றன.\n")
        sb.append("இவை ஆரம்ப நிலை structural signals மட்டுமே; முழுமையான பாரம்பரிய யோகத் தீர்ப்பு அல்ல.\n")

        if (charts.isEmpty()) {
            sb.append("வர்க்கத் தரவு கிடைக்கவில்லை.\n")
            return sb.toString()
        }

        charts.forEach { chart ->
            sb.append("\n---------------- ${chart.chartName} ----------------\n")
            val conjunctionGroups = chart.placements.groupBy { it.sign }
                .filterValues { it.size >= 2 }
            if (conjunctionGroups.isEmpty()) {
                sb.append("ராசி சேர்க்கை: இரண்டு அல்லது அதற்கு மேற்பட்ட கிரகங்கள் ஒரே ராசியில் இல்லை.\n")
            } else {
                conjunctionGroups.forEach { (sign, planets) ->
                    val signName = rasiNames.getOrNull(sign) ?: "ராசி $sign"
                    sb.append("ராசி சேர்க்கை — $signName: ${planets.joinToString { it.planet }}\n")
                }
            }

            if (chart.signals.isEmpty()) {
                sb.append("கண்டறியப்பட்ட கேந்திர–திரிகோண அதிபதி தொடர்பு இல்லை.\n")
            } else {
                chart.signals.forEach { signal ->
                    sb.append("• ${signal.yogaName}: ${signal.planets.joinToString(", ")}\n")
                    sb.append("  ஆதாரம்: ${signal.evidence}\n")
                }
            }
        }

        sb.append("\nவிளக்குவதற்கு முன் சரிபார்க்க வேண்டியவை:\n")
        sb.append("• சம்பந்தப்பட்ட கிரகங்களின் இயற்கை மற்றும் செயல்பாட்டு சுப/பாப தன்மை.\n")
        sb.append("• கிரக பலம், dignity, அஸ்தங்கம், வக்கிரம், பாப/சுப பார்வை மற்றும் பாவ நிலை.\n")
        sb.append("• யோகத்தின் பங்கு அந்த வர்க்கத்தின் வாழ்க்கைத் துறைக்கு பொருந்துகிறதா என்பதும்.\n")
        sb.append("• D1 ஆதரவு மற்றும் பிற தொடர்புடைய வர்க்கங்களின் உறுதிப்படுத்தலும்.\n")
        sb.append("\nகுறிப்பு: இங்கு காணப்படும் தொடர்பு மட்டும் யோகம் முழுமையாக உருவாகியுள்ளது அல்லது அதன் பலன் நிச்சயம் கிடைக்கும் என்பதை நிரூபிக்காது.\n")
        return sb.toString()
    }
}
