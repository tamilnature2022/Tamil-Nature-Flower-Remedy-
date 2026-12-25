package com.tamilnature.ephemeratest

import java.util.Locale

object BhavaShellAffinityEngine {
    fun appendStep87Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 87 - SHELL GAP COMPARATIVE FREQUENCY RATIO PROFILE\n")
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
        val total = freq.values.sum()
        val mean = freq.values.map { it.toDouble() }.average()
        val highest = freq.maxByOrNull { it.value }
        val lowest = freq.minByOrNull { it.value }
        result.append("Gap | Count | Share (%) | Ratio to mean frequency\n")
        freq.forEach { (gap, count) ->
            val share = count.toDouble() / total * 100.0
            val ratio = if (mean > 0.0) count.toDouble() / mean else 0.0
            result.append("$gap | $count | ${String.format(Locale.US, "%.5f", share)} | ${String.format(Locale.US, "%.5f", ratio)}\n")
        }
        result.append("Mean frequency | ${String.format(Locale.US, "%.5f", mean)}\n")
        if (highest != null) result.append("Highest-frequency gap | ${highest.key} (count ${highest.value})\n")
        if (lowest != null) result.append("Lowest-frequency gap | ${lowest.key} (count ${lowest.value})\n")
        result.append("\nRatios compare observed gap-category frequencies with their mean; descriptive, not causal or predictive.\n")
    }
}
