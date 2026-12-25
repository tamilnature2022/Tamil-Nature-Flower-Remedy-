package com.tamilnature.ephemeratest

import java.util.Locale

object BhavaShellSynchronizationEngine {
    fun appendStep85Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 85 - SHELL GAP COMPARATIVE FREQUENCY PROFILE\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps.isEmpty()) {
            result.append("No cross-shell links available for comparative frequency analysis.\n")
            result.append("\nStatistics are descriptive only, not causal or predictive.\n")
            return
        }
        val freq = gaps.groupingBy { it }.eachCount().toSortedMap()
        val total = gaps.size.toDouble()
        val meanFrequency = freq.values.map { it.toDouble() }.average()
        result.append("Total cross-shell links | ${gaps.size}\n")
        result.append("Gap category | Link count | Share (%) | Ratio to mean category frequency\n")
        freq.forEach { (gap, count) ->
            val share = count / total * 100.0
            val ratio = if (meanFrequency > 0.0) count / meanFrequency else 0.0
            result.append("Gap $gap | $count | ${String.format(Locale.US, "%.5f", share)} | ${String.format(Locale.US, "%.5f", ratio)}\n")
        }
        result.append("Mean category frequency | ${String.format(Locale.US, "%.5f", meanFrequency)}\n")
        result.append("\nComparisons describe observed gap frequencies only; they are not causal or predictive.\n")
    }
}
