package com.tamilnature.ephemeratest

/**
 * D1 cross-chart analysis extracted from the Phase19 BEFORE SPLIT source.
 * Keeps the original comparison wording and calculations unchanged.
 */
object D1AnalysisEngine {
    fun buildD1VargaCrossAnalysisText(
        chart: String,
        selectedLagnaLongitude: Double,
        selectedPositions: Map<String, Double>,
        d1LagnaLongitude: Double,
        d1Positions: Map<String, Double>,
        rasiNames: Array<String>,
        getVargaDignity: (String, Int) -> String,
        signIndex: (Double) -> Int
    ): String {
        val sb = StringBuilder()
        sb.append("\n\n==============================\n")
        sb.append("D1 ↔ $chart CROSS-CHART COMPARISON\n")
        sb.append("==============================\n")
        if (chart == "D1 RASI") {
            sb.append("Selected chart is D1 itself; cross-chart comparison is not applicable.\n")
            return sb.toString()
        }
        val d1LagnaSign = signIndex(d1LagnaLongitude)
        val selectedLagnaSign = signIndex(selectedLagnaLongitude)
        sb.append("D1 Lagna: ${rasiNames[d1LagnaSign]} | $chart Lagna: ${rasiNames[selectedLagnaSign]}\n")
        sb.append("\nPlanet-by-planet comparison (sign, house and dignity):\n")
        val commonNames = (d1Positions.keys intersect selectedPositions.keys).sorted()
        if (commonNames.isEmpty()) {
            sb.append("No common planet-position records available for comparison.\n")
            return sb.toString()
        }
        for (name in commonNames) {
            val d1Lon = d1Positions[name] ?: continue
            val vargaLon = selectedPositions[name] ?: continue
            val d1Sign = signIndex(d1Lon)
            val vargaSign = signIndex(vargaLon)
            val d1House = ((d1Sign - d1LagnaSign + 12) % 12) + 1
            val vargaHouse = ((vargaSign - selectedLagnaSign + 12) % 12) + 1
            val d1Dignity = getVargaDignity(name, d1Sign)
            val vargaDignity = getVargaDignity(name, vargaSign)
            sb.append("\n$name:\n")
            sb.append("  D1: ${rasiNames[d1Sign]} rasi, $d1House-ஆம் பாவம் | $d1Dignity\n")
            sb.append("  $chart: ${rasiNames[vargaSign]} rasi, $vargaHouse-ஆம் பாவம் | $vargaDignity\n")
            sb.append("  Rasi match: ${if (d1Sign == vargaSign) "same sign" else "different signs"} | House match: ${if (d1House == vargaHouse) "same house number" else "different house numbers"}\n")
        }
        sb.append("\nComparison note: this section reports chart-position differences only; it does not automatically label them as positive or negative outcomes.\n")
        return sb.toString()
    }
}
