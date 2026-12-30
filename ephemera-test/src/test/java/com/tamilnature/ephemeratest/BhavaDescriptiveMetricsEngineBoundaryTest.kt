package com.tamilnature.ephemeratest

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BhavaDescriptiveMetricsEngineBoundaryTest {

    @Test
    fun extremeOppositeValuesReportOverflowInsteadOfInfinityForRangeAndIqr() {
        val metrics = BhavaDescriptiveMetricsEngine.metrics(
            listOf(-Double.MAX_VALUE, Double.MAX_VALUE),
            edgeCount = 1,
            coreCount = 2
        )

        assertTrue(metrics.contains("Range=Overflow"))
        assertTrue(metrics.any { it.startsWith("IQR=") && !it.contains("Infinity") && !it.contains("NaN") })
        assertTrue(metrics.none { it.contains("Infinity") || it.contains("NaN") })
        assertTrue(metrics.contains("Median=0.0000"))
    }

    @Test
    fun sameExtremeValuesKeepZeroRangeAndIqr() {
        val metrics = BhavaDescriptiveMetricsEngine.metrics(
            listOf(Double.MAX_VALUE, Double.MAX_VALUE, Double.MAX_VALUE),
            edgeCount = 2,
            coreCount = 3
        )

        assertTrue(metrics.contains("Range=0.0000"))
        assertTrue(metrics.contains("IQR=0.0000"))
        assertTrue(metrics.contains("Median=" + String.format(java.util.Locale.US, "%.4f", Double.MAX_VALUE)))
    }

    @Test
    fun tinyDecimalBoundaryValuesRemainFiniteAndOrdered() {
        val metrics = BhavaDescriptiveMetricsEngine.metrics(
            listOf(-2.0e-300, -1.0e-300, 1.0e-300, 2.0e-300),
            edgeCount = 3,
            coreCount = 4
        )

        assertTrue(metrics.contains("Finite=true"))
        assertTrue(metrics.contains("Sorted=true"))
        assertTrue(metrics.none { it.contains("Infinity") || it.contains("NaN") })
        assertEquals(0.0, -1.0e-300 / 2.0 + 1.0e-300 / 2.0, 0.0)
    }

    @Test
    fun nonFiniteInputsAreRejected() {
        for (value in listOf(Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY)) {
            var rejected = false
            try {
                BhavaDescriptiveMetricsEngine.metrics(listOf(0.0, value), 1, 2)
            } catch (_: IllegalArgumentException) {
                rejected = true
            }
            assertTrue("Expected non-finite input $value to be rejected", rejected)
        }
    }
}
