package com.tamilnature.ephemeratest

import java.util.Locale

object BhavaShellHierarchyEngine {
    fun appendStep83Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 83 - SHELL GAP FREQUENCY CONCENTRATION PROFILE\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps.isEmpty()) {
            result.append("No cross-shell links available for gap-frequency concentration analysis.\n")
            result.append("\nStatistics are descriptive only, not causal or predictive.\n")
            return
        }
        val frequencies = gaps.groupingBy { it }.eachCount().values.map { it.toDouble() }.sortedDescending()
        val total = frequencies.sum()
        val shares = frequencies.map { it / total }
        val hhi = shares.sumOf { it * it }
        val effectiveCategories = if (hhi > 0.0) 1.0 / hhi else 0.0
        val sortedAsc = frequencies.sorted()
        val n = sortedAsc.size
        val gini = if (total > 0.0 && n > 0) {
            val weighted = sortedAsc.mapIndexed { i, v -> (i + 1).toDouble() * v }.sum()
            (2.0 * weighted / (n * total)) - ((n + 1.0) / n)
        } else 0.0
        result.append("Observed cross-shell links | ${gaps.size}\n")
        result.append("Distinct shell-gap values | ${frequencies.size}\n")
        result.append("Largest gap-frequency share | ${String.format(Locale.US, "%.2f", shares.maxOrNull()?.times(100.0) ?: 0.0)}%\n")
        result.append("Gap-frequency HHI | ${String.format(Locale.US, "%.5f", hhi)}\n")
        result.append("Effective distinct-gap count | ${String.format(Locale.US, "%.5f", effectiveCategories)}\n")
        result.append("Gap-frequency Gini coefficient | ${String.format(Locale.US, "%.5f", gini.coerceIn(0.0, 1.0))}\n")
        result.append("\nThese concentration indicators describe the distribution of observed shell-gap categories; they are not inferential or predictive.\n")
    }
}
