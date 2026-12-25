package com.tamilnature.ephemeratest

import java.util.Locale

object BhavaShellBalanceIndexEngine {
    fun appendStep90Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 90 - SHELL GAP TREND STABILITY PROFILE\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps.isEmpty()) {
            result.append("No cross-shell links available for Step 90 stability analysis.\n")
            result.append("\nStatistics are descriptive only, not causal or predictive.\n")
            return
        }
        val observedFreq = gaps.groupingBy { it }.eachCount().toSortedMap()
        val freq = if (observedFreq.isEmpty()) sortedMapOf<Int, Int>() else
            (observedFreq.keys.first()..observedFreq.keys.last()).associateWith { observedFreq[it] ?: 0 }.toSortedMap()
        val adjacentChanges = freq.keys.toList().zipWithNext()
            .filter { (a, b) -> b == a + 1 }
            .map { (a, b) -> freq[b]!! - freq[a]!! }
        if (adjacentChanges.isEmpty()) {
            result.append("Trend stability | Insufficient consecutive gap categories\n")
            result.append("\nStatistics are descriptive only, not causal or predictive.\n")
            return
        }
        val mean = adjacentChanges.average()
        val variance = adjacentChanges.map { (it - mean) * (it - mean) }.average()
        val sd = kotlin.math.sqrt(variance)
        val signChanges = adjacentChanges.zipWithNext().count { (a, b) ->
            (a > 0 && b < 0) || (a < 0 && b > 0)
        }
        val positive = adjacentChanges.count { it > 0 }
        val negative = adjacentChanges.count { it < 0 }
        val zero = adjacentChanges.count { it == 0 }
        result.append("Adjacent frequency changes | ${adjacentChanges.joinToString(", ")}\n")
        result.append("Mean change | ${String.format(Locale.US, "%.5f", mean)}\n")
        result.append("Change variance | ${String.format(Locale.US, "%.5f", variance)}\n")
        result.append("Change standard deviation | ${String.format(Locale.US, "%.5f", sd)}\n")
        result.append("Positive changes | $positive\n")
        result.append("Negative changes | $negative\n")
        result.append("Zero changes | $zero\n")
        result.append("Direction reversals between changes | $signChanges\n")
        val stability = if (sd == 0.0) "No variation in observed adjacent changes"
            else "Observed adjacent changes vary (SD=${String.format(Locale.US, "%.5f", sd)})"
        result.append("Descriptive stability summary | $stability\n")
        result.append("\nThis profile is descriptive and does not imply causation or prediction.\n")
    }
}
