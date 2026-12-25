package com.tamilnature.ephemeratest

import java.util.Locale

object BhavaShellModularityEngine {
    fun appendStep82Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 82 - SHELL GAP OUTLIER DETAIL PROFILE\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb).toDouble() else null
        }.sorted()
        if (gaps.isEmpty()) {
            result.append("No cross-shell links available for outlier detail analysis.\n")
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
        val q3 = percentile(0.75)
        val iqr = q3 - q1
        val lowerFence = q1 - 1.5 * iqr
        val upperFence = q3 + 1.5 * iqr
        val lowerOutliers = gaps.filter { it < lowerFence }
        val upperOutliers = gaps.filter { it > upperFence }
        val inRange = gaps.count { it >= lowerFence && it <= upperFence }
        result.append("Observed cross-shell links | ${gaps.size}\n")
        result.append("Within Tukey fences | $inRange (${String.format(Locale.US, "%.2f", 100.0 * inRange / gaps.size)}%)\n")
        result.append("Below lower fence | ${lowerOutliers.size}\n")
        result.append("Above upper fence | ${upperOutliers.size}\n")
        result.append("Lower fence | ${String.format(Locale.US, "%.5f", lowerFence)}\n")
        result.append("Upper fence | ${String.format(Locale.US, "%.5f", upperFence)}\n")
        result.append("\nOutlier counts describe unusual gap sizes within this dataset; they do not imply significance, error, or causality.\n")
    }
}
