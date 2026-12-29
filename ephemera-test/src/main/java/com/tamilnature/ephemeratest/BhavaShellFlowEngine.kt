package com.tamilnature.ephemeratest

import java.util.Locale

object BhavaShellFlowEngine {
    fun appendStep80Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 80 - SHELL GAP DISPERSION AND SHAPE PROFILE\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb).toDouble() else null
        }
        if (gaps.isEmpty()) {
            result.append("No cross-shell links available for dispersion and shape analysis.\n")
            result.append("\nStatistics are descriptive only, not causal or predictive.\n")
            return
        }
        val mean = gaps.average()
        val variance = gaps.map { (it - mean) * (it - mean) }.average()
        val sd = kotlin.math.sqrt(variance)
        val thirdMoment = gaps.map { (it - mean) * (it - mean) * (it - mean) }.average()
        val fourthMoment = gaps.map { val d = it - mean; d * d * d * d }.average()
        val skewness = if (sd > 0.0) thirdMoment / (sd * sd * sd) else 0.0
        val excessKurtosis = if (variance > 0.0) fourthMoment / (variance * variance) - 3.0 else 0.0
        val sorted = gaps.sorted()
        val range = sorted.last() - sorted.first()
        result.append("Observed cross-shell link count | ${gaps.size}\n")
        result.append("Mean shell gap | ${String.format(Locale.US, "%.5f", mean)}\n")
        result.append("Standard deviation | ${String.format(Locale.US, "%.5f", sd)}\n")
        result.append("Variance | ${String.format(Locale.US, "%.5f", variance)}\n")
        result.append("Gap range (max-min) | ${String.format(Locale.US, "%.5f", range)}\n")
        result.append("Skewness | ${String.format(Locale.US, "%.5f", skewness)}\n")
        result.append("Excess kurtosis | ${String.format(Locale.US, "%.5f", excessKurtosis)}\n")
        result.append("\nThese descriptive distribution-shape measures summarize observed shell gaps only; they do not imply causal or predictive relationships.\n")
    }
}
