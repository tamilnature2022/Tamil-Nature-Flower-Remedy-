package com.tamilnature.ephemeratest

import java.util.Locale

object BhavaShellDensityEngine {
    fun appendStep89Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 89 - SHELL GAP FREQUENCY TREND PROFILE\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps.isEmpty()) {
            result.append("No cross-shell links available for Step 89 trend analysis.\n")
            result.append("\nStatistics are descriptive only, not causal or predictive.\n")
            return
        }
        val observedFreq = gaps.groupingBy { it }.eachCount().toSortedMap()
        val freq = if (observedFreq.isEmpty()) sortedMapOf<Int, Int>() else
            (observedFreq.keys.first()..observedFreq.keys.last()).associateWith { observedFreq[it] ?: 0 }.toSortedMap()
        val keys = freq.keys.toList()
        val total = gaps.size
        result.append("Gap | Count | Share (%) | Change from previous observed gap\n")
        var previous: Int? = null
        var previousCount: Int? = null
        freq.forEach { (gap, count) ->
            val share = count.toDouble() / total * 100.0
            val change = if (previous != null && previousCount != null && gap == previous!! + 1) count - previousCount!! else null
            result.append("$gap | $count | ${String.format(Locale.US, "%.5f", share)} | ${change?.toString() ?: "N/A"}\n")
            previous = gap
            previousCount = count
        }
        val adjacentChanges = keys.zipWithNext().filter { (a, b) -> b == a + 1 }.map { (a, b) -> freq[b]!! - freq[a]!! }
        if (adjacentChanges.isNotEmpty()) {
            val rising = adjacentChanges.count { it > 0 }
            val falling = adjacentChanges.count { it < 0 }
            val unchanged = adjacentChanges.count { it == 0 }
            result.append("Adjacent-gap count increases | $rising\n")
            result.append("Adjacent-gap count decreases | $falling\n")
            result.append("Adjacent-gap count unchanged | $unchanged\n")
            result.append("Mean adjacent frequency change | ${String.format(Locale.US, "%.5f", adjacentChanges.average())}\n")
        } else {
            result.append("Adjacent-gap trend | Insufficient consecutive gap categories\n")
        }
        result.append("\nObserved frequency changes are descriptive; they do not imply causation or prediction.\n")
    }
}
