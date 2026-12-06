package com.tamilnature.ephemeratest

import com.tamilnature.ephemeratest.astrology.flowerremedy.ConjunctionRemedyDatabase
import com.tamilnature.ephemeratest.astrology.flowerremedy.ConjunctionRemedyRecord
import kotlin.math.abs

/**
 * D1 conjunction detection and Astro Flower Remedy report integration.
 * Uses existing Lahiri sidereal longitudes from MainActivity.
 * Remedy associations are conceptual astrology mappings, not medical diagnoses.
 */
object AstroFlowerConjunctionEngine {

    private val planetOrder = listOf(
        "சூரியன்", "சந்திரன்", "செவ்வாய்", "புதன்", "குரு",
        "சுக்கிரன்", "சனி", "ராகு", "கேது"
    )

    private fun normalize(value: Double): Double =
        ((value % 360.0) + 360.0) % 360.0

    fun shortestAngularDistance(first: Double, second: Double): Double {
        val raw = abs(normalize(first) - normalize(second))
        return minOf(raw, 360.0 - raw)
    }

    data class ConjunctionMatch(
        val firstPlanet: String,
        val secondPlanet: String,
        val separationDegrees: Double
    )

    /**
     * Orders a conjunction along the zodiac's forward longitude direction.
     * This also handles conjunctions crossing 0° Aries / 360°.
     */
    private fun degreeOrderedPair(
        planetA: String,
        planetB: String,
        positions: Map<String, Double>
    ): Pair<String, String> {
        val longitudeA = normalize(positions.getValue(planetA))
        val longitudeB = normalize(positions.getValue(planetB))
        val forwardAtoB = (longitudeB - longitudeA + 360.0) % 360.0

        return if (forwardAtoB <= 180.0) {
            planetA to planetB
        } else {
            planetB to planetA
        }
    }

    fun detect(
        siderealPositions: Map<String, Double>,
        orbDegrees: Double = ConjunctionRemedyDatabase.DEFAULT_ORB_DEGREES
    ): List<ConjunctionMatch> {
        require(orbDegrees in 0.0..30.0) {
            "Orb must be between 0 and 30 degrees"
        }

        val available = planetOrder.filter { siderealPositions.containsKey(it) }
        val matches = mutableListOf<ConjunctionMatch>()

        for (i in 0 until available.size) {
            for (j in i + 1 until available.size) {
                val planetA = available[i]
                val planetB = available[j]
                val separation = shortestAngularDistance(
                    siderealPositions.getValue(planetA),
                    siderealPositions.getValue(planetB)
                )

                if (separation <= orbDegrees + 1e-9) {
                    val orderedPair = degreeOrderedPair(
                        planetA, planetB, siderealPositions
                    )
                    matches += ConjunctionMatch(
                        firstPlanet = orderedPair.first,
                        secondPlanet = orderedPair.second,
                        separationDegrees = separation
                    )
                }
            }
        }

        return matches.sortedBy { it.separationDegrees }
    }

    /**
     * Selects exactly one directional source record:
     * the record whose sourceGraha is the first planet in degree order,
     * and whose planets list matches the same ordered pair.
     */
    private fun findDirectionalRecord(
        firstPlanet: String,
        secondPlanet: String
    ): ConjunctionRemedyRecord? {
        return ConjunctionRemedyDatabase
            .findForPlanets(setOf(firstPlanet, secondPlanet))
            .firstOrNull { record ->
                record.sourceGraha == firstPlanet &&
                    record.planets == listOf(firstPlanet, secondPlanet)
            }
    }

    fun buildDetectionReport(
        siderealPositions: Map<String, Double>,
        orbDegrees: Double = ConjunctionRemedyDatabase.DEFAULT_ORB_DEGREES
    ): String {
        val matches = detect(siderealPositions, orbDegrees)

        return buildString {
            append("ASTRO FLOWER REMEDY – D1 CONJUNCTION SCREENING\n")
            append("Method: Lahiri sidereal longitude | Orb: %.1f°\n".format(orbDegrees))
            append("Pair order: Increasing zodiac degree\n")
            append("----------------------------------------\n")

            if (matches.isEmpty()) {
                append(
                    "இந்த D1 ஜாதகத்தில் %.1f° Orb-க்குள் கிரகச் சேர்க்கை இல்லை.\n"
                        .format(orbDegrees)
                )
            } else {
                matches.forEach { match ->
                    append(
                        "${match.firstPlanet} + ${match.secondPlanet} : " +
                            "%.2f°\n".format(match.separationDegrees)
                    )

                    val record = findDirectionalRecord(
                        match.firstPlanet, match.secondPlanet
                    )

                    if (record == null) {
                        append("  Remedy mapping: இந்த Degree Order-க்கான பதிவு இல்லை.\n")
                    } else {
                        append("  Source section: ${record.sourceGraha}\n")
                        append("  மனநிலை விளக்கம்: ${record.psychologicalDescription}\n")
                        append(
                            "  Bach Flower Remedies: " +
                                "${record.mainRemedies.joinToString(", ")}\n"
                        )

                        if (record.specialExamples.isNotEmpty()) {
                            append("  சிறப்பு காம்பினேஷன்கள்:\n")
                            record.specialExamples.forEachIndexed { index, remedies ->
                                append(
                                    "    ${index + 1}. " +
                                        "${remedies.joinToString(" + ")}\n"
                                )
                            }
                        }
                    }
                    append("\n")
                }

                val selectedRecords = matches.mapNotNull { match ->
                    findDirectionalRecord(match.firstPlanet, match.secondPlanet)
                }
                val aggregated =
                    ConjunctionRemedyDatabase.aggregateMainRemedies(selectedRecords)

                if (aggregated.isNotEmpty()) {
                    append("மொத்த Main Remedy பட்டியல்:\n")
                    append(aggregated.joinToString(", "))
                    append("\n")
                }
            }

            append("\nகுறிப்பு: இது கோண அடிப்படையிலான ஜோதிட mapping மட்டுமே.\n")
            append("மலர் மருந்து தொடர்புகள் மருத்துவ நோயறிதல் அல்லது நிரூபிக்கப்பட்ட சிகிச்சை அல்ல.\n")
        }
    }
}
