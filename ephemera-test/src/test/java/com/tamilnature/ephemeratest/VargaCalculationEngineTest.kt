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
    fun d30OddAndEvenSignSegmentBoundariesAreHandled() {
        // 5 degrees in Aries enters the second odd-sign D30 segment.
        val oddSignBoundary =
            VargaCalculationEngine.calculate(5.0, "D30 TRIMSHAMSA")

        assertEquals(10, oddSignBoundary.signIndex)
        assertEquals(300.0, oddSignBoundary.longitude, 1e-9)

        // 5 degrees in Taurus enters the second even-sign D30 segment.
        val evenSignBoundary =
            VargaCalculationEngine.calculate(35.0, "D30 TRIMSHAMSA")

        assertEquals(5, evenSignBoundary.signIndex)
        assertEquals(150.0, evenSignBoundary.longitude, 1e-9)
    }

    @Test(expected = IllegalArgumentException::class)
    fun nonFiniteLongitudeIsRejected() {
        VargaCalculationEngine.calculate(Double.NaN, "D9 NAVAMSA")
    }
}
