package com.tamilnature.ephemeratest

import java.util.Locale

object BhavaShellReachabilityEngine {
    fun appendStep79Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 79 - SHELL GAP CUMULATIVE DISTRIBUTION PROFILE\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }.sorted()
        if (gaps.isEmpty()) {
            result.append("No cross-shell links available for cumulative gap distribution.\n")
            result.append("\nStatistics are descriptive only, not causal or predictive.\n")
            return
        }
        val total = gaps.size
        val counts = gaps.groupingBy { it }.eachCount().toSortedMap()
        result.append("Shell gap | count | share | cumulative count | cumulative share\n")
        var cumulative = 0
        counts.forEach { (gap, count) ->
            cumulative += count
            val share = count.toDouble() / total.toDouble()
            val cumulativeShare = cumulative.toDouble() / total.toDouble()
            result.append("$gap | $count | ${String.format(Locale.US, "%.5f", share)} | $cumulative | ${String.format(Locale.US, "%.5f", cumulativeShare)}\n")
        }
        fun percentile(p: Double): Int = gaps[(kotlin.math.ceil(p * total).toInt().coerceAtLeast(1) - 1).coerceAtMost(total - 1)]
        result.append("\nCross-shell link count | $total\n")
        result.append("Gap median | ${percentile(0.50)}\n")
        result.append("Gap 75th percentile | ${percentile(0.75)}\n")
        result.append("Gap 90th percentile | ${percentile(0.90)}\n")
        result.append("Gap 95th percentile | ${percentile(0.95)}\n")
        result.append("\nCumulative distribution summarizes observed shell-gap distances and is descriptive, not causal or predictive.\n")
    }
}
