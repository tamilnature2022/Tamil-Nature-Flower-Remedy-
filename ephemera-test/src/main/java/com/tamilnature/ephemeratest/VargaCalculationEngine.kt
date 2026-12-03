package com.tamilnature.ephemeratest

/**
 * Pure divisional-chart longitude transformation.
 * Extracted from the existing MainActivity mapping for independent testing.
 */
internal object VargaCalculationEngine {
    data class Position(val longitude: Double, val signIndex: Int)

    private fun normalize(value: Double): Double =
        ((value % 360.0) + 360.0) % 360.0

    private fun makeVarga(longitude: Double, divisions: Int, startingSign: Int): Position {
        val normalized = normalize(longitude)
        val degreeInSign = normalized % 30.0
        val size = 30.0 / divisions

        // Avoid assigning an exact division boundary to the previous segment
        // because of floating-point values such as 0.9999999999999999.
        val boundaryTolerance = 1e-10
        val division = ((degreeInSign / size) + boundaryTolerance)
            .toInt()
            .coerceIn(0, divisions - 1)

        // Clamp tiny negative residuals produced at exact boundaries to zero.
        val remaining = (degreeInSign - division * size).coerceAtLeast(0.0)
        val targetDegree = remaining * divisions
        val targetSign = (startingSign + division) % 12
        val targetLongitude = targetSign * 30.0 + targetDegree
        return Position(normalize(targetLongitude), targetSign)
    }

    fun calculate(longitude: Double, chart: String): Position {
        require(longitude.isFinite()) { "Longitude must be finite" }
        val n = normalize(longitude)
        val sign = (n / 30.0).toInt()
        val degree = n % 30.0

        return when (chart) {
            "D1 RASI" -> Position(n, sign)
            "D2 HORA" -> {
                val target = if (sign % 2 == 0) {
                    if (degree < 15.0) 4 else 3
                } else {
                    if (degree < 15.0) 3 else 4
                }
                val lon = target * 30.0 + (degree % 15.0) * 2.0
                Position(normalize(lon), target)
            }
            "D3 DREKKANA" -> {
                val division = (degree / 10.0).toInt().coerceIn(0, 2)
                val target = (sign + division * 4) % 12
                val lon = target * 30.0 + (degree - division * 10.0) * 3.0
                Position(normalize(lon), target)
            }
            "D4 CHATURTHAMSA" -> {
                val division = (degree / 7.5).toInt().coerceIn(0, 3)
                val target = (sign + division * 3) % 12
                val lon = target * 30.0 + (degree - division * 7.5) * 4.0
                Position(normalize(lon), target)
            }
            "D7 SAPTAMSA" -> makeVarga(n, 7, if (sign % 2 == 0) sign else (sign + 6) % 12)
            "D9 NAVAMSA" -> makeVarga(n, 9, (sign + when (sign % 3) { 0 -> 0; 1 -> 8; else -> 4 }) % 12)
            "D10 DASAMSA" -> makeVarga(n, 10, if (sign % 2 == 0) sign else (sign + 8) % 12)
            "D12 DWADASAMSA" -> makeVarga(n, 12, sign)
            "D16 SHODASHAMSA" -> makeVarga(n, 16, when (sign % 3) { 0 -> 0; 1 -> 4; else -> 8 })
            "D20 VIMSHAMSA" -> makeVarga(n, 20, when (sign % 3) { 0 -> 0; 1 -> 8; else -> 4 })
            "D24 CHATURVIMSHAMSA" -> makeVarga(n, 24, if (sign % 2 == 0) 4 else 3)
            "D27 BHAMSHA" -> makeVarga(n, 27, when (sign % 3) { 0 -> 0; 1 -> 3; else -> 6 })
            "D30 TRIMSHAMSA" -> {
                data class Segment(val upper: Double, val target: Int, val size: Double)
                val segments = if (sign % 2 == 0) {
                    listOf(Segment(5.0, 0, 5.0), Segment(10.0, 10, 5.0),
                        Segment(18.0, 8, 8.0), Segment(25.0, 2, 7.0),
                        Segment(30.0, 6, 5.0))
                } else {
                    listOf(Segment(5.0, 1, 5.0), Segment(12.0, 5, 7.0),
                        Segment(20.0, 11, 8.0), Segment(25.0, 9, 5.0),
                        Segment(30.0, 7, 5.0))
                }
                var lower = 0.0
                var chosen = segments.last()
                for (segment in segments) {
                    if (degree < segment.upper) {
                        chosen = segment
                        break
                    }
                    lower = segment.upper
                }
                val lon = chosen.target * 30.0 + (degree - lower) * (30.0 / chosen.size)
                Position(normalize(lon), chosen.target)
            }
            "D40 KHAVEDAMSA" -> makeVarga(n, 40, if (sign % 2 == 0) 0 else 6)
            "D45 AKSHAVEDAMSA" -> makeVarga(n, 45, when (sign % 3) { 0 -> 0; 1 -> 4; else -> 8 })
            "D60 SHASHTIAMSA" -> makeVarga(n, 60, if (sign % 2 == 0) 0 else 6)
            else -> Position(n, sign)
        }
    }
}
