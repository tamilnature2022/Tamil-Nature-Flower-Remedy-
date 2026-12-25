package com.tamilnature.ephemeratest

import java.util.Locale

object BhavaShellIntensityEngine {
    fun appendStep71Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 71 - SHELL INTERACTION INTENSITY & PARTICIPATION ANALYSIS\n")
        result.append("=============================\n\n")
        val shells = step50CoreNumbers.values.toSet().sorted()
        val pairCounts = mutableMapOf<Pair<Int, Int>, Int>()
        step67CrossShellEdges.forEach { (a, b) ->
            val sa = step50CoreNumbers[a] ?: 0
            val sb = step50CoreNumbers[b] ?: 0
            if (sa != sb) {
                val pair = if (sa < sb) sa to sb else sb to sa
                pairCounts[pair] = (pairCounts[pair] ?: 0) + 1
            }
        }
        result.append("Shell-pair interaction intensity (pair | links | possible node pairs | normalized intensity):\n")
        val pairIntensity = pairCounts.entries.map { (pair, count) ->
            val nA = step50CoreNumbers.count { it.value == pair.first }
            val nB = step50CoreNumbers.count { it.value == pair.second }
            val possible = nA * nB
            val intensity = if (possible > 0) count.toDouble() / possible else 0.0
            Triple(pair, count, intensity)
        }.sortedWith(compareByDescending<Triple<Pair<Int, Int>, Int, Double>> { it.third }.thenByDescending { it.second })
        pairIntensity.forEach { (pair, count, intensity) ->
            val possible = (step50CoreNumbers.count { it.value == pair.first }) * (step50CoreNumbers.count { it.value == pair.second })
            result.append("${pair.first}-${pair.second} | $count | $possible | ${String.format(Locale.US, "%.4f", intensity)}\n")
        }
        val totalLinks = pairCounts.values.sum()
        result.append("\nShell participation profile (shell | cross-shell links | share of cross-shell links):\n")
        shells.forEach { shell ->
            val incident = pairCounts.filterKeys { shell == it.first || shell == it.second }.values.sum()
            val share = if (totalLinks > 0) incident.toDouble() / (2.0 * totalLinks) else 0.0
            result.append("$shell | $incident | ${String.format(Locale.US, "%.4f", share)}\n")
        }
        val strongest = pairIntensity.firstOrNull()
        result.append("\nHighest normalized shell-pair intensity | ${strongest?.first ?: "N/A"} | ${strongest?.third?.let { String.format(Locale.US, "%.4f", it) } ?: "N/A"}\n")
        result.append("This analysis describes normalized cross-shell connectivity, not causal influence.\n")
    }
}
