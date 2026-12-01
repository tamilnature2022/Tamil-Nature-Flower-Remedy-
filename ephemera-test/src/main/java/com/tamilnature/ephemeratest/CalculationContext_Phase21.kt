package com.tamilnature.ephemeratest

/**
 * Phase 21 foundation extracted from the Phase 19 source audit.
 * This type is intentionally not wired into MainActivity yet.
 * Wiring will happen only after all worker-shared values are audited.
 */
data class CalculationContext(
    val tithiSunyaSigns: Set<String> = emptySet(),
    val mudakkuSign: String? = null,
    val lagnaSignIndex: Int = 0,
    val lagnaLongitude: Double = 0.0,
    val planetPositions: Map<String, Double> = emptyMap(),
    val retrogradeNames: Set<String> = emptySet()
)
