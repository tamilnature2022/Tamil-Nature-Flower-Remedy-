package com.tamilnature.ephemeratest.astrology.flowerremedy

/**
 * Core data models for the TamilNatureShanmugam Astro Flower Remedy module.
 *
 * Main and special remedy mappings are intentionally stored separately.
 * These mappings represent the supplied astrology-based conceptual framework;
 * they are not medical diagnoses or clinically validated treatments.
 */

data class FlowerRemedy(
    val name: String,
    val system: String = "BACH"
)

data class PlanetCombination(
    val planets: List<String>,
    val psychologicalDescription: String,
    val mainRemedies: List<FlowerRemedy>,
    val specialRemedies: List<FlowerRemedy> = emptyList()
)

data class NakshatraRemedy(
    val nakshatra: String,
    val nature: String,
    val remedy: FlowerRemedy
)

data class GrahaRemedy(
    val planet: String,
    val naturalQualities: String,
    val disturbedState: String,
    val remedies: List<FlowerRemedy>
)
