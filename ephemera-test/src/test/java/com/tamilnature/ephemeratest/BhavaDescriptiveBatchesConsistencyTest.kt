package com.tamilnature.ephemeratest

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BhavaDescriptiveBatchesConsistencyTest {

    @Test
    fun allFourBatchesUseIdenticalSharedStatisticsForSameInput() {
        val core = mapOf("A" to 0, "B" to 2, "C" to 5, "D" to 9)
        val edges = listOf("A" to "B", "A" to "C", "A" to "D")
        val reports = listOf(
            StringBuilder().also {
                BhavaShellMegaAnalysisBatch1511To2510Engine.appendSteps1511To2510(it, core, edges)
            }.toString(),
            StringBuilder().also {
                BhavaShellExtendedDescriptiveBatch2511To3510Engine.appendSteps2511To3510(it, core, edges)
            }.toString(),
            StringBuilder().also {
                BhavaShellIntegratedDescriptiveBatch3511To4510Engine.appendSteps3511To4510(it, core, edges)
            }.toString(),
            StringBuilder().also {
                BhavaShellFinalDescriptiveBatch4511To5000Engine.appendSteps4511To5000(it, core, edges)
            }.toString()
        )

        val expectedMetrics = listOf(
            "Count=3",
            "Mean=5.3333",
            "Median=5.0000",
            "Min=2.0000",
            "Max=9.0000",
            "Range=7.0000",
            "Edge count=3",
            "Core count=4"
        )
        reports.forEachIndexed { index, report ->
            expectedMetrics.forEach { metric ->
                assertTrue("Batch $index missing $metric", report.contains(metric))
            }
        }

        val metricSnapshots = reports.map { report ->
            expectedMetrics.map { metric -> report.contains(metric) }
        }
        assertEquals(metricSnapshots.first(), metricSnapshots[1])
        assertEquals(metricSnapshots.first(), metricSnapshots[2])
        assertEquals(metricSnapshots.first(), metricSnapshots[3])
    }

    @Test
    fun allFourBatchesHandleEmptyInputWithoutThrowing() {
        val calls = listOf<() -> String>(
            { StringBuilder().also { BhavaShellMegaAnalysisBatch1511To2510Engine.appendSteps1511To2510(it, emptyMap(), emptyList()) }.toString() },
            { StringBuilder().also { BhavaShellExtendedDescriptiveBatch2511To3510Engine.appendSteps2511To3510(it, emptyMap(), emptyList()) }.toString() },
            { StringBuilder().also { BhavaShellIntegratedDescriptiveBatch3511To4510Engine.appendSteps3511To4510(it, emptyMap(), emptyList()) }.toString() },
            { StringBuilder().also { BhavaShellFinalDescriptiveBatch4511To5000Engine.appendSteps4511To5000(it, emptyMap(), emptyList()) }.toString() }
        )

        calls.forEachIndexed { index, call ->
            val output = call()
            assertTrue("Batch $index should return a no-data message", output.contains("No finite numeric values available"))
        }
    }
}
