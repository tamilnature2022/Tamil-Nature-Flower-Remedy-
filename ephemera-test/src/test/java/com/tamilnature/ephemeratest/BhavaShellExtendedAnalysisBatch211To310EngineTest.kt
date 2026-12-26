package com.tamilnature.ephemeratest

import org.junit.Assert.assertTrue
import org.junit.Test

class BhavaShellExtendedAnalysisBatch211To310EngineTest {

    @Test
    fun evenSizedDatasetUsesAverageOfTwoMiddleValuesForMedian() {
        val core = mapOf("A" to 0, "B" to 1, "C" to 4, "D" to 10)
        val edges = listOf("A" to "B", "A" to "C", "B" to "D", "C" to "D")
        val report = StringBuilder()

        BhavaShellExtendedAnalysisBatch211To310Engine.appendSteps211To310(report, core, edges)

        assertTrue(report.toString().contains("Median=5.000"))
    }

    @Test
    fun emptyDatasetReturnsNoValidObservationMessage() {
        val report = StringBuilder()

        BhavaShellExtendedAnalysisBatch211To310Engine.appendSteps211To310(
            report,
            emptyMap(),
            emptyList()
        )

        assertTrue(report.toString().contains("No valid shift observations"))
    }
}
