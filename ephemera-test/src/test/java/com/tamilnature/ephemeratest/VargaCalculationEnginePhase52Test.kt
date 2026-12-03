package com.tamilnature.ephemeratest

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Phase 52: exhaustive boundary checks for all supported divisional charts.
 * This file supplements VargaCalculationEngineTest; it does not replace it.
 */
class VargaCalculationEnginePhase52Test {

    private data class Rule(
        val chart: String,
        val divisions: Int,
        val startingSign: (Int) -> Int
    )

    private val rules = listOf(
        Rule("D7 SAPTAMSA", 7) { sign ->
            if (sign % 2 == 0) sign else (sign + 6) % 12
        },
        Rule("D9 NAVAMSA", 9) { sign ->
            (sign + when (sign % 3) { 0 -> 0; 1 -> 8; else -> 4 }) % 12
        },
        Rule("D10 DASAMSA", 10) { sign ->
            if (sign % 2 == 0) sign else (sign + 8) % 12
        },
        Rule("D12 DWADASAMSA", 12) { sign -> sign },
        Rule("D16 SHODASHAMSA", 16) { sign ->
            (when (sign % 3) { 0 -> 0; 1 -> 4; else -> 8 })
        },
        Rule("D20 VIMSHAMSA", 20) { sign ->
            (when (sign % 3) { 0 -> 0; 1 -> 8; else -> 4 })
        },
        Rule("D24 CHATURVIMSHAMSA", 24) { sign ->
            if (sign % 2 == 0) 4 else 3
        },
        Rule("D27 BHAMSHA", 27) { sign ->
            (when (sign % 3) { 0 -> 0; 1 -> 3; else -> 6 })
        },
        Rule("D40 KHAVEDAMSA", 40) { sign ->
            if (sign % 2 == 0) 0 else 6
        },
        Rule("D45 AKSHAVEDAMSA", 45) { sign ->
            (when (sign % 3) { 0 -> 0; 1 -> 4; else -> 8 })
        },
        Rule("D60 SHASHTIAMSA", 60) { sign ->
            if (sign % 2 == 0) 0 else 6
        }
    )

    @Test
    fun everyGenericVargaBoundaryIsAssignedToTheNewDivision() {
        val epsilon = 1e-7

        for (rule in rules) {
            for (sign in 0..11) {
                val start = rule.startingSign(sign)
                val divisionSize = 30.0 / rule.divisions

                for (boundary in 1 until rule.divisions) {
                    val boundaryDegree = boundary * divisionSize
                    val inputAt = sign * 30.0 + boundaryDegree
                    val expectedSignAt = (start + boundary) % 12

                    val before = VargaCalculationEngine.calculate(
                        inputAt - epsilon, rule.chart
                    )
                    val exact = VargaCalculationEngine.calculate(
                        inputAt, rule.chart
                    )
                    val after = VargaCalculationEngine.calculate(
                        inputAt + epsilon, rule.chart
                    )

                    assertEquals(
                        "${rule.chart}: sign=$sign boundary=$boundary just before",
                        (start + boundary - 1) % 12,
                        before.signIndex
                    )
                    assertEquals(
                        "${rule.chart}: sign=$sign boundary=$boundary exact",
                        expectedSignAt,
                        exact.signIndex
                    )
                    assertEquals(
                        "${rule.chart}: sign=$sign boundary=$boundary just after",
                        expectedSignAt,
                        after.signIndex
                    )
                    assertTrue(
                        "${rule.chart}: exact boundary longitude out of range",
                        exact.longitude >= 0.0 && exact.longitude < 360.0
                    )
                    assertEquals(
                        "${rule.chart}: exact boundary longitude",
                        expectedSignAt * 30.0,
                        exact.longitude,
                        1e-6
                    )
                }
            }
        }
    }

