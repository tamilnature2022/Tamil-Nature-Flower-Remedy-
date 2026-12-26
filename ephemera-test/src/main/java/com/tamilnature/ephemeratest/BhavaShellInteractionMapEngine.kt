package com.tamilnature.ephemeratest

import java.util.Locale

object BhavaShellInteractionMapEngine {
    fun appendStep91Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 91 - SHELL GAP TREND ACCELERATION PROFILE\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps.isEmpty()) {
            result.append("No cross-shell links available for Step 91 analysis.\n")
            result.append("\nStatistics are descriptive only, not causal or predictive.\n")
            return
        }
        val observedFreq = gaps.groupingBy { it }.eachCount().toSortedMap()
        val freq = if (observedFreq.isEmpty()) sortedMapOf<Int, Int>() else
            (observedFreq.keys.first()..observedFreq.keys.last()).associateWith { observedFreq[it] ?: 0 }.toSortedMap()
        val changes = freq.keys.toList().zipWithNext()
            .filter { (a, b) -> b == a + 1 }
            .map { (a, b) -> freq[b]!! - freq[a]!! }
        val acceleration = changes.zipWithNext().map { (a, b) -> b - a }
        if (acceleration.isEmpty()) {
            result.append("Insufficient adjacent frequency changes to calculate acceleration.\n")
            result.append("\nStatistics are descriptive only, not causal or predictive.\n")
            return
        }
        val mean = acceleration.average()
        val variance = acceleration.map { (it - mean) * (it - mean) }.average()
        result.append("Frequency changes | ${changes.joinToString(", ")}\n")
        result.append("Second differences (acceleration) | ${acceleration.joinToString(", ")}\n")
        result.append("Mean acceleration | ${String.format(Locale.US, "%.5f", mean)}\n")
        result.append("Acceleration variance | ${String.format(Locale.US, "%.5f", variance)}\n")
        result.append("Positive acceleration | ${acceleration.count { it > 0 }}\n")
        result.append("Negative acceleration | ${acceleration.count { it < 0 }}\n")
        result.append("Zero acceleration | ${acceleration.count { it == 0 }}\n")
        result.append("\nThis profile is descriptive and does not imply causation or prediction.\n")
    }
}
