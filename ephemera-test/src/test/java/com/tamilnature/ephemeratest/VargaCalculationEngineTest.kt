package com.tamilnature.ephemeratest

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VargaCalculationEngineTest {

    private val charts = listOf(
        "D1 RASI",
        "D2 HORA",
        "D3 DREKKANA",
        "D4 CHATURTHAMSA",
        "D7 SAPTAMSA",
        "D9 NAVAMSA",
        "D10 DASAMSA",
        "D12 DWADASAMSA",
        "D16 SHODASHAMSA",
        "D20 VIMSHAMSA",
        "D24 CHATURVIMSHAMSA",
        "D27 BHAMSHA",
        "D30 TRIMSHAMSA",
        "D40 KHAVEDAMSA",
        "D45 AKSHAVEDAMSA",
        "D60 SHASHTIAMSA"
    )

    @Test
    fun allSixteenChartsReturnValidPositionsAcrossAllSigns() {
        val testDegrees = listOf(
            0.0, 0.001, 4.999, 5.0, 7.499, 7.5,
            9.999, 10.0, 14.999, 15.0, 17.999, 18.0,
            24.999, 25.0, 29.999
        )

        for (chart in charts) {
            for (sign in 0..11) {
                for (degree in testDegrees) {
                    val input = sign * 30.0 + degree
                    val result = VargaCalculationEngine.calculate(input, chart)

                    assertTrue(
                        "$chart input=$input longitude out of range",
                        result.longitude >= 0.0 && result.longitude < 360.0
                    )
                    assertTrue(
                        "$chart input=$input sign out of range",
                        result.signIndex in 0..11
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

    @Test
    fun d1PreservesNormalizedLongitude() {
        val inputs = listOf(
            -720.25, -0.25, 0.0, 29.999,
            180.0, 359.999, 360.0, 720.25
        )

        for (input in inputs) {
            val expected = ((input % 360.0) + 360.0) % 360.0
            val result = VargaCalculationEngine.calculate(input, "D1 RASI")

            assertEquals(expected, result.longitude, 1e-9)
            assertEquals((expected / 30.0).toInt(), result.signIndex)
        }
    }

    @Test
    fun vargaStartingSignsMatchExpectedOddEvenAndDualSignRules() {
        data class Case(
            val chart: String,
            val inputLongitude: Double,
            val expectedSign: Int
        )

        val cases = listOf(
            // D2: odd signs begin Leo; even signs begin Cancer.
            Case("D2 HORA", 0.0, 4),
            Case("D2 HORA", 30.0, 3),

            // D7: odd signs begin from themselves; even signs begin sixth from themselves.
            Case("D7 SAPTAMSA", 0.0, 0),
            Case("D7 SAPTAMSA", 30.0, 6),

            // D9: movable same, fixed +8, dual +4.
            Case("D9 NAVAMSA", 0.0, 0),
            Case("D9 NAVAMSA", 30.0, 9),
            Case("D9 NAVAMSA", 60.0, 4),

            // D10: odd signs same; even signs +8.
            Case("D10 DASAMSA", 0.0, 0),
            Case("D10 DASAMSA", 30.0, 9),

            // D12: starts from the natal sign.
            Case("D12 DWADASAMSA", 0.0, 0),
            Case("D12 DWADASAMSA", 30.0, 1),

            // D16: movable Aries, fixed Leo, dual Sagittarius.
            Case("D16 SHODASHAMSA", 0.0, 0),
            Case("D16 SHODASHAMSA", 30.0, 4),
            Case("D16 SHODASHAMSA", 60.0, 8),

            // D20: movable Aries, fixed Sagittarius, dual Leo.
            Case("D20 VIMSHAMSA", 0.0, 0),
            Case("D20 VIMSHAMSA", 30.0, 8),
            Case("D20 VIMSHAMSA", 60.0, 4),

            // D24: odd signs begin Leo; even signs begin Cancer.
            Case("D24 CHATURVIMSHAMSA", 0.0, 4),
            Case("D24 CHATURVIMSHAMSA", 30.0, 3),

            // D27: movable Aries, fixed Cancer, dual Libra.
            Case("D27 BHAMSHA", 0.0, 0),
            Case("D27 BHAMSHA", 30.0, 3),
            Case("D27 BHAMSHA", 60.0, 6),

            // D40 and D60: odd signs Aries, even signs Libra.
            Case("D40 KHAVEDAMSA", 0.0, 0),
            Case("D40 KHAVEDAMSA", 30.0, 6),
            Case("D60 SHASHTIAMSA", 0.0, 0),
            Case("D60 SHASHTIAMSA", 30.0, 6),

            // D45: movable Aries, fixed Leo, dual Sagittarius.
            Case("D45 AKSHAVEDAMSA", 0.0, 0),
            Case("D45 AKSHAVEDAMSA", 30.0, 4),
            Case("D45 AKSHAVEDAMSA", 60.0, 8)
        )

        for (case in cases) {
            val result =
                VargaCalculationEngine.calculate(case.inputLongitude, case.chart)

            assertEquals(
                "${case.chart} at ${case.inputLongitude}",
                case.expectedSign,
                result.signIndex
            )
            assertEquals(
                "${case.chart} longitude at ${case.inputLongitude}",
                case.expectedSign * 30.0,
                result.longitude,
                1e-9
            )
        }
    }

    @Test
    fun d2HoraChangesAtFifteenDegreeBoundary() {
        val ariesBoundary =
            VargaCalculationEngine.calculate(15.0, "D2 HORA")

        assertEquals(3, ariesBoundary.signIndex)
        assertEquals(90.0, ariesBoundary.longitude, 1e-9)

        val taurusBoundary =
            VargaCalculationEngine.calculate(45.0, "D2 HORA")

        assertEquals(4, taurusBoundary.signIndex)
        assertEquals(120.0, taurusBoundary.longitude, 1e-9)
    }

    @Test
    fun d3AndD4RespectDivisionBoundaries() {
        val d3 =
            VargaCalculationEngine.calculate(10.0, "D3 DREKKANA")

        assertEquals(4, d3.signIndex)
        assertEquals(120.0, d3.longitude, 1e-9)

        val d4 =
            VargaCalculationEngine.calculate(7.5, "D4 CHATURTHAMSA")

        assertEquals(3, d4.signIndex)
        assertEquals(90.0, d4.longitude, 1e-9)
    }

    @Test
    fun d30AllOddSignSegmentBoundariesAreHandled() {
        val cases = listOf(
            Triple(0.0, 0, 0.0),
            Triple(5.0, 10, 300.0),
            Triple(10.0, 8, 240.0),
            Triple(18.0, 2, 60.0),
            Triple(25.0, 6, 180.0)
        )

        for ((degree, expectedSign, expectedLongitude) in cases) {
            val result =
                VargaCalculationEngine.calculate(degree, "D30 TRIMSHAMSA")

            assertEquals("Odd-sign D30 at $degree degrees", expectedSign, result.signIndex)
            assertEquals(
                "Odd-sign D30 longitude at $degree degrees",
                expectedLongitude,
                result.longitude,
                1e-9
            )
        }
    }

    @Test
    fun d30AllEvenSignSegmentBoundariesAreHandled() {
        val cases = listOf(
            Triple(30.0, 1, 30.0),
            Triple(35.0, 5, 150.0),
            Triple(42.0, 11, 330.0),
            Triple(50.0, 9, 270.0),
            Triple(55.0, 7, 210.0)
        )

        for ((longitude, expectedSign, expectedLongitude) in cases) {
            val result =
                VargaCalculationEngine.calculate(longitude, "D30 TRIMSHAMSA")

            assertEquals(
                "Even-sign D30 at longitude $longitude",
                expectedSign,
                result.signIndex
            )
            assertEquals(
                "Even-sign D30 transformed longitude at $longitude",
                expectedLongitude,
                result.longitude,
                1e-9
            )
        }
    }

    @Test(expected = IllegalArgumentException::class)
    fun nonFiniteLongitudeIsRejected() {
        VargaCalculationEngine.calculate(Double.NaN, "D9 NAVAMSA")
    }
}
