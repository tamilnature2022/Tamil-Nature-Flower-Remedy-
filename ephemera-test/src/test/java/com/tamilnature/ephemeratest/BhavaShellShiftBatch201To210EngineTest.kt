package com.tamilnature.ephemeratest

import org.junit.Assert.assertEquals
import org.junit.Test

class BhavaShellShiftBatch201To210EngineTest {

    @Test
    fun values201CalculatesSignedDifferencesForValidEdges() {
        val core = mapOf("A" to 10, "B" to 15, "C" to 7)
        val edges = listOf("A" to "B", "A" to "C", "B" to "C")

        val actual = BhavaShellShiftBatch201To210Engine.values201(core, edges)

        assertEquals(listOf(5.0, -3.0, -8.0), actual)
    }

    @Test
    fun values201SkipsEdgesWithMissingEndpoints() {
        val core = mapOf("A" to 10, "B" to 15)
        val edges = listOf("A" to "B", "A" to "C", "X" to "B")

        val actual = BhavaShellShiftBatch201To210Engine.values201(core, edges)

        assertEquals(listOf(5.0), actual)
    }

    @Test
    fun values201ReturnsEmptyListWhenNoEdgeCanBeResolved() {
        val core = mapOf("A" to 10)
        val edges = listOf("A" to "B", "X" to "A")

        val actual = BhavaShellShiftBatch201To210Engine.values201(core, edges)

        assertEquals(emptyList<Double>(), actual)
    }

    @Test
    fun values201PreservesZeroDifference() {
        val core = mapOf("A" to 12, "B" to 12)
        val edges = listOf("A" to "B")

        val actual = BhavaShellShiftBatch201To210Engine.values201(core, edges)

        assertEquals(listOf(0.0), actual)
    }
}
