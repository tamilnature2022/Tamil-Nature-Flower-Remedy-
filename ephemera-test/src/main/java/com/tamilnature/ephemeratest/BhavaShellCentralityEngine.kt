package com.tamilnature.ephemeratest

import java.util.Locale

object BhavaShellCentralityEngine {
    fun appendStep78Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 78 - SHELL GAP WEIGHTED DISTANCE PROFILE\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        val total = gaps.size
        if (total == 0) {
            result.append("No cross-shell links available for shell-gap distance statistics.\n")
            result.append("\nStatistics are descriptive only, not causal or predictive.\n")
            return
        }
        val sorted = gaps.sorted()
        val mean = sorted.average()
        val median = if (sorted.size % 2 == 1) sorted[sorted.size / 2].toDouble() else (sorted[sorted.size / 2 - 1] + sorted[sorted.size / 2]) / 2.0
        val variance = sorted.map { (it - mean) * (it - mean) }.average()
        val counts = sorted.groupingBy { it }.eachCount().toSortedMap()
        result.append("Shell gap | link count | share | weighted distance contribution\n")
        counts.forEach { (gap, count) ->
            val share = count.toDouble() / total.toDouble()
            result.append("$gap | $count | ${String.format(Locale.US, "%.5f", share)} | ${String.format(Locale.US, "%.5f", gap * share)}\n")
        }
        result.append("\nCross-shell link count | $total\n")
        result.append("Mean shell gap (link-weighted) | ${String.format(Locale.US, "%.5f", mean)}\n")
        result.append("Median shell gap | ${String.format(Locale.US, "%.5f", median)}\n")
        result.append("Shell-gap variance | ${String.format(Locale.US, "%.5f", variance)}\n")
        result.append("Maximum observed shell gap | ${sorted.maxOrNull() ?: 0}\n")
        result.append("\nThese statistics summarize observed shell-level distances in the derived graph and do not imply causal or predictive relationships.\n")
    }
}
