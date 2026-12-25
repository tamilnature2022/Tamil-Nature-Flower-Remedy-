package com.tamilnature.ephemeratest

import java.util.Locale

object BhavaShellResilienceEngine {
    fun appendStep73Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 73 - NODE SHELL INTERACTION CENTRALITY & PARTICIPATION ANALYSIS\n")
        result.append("=============================\n\n")
        val nodeShellLinks = mutableMapOf<String, MutableMap<Int, Int>>()
        step67CrossShellEdges.forEach { (a, b) ->
            val sa = step50CoreNumbers[a] ?: 0
            val sb = step50CoreNumbers[b] ?: 0
            if (sa != sb) {
                nodeShellLinks.getOrPut(a) { mutableMapOf() }[sb] = (nodeShellLinks[a]?.get(sb) ?: 0) + 1
                nodeShellLinks.getOrPut(b) { mutableMapOf() }[sa] = (nodeShellLinks[b]?.get(sa) ?: 0) + 1
            }
        }
        val totals = nodeShellLinks.mapValues { (_, links) -> links.values.sum() }
        result.append("Node shell-interaction centrality (node | own shell | cross-shell links | shells reached):\n")
        totals.entries.sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key }).forEach { (node, count) ->
            val ownShell = step50CoreNumbers[node] ?: 0
            val reached = nodeShellLinks[node]?.keys?.sorted()?.joinToString(", ") ?: ""
            result.append("$node | $ownShell | $count | $reached\n")
        }
        val maxLinks = totals.values.maxOrNull() ?: 0
        val mean = if (totals.isNotEmpty()) totals.values.average() else 0.0
        val topShare = if (totals.values.sum() > 0) maxLinks.toDouble() / totals.values.sum() else 0.0
        val shellReach = nodeShellLinks.values.map { it.keys.size }
        result.append("\nNode interaction summary metrics:\n")
        result.append("Active boundary nodes | ${totals.size}\n")
        result.append("Mean cross-shell links per active node | ${String.format(Locale.US, "%.3f", mean)}\n")
        result.append("Maximum node interaction count | $maxLinks\n")
        result.append("Top node share of counted node-link incidences | ${String.format(Locale.US, "%.4f", topShare)}\n")
        result.append("Mean distinct shell levels reached | ${String.format(Locale.US, "%.3f", if (shellReach.isNotEmpty()) shellReach.average() else 0.0)}\n")
        result.append("\nInterpretation: these rankings describe cross-shell connectivity participation only and should not be interpreted as causal or predictive evidence.\n")
    }
}
