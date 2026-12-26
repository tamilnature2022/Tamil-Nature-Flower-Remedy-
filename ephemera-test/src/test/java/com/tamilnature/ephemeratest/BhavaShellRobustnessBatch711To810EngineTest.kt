package com.tamilnature.ephemeratest

import org.junit.Assert.assertTrue
import org.junit.Test

class BhavaShellRobustnessBatch711To810EngineTest {

    @Test
    fun madUsesAverageOfMiddleDeviationsForEvenSizedInput() {
        val core = mapOf("A" to 0, "B" to 1, "C" to 2, "D" to 4, "E" to 8)
        val edges = listOf("A" to "B", "A" to "C", "A" to "D", "A" to "E")
        val report = StringBuilder()

        BhavaShellRobustnessBatch711To810Engine.appendSteps711To810(report, core, edges)

        assertTrue(report.toString().contains("MAD=1.000"))
    }

    @Test
    fun emptyInputReturnsNoDataMessage() {
        val report = StringBuilder()

        BhavaShellRobustnessBatch711To810Engine.appendSteps711To810(
            report,
            emptyMap(),
            emptyList()
        )

        assertTrue(report.toString().contains("No data available"))
    }
}
