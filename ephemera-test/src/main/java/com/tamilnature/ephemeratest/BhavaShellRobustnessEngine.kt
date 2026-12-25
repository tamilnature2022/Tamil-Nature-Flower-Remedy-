package com.tamilnature.ephemeratest

import java.util.Locale

object BhavaShellRobustnessEngine {
    fun appendStep81Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 81 - SHELL GAP QUARTILE AND ROBUST SPREAD PROFILE\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb).toDouble() else null
        }.sorted()
        if (gaps.isEmpty()) {
            result.append("No cross-shell links available for quartile analysis.\n")
            result.append("\nStatistics are descriptive only, not causal or predictive.\n")
            return
        }
        fun percentile(p: Double): Double {
            val index = (p * (gaps.size - 1)).coerceIn(0.0, (gaps.size - 1).toDouble())
            val lower = index.toInt()
            val upper = kotlin.math.ceil(index).toInt()
            val fraction = index - lower
            return gaps[lower] * (1.0 - fraction) + gaps[upper] * fraction
        }
        val q1 = percentile(0.25)
        val median = percentile(0.50)
        val q3 = percentile(0.75)
        val iqr = q3 - q1
        val lowerFence = q1 - 1.5 * iqr
        val upperFence = q3 + 1.5 * iqr
        val outliers = gaps.filter { it < lowerFence || it > upperFence }
        result.append("Observed cross-shell links | ${gaps.size}\n")
        result.append("First quartile (Q1) | ${String.format(Locale.US, "%.5f", q1)}\n")
        result.append("Median (Q2) | ${String.format(Locale.US, "%.5f", median)}\n")
        result.append("Third quartile (Q3) | ${String.format(Locale.US, "%.5f", q3)}\n")
        result.append("Interquartile range (IQR) | ${String.format(Locale.US, "%.5f", iqr)}\n")
        result.append("Lower Tukey fence | ${String.format(Locale.US, "%.5f", lowerFence)}\n")
        result.append("Upper Tukey fence | ${String.format(Locale.US, "%.5f", upperFence)}\n")
        result.append("Values outside fences (potential outliers) | ${outliers.size}\n")
        result.append("\nQuartiles and fences summarize the observed gap distribution; potential outliers are not errors or causal indicators.\n")
    }
}
