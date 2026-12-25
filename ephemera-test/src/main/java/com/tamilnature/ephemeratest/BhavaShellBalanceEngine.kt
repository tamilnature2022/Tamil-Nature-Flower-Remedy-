package com.tamilnature.ephemeratest

import java.util.Locale

object BhavaShellBalanceEngine {
    fun appendStep74Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 74 - NODE CROSS-SHELL INTERACTION DIVERSITY ANALYSIS\n")
        result.append("=============================\n\n")
        val linksByNode = mutableMapOf<String, MutableMap<Int, Int>>()
        step67CrossShellEdges.forEach { (a, b) ->
            val sa = step50CoreNumbers[a] ?: 0
            val sb = step50CoreNumbers[b] ?: 0
            if (sa != sb) {
                linksByNode.getOrPut(a) { mutableMapOf() }[sb] = (linksByNode[a]?.get(sb) ?: 0) + 1
                linksByNode.getOrPut(b) { mutableMapOf() }[sa] = (linksByNode[b]?.get(sa) ?: 0) + 1
            }
        }
        fun entropy(counts: Collection<Int>): Double {
            val total = counts.sum().toDouble()
            if (total <= 0.0 || counts.size <= 1) return 0.0
            val raw = counts.map { it / total }.sumOf { -it * kotlin.math.ln(it) }
            return raw / kotlin.math.ln(counts.size.toDouble())
        }
        result.append("Node | own shell | total cross-shell links | distinct shells | normalized interaction entropy\n")
        val nodeProfiles = linksByNode.entries.map { (node, shellCounts) ->
            val total = shellCounts.values.sum()
            Triple(node, shellCounts, entropy(shellCounts.values)) to total
        }.sortedWith(compareByDescending<Pair<Triple<String, MutableMap<Int, Int>, Double>, Int>> { it.second }.thenBy { it.first.first })
        nodeProfiles.forEach { (profile, total) ->
            val (node, shellCounts, ent) = profile
            result.append("$node | ${step50CoreNumbers[node] ?: 0} | $total | ${shellCounts.keys.size} | ${String.format(Locale.US, "%.4f", ent)}\n")
        }
        val shellGroups = step50CoreNumbers.keys.groupBy { step50CoreNumbers[it] ?: 0 }.toSortedMap()
        result.append("\nOwn-shell aggregate (shell | active nodes | mean normalized diversity):\n")
        shellGroups.forEach { (shell, nodes) ->
            val active = nodes.mapNotNull { linksByNode[it] }.filter { it.isNotEmpty() }
            val avg = if (active.isNotEmpty()) active.map { entropy(it.values) }.average() else 0.0
            result.append("$shell | ${active.size} | ${String.format(Locale.US, "%.4f", avg)}\n")
        }
        result.append("\nNormalized entropy reflects how evenly a node's cross-shell links are distributed among the shell levels it reaches; it is descriptive, not causal or predictive.\n")
    }
}
