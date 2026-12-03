package com.tamilnature.ephemeratest

/**
 * Comparative Varga strength indicator.
 * Scores are transparent heuristic indicators, not classical Shadbala or scientific probabilities.
 */
object VargaStrengthRankingEngine {
    data class PlanetStrengthInput(
        val chartName: String,
        val planet: String,
        val sign: Int,
        val dignity: String,
        val aspectCount: Int,
        val isKeyHouseLord: Boolean
    )

    data class StrengthResult(
        val chartName: String,
        val planet: String,
        val score: Int,
        val dignity: String,
        val aspectCount: Int,
        val keyHouseLord: Boolean
    )

    fun buildReport(inputs: List<PlanetStrengthInput>): String {
        val sb = StringBuilder()
        sb.append("\n\n==============================================\n")
        sb.append("PHASE 38 — VARGA STRENGTH & RANKING\n")
        sb.append("==============================================\n")
        if (inputs.isEmpty()) {
            sb.append("Strength input data கிடைக்கவில்லை.\n")
            return sb.toString()
        }

        val results = inputs.map { input ->
            val dignityScore = when {
                input.dignity.contains("உச்சம்") -> 40
                input.dignity.contains("ஆட்சி") -> 32
                input.dignity.contains("நட்பு") -> 24
                input.dignity.contains("சமம்") -> 18
                input.dignity.contains("Other Sign") -> 18
                input.dignity.contains("பகை") -> 10
                input.dignity.contains("நீச்சம்") -> 0
                else -> 15
            }
            val aspectScore = (input.aspectCount.coerceAtMost(5) * 2)
            val lordBonus = if (input.isKeyHouseLord) 5 else 0
            StrengthResult(
                chartName = input.chartName,
                planet = input.planet,
                score = (dignityScore + aspectScore + lordBonus).coerceIn(0, 55),
                dignity = input.dignity,
                aspectCount = input.aspectCount,
                keyHouseLord = input.isKeyHouseLord
            )
        }

        sb.append("Scoring: dignity 0–40 + aspect-count indicator 0–10 + key-house-lord indicator 0–5. Maximum 55.\n")
        sb.append("இது இந்த App-க்கான comparative heuristic score மட்டுமே; பாரம்பரிய Shadbala கணக்கீடு அல்ல.\n")

        sb.append("\n1. வர்க்கம் வாரியான கிரக Ranking:\n")
        results.groupBy { it.chartName }.forEach { (chart, rows) ->
            sb.append("\n$chart:\n")
            rows.sortedByDescending { it.score }.forEachIndexed { index, r ->
                sb.append("${index + 1}. ${r.planet} — ${r.score}/55 | ${r.dignity} | பார்வை எண்ணிக்கை ${r.aspectCount}${if (r.keyHouseLord) " | முக்கிய பாவ அதிபதி" else ""}\n")
            }
        }

        sb.append("\n2. D1–D60 மொத்த ஒப்பீட்டு Ranking:\n")
        results.groupBy { it.planet }.mapValues { (_, rows) ->
            rows.map { it.score }.average()
        }.entries.sortedByDescending { it.value }.forEachIndexed { index, entry ->
            sb.append("${index + 1}. ${entry.key} — ${"%.1f".format(java.util.Locale.US, entry.value)}/55 சராசரி\n")
        }

        sb.append("\n3. விளக்கக் குறிப்புகள்:\n")
        sb.append("• உச்சம்/ஆட்சி போன்ற dignity நிலைகள் இந்த heuristic முறையில் அதிக மதிப்பைப் பெறுகின்றன.\n")
        sb.append("• பார்வை எண்ணிக்கை மட்டும் வைத்து பார்வை நன்மை அல்லது தீமை என்று வகைப்படுத்தப்படவில்லை.\n")
        sb.append("• முக்கிய பாவ அதிபதி bonus என்பது லக்னம், 5, 9, 10-ம் பாவ அதிபதிகளுக்கான குறியீடு.\n")
        sb.append("• ஒவ்வொரு வர்க்கத்திற்கும் தனித்தனி Ranking-ஐ அதன் chart-specific பலன்களுடன் இணைத்துப் படிக்கவும்.\n")
        sb.append("• இந்த score-ஐ மட்டும் வைத்து இறுதி பலன் அல்லது நிகழ்வு முடிவு செய்ய வேண்டாம்.\n")
        return sb.toString()
    }
}
