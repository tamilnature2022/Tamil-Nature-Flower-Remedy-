package com.tamilnature.ephemeratest

import java.util.Locale

object BhavaShellCouplingEngine {
    fun appendStep75Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 75 - CROSS-SHELL EDGE DENSITY & OCCUPANCY PROFILE\n")
        result.append("=============================\n\n")
        val shellNodes = step50CoreNumbers.keys.groupBy { step50CoreNumbers[it] ?: 0 }.toSortedMap()
        val pairCounts = mutableMapOf<Pair<Int, Int>, Int>()
        step67CrossShellEdges.forEach { (a, b) ->
            val sa = step50CoreNumbers[a] ?: 0
            val sb = step50CoreNumbers[b] ?: 0
            if (sa != sb) {
                val pair = if (sa < sb) Pair(sa, sb) else Pair(sb, sa)
                pairCounts[pair] = (pairCounts[pair] ?: 0) + 1
            }
        }
        result.append("Shell pair | nodes in shell A | nodes in shell B | observed cross-shell links | possible pairs | density\n")
        pairCounts.entries.sortedWith(Comparator { a, b ->
            val firstCompare = a.key.first.compareTo(b.key.first)
            if (firstCompare != 0) firstCompare else a.key.second.compareTo(b.key.second)
        }).forEach { (pair, count) ->
            val nA = shellNodes[pair.first]?.size ?: 0
            val nB = shellNodes[pair.second]?.size ?: 0
            val possible = nA.toLong() * nB.toLong()
            val density = if (possible > 0L) count.toDouble() / possible.toDouble() else 0.0
            result.append("${pair.first}-${pair.second} | $nA | $nB | $count | $possible | ${String.format(Locale.US, "%.5f", density)}\n")
        }
        val densities = pairCounts.map { (pair, count) ->
            val possible = (shellNodes[pair.first]?.size ?: 0).toLong() * (shellNodes[pair.second]?.size ?: 0).toLong()
            if (possible > 0L) count.toDouble() / possible.toDouble() else 0.0
        }
        result.append("\nObserved shell-pair combinations | ${pairCounts.size}\n")
        result.append("Mean density among observed shell pairs | ${String.format(Locale.US, "%.5f", if (densities.isNotEmpty()) densities.average() else 0.0)}\n")
        result.append("\nDensity is a structural occupancy measure for the derived graph and is descriptive, not causal or predictive.\n")
    }
}
