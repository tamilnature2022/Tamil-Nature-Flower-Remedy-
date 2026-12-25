package com.tamilnature.ephemeratest

import java.util.Locale

object BhavaShellConvergenceEngine {
    fun appendStep84Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 84 - SHELL GAP FREQUENCY BALANCE PROFILE\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps.isEmpty()) {
            result.append("No cross-shell links available for gap-frequency balance analysis.\n")
            result.append("\nStatistics are descriptive only, not causal or predictive.\n")
            return
        }
        val frequencyMap = gaps.groupingBy { it }.eachCount().toSortedMap()
        val counts = frequencyMap.values.map { it.toDouble() }
        val mean = counts.average()
        val variance = if (counts.size > 1) counts.sumOf { (it - mean) * (it - mean) } / counts.size else 0.0
        val sd = kotlin.math.sqrt(variance)
        val cv = if (mean > 0.0) sd / mean else 0.0
        val maxGap = frequencyMap.maxByOrNull { it.value }
        val minGap = frequencyMap.minByOrNull { it.value }
        val total = counts.sum()
        val normalizedBalance = if (counts.size > 1 && total > 0.0) {
            val entropy = counts.map { it / total }.sumOf { share -> if (share > 0.0) -share * kotlin.math.ln(share) else 0.0 }
            entropy / kotlin.math.ln(counts.size.toDouble())
        } else 1.0
        result.append("Observed cross-shell links | ${gaps.size}\n")
        result.append("Distinct gap categories | ${frequencyMap.size}\n")
        result.append("Mean links per gap category | ${String.format(Locale.US, "%.5f", mean)}\n")
        result.append("Frequency standard deviation | ${String.format(Locale.US, "%.5f", sd)}\n")
        result.append("Frequency coefficient of variation | ${String.format(Locale.US, "%.5f", cv)}\n")
        result.append("Normalized gap-frequency balance (0-1) | ${String.format(Locale.US, "%.5f", normalizedBalance)}\n")
        if (maxGap != null) result.append("Most frequent gap | ${maxGap.key} (links: ${maxGap.value})\n")
        if (minGap != null) result.append("Least frequent gap | ${minGap.key} (links: ${minGap.value})\n")
        result.append("\nBalance metrics describe observed category distribution only; they are not causal or predictive.\n")
    }
}
