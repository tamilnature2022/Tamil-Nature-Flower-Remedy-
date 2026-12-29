package com.tamilnature.ephemeratest

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BhavaDescriptiveMetricsEngineTest {

    @Test
    fun calculatesSharedMetricsForEvenSizedDataset() {
        val metrics = BhavaDescriptiveMetricsEngine.metrics(
            raw = listOf(1.0, 3.0, 5.0, 7.0),
            edgeCount = 4,
            coreCount = 4
        )

        assertTrue(metrics.contains("Count=4"))
        assertTrue(metrics.contains("Mean=4.0000"))
        assertTrue(metrics.contains("Median=4.0000"))
        assertTrue(metrics.contains("Min=1.0000"))
        assertTrue(metrics.contains("Max=7.0000"))
        assertTrue(metrics.contains("Range=6.0000"))
        assertTrue(metrics.contains("Edge count=4"))
        assertTrue(metrics.contains("Core count=4"))
    }

    @Test
    fun calculatesInterpolatedQuartilesForEvenSizedDataset() {
        val metrics = BhavaDescriptiveMetricsEngine.metrics(
            raw = listOf(1.0, 3.0, 5.0, 7.0),
            edgeCount = 4,
            coreCount = 4
        )

        assertTrue(metrics.contains("Q1=2.5000"))
        assertTrue(metrics.contains("Q3=5.5000"))
        assertTrue(metrics.contains("IQR=3.0000"))
    }

    @Test
    fun extremeOppositeValuesLabelUnrepresentableRangeWithoutInfinityText() {
        val metrics = BhavaDescriptiveMetricsEngine.metrics(
            raw = listOf(-1.0e308, 1.0e308),
            edgeCount = 2,
            coreCount = 2
        )

        assertTrue(metrics.contains("Range=Overflow"))
        assertTrue(metrics.contains("Median=0.0000"))
        assertTrue(metrics.contains("Finite=true"))
    }

    @Test
    fun percentileInterpolationAvoidsIntermediateOverflowForExtremeValues() {
        val metrics = BhavaDescriptiveMetricsEngine.metrics(
            raw = listOf(-1.0e308, 1.0e308, 1.0e308, 1.0e308),
            edgeCount = 4,
            coreCount = 4
        )

        val q1 = metrics.first { it.startsWith("Q1=") }.substringAfter("=").toDouble()
        val q3 = metrics.first { it.startsWith("Q3=") }.substringAfter("=").toDouble()
        val iqr = metrics.first { it.startsWith("IQR=") }.substringAfter("=").toDouble()

        assertEquals(5.0e307, q1, 1.0e293)
        assertEquals(1.0e308, q3, 1.0e293)
        assertEquals(5.0e307, iqr, 1.0e293)
    }


    @Test
    fun interquartileRangeReportsOverflowWhenQuartileDifferenceIsNotRepresentable() {
        val metrics = BhavaDescriptiveMetricsEngine.metrics(
            raw = listOf(-1.0e308, -1.0e308, 1.0e308, 1.0e308),
            edgeCount = 4,
            coreCount = 4
        )

        assertTrue(metrics.contains("Range=Overflow"))
        val q1 = metrics.first { it.startsWith("Q1=") }.substringAfter("=").toDouble()
        val q3 = metrics.first { it.startsWith("Q3=") }.substringAfter("=").toDouble()
        assertEquals(-1.0e308, q1, 1.0e293)
        assertEquals(1.0e308, q3, 1.0e293)
        assertTrue(metrics.contains("IQR=Overflow"))
    }

    @Test
    fun largeOppositeSignedValuesRemainFiniteWhenRepresentable() {
        val metrics = BhavaDescriptiveMetricsEngine.metrics(
            raw = listOf(-1.0e150, 1.0e150),
            edgeCount = 2,
            coreCount = 2
        )

        assertTrue(metrics.any { it.startsWith("Mean=") && !it.contains("NaN") && !it.contains("Infinity") })
        assertTrue(metrics.contains("Finite=true"))
        assertTrue(metrics.any { it.startsWith("SD=") && !it.contains("NaN") && !it.contains("Infinity") })
    }

    @Test
    fun meanRemainsFiniteForOppositeExtremeFiniteValues() {
        val metrics = BhavaDescriptiveMetricsEngine.metrics(
            raw = listOf(-1.0e308, 1.0e308),
            edgeCount = 2,
            coreCount = 2
        )

        assertTrue(metrics.contains("Mean=0.0000"))
        assertTrue(metrics.contains("Median=0.0000"))
        assertTrue(metrics.contains("Variance=Overflow"))
        assertTrue(metrics.any { it.startsWith("SD=") && !it.contains("Infinity") && !it.contains("NaN") })
    }

    @Test
    fun normalizedMeanAndStandardDeviationHandleUnevenExtremeValues() {
        val metrics = BhavaDescriptiveMetricsEngine.metrics(
            raw = listOf(-1.0e308, 1.0e308, 1.0e308),
            edgeCount = 3,
            coreCount = 3
        )

        val mean = metrics.first { it.startsWith("Mean=") }.substringAfter("=").toDouble()
        val sd = metrics.first { it.startsWith("SD=") }.substringAfter("=").toDouble()

        assertEquals(3.3333e307, mean, 1.0e303)
        assertEquals(1.1547e308, sd, 1.0e304)
        assertTrue(metrics.contains("Variance=Overflow"))
        assertTrue(metrics.contains("Finite=true"))
    }

    @Test
    fun identicalMaximumFiniteValuesKeepZeroDeviation() {
        val metrics = BhavaDescriptiveMetricsEngine.metrics(
            raw = listOf(Double.MAX_VALUE, Double.MAX_VALUE, Double.MAX_VALUE),
            edgeCount = 3,
            coreCount = 3
        )

        assertTrue(metrics.any { it.startsWith("Mean=") && !it.contains("Infinity") && !it.contains("NaN") })
        assertTrue(metrics.contains("Variance=0.0000"))
        assertTrue(metrics.contains("SD=0.0000"))
        assertTrue(metrics.contains("Finite=true"))
    }

    @Test
    fun extremeFiniteStatisticsRemainStableAcrossInputOrder() {
        val ascending = BhavaDescriptiveMetricsEngine.metrics(
            raw = listOf(-1.0e308, 1.0e308, 1.0e308),
            edgeCount = 3,
            coreCount = 3
        )
        val reordered = BhavaDescriptiveMetricsEngine.metrics(
            raw = listOf(1.0e308, -1.0e308, 1.0e308),
            edgeCount = 3,
            coreCount = 3
        )

        assertEquals(ascending, reordered)
        assertTrue(ascending.contains("Finite=true"))
        assertTrue(ascending.contains("Variance=Overflow"))
    }

    @Test
    fun zeroAndSubnormalFiniteInputsRemainAccepted() {
        val metrics = BhavaDescriptiveMetricsEngine.metrics(
            raw = listOf(0.0, Double.MIN_VALUE, Double.MIN_VALUE * 2.0),
            edgeCount = 3,
            coreCount = 3
        )

        assertTrue(metrics.contains("Finite=true"))
        assertTrue(metrics.contains("Count=3"))
        assertTrue(metrics.any { it.startsWith("Mean=") && !it.contains("NaN") && !it.contains("Infinity") })
    }

    @Test
    fun verySmallFiniteValuesAreNotTreatedAsNonFinite() {
        val tiny = 1.0e-200
        val metrics = BhavaDescriptiveMetricsEngine.metrics(
            raw = listOf(tiny, tiny * 2, tiny * 3),
            edgeCount = 3,
            coreCount = 3
        )

        assertTrue(metrics.contains("Finite=true"))
        assertTrue(metrics.any { it.startsWith("Mean=") && !it.contains("NaN") && !it.contains("Infinity") })
    }

    @Test
    fun largeFiniteValuesDoNotOverflowMeanOrVarianceUnnecessarily() {
        val metrics = BhavaDescriptiveMetricsEngine.metrics(
            raw = listOf(1.0e150, 1.0e150, 1.0e150),
            edgeCount = 3,
            coreCount = 3
        )

        assertTrue(metrics.contains("Mean=1.0000e+150") || metrics.any { it.startsWith("Mean=") && !it.contains("Infinity") })
        assertTrue(metrics.contains("Variance=0.0000"))
        assertTrue(metrics.contains("SD=0.0000"))
        assertTrue(metrics.contains("Finite=true"))
    }

    @Test
    fun calculatesQuartilesForOddSizedDataset() {
        val metrics = BhavaDescriptiveMetricsEngine.metrics(
            raw = listOf(1.0, 3.0, 5.0, 7.0, 9.0),
            edgeCount = 5,
            coreCount = 5
        )

        assertTrue(metrics.contains("Median=5.0000"))
        assertTrue(metrics.contains("Q1=3.0000"))
        assertTrue(metrics.contains("Q3=7.0000"))
        assertTrue(metrics.contains("IQR=4.0000"))
    }

    @Test
    fun metricsAreIndependentOfInputOrder() {
        val ascending = BhavaDescriptiveMetricsEngine.metrics(
            raw = listOf(-3.0, 1.0, 4.0, 8.0, 10.0),
            edgeCount = 5,
            coreCount = 5
        )
        val shuffled = BhavaDescriptiveMetricsEngine.metrics(
            raw = listOf(8.0, -3.0, 10.0, 1.0, 4.0),
            edgeCount = 5,
            coreCount = 5
        )

        assertEquals(ascending, shuffled)
    }

    @Test
    fun singleObservationHasZeroVarianceAndStandardDeviation() {
        val metrics = BhavaDescriptiveMetricsEngine.metrics(
            raw = listOf(4.0),
            edgeCount = 1,
            coreCount = 1
        )

        assertTrue(metrics.contains("Mean=4.0000"))
        assertTrue(metrics.contains("Median=4.0000"))
        assertTrue(metrics.contains("Variance=0.0000"))
        assertTrue(metrics.contains("SD=0.0000"))
        assertTrue(metrics.contains("Q1=4.0000"))
        assertTrue(metrics.contains("Q3=4.0000"))
        assertTrue(metrics.contains("IQR=0.0000"))
    }

    @Test
    fun repeatedObservationsHaveZeroVarianceAndStableQuartiles() {
        val metrics = BhavaDescriptiveMetricsEngine.metrics(
            raw = listOf(2.0, 2.0, 2.0, 2.0),
            edgeCount = 4,
            coreCount = 4
        )

        assertTrue(metrics.contains("Mean=2.0000"))
        assertTrue(metrics.contains("Median=2.0000"))
        assertTrue(metrics.contains("Variance=0.0000"))
        assertTrue(metrics.contains("SD=0.0000"))
        assertTrue(metrics.contains("Q1=2.0000"))
        assertTrue(metrics.contains("Q3=2.0000"))
        assertTrue(metrics.contains("IQR=0.0000"))
    }

    @Test
    fun rejectsNaNAndInfiniteObservations() {
        listOf(
            listOf(1.0, Double.NaN, 3.0),
            listOf(1.0, Double.POSITIVE_INFINITY),
            listOf(Double.NEGATIVE_INFINITY, 2.0)
        ).forEach { values ->
            try {
                BhavaDescriptiveMetricsEngine.metrics(values, edgeCount = values.size, coreCount = 0)
                throw AssertionError("Expected non-finite values to be rejected")
            } catch (expected: IllegalArgumentException) {
                assertTrue(expected.message!!.contains("NaN and Infinity"))
            }
        }
    }

    @Test
    fun calculatesSampleVarianceAndStandardDeviation() {
        val metrics = BhavaDescriptiveMetricsEngine.metrics(
            raw = listOf(1.0, 3.0, 5.0),
            edgeCount = 3,
            coreCount = 3
        )

        assertTrue(metrics.contains("Variance=4.0000"))
        assertTrue(metrics.contains("SD=2.0000"))
    }

    @Test
    fun reportsUniqueDuplicateAndSignCounts() {
        val metrics = BhavaDescriptiveMetricsEngine.metrics(
            raw = listOf(-2.0, 0.0, 2.0, 2.0),
            edgeCount = 4,
            coreCount = 3
        )

        assertTrue(metrics.contains("Unique=3"))
        assertTrue(metrics.contains("Duplicate count=1"))
        assertTrue(metrics.contains("Zero count=1"))
        assertTrue(metrics.contains("Positive=2"))
        assertTrue(metrics.contains("Negative=1"))
    }


    @Test
    fun standardDeviationReportsOverflowInsteadOfInfinityForUnrepresentableResult() {
        val metrics = BhavaDescriptiveMetricsEngine.metrics(
            raw = listOf(-Double.MAX_VALUE, Double.MAX_VALUE),
            edgeCount = 2,
            coreCount = 2
        )

        assertTrue(metrics.contains("Mean=0.0000"))
        assertTrue(metrics.contains("SD=Overflow"))
        assertTrue(metrics.contains("Variance=Overflow"))
        assertTrue(metrics.contains("Finite=true"))
        assertTrue(metrics.none { it.contains("Infinity") || it.contains("NaN") })
    }


    @Test
    fun numericLabelsAlwaysUseDotDecimalRegardlessOfDefaultLocale() {
        val previousLocale = java.util.Locale.getDefault()
        try {
            java.util.Locale.setDefault(java.util.Locale.GERMANY)
            val metrics = BhavaDescriptiveMetricsEngine.metrics(
                raw = listOf(1.25, 2.5, 3.75),
                edgeCount = 3,
                coreCount = 3
            )

            assertTrue(metrics.contains("Mean=2.5000"))
            assertTrue(metrics.contains("Median=2.5000"))
            assertTrue(metrics.contains("SD=1.2500"))
            assertTrue(metrics.none { it.contains("2,5000") || it.contains("1,2500") })
        } finally {
            java.util.Locale.setDefault(previousLocale)
        }
    }

    @Test
    fun rejectsEmptyInputInsteadOfReturningMisleadingStatistics() {
        try {
            BhavaDescriptiveMetricsEngine.metrics(emptyList(), edgeCount = 0, coreCount = 0)
            throw AssertionError("Expected empty input to be rejected")
        } catch (expected: IllegalArgumentException) {
            assertEquals("At least one finite observation is required; NaN and Infinity are not supported", expected.message)
        }
    }
}