    @Test
    fun d2D3AndD4BoundariesAreCheckedAcrossAllTwelveSigns() {
        val epsilon = 1e-7

        for (sign in 0..11) {
            // D2: the 15-degree midpoint changes Hora sign.
            val d2Boundary = sign * 30.0 + 15.0
            val d2 = VargaCalculationEngine.calculate(d2Boundary, "D2 HORA")
            val expectedD2Sign = if (sign % 2 == 0) 3 else 4
            assertEquals("D2 boundary for sign=$sign", expectedD2Sign, d2.signIndex)
            assertEquals(expectedD2Sign * 30.0, d2.longitude, 1e-6)

            // D3: 10-degree and 20-degree boundaries.
            for (boundary in 1..2) {
                val input = sign * 30.0 + boundary * 10.0
                val result = VargaCalculationEngine.calculate(input, "D3 DREKKANA")
                assertEquals(
                    "D3 sign=$sign boundary=$boundary",
                    (sign + boundary * 4) % 12,
                    result.signIndex
                )
                assertEquals(result.signIndex * 30.0, result.longitude, 1e-6)
                assertEquals(
                    (sign + (boundary - 1) * 4) % 12,
                    VargaCalculationEngine.calculate(
                        input - epsilon, "D3 DREKKANA"
                    ).signIndex
                )
            }

            // D4: 7.5, 15 and 22.5 degree boundaries.
            for (boundary in 1..3) {
                val input = sign * 30.0 + boundary * 7.5
                val result = VargaCalculationEngine.calculate(
                    input, "D4 CHATURTHAMSA"
                )
                assertEquals(
                    "D4 sign=$sign boundary=$boundary",
                    (sign + boundary * 3) % 12,
                    result.signIndex
                )
                assertEquals(result.signIndex * 30.0, result.longitude, 1e-6)
                assertEquals(
                    (sign + (boundary - 1) * 3) % 12,
                    VargaCalculationEngine.calculate(
                        input - epsilon, "D4 CHATURTHAMSA"
                    ).signIndex
                )
            }
        }
    }

    @Test
    fun d30AllSegmentBoundariesAreCheckedAcrossAllOddAndEvenSigns() {
        val epsilon = 1e-7
        val oddSignSegments = listOf(
            5.0 to 10, 10.0 to 8, 18.0 to 2, 25.0 to 6
        )
        val evenSignSegments = listOf(
            5.0 to 5, 12.0 to 11, 20.0 to 9, 25.0 to 7
        )

        for (sign in 0..11) {
            val segments = if (sign % 2 == 0) {
                oddSignSegments
            } else {
                evenSignSegments
            }

            for ((degree, expectedSign) in segments) {
                val input = sign * 30.0 + degree
                val exact = VargaCalculationEngine.calculate(
                    input, "D30 TRIMSHAMSA"
                )
                val before = VargaCalculationEngine.calculate(
                    input - epsilon, "D30 TRIMSHAMSA"
                )

                assertEquals(
                    "D30 exact boundary sign=$sign degree=$degree",
                    expectedSign,
                    exact.signIndex
                )
                assertEquals(
                    "D30 just before sign=$sign degree=$degree",
                    if (sign % 2 == 0) {
                        when (degree) {
                            5.0 -> 0
                            10.0 -> 10
                            18.0 -> 8
                            else -> 2
                        }
                    } else {
                        when (degree) {
                            5.0 -> 1
                            12.0 -> 5
                            20.0 -> 11
                            else -> 9
                        }
                    },
                    before.signIndex
                )
                assertEquals(
                    expectedSign * 30.0,
                    exact.longitude,
                    1e-6
                )
            }
        }
    }

    @Test
    fun everyChartNormalizesNegativeAndOver360DegreeInputs() {
        val charts = listOf(
            "D1 RASI", "D2 HORA", "D3 DREKKANA", "D4 CHATURTHAMSA",
            "D7 SAPTAMSA", "D9 NAVAMSA", "D10 DASAMSA", "D12 DWADASAMSA",
            "D16 SHODASHAMSA", "D20 VIMSHAMSA", "D24 CHATURVIMSHAMSA",
            "D27 BHAMSHA", "D30 TRIMSHAMSA", "D40 KHAVEDAMSA",
            "D45 AKSHAVEDAMSA", "D60 SHASHTIAMSA"
        )
        val inputs = listOf(-721.25, -360.0, -0.001, 360.0, 720.25)

        for (chart in charts) {
            for (input in inputs) {
                val result = VargaCalculationEngine.calculate(input, chart)
                assertTrue(
                    "$chart input=$input longitude out of range",
                    result.longitude >= 0.0 && result.longitude < 360.0
                )
                assertEquals(
                    "$chart input=$input sign/longitude mismatch",
                    (result.longitude / 30.0).toInt(),
                    result.signIndex
                )
            }
        }
    }
}
