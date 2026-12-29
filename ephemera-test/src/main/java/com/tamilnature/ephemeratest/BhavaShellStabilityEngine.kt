package com.tamilnature.ephemeratest

import java.util.Locale

object BhavaShellStabilityEngine {
    fun appendStep76Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 76 - SHELL GAP CONNECTIVITY PROFILE\n")
        result.append("=============================\n\n")
        val shellNodes = step50CoreNumbers.keys.groupBy { step50CoreNumbers[it] ?: 0 }.toSortedMap()
        val edgeCounts = mutableMapOf<Int, Int>()
        step67CrossShellEdges.forEach { (a, b) ->
            val sa = step50CoreNumbers[a] ?: 0
            val sb = step50CoreNumbers[b] ?: 0
            if (sa != sb) {
                val gap = kotlin.math.abs(sa - sb)
                edgeCounts[gap] = (edgeCounts[gap] ?: 0) + 1
            }
        }
        val possibleByGap = mutableMapOf<Int, Long>()
        val shellIds = shellNodes.keys.toList()
        for (i in shellIds.indices) {
            for (j in i + 1 until shellIds.size) {
                val gap = kotlin.math.abs(shellIds[i] - shellIds[j])
                val possible = (shellNodes[shellIds[i]]?.size ?: 0).toLong() * (shellNodes[shellIds[j]]?.size ?: 0).toLong()
                possibleByGap[gap] = (possibleByGap[gap] ?: 0L) + possible
            }
        }
        result.append("Shell gap | observed links | possible node pairs | occupancy density | link share\n")
        val totalEdges = edgeCounts.values.sum()
        edgeCounts.keys.union(possibleByGap.keys).sorted().forEach { gap ->
            val count = edgeCounts[gap] ?: 0
            val possible = possibleByGap[gap] ?: 0L
            val density = if (possible > 0L) count.toDouble() / possible.toDouble() else 0.0
            val share = if (totalEdges > 0) count.toDouble() / totalEdges.toDouble() else 0.0
            result.append("$gap | $count | $possible | ${String.format(Locale.US, "%.5f", density)} | ${String.format(Locale.US, "%.5f", share)}\n")
        }
        result.append("\nTotal cross-shell links | $totalEdges\n")
        result.append("\nShell-gap occupancy is a descriptive graph statistic and does not establish causal or predictive relationships.\n")
    }
}
