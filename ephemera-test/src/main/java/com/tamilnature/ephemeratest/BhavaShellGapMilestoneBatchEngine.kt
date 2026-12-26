package com.tamilnature.ephemeratest

import java.util.Locale

object BhavaShellGapMilestoneBatchEngine {
    fun appendStep92Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 92 - SHELL GAP TREND JERK PROFILE\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps.isEmpty()) {
            result.append("No cross-shell links available for Step 92 analysis.\n")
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
        val jerk = acceleration.zipWithNext().map { (a, b) -> b - a }
        if (jerk.isEmpty()) {
            result.append("Insufficient consecutive acceleration values to calculate third differences.\n")
            result.append("\nStatistics are descriptive only, not causal or predictive.\n")
            return
        }
        val mean = jerk.average()
        val variance = jerk.map { (it - mean) * (it - mean) }.average()
        result.append("Third differences (jerk-like profile) | ${jerk.joinToString(", ")}\n")
        result.append("Mean third difference | ${String.format(Locale.US, "%.5f", mean)}\n")
        result.append("Third-difference variance | ${String.format(Locale.US, "%.5f", variance)}\n")
        result.append("Positive values | ${jerk.count { it > 0 }}\n")
        result.append("Negative values | ${jerk.count { it < 0 }}\n")
        result.append("Zero values | ${jerk.count { it == 0 }}\n")
        result.append("\nThis profile is descriptive and does not imply causation or prediction.\n")
    }

    fun appendStep93Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 93 - SHELL GAP FREQUENCY TURNING-POINT PROFILE\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps.isEmpty()) {
            result.append("No cross-shell links available for Step 93 analysis.\n")
            result.append("\nStatistics are descriptive only, not causal or predictive.\n")
            return
        }
        val observedFreq = gaps.groupingBy { it }.eachCount().toSortedMap()
        val freq = if (observedFreq.isEmpty()) sortedMapOf<Int, Int>() else
            (observedFreq.keys.first()..observedFreq.keys.last()).associateWith { observedFreq[it] ?: 0 }.toSortedMap()
        val keys = freq.keys.toList()
        val consecutive = keys.zipWithNext().filter { (a, b) -> b == a + 1 }
        val changes = consecutive.map { (a, b) -> freq[b]!! - freq[a]!! }
        val signs = changes.map { if (it > 0) 1 else if (it < 0) -1 else 0 }
        val nonZeroSigns = signs.filter { it != 0 }
        val turningPoints = nonZeroSigns.zipWithNext().count { (a, b) -> a != b }
        result.append("Gap frequency | ${freq.entries.joinToString { "${it.key}:${it.value}" }}\n")
        result.append("Consecutive-gap frequency changes | ${changes.joinToString(", ")}\n")
        result.append("Trend sign changes (turning points) | $turningPoints\n")
        result.append("Increasing transitions | ${changes.count { it > 0 }}\n")
        result.append("Decreasing transitions | ${changes.count { it < 0 }}\n")
        result.append("Flat transitions | ${changes.count { it == 0 }}\n")
        result.append("\nThis profile is descriptive and does not imply causation or prediction.\n")
    }

    fun appendStep94Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 94 - SHELL GAP FREQUENCY LOCAL PEAK AND VALLEY PROFILE\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps.isEmpty()) {
            result.append("No cross-shell links available for Step 94 analysis.\n")
            result.append("\nStatistics are descriptive only, not causal or predictive.\n")
            return
        }
        val observedFreq = gaps.groupingBy { it }.eachCount().toSortedMap()
        val freq = if (observedFreq.isEmpty()) sortedMapOf<Int, Int>() else
            (observedFreq.keys.first()..observedFreq.keys.last()).associateWith { observedFreq[it] ?: 0 }.toSortedMap()
        val keys = freq.keys.toList()
        val peaks = mutableListOf<String>()
        val valleys = mutableListOf<String>()
        for (i in 1 until keys.lastIndex) {
            val prev = freq[keys[i - 1]] ?: 0
            val current = freq[keys[i]] ?: 0
            val next = freq[keys[i + 1]] ?: 0
            if (current > prev && current > next) peaks.add("gap ${keys[i]} (frequency $current)")
            if (current < prev && current < next) valleys.add("gap ${keys[i]} (frequency $current)")
        }
        result.append("Gap frequency | ${freq.entries.joinToString { "${it.key}:${it.value}" }}\n")
        result.append("Local peaks | ${if (peaks.isEmpty()) "None detected" else peaks.joinToString()}\n")
        result.append("Local valleys | ${if (valleys.isEmpty()) "None detected" else valleys.joinToString()}\n")
        result.append("Interior gap positions evaluated | ${maxOf(0, keys.size - 2)}\n")
        result.append("\nThis profile is descriptive and does not imply causation or prediction.\n")
    }

    fun appendStep95Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 95 - SHELL GAP LOCAL PEAK PROMINENCE PROFILE\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps.isEmpty()) {
            result.append("No cross-shell links available for Step 95 analysis.\n")
            result.append("\nStatistics are descriptive only, not causal or predictive.\n")
            return
        }
        val observedFreq = gaps.groupingBy { it }.eachCount().toSortedMap()
        val freq = if (observedFreq.isEmpty()) sortedMapOf<Int, Int>() else
            (observedFreq.keys.first()..observedFreq.keys.last()).associateWith { observedFreq[it] ?: 0 }.toSortedMap()
        val keys = freq.keys.toList()
        val peaks = mutableListOf<String>()
        for (i in 1 until keys.lastIndex) {
            val left = freq[keys[i - 1]] ?: 0
            val current = freq[keys[i]] ?: 0
            val right = freq[keys[i + 1]] ?: 0
            if (current > left && current > right) {
                val prominence = current - maxOf(left, right)
                peaks.add("gap ${keys[i]}: frequency $current, prominence $prominence")
            }
        }
        result.append("Gap frequency | ${freq.entries.joinToString { "${it.key}:${it.value}" }}\n")
        result.append("Local peak prominence | ${if (peaks.isEmpty()) "No interior peaks detected" else peaks.joinToString("; ")}\n")
        result.append("Peak prominence definition | peak frequency minus the larger adjacent frequency\n")
        result.append("\nThis profile is descriptive and does not imply causation or prediction.\n")
    }

    fun appendStep96Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 96 - SHELL GAP LOCAL VALLEY PROMINENCE PROFILE\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps.isEmpty()) {
            result.append("No cross-shell links available for Step 96 analysis.\n")
            result.append("\nStatistics are descriptive only, not causal or predictive.\n")
            return
        }
        val observedFreq = gaps.groupingBy { it }.eachCount().toSortedMap()
        val freq = if (observedFreq.isEmpty()) sortedMapOf<Int, Int>() else
            (observedFreq.keys.first()..observedFreq.keys.last()).associateWith { observedFreq[it] ?: 0 }.toSortedMap()
        val keys = freq.keys.toList()
        val valleys = mutableListOf<String>()
        for (i in 1 until keys.lastIndex) {
            val left = freq[keys[i - 1]] ?: 0
            val current = freq[keys[i]] ?: 0
            val right = freq[keys[i + 1]] ?: 0
            if (current < left && current < right) {
                val prominence = minOf(left, right) - current
                valleys.add("gap ${keys[i]}: frequency $current, prominence $prominence")
            }
        }
        result.append("Gap frequency | ${freq.entries.joinToString { "${it.key}:${it.value}" }}\n")
        result.append("Local valley prominence | ${if (valleys.isEmpty()) "No interior valleys detected" else valleys.joinToString("; ")}\n")
        result.append("Valley prominence definition | the smaller adjacent frequency minus valley frequency\n")
        result.append("\nThis profile is descriptive and does not imply causation or prediction.\n")
    }

    fun appendStep97Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 97 - SHELL GAP PEAK-VALLEY CONTRAST PROFILE\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps.isEmpty()) {
            result.append("No cross-shell links available for Step 97 analysis.\n")
            result.append("\nStatistics are descriptive only, not causal or predictive.\n")
            return
        }
        val observedFreq = gaps.groupingBy { it }.eachCount().toSortedMap()
        val freq = if (observedFreq.isEmpty()) sortedMapOf<Int, Int>() else
            (observedFreq.keys.first()..observedFreq.keys.last()).associateWith { observedFreq[it] ?: 0 }.toSortedMap()
        val keys = freq.keys.toList()
        val peaks = mutableListOf<String>()
        val valleys = mutableListOf<String>()
        for (i in 1 until keys.lastIndex) {
            val left = freq[keys[i - 1]] ?: 0
            val current = freq[keys[i]] ?: 0
            val right = freq[keys[i + 1]] ?: 0
            if (current > left && current > right) {
                peaks.add("gap ${keys[i]}: frequency $current, contrast ${current - maxOf(left, right)}")
            }
            if (current < left && current < right) {
                valleys.add("gap ${keys[i]}: frequency $current, contrast ${minOf(left, right) - current}")
            }
        }
        result.append("Gap frequency | ${freq.entries.joinToString { "${it.key}:${it.value}" }}\n")
        result.append("Peak-valley contrast | peaks: ${if (peaks.isEmpty()) "none detected" else peaks.joinToString("; ")}\n")
        result.append("Peak-valley contrast | valleys: ${if (valleys.isEmpty()) "none detected" else valleys.joinToString("; ")}\n")
        result.append("Contrast compares an interior point with its two adjacent observed gap values.\n")
        result.append("\nThis profile is descriptive and does not imply causation or prediction.\n")
    }

    fun appendStep98Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 98 - SHELL GAP PEAK-VALLEY SEPARATION PROFILE\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps.isEmpty()) {
            result.append("No cross-shell links available for Step 98 analysis.\n")
            result.append("\nStatistics are descriptive only, not causal or predictive.\n")
            return
        }
        val observedFreq = gaps.groupingBy { it }.eachCount().toSortedMap()
        val freq = if (observedFreq.isEmpty()) sortedMapOf<Int, Int>() else
            (observedFreq.keys.first()..observedFreq.keys.last()).associateWith { observedFreq[it] ?: 0 }.toSortedMap()
        val keys = freq.keys.toList()
        val peaks = mutableListOf<Int>()
        val valleys = mutableListOf<Int>()
        for (i in 1 until keys.lastIndex) {
            val left = freq[keys[i - 1]] ?: 0
            val current = freq[keys[i]] ?: 0
            val right = freq[keys[i + 1]] ?: 0
            if (current > left && current > right) peaks.add(keys[i])
            if (current < left && current < right) valleys.add(keys[i])
        }
        val peakPairs = peaks.flatMapIndexed { i, p -> peaks.drop(i + 1).map { q -> kotlin.math.abs(q - p) } }
        val valleyPairs = valleys.flatMapIndexed { i, p -> valleys.drop(i + 1).map { q -> kotlin.math.abs(q - p) } }
        val peakValleyPairs = peaks.flatMap { p -> valleys.map { v -> kotlin.math.abs(p - v) } }
        fun describe(name: String, values: List<Int>) {
            if (values.isEmpty()) {
                result.append("$name | no pairs available\n")
            } else {
                val sorted = values.sorted()
                val mean = sorted.average()
                result.append("$name | count ${sorted.size}, mean separation %.2f, min %d, max %d\n".format(mean, sorted.first(), sorted.last()))
            }
        }
        result.append("Gap frequency | ${freq.entries.joinToString { "${it.key}:${it.value}" }}\n")
        result.append("Detected peak gaps | ${if (peaks.isEmpty()) "none" else peaks.joinToString()}\n")
        result.append("Detected valley gaps | ${if (valleys.isEmpty()) "none" else valleys.joinToString()}\n")
        describe("Peak-to-peak separation", peakPairs)
        describe("Valley-to-valley separation", valleyPairs)
        describe("Peak-valley separation", peakValleyPairs)
        result.append("Separations use absolute differences between detected gap values.\n")
        result.append("\nThis profile is descriptive and does not imply causation or prediction.\n")
    }

    fun appendStep99Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 99 - SHELL GAP PEAK-VALLEY STRUCTURE COMPARISON\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps.isEmpty()) {
            result.append("No cross-shell links available for Step 99 analysis.\n")
            result.append("\nStatistics are descriptive only, not causal or predictive.\n")
            return
        }
        val observedFreq = gaps.groupingBy { it }.eachCount().toSortedMap()
        val freq = if (observedFreq.isEmpty()) sortedMapOf<Int, Int>() else
            (observedFreq.keys.first()..observedFreq.keys.last()).associateWith { observedFreq[it] ?: 0 }.toSortedMap()
        val keys = freq.keys.toList()
        var peaks = 0
        var valleys = 0
        for (i in 1 until keys.lastIndex) {
            val left = freq[keys[i - 1]] ?: 0
            val current = freq[keys[i]] ?: 0
            val right = freq[keys[i + 1]] ?: 0
            if (current > left && current > right) peaks++
            if (current < left && current < right) valleys++
        }
        val total = peaks + valleys
        val ratio = if (valleys > 0) peaks.toDouble() / valleys.toDouble() else null
        result.append("Gap frequency | ${freq.entries.joinToString { "${it.key}:${it.value}" }}\n")
        result.append("Detected local peaks | $peaks\n")
        result.append("Detected local valleys | $valleys\n")
        result.append("Peak-valley count ratio | ${ratio?.let { "%.3f".format(it) } ?: "undefined (no valleys detected"}\n")
        result.append("Combined detected extrema | $total\n")
        result.append("Interior observed gap values examined | ${maxOf(0, keys.size - 2)}\n")
        result.append("Peak/valley counts use strict comparisons against adjacent observed gap values.\n")
        result.append("\nThis profile is descriptive and does not imply causation or prediction.\n")
    }

    fun appendStep100MilestoneAnalysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 100 - SHELL GAP ANALYSIS MILESTONE SUMMARY\n")
        result.append("=============================\n\n")

        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }

        if (gaps.isEmpty()) {
            result.append("No cross-shell links available for Step 100 summary.\n")
            result.append("Summary metrics cannot be calculated for an empty gap dataset.\n")
            result.append("\nStatistics are descriptive only, not causal or predictive.\n")
            return
        }

        val observedFreq = gaps.groupingBy { it }.eachCount().toSortedMap()
        val freq = if (observedFreq.isEmpty()) sortedMapOf<Int, Int>() else
            (observedFreq.keys.first()..observedFreq.keys.last()).associateWith { observedFreq[it] ?: 0 }.toSortedMap()
        val sorted = gaps.sorted()
        val total = gaps.size
        val mean = gaps.average()
        val median = if (sorted.size % 2 == 1) sorted[sorted.size / 2].toDouble()
            else (sorted[sorted.size / 2 - 1] + sorted[sorted.size / 2]) / 2.0
        val variance = gaps.map { (it - mean) * (it - mean) }.average()
        val sd = kotlin.math.sqrt(variance)
        val cumulative = freq.entries.fold(0) { acc, entry -> acc + entry.value }
        val shares = freq.mapValues { it.value.toDouble() / total.toDouble() }
        val entropy = -shares.values.filter { it > 0.0 }.sumOf { it * kotlin.math.ln(it) }
        val normalizedEntropy = if (freq.size > 1) entropy / kotlin.math.ln(freq.size.toDouble()) else 0.0
        val peakGaps = freq.keys.filterIndexed { index, gap ->
            index > 0 && index < freq.size - 1 &&
                freq[gap]!! > freq[freq.keys.elementAt(index - 1)]!! &&
                freq[gap]!! > freq[freq.keys.elementAt(index + 1)]!!
        }
        val valleyGaps = freq.keys.filterIndexed { index, gap ->
            index > 0 && index < freq.size - 1 &&
                freq[gap]!! < freq[freq.keys.elementAt(index - 1)]!! &&
                freq[gap]!! < freq[freq.keys.elementAt(index + 1)]!!
        }

        result.append("Total cross-shell links represented | $total\n")
        result.append("Observed shell-gap categories | ${freq.size}\n")
        result.append("Minimum gap | ${sorted.first()}\n")
        result.append("Maximum gap | ${sorted.last()}\n")
        result.append("Mean gap | %.3f\n".format(mean))
        result.append("Median gap | %.3f\n".format(median))
        result.append("Variance | %.3f\n".format(variance))
        result.append("Standard deviation | %.3f\n".format(sd))
        result.append("Gap frequency | ${freq.entries.joinToString { "${it.key}:${it.value}" }}\n")
        result.append("Gap share (%) | ${freq.entries.joinToString { "${it.key}:%.2f".format(shares[it.key]!! * 100.0) }}\n")
        result.append("Cumulative count (ordered gap categories) | $cumulative\n")
        result.append("Shannon entropy | %.4f\n".format(entropy))
        result.append("Normalized entropy | %.4f\n".format(normalizedEntropy))
        result.append("Detected local peaks | ${if (peakGaps.isEmpty()) "none" else peakGaps.joinToString()}\n")
        result.append("Detected local valleys | ${if (valleyGaps.isEmpty()) "none" else valleyGaps.joinToString()}\n")
        result.append("Peak and valley detection uses strict comparisons of adjacent observed gap categories.\n")
        result.append("\nThis milestone summary consolidates descriptive metrics and does not imply causation or prediction.\n")
    }

}
