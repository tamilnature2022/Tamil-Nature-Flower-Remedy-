package com.tamilnature.ephemeratest

import java.util.Locale

object BhavaShellDistributionEngine {
    fun appendStep72Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 72 - SHELL INTERACTION DISTRIBUTION & BALANCE ANALYSIS\n")
        result.append("=============================\n\n")
        val shellSizes = step50CoreNumbers.values.groupingBy { it }.eachCount().toSortedMap()
        val pairCounts = mutableMapOf<Pair<Int, Int>, Int>()
        step67CrossShellEdges.forEach { (a, b) ->
            val sa = step50CoreNumbers[a] ?: 0
            val sb = step50CoreNumbers[b] ?: 0
            if (sa != sb) {
                val pair = if (sa < sb) sa to sb else sb to sa
                pairCounts[pair] = (pairCounts[pair] ?: 0) + 1
            }
        }
        val total = pairCounts.values.sum()
        result.append("Cross-shell interaction distribution (shell pair | links | percentage):\n")
        pairCounts.entries.sortedByDescending { it.value }.forEach { (pair, count) ->
            val pct = if (total > 0) count.toDouble() / total * 100.0 else 0.0
            result.append("${pair.first}-${pair.second} | $count | ${String.format(Locale.US, "%.2f", pct)}%\n")
        }
        val shares = pairCounts.values.map { if (total > 0) it.toDouble() / total else 0.0 }
        val hhi = shares.sumOf { it * it }
        val entropy = if (shares.size > 1) -shares.filter { it > 0 }.sumOf { it * kotlin.math.ln(it) } else 0.0
        val maxEntropy = if (shares.size > 1) kotlin.math.ln(shares.size.toDouble()) else 0.0
        val normalizedEntropy = if (maxEntropy > 0) entropy / maxEntropy else 0.0
        result.append("\nDistribution metrics:\n")
        result.append("Total cross-shell links | $total\n")
        result.append("Pair concentration (HHI) | ${String.format(Locale.US, "%.4f", hhi)}\n")
        result.append("Normalized distribution entropy | ${String.format(Locale.US, "%.4f", normalizedEntropy)}\n")
        result.append("\nShell-pair opportunity-normalized balance (pair | observed | possible | rate):\n")
        pairCounts.entries.sortedWith(compareBy<Map.Entry<Pair<Int, Int>, Int>> { it.key.first }.thenBy { it.key.second }).forEach { (pair, count) ->
            val possible = (shellSizes[pair.first] ?: 0) * (shellSizes[pair.second] ?: 0)
            val rate = if (possible > 0) count.toDouble() / possible else 0.0
            result.append("${pair.first}-${pair.second} | $count | $possible | ${String.format(Locale.US, "%.4f", rate)}\n")
        }
        result.append("\nInterpretation: higher entropy indicates links distributed across more shell-pairs; HHI reflects concentration. These are descriptive network statistics, not causal measures.\n")
    }
}
