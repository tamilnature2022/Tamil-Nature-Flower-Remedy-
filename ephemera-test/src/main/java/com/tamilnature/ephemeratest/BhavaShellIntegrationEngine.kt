package com.tamilnature.ephemeratest

import java.util.Locale

object BhavaShellIntegrationEngine {
    fun appendStep86Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 86 - SHELL GAP FREQUENCY RANK & RELATIVE DEVIATION PROFILE\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps.isEmpty()) {
            result.append("No cross-shell links available for gap ranking.\n")
            result.append("\nStatistics are descriptive only, not causal or predictive.\n")
            return
        }
        val freq = gaps.groupingBy { it }.eachCount().toSortedMap()
        val mean = freq.values.map { it.toDouble() }.average()
        result.append("Gap | Count | Rank | Deviation from mean frequency | Relative deviation (%)\n")
        val ranked = freq.entries.sortedWith(compareByDescending<Map.Entry<Int, Int>> { it.value }.thenBy { it.key })
        ranked.forEachIndexed { index, entry ->
            val deviation = entry.value.toDouble() - mean
            val relative = if (mean != 0.0) deviation / mean * 100.0 else 0.0
            result.append("${entry.key} | ${entry.value} | ${index + 1} | ${String.format(Locale.US, "%.5f", deviation)} | ${String.format(Locale.US, "%.5f", relative)}\n")
        }
        result.append("Mean gap-category frequency | ${String.format(Locale.US, "%.5f", mean)}\n")
        result.append("\nThis ranking compares observed gap-category frequencies; it is descriptive, not causal or predictive.\n")
    }
}
