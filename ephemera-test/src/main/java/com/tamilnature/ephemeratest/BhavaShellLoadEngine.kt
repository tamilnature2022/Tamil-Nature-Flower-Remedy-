package com.tamilnature.ephemeratest

import java.util.Locale

object BhavaShellLoadEngine {
    fun appendStep88Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 88 - SHELL GAP FREQUENCY COMPARISON SUMMARY\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps.isEmpty()) {
            result.append("No cross-shell links available for Step 88 summary.\n")
            result.append("\nStatistics are descriptive only, not causal or predictive.\n")
            return
        }
        val freq = gaps.groupingBy { it }.eachCount().toSortedMap()
        val total = gaps.size
        val maxCount = freq.values.maxOrNull() ?: 0
        val minCount = freq.values.minOrNull() ?: 0
        val distinct = freq.size
        val meanCount = freq.values.map { it.toDouble() }.average()
        val dominant = freq.filterValues { it == maxCount }.keys
        val rare = freq.filterValues { it == minCount }.keys
        result.append("Gap | Count | Share (%) | Difference from mean count\n")
        freq.forEach { (gap, count) ->
            val share = count.toDouble() / total * 100.0
            val diff = count.toDouble() - meanCount
            result.append("$gap | $count | ${String.format(Locale.US, "%.5f", share)} | ${String.format(Locale.US, "%.5f", diff)}\n")
        }
        result.append("Observed gap categories | $distinct\n")
        result.append("Mean category frequency | ${String.format(Locale.US, "%.5f", meanCount)}\n")
        result.append("Most frequent gap value(s) | ${dominant.joinToString(", ")} (count $maxCount)\n")
        result.append("Least frequent gap value(s) | ${rare.joinToString(", ")} (count $minCount)\n")
        result.append("\nThis is a descriptive comparison of observed shell-gap frequencies, not causal or predictive.\n")
    }
}
