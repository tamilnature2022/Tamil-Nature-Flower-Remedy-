package com.tamilnature.ephemeratest

/**
 * Phase 48: Life-domain synthesis across D1 and domain-specific Vargas.
 *
 * Reports observable similarities and differences between corresponding
 * houses. These are comparison indicators, not deterministic predictions.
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
        out.appendLine(
            "ஒத்திசைவு என்பது இரண்டு chart-களிலும் காணப்படும் ஒரே மாதிரியான " +
                "குறியீடுகளைக் குறிக்கும்; அது தானாகவே சுப/அசுப முடிவு அல்ல."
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
                out.appendLine(
                    "${vargaHouse.house}ம் வீடு – " +
                        rasiName(vargaHouse.signIndex, rasiNames)
                )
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
        val aspects = state.aspectingPlanets.ifEmpty {
            listOf("குறிப்பிடப்பட்ட பார்வை இல்லை")
        }

        out.appendLine("  ராசி: ${rasiName(state.signIndex, rasiNames)}")
        out.appendLine("  கிரக இருப்பு: ${occupants.joinToString(", ")}")
        out.appendLine("  வீட்டு அதிபதி: ${state.lord}")
        out.appendLine("  அதிபதி இருக்கும் வீடு: ${state.lordHouse}ம் வீடு")
        out.appendLine(
            "  அதிபதி Dignity: " +
                state.lordDignity.ifBlank { "தகவல் இல்லை" }
        )
        out.appendLine("  பார்வை தரும் கிரகங்கள்: ${aspects.joinToString(", ")}")
    }

    private fun appendComparison(
        out: StringBuilder,
        d1: HouseState,
        varga: HouseState
    ) {
        val commonOccupants = intersection(d1.occupants, varga.occupants)
        val d1OnlyOccupants = difference(d1.occupants, varga.occupants)
        val vargaOnlyOccupants = difference(varga.occupants, d1.occupants)

        val commonAspects = intersection(
            d1.aspectingPlanets,
            varga.aspectingPlanets
        )
        val d1OnlyAspects = difference(
            d1.aspectingPlanets,
            varga.aspectingPlanets
        )
        val vargaOnlyAspects = difference(
            varga.aspectingPlanets,
            d1.aspectingPlanets
        )

        val sameLord = d1.lord == varga.lord
        val sameLordHouse = d1.lordHouse == varga.lordHouse
        val sameDignityText = d1.lordDignity.isNotBlank() &&
            d1.lordDignity.equals(varga.lordDignity, ignoreCase = true)

        val matchingSignals = listOf(
            commonOccupants.isNotEmpty(),
            sameLord,
            commonAspects.isNotEmpty(),
            sameLordHouse,
            sameDignityText
        ).count { it }

        out.appendLine("D1 – Varga ஒப்பீடு:")
        out.appendLine(
            "  பொதுவான கிரக இருப்பு: ${formatList(commonOccupants)}"
        )
        out.appendLine(
            "  D1-ல் மட்டும் உள்ள கிரகங்கள்: ${formatList(d1OnlyOccupants)}"
        )
        out.appendLine(
            "  Varga-வில் மட்டும் உள்ள கிரகங்கள்: ${formatList(vargaOnlyOccupants)}"
        )
        out.appendLine(
            "  வீட்டு அதிபதி: " +
                if (sameLord) "இரண்டிலும் ஒரே அதிபதி (${d1.lord})"
                else "D1: ${d1.lord} / Varga: ${varga.lord}"
        )
        out.appendLine(
            "  பொதுவான பார்வைக் கிரகங்கள்: ${formatList(commonAspects)}"
        )
        out.appendLine(
            "  D1-ல் மட்டும் பார்வை தருபவை: ${formatList(d1OnlyAspects)}"
        )
        out.appendLine(
            "  Varga-வில் மட்டும் பார்வை தருபவை: ${formatList(vargaOnlyAspects)}"
        )
        out.appendLine(
            "  அதிபதி இருப்பிடம்: D1 ${d1.lordHouse}ம் வீடு / " +
                "Varga ${varga.lordHouse}ம் வீடு " +
                if (sameLordHouse) "(ஒத்த இடம்)" else "(வேறுபட்ட இடம்)"
        )
        out.appendLine(
            "  அதிபதி Dignity: D1 ${displayValue(d1.lordDignity)} / " +
                "Varga ${displayValue(varga.lordDignity)}"
        )
        out.appendLine(
            "  ஒத்திசைவு குறியீடுகள்: $matchingSignals / 5"
        )
        out.appendLine(
            "  ஒப்பீட்டு நிலை: ${comparisonLabel(matchingSignals)}"
        )
    }

    private fun buildDomainSummary(domain: DomainState): String {
        if (domain.d1Houses.isEmpty()) {
            return "D1 ஒப்பீடு இணைக்கப்படவில்லை; Varga தகவல் மட்டும் உள்ளது."
        }

        val paired = domain.houses.mapNotNull { varga ->
            domain.d1Houses.firstOrNull { it.house == varga.house }
                ?.let { d1 -> d1 to varga }
        }

        if (paired.isEmpty()) {
            return "ஒப்பிடக்கூடிய D1 வீட்டு தகவல் கிடைக்கவில்லை."
        }

        val sameLordCount = paired.count { (d1, varga) ->
            d1.lord == varga.lord
        }
        val commonOccupantCount = paired.count { (d1, varga) ->
            intersection(d1.occupants, varga.occupants).isNotEmpty()
        }
        val commonAspectCount = paired.count { (d1, varga) ->
            intersection(d1.aspectingPlanets, varga.aspectingPlanets).isNotEmpty()
        }
        val differentLordPlacementCount = paired.count { (d1, varga) ->
            d1.lordHouse != varga.lordHouse
        }

        return buildString {
            append("ஒப்பிடப்பட்ட வீடுகள்: ${paired.size}. ")
            append("ஒரே அதிபதி உள்ள வீடுகள்: $sameLordCount. ")
            append("பொதுவான கிரக இருப்பு உள்ள வீடுகள்: $commonOccupantCount. ")
            append("பொதுவான பார்வை உள்ள வீடுகள்: $commonAspectCount. ")
            append("அதிபதி இருப்பிடம் மாறிய வீடுகள்: $differentLordPlacementCount. ")
            append(
                "இந்த எண்ணிக்கைகள் D1–Varga ஒற்றுமை/வேறுபாட்டைக் காட்டுகின்றன; " +
                    "பலன் வலிமையைத் தனியாக நிர்ணயிப்பவை அல்ல."
            )
        }
    }

    private fun comparisonLabel(count: Int): String {
        return when {
            count >= 4 -> "பல ஒப்பீட்டு அம்சங்களில் ஒத்திசைவு"
            count in 2..3 -> "பகுதி ஒத்திசைவு மற்றும் சில வேறுபாடுகள்"
            else -> "குறியீடுகளில் அதிக வேறுபாடு"
        }
    }

    private fun intersection(
        first: List<String>,
        second: List<String>
    ): List<String> {
        return first.toSet().intersect(second.toSet()).sorted()
    }

    private fun difference(
        first: List<String>,
        second: List<String>
    ): List<String> {
        return first.toSet().subtract(second.toSet()).sorted()
    }

    private fun formatList(items: List<String>): String {
        return items.takeIf { it.isNotEmpty() }?.joinToString(", ")
            ?: "பொதுவானவை இல்லை"
    }

    private fun displayValue(value: String): String {
        return value.ifBlank { "தகவல் இல்லை" }
    }

    private fun rasiName(index: Int, rasiNames: List<String>): String {
        return rasiNames.getOrNull(index.mod(12))
            ?: "ராசி ${index.mod(12) + 1}"
    }
}
