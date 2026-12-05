package com.tamilnature.ephemeratest

import kotlin.math.abs

/** D1 conjunction detector using existing Lahiri sidereal longitudes. */
object AstroFlowerConjunctionEngine {
    private val planetOrder = listOf(
        "சூரியன்", "சந்திரன்", "செவ்வாய்", "புதன்", "குரு",
        "சுக்கிரன்", "சனி", "ராகு", "கேது"
    )

    private fun normalize(value: Double): Double = ((value % 360.0) + 360.0) % 360.0

    fun shortestAngularDistance(first: Double, second: Double): Double {
        val raw = abs(normalize(first) - normalize(second))
        return minOf(raw, 360.0 - raw)
    }

    data class ConjunctionMatch(
        val firstPlanet: String,
        val secondPlanet: String,
        val separationDegrees: Double
    )

    fun detect(
        siderealPositions: Map<String, Double>,
        orbDegrees: Double = 3.0
    ): List<ConjunctionMatch> {
        require(orbDegrees in 0.0..30.0) { "Orb must be between 0 and 30 degrees" }
        val available = planetOrder.filter { siderealPositions.containsKey(it) }
        val matches = mutableListOf<ConjunctionMatch>()
        for (i in 0 until available.size) {
            for (j in i + 1 until available.size) {
                val first = available[i]
                val second = available[j]
                val separation = shortestAngularDistance(
                    siderealPositions.getValue(first), siderealPositions.getValue(second)
                )
                if (separation <= orbDegrees + 1e-9) {
                    matches += ConjunctionMatch(first, second, separation)
                }
            }
        }
        return matches.sortedBy { it.separationDegrees }
    }

    fun buildDetectionReport(
        siderealPositions: Map<String, Double>,
        orbDegrees: Double = 3.0
    ): String {
        val matches = detect(siderealPositions, orbDegrees)
        return buildString {
            append("ASTRO FLOWER REMEDY – D1 CONJUNCTION SCREENING\n")
            append("Method: Lahiri sidereal longitude | Orb: %.1f°\n".format(orbDegrees))
            append("----------------------------------------\n")
            if (matches.isEmpty()) {
                append("இந்த D1 ஜாதகத்தில் %.1f° Orb-க்குள் கிரகச் சேர்க்கை இல்லை.\n".format(orbDegrees))
            } else {
                matches.forEach { match ->
                    append("${match.firstPlanet} + ${match.secondPlanet} : ")
                    append("%.2f°\n".format(match.separationDegrees))
                }
                append("\nகுறிப்பு: இது கோண அடிப்படையிலான சேர்க்கை கண்டறிதல் மட்டுமே.\n")
                append("Remedy mapping அடுத்த கட்டத்தில் source database-இலிருந்து இணைக்கப்படும்.\n")
            }
            append("இந்த ஜோதிட mapping மருத்துவ நோயறிதல் அல்லது சிகிச்சை அல்ல.\n")
        }
    }
}
