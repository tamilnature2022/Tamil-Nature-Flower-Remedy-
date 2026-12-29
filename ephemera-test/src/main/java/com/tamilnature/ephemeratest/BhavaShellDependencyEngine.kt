package com.tamilnature.ephemeratest

import java.util.Locale

object BhavaShellDependencyEngine {
    fun appendStep77Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 77 - SHELL GAP LINK SHARE & ENTROPY PROFILE\n")
        result.append("=============================\n\n")
        val gapCounts = mutableMapOf<Int, Int>()
        step67CrossShellEdges.forEach { (a, b) ->
            val sa = step50CoreNumbers[a] ?: 0
            val sb = step50CoreNumbers[b] ?: 0
            if (sa != sb) {
                val gap = kotlin.math.abs(sa - sb)
                gapCounts[gap] = (gapCounts[gap] ?: 0) + 1
            }
        }
        val total = gapCounts.values.sum()
        result.append("Shell gap | link count | link share | contribution to entropy\n")
        var entropy = 0.0
        gapCounts.toSortedMap().forEach { (gap, count) ->
            val share = if (total > 0) count.toDouble() / total.toDouble() else 0.0
            val contribution = if (share > 0.0) -share * kotlin.math.ln(share) else 0.0
            entropy += contribution
            result.append("$gap | $count | ${String.format(Locale.US, "%.5f", share)} | ${String.format(Locale.US, "%.5f", contribution)}\n")
        }
        val normalized = if (gapCounts.size > 1) entropy / kotlin.math.ln(gapCounts.size.toDouble()) else 0.0
        result.append("\nTotal cross-shell links | $total\n")
        result.append("Shell-gap Shannon entropy | ${String.format(Locale.US, "%.5f", entropy)}\n")
        result.append("Normalized shell-gap entropy | ${String.format(Locale.US, "%.5f", normalized)}\n")
        result.append("\nEntropy describes the distribution of cross-shell links across gap sizes; it is not causal or predictive.\n")
    }
}
