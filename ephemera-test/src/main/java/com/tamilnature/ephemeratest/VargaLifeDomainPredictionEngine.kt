package com.tamilnature.ephemeratest

/**
 * Phase 48: Life-domain synthesis across D1 and domain-specific Vargas.
 *
 * Compares the same relevant house numbers in D1 and the selected Varga.
 * These are interpretive comparison signals, not deterministic predictions.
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
        val houses: List<HouseState>,
        val d1Houses: List<HouseState> = emptyList()
    )

    fun buildReport(
        domains: List<DomainState>,
        rasiNames: List<String>
    ): String {
        val out = StringBuilder()

        out.appendLine("வாழ்க்கைத் துறை வாரியான D1 – Varga ஆய்வு")
        out.appendLine("====================================")
        out.appendLine(
            "குறிப்பு: இது ஜோதிடக் குறியீடுகளின் ஒப்பீட்டு விளக்கம்; " +
                "உறுதியான நிகழ்வு கணிப்பு அல்ல."
        )

        domains.forEach { domain ->
            out.appendLine()
            out.appendLine("------------------------------------")
            out.appendLine("${domain.tamilTitle} (${domain.title})")
            out.appendLine("Varga: ${domain.chartName}")
            out.appendLine("தொடர்புடைய வீடுகள்: ${domain.focus}")
            out.appendLine("------------------------------------")

            if (domain.d1Houses.isEmpty()) {
                out.appendLine("D1 ஒப்பீட்டுத் தகவல் கிடைக்கவில்லை.")
            }

            domain.houses.forEach { vargaHouse ->
                val d1House = domain.d1Houses.firstOrNull {
                    it.house == vargaHouse.house
                }

                out.appendLine()
                out.appendLine("${vargaHouse.house}ம் வீடு – ${rasiName(vargaHouse.signIndex, rasiNames)}")
                out.appendLine("Varga (${vargaHouse.chartName}):")
                appendHouseDetails(out, vargaHouse, rasiNames)

                if (d1House != null) {
                    out.appendLine("D1 RASI:")
                    appendHouseDetails(out, d1House, rasiNames)
                    appendComparison(out, d1House, vargaHouse)
                }
            }

            out.appendLine()
            out.appendLine("துறைச் சுருக்கம்:")
            out.appendLine(buildDomainSummary(domain))
        }

        return out.toString()
    }

    private fun appendHouseDetails(
        out: StringBuilder,
        state: HouseState,
        rasiNames: List<String>
    ) {
        val occupants = state.occupants.ifEmpty { listOf("கிரகங்கள் இல்லை") }
        val aspects = state.aspectingPlanets.ifEmpty { listOf("குறிப்பிடப்பட்ட பார்வை இல்லை") }

        out.appendLine("  ராசி: ${rasiName(state.signIndex, rasiNames)}")
        out.appendLine("  கிரக இருப்பு: ${occupants.joinToString(", ")}")
        out.appendLine("  வீட்டு அதிபதி: ${state.lord}")
        out.appendLine("  அதிபதி இருக்கும் வீடு: ${state.lordHouse}ம் வீடு")
        out.appendLine("  அதிபதி Dignity: ${state.lordDignity.ifBlank { "தகவல் இல்லை" }}")
        out.appendLine("  பார்வை தரும் கிரகங்கள்: ${aspects.joinToString(", ")}")
    }

    private fun appendComparison(
        out: StringBuilder,
        d1: HouseState,
        varga: HouseState
    ) {
        out.appendLine("D1 – Varga ஒப்பீடு:")
        out.appendLine(
            "  ஒரே வீட்டில் உள்ள பொதுக் கிரகங்கள்: " +
                commonItems(d1.occupants, varga.occupants)
        )
        out.appendLine(
            "  வீட்டு அதிபதி ஒப்பீடு: " +
                if (d1.lord == varga.lord) "ஒரே அதிபதி (${d1.lord})"
                else "D1: ${d1.lord} / Varga: ${varga.lord}"
        )
        out.appendLine(
            "  பொதுவான பார்வைக் கிரகங்கள்: " +
                commonItems(d1.aspectingPlanets, varga.aspectingPlanets)
        )
        out.appendLine(
            "  அதிபதி இருப்பிடம்: D1 ${d1.lordHouse}ம் வீடு / " +
                "Varga ${varga.lordHouse}ம் வீடு"
        )
        out.appendLine(
            "  Dignity: D1 ${d1.lordDignity} / Varga ${varga.lordDignity}"
        )
    }

    private fun buildDomainSummary(domain: DomainState): String {
        val total = domain.houses.size
        val withOccupants = domain.houses.count { it.occupants.isNotEmpty() }
        val withAspects = domain.houses.count { it.aspectingPlanets.isNotEmpty() }
        val strongDignity = domain.houses.count {
            val dignity = it.lordDignity
            dignity.contains("உச்ச") ||
                dignity.contains("சுய") ||
                dignity.contains("Exalt", ignoreCase = true) ||
                dignity.contains("Own", ignoreCase = true)
        }

        return buildString {
            append("ஆய்வு செய்யப்பட்ட வீடுகள்: $total; ")
            append("கிரகங்கள் உள்ள வீடுகள்: $withOccupants; ")
            append("பார்வை உள்ள வீடுகள்: $withAspects; ")
            append("உச்சம்/சுயராசி dignity கொண்ட அதிபதிகள்: $strongDignity.")
            if (domain.d1Houses.isEmpty()) {
                append(" D1 ஒப்பீடு இணைக்கப்படவில்லை.")
            } else {
                append(" D1 ஒப்பீடு இணைக்கப்பட்டுள்ளது.")
            }
        }
    }

    private fun commonItems(first: List<String>, second: List<String>): String {
        val common = first.toSet().intersect(second.toSet())
        return common.takeIf { it.isNotEmpty() }?.joinToString(", ") ?: "பொதுவானவை இல்லை"
    }

    private fun rasiName(index: Int, rasiNames: List<String>): String {
        return rasiNames.getOrNull(index.mod(12)) ?: "ராசி ${index.mod(12) + 1}"
    }
}
