package com.tamilnature.ephemeratest

import java.util.Locale

/**
 * Descriptive Bhava core/shell analysis (Steps 50–69).
 * Its outputs are consumed by the existing Steps 70–148 analysis.
 */
object BhavaCoreShellAnalysisEngine {
    data class Result(
        val coreNumbers: MutableMap<String, Int>,
        val crossShellEdges: MutableList<Pair<String, String>>
    )

    fun appendReport(
        result: StringBuilder,
        step43BlockCutAdjacency: MutableMap<String, MutableSet<String>>
    ): Result {
// STEP 50: K-CORE DECOMPOSITION (STRUCTURAL ONLY)
        result.append("\n=============================\n")
        result.append("STEP 50 - K-CORE DECOMPOSITION\n")
        result.append("=============================\n\n")
        result.append("Identifies nested subgraphs by iterative degree peeling. Structural measures only.\n\n")

        val step50Graph = mutableMapOf<String, MutableSet<String>>()
        for ((step50Node, step50NeighborsRaw) in step43BlockCutAdjacency) {
            step50Graph[step50Node] = step50NeighborsRaw.filter { it in step43BlockCutAdjacency.keys && it != step50Node }.toMutableSet()
        }
        val step50CoreNumbers = mutableMapOf<String, Int>()
        val step50Remaining = step50Graph.keys.toMutableSet()
        var step50Core = 0
        while (step50Remaining.isNotEmpty()) {
            val step50LowDegreeNodes = step50Remaining.filter { node ->
                (step50Graph[node] ?: emptySet()).count { it in step50Remaining } <= step50Core
            }
            if (step50LowDegreeNodes.isNotEmpty()) {
                for (node in step50LowDegreeNodes) {
                    step50CoreNumbers[node] = step50Core
                    step50Remaining.remove(node)
                }
            } else {
                step50Core++
            }
        }
        val step50CoreFrequency = step50CoreNumbers.values.groupingBy { it }.eachCount().toSortedMap()
        val step50MaxCore = step50CoreNumbers.values.maxOrNull() ?: 0
        val step50MaxCoreNodes = step50CoreNumbers.filterValues { it == step50MaxCore }.keys.sorted()
        result.append("NODE CORE NUMBERS\n")
        result.append(if (step50CoreNumbers.isEmpty()) "No nodes\n" else step50CoreNumbers.entries.sortedBy { it.key }.joinToString("\n") { "Node ${it.key}: k-core ${it.value}" } + "\n")
        result.append("\nK-CORE FREQUENCY\n")
        result.append(if (step50CoreFrequency.isEmpty()) "No cores\n" else step50CoreFrequency.entries.joinToString("\n") { "Core ${it.key}: ${it.value} node(s)" } + "\n")
        result.append("\nSTEP 50 SUMMARY\n")
        result.append("Nodes evaluated: ${step50CoreNumbers.size}\n")
        result.append("Maximum core index: $step50MaxCore\n")
        result.append("Maximum-core nodes: ${if (step50MaxCoreNodes.isEmpty()) "None" else step50MaxCoreNodes.joinToString(", ")}\n")
        result.append("Step 50 note: k-core decomposition is a descriptive graph-topology measure only; it does not indicate astrological strength, causation, outcome, or prediction.\n")

        // STEP 51: K-CORE STRUCTURE PROFILE (DESCRIPTIVE)
        result.append("\n=============================\n")
        result.append("STEP 51 - K-CORE STRUCTURE PROFILE\n")
        result.append("=============================\n\n")
        val step51CoreLevels = (1..step50MaxCore).toList()
        result.append("CORE LEVEL PROFILE\n")
        if (step51CoreLevels.isEmpty()) {
            result.append("No positive core levels found\n")
        } else {
            for (step51Level in step51CoreLevels) {
                val step51Nodes = step50CoreNumbers.filterValues { it >= step51Level }.keys
                val step51NodeCount = step51Nodes.size
                var step51EdgeCount = 0L
                for (step51Node in step51Nodes) {
                    step51EdgeCount += (step50Graph[step51Node] ?: mutableSetOf()).count { it in step51Nodes }
                }
                step51EdgeCount /= 2L
                val step51Density = if (step51NodeCount > 1) {
                    2.0 * step51EdgeCount.toDouble() / (step51NodeCount.toDouble() * (step51NodeCount - 1).toDouble())
                } else 0.0
                result.append("k >= $step51Level: nodes=$step51NodeCount, edges=$step51EdgeCount, density=${String.format(Locale.US, "%.4f", step51Density)}\n")
            }
        }
        result.append("\nSTEP 51 SUMMARY\n")
        result.append("Core levels profiled: ${step51CoreLevels.size}\n")
        result.append("Step 51 note: core-level profiles describe graph structure only; they do not imply astrological strength, causation, outcome, or prediction.\n")

        // STEP 52: K-CORE SHELL AND INTER-SHELL EDGE PROFILE (DESCRIPTIVE)
        result.append("\n=============================\n")
        result.append("STEP 52 - K-CORE SHELL AND INTER-SHELL EDGE PROFILE\n")
        result.append("=============================\n\n")
        val step52Shells = step50CoreNumbers.entries.groupBy { it.value }.toSortedMap()
        result.append("CORE SHELL NODE DISTRIBUTION\n")
        if (step52Shells.isEmpty()) {
            result.append("No core shell data\n")
        } else {
            for ((step52Shell, step52Entries) in step52Shells) {
                result.append("Shell $step52Shell: ${step52Entries.size} node(s) - ${step52Entries.map { it.key }.sorted().joinToString(", ")}\n")
            }
        }
        val step52ShellEdgeCounts = sortedMapOf<String, Long>()
        val step52ShellKeys = step50CoreNumbers.keys
        for (step52Node in step52ShellKeys) {
            val step52Neighbors = step50Graph[step52Node] ?: mutableSetOf()
            for (step52Neighbor in step52Neighbors) {
                if (step52Neighbor in step52ShellKeys && step52Node < step52Neighbor) {
                    val step52A = step50CoreNumbers[step52Node] ?: 0
                    val step52B = step50CoreNumbers[step52Neighbor] ?: 0
                    val step52Key = if (step52A == step52B) "Shell $step52A internal" else "Shell $step52A - Shell $step52B"
                    step52ShellEdgeCounts[step52Key] = (step52ShellEdgeCounts[step52Key] ?: 0L) + 1L
                }
            }
        }
        result.append("\nSHELL EDGE PROFILE\n")
        if (step52ShellEdgeCounts.isEmpty()) result.append("No edges counted\n")
        else step52ShellEdgeCounts.forEach { (step52Key, step52Count) -> result.append("$step52Key: $step52Count edge(s)\n") }
        result.append("\nSTEP 52 SUMMARY\n")
        result.append("Shell levels present: ${step52Shells.keys.joinToString(", ")}\n")
        result.append("Step 52 note: shell and edge profiles are descriptive graph topology metrics only.\n")

        // STEP 53: CORE-SHELL EDGE ASSORTATIVITY (DESCRIPTIVE)
        result.append("\n=============================\n")
        result.append("STEP 53 - CORE-SHELL EDGE ASSORTATIVITY\n")
        result.append("=============================\n\n")
        val step53ShellPairs = mutableListOf<Pair<Double, Double>>()
        for (step53Node in step50CoreNumbers.keys.sorted()) {
            val step53Neighbors = step50Graph[step53Node] ?: mutableSetOf()
            for (step53Neighbor in step53Neighbors) {
                if (step53Neighbor in step50CoreNumbers && step53Node < step53Neighbor) {
                    step53ShellPairs.add(Pair(
                        (step50CoreNumbers[step53Node] ?: 0).toDouble(),
                        (step50CoreNumbers[step53Neighbor] ?: 0).toDouble()
                    ))
                }
            }
        }
        val step53ShellAssortativity = if (step53ShellPairs.size >= 2) {
            val step53XMean = step53ShellPairs.map { it.first }.average()
            val step53YMean = step53ShellPairs.map { it.second }.average()
            val step53Numerator = step53ShellPairs.sumOf { (x, y) -> (x - step53XMean) * (y - step53YMean) }
            val step53XDenominator = step53ShellPairs.sumOf { (x, _) -> (x - step53XMean) * (x - step53XMean) }
            val step53YDenominator = step53ShellPairs.sumOf { (_, y) -> (y - step53YMean) * (y - step53YMean) }
            if (step53XDenominator > 0.0 && step53YDenominator > 0.0)
                step53Numerator / kotlin.math.sqrt(step53XDenominator * step53YDenominator) else null
        } else null
        result.append("CORE-SHELL EDGE CORRELATION\n")
        result.append("Edges sampled: ${step53ShellPairs.size}\n")
        result.append("Shell assortativity (Pearson): ${step53ShellAssortativity?.let { String.format(Locale.US, "%.4f", it) } ?: "Not defined"}\n")
        result.append("\nSTEP 53 SUMMARY\n")
        result.append("This coefficient describes whether edges tend to connect nodes with similar core-shell indices.\n")
        result.append("Step 53 note: descriptive graph topology only; it does not indicate astrological strength, causation, outcome, or prediction.\n")

        // STEP 54: CORE-SHELL CONNECTED COMPONENT PROFILE (DESCRIPTIVE)
        result.append("\n=============================\n")
        result.append("STEP 54 - CORE-SHELL CONNECTED COMPONENT PROFILE\n")
        result.append("=============================\n\n")
        val step54ShellGroups = step50CoreNumbers.entries.groupBy { it.value }
        for (step54Shell in step54ShellGroups.keys.sorted()) {
            val step54Nodes = step54ShellGroups[step54Shell]?.map { it.key }?.toSet() ?: emptySet()
            val step54Remaining = step54Nodes.toMutableSet()
            var step54ComponentCount = 0
            val step54ComponentSizes = mutableListOf<Int>()
            while (step54Remaining.isNotEmpty()) {
                val step54Start = step54Remaining.first()
                val step54Queue = ArrayDeque<String>()
                val step54Visited = mutableSetOf<String>()
                step54Queue.add(step54Start)
                step54Visited.add(step54Start)
                step54Remaining.remove(step54Start)
                while (step54Queue.isNotEmpty()) {
                    val step54Current = step54Queue.removeFirst()
                    for (step54Neighbor in (step50Graph[step54Current] ?: emptySet())) {
                        if (step54Neighbor in step54Nodes && step54Neighbor !in step54Visited) {
                            step54Visited.add(step54Neighbor)
                            step54Remaining.remove(step54Neighbor)
                            step54Queue.add(step54Neighbor)
                        }
                    }
                }
                step54ComponentCount++
                step54ComponentSizes.add(step54Visited.size)
            }
            result.append("Shell $step54Shell: nodes=${step54Nodes.size}, components=$step54ComponentCount, component sizes=${step54ComponentSizes.sortedDescending().joinToString(", ")}\n")
        }
        result.append("Step 54 note: shell-restricted connectivity profile is descriptive graph topology only.\n")

        // STEP 55: CORE-SHELL MIXING MATRIX (DESCRIPTIVE)
        result.append("\n=============================\n")
        result.append("STEP 55 - CORE-SHELL MIXING MATRIX\n")
        result.append("=============================\n\n")
        val step55ShellPairCounts = mutableMapOf<Pair<Int, Int>, Int>()
        val step55Shells = step50CoreNumbers.values.toSet().sorted()
        for (step55Node in step50CoreNumbers.keys.sorted()) {
            for (step55Neighbor in (step50Graph[step55Node] ?: emptySet())) {
                if (step55Neighbor in step50CoreNumbers && step55Node < step55Neighbor) {
                    val step55A = step50CoreNumbers[step55Node] ?: 0
                    val step55B = step50CoreNumbers[step55Neighbor] ?: 0
                    val step55Pair = if (step55A <= step55B) Pair(step55A, step55B) else Pair(step55B, step55A)
                    step55ShellPairCounts[step55Pair] = (step55ShellPairCounts[step55Pair] ?: 0) + 1
                }
            }
        }
        result.append("Shell-pair edge counts (upper-triangle representation):\n")
        for (step55A in step55Shells) {
            for (step55B in step55Shells.filter { it >= step55A }) {
                result.append("Shell $step55A - Shell $step55B: ${step55ShellPairCounts[Pair(step55A, step55B)] ?: 0} edges\n")
            }
        }
        result.append("Step 55 note: edge counts between core shells are descriptive graph topology only.\n")


        // STEP 56: CORE-SHELL STRUCTURAL COHESION (DESCRIPTIVE)
        result.append("\n=============================\n")
        result.append("STEP 56 - CORE-SHELL STRUCTURAL COHESION\n")
        result.append("=============================\n\n")
        for (step56Shell in step50CoreNumbers.values.toSet().sorted()) {
            val step56Nodes = step50CoreNumbers.filterValues { it == step56Shell }.keys
            val step56NodeCount = step56Nodes.size
            var step56InternalEdges = 0
            var step56ExternalEdges = 0
            var step56BoundaryNodes = 0
            for (step56Node in step56Nodes) {
                var step56HasExternal = false
                for (step56Neighbor in (step50Graph[step56Node] ?: emptySet())) {
                    if (step56Neighbor in step50CoreNumbers) {
                        if (step56Neighbor in step56Nodes) {
                            if (step56Node < step56Neighbor) step56InternalEdges++
                        } else {
                            step56ExternalEdges++
                            step56HasExternal = true
                        }
                    }
                }
                if (step56HasExternal) step56BoundaryNodes++
            }
            val step56PossibleEdges = step56NodeCount * (step56NodeCount - 1) / 2
            val step56Density = if (step56PossibleEdges > 0) step56InternalEdges.toDouble() / step56PossibleEdges else 0.0
            val step56ExternalRatio = if (step56InternalEdges + step56ExternalEdges > 0) step56ExternalEdges.toDouble() / (step56InternalEdges + step56ExternalEdges) else 0.0
            result.append("Shell $step56Shell: nodes=$step56NodeCount, internal edges=$step56InternalEdges, density=${String.format(Locale.US, "%.4f", step56Density)}, external edges=$step56ExternalEdges, boundary nodes=$step56BoundaryNodes, external edge ratio=${String.format(Locale.US, "%.4f", step56ExternalRatio)}\n")
        }
        result.append("Step 56 note: cohesion indicators are descriptive graph-topology measures.\n")

        // STEP 57: CORE-SHELL NEIGHBOR COMPOSITION PROFILE (DESCRIPTIVE)
        result.append("\n=============================\n")
        result.append("STEP 57 - CORE-SHELL NEIGHBOR COMPOSITION PROFILE\n")
        result.append("=============================\n\n")
        val step57Shells = step50CoreNumbers.values.toSet().sorted()
        for (step57Shell in step57Shells) {
            val step57Nodes = step50CoreNumbers.filterValues { it == step57Shell }.keys
            val step57Composition = mutableMapOf<Int, Int>()
            var step57TotalEdges = 0
            for (step57Node in step57Nodes) {
                for (step57Neighbor in (step50Graph[step57Node] ?: emptySet())) {
                    val step57NeighborShell = step50CoreNumbers[step57Neighbor] ?: continue
                    step57Composition[step57NeighborShell] = (step57Composition[step57NeighborShell] ?: 0) + 1
                    step57TotalEdges++
                }
            }
            result.append("Shell $step57Shell neighbor-shell composition (edge incidences):\n")
            for (step57NeighborShell in step57Shells) {
                val step57Count = step57Composition[step57NeighborShell] ?: 0
                val step57Share = if (step57TotalEdges > 0) step57Count.toDouble() / step57TotalEdges else 0.0
                result.append("  Neighbor shell $step57NeighborShell: $step57Count (${String.format(Locale.US, "%.4f", step57Share)})\n")
            }
            result.append("  Total incident edges counted: $step57TotalEdges\n")
        }
        result.append("Step 57 note: neighbor-shell composition is descriptive graph topology only.\n")


        // STEP 58: CORE-SHELL HIERARCHY TRANSITION PROFILE (DESCRIPTIVE)
        result.append("\n=============================\n")
        result.append("STEP 58 - CORE-SHELL HIERARCHY TRANSITION PROFILE\n")
        result.append("=============================\n\n")
        val step58Shells = step50CoreNumbers.values.toSet().sorted()
        val step58TransitionMatrix = mutableMapOf<Pair<Int, Int>, Int>()
        var step58SameShellEdges = 0
        var step58UpwardEdges = 0
        var step58DownwardEdges = 0
        for (step58Node in step50Graph.keys.sorted()) {
            val step58NodeShell = step50CoreNumbers[step58Node] ?: continue
            for (step58Neighbor in (step50Graph[step58Node] ?: emptySet()).sorted()) {
                if (step58Node >= step58Neighbor) continue
                val step58NeighborShell = step50CoreNumbers[step58Neighbor] ?: continue
                step58TransitionMatrix[step58NodeShell to step58NeighborShell] =
                    (step58TransitionMatrix[step58NodeShell to step58NeighborShell] ?: 0) + 1
                when {
                    step58NodeShell == step58NeighborShell -> step58SameShellEdges++
                    step58NodeShell < step58NeighborShell -> step58UpwardEdges++
                    else -> step58DownwardEdges++
                }
            }
        }
        result.append("Shell transition matrix (edge counts):\n")
        result.append("Rows = source shell; columns = target shell\n")
        for (step58RowShell in step58Shells) {
            result.append("Shell $step58RowShell: ")
            result.append(step58Shells.joinToString(", ") { step58ColShell ->
                "$step58ColShell=${step58TransitionMatrix[step58RowShell to step58ColShell] ?: 0}"
            })
            result.append("\n")
        }
        result.append("Undirected same-shell edges: $step58SameShellEdges\n")
        result.append("Undirected cross-shell edges: ${step58UpwardEdges + step58DownwardEdges}\n")
        result.append("Cross-shell pairs (lower-to-higher shell orientation): $step58UpwardEdges\n")
        result.append("Step 58 note: each undirected edge is counted once; orientation is based on shell index only.\n")

        // STEP 59: CORE-SHELL RETENTION PROFILE (DESCRIPTIVE, NOT DYNAMIC STABILITY)
        result.append("\n=============================\n")
        result.append("STEP 59 - CORE-SHELL RETENTION PROFILE\n")
        result.append("=============================\n\n")
        val step59TotalNodes = step50CoreNumbers.size
        val step59ShellLevels = step50CoreNumbers.values.toSet().sorted()
        result.append("Total nodes in core-number profile: $step59TotalNodes\n")
        result.append("Shell level | nodes exactly at level | nodes retained at or above level | retained share\n")
        for (step59Level in step59ShellLevels) {
            val step59Exact = step50CoreNumbers.values.count { it == step59Level }
            val step59Retained = step50CoreNumbers.values.count { it >= step59Level }
            val step59Share = if (step59TotalNodes > 0) step59Retained.toDouble() / step59TotalNodes else 0.0
            result.append("$step59Level | $step59Exact | $step59Retained | ${String.format(Locale.US, "%.4f", step59Share)}\n")
        }
        val step59MaxShell = step50CoreNumbers.values.maxOrNull() ?: 0
        val step59MaxShellCount = step50CoreNumbers.values.count { it == step59MaxShell }
        val step59MaxShellShare = if (step59TotalNodes > 0) step59MaxShellCount.toDouble() / step59TotalNodes else 0.0
        result.append("Maximum core index: $step59MaxShell\n")
        result.append("Nodes at maximum core index: $step59MaxShellCount\n")
        result.append("Maximum-shell node share: ${String.format(Locale.US, "%.4f", step59MaxShellShare)}\n")
        result.append("Step 59 note: this is a static core-retention profile derived from k-core numbers; it does not model temporal stability or node-removal simulations.\n")


        // STEP 60: CORE-SHELL NODE IMPORTANCE RANKING (CORE NUMBER + DEGREE)
        result.append("\n=============================\n")
        result.append("STEP 60 - CORE-SHELL NODE IMPORTANCE RANKING\n")
        result.append("=============================\n\n")
        val step60NodeProfile = step50CoreNumbers.keys.map { step60Node ->
            val step60Core = step50CoreNumbers[step60Node] ?: 0
            val step60Degree = (step50Graph[step60Node] ?: emptySet()).size
            Triple(step60Node, step60Core, step60Degree)
        }.sortedWith(compareByDescending<Triple<String, Int, Int>> { it.second }
            .thenByDescending { it.third }.thenBy { it.first })
        result.append("Rank | Node | Core Number | Degree\n")
        step60NodeProfile.forEachIndexed { step60Index, step60Item ->
            result.append("${step60Index + 1} | ${step60Item.first} | ${step60Item.second} | ${step60Item.third}\n")
        }
        val step60MaxCore = step50CoreNumbers.values.maxOrNull() ?: 0
        result.append("Maximum core index: $step60MaxCore\n")
        result.append("Nodes at maximum core index: ${step50CoreNumbers.filterValues { it == step60MaxCore }.keys.sorted().joinToString(", ")}\n")
        result.append("Ranking rule: core number descending, then degree descending, then node name ascending.\n")

        // STEP 61: CORE-PEELING ORDER ANALYSIS (STRUCTURAL ONLY)
        result.append("\n=============================\n")
        result.append("STEP 61 - CORE-PEELING ORDER ANALYSIS\n")
        result.append("=============================\n\n")
        val step61Remaining = step50Graph.keys.toMutableSet()
        val step61PeelingOrder = mutableListOf<Triple<String, Int, Int>>()
        var step61Order = 1
        while (step61Remaining.isNotEmpty()) {
            val step61Candidate = step61Remaining.minWithOrNull(
                compareBy<String> { (step50Graph[it] ?: emptySet()).count { neighbor -> neighbor in step61Remaining } }
                    .thenBy { it }
            ) ?: break
            val step61Degree = (step50Graph[step61Candidate] ?: emptySet()).count { it in step61Remaining }
            val step61Shell = step50CoreNumbers[step61Candidate] ?: 0
            step61PeelingOrder.add(Triple(step61Candidate, step61Degree, step61Shell))
            step61Remaining.remove(step61Candidate)
            step61Order++
        }
        result.append("Order | Node | Degree-at-removal | Core shell\n")
        step61PeelingOrder.forEachIndexed { step61Index, step61Item ->
            result.append("${step61Index + 1} | ${step61Item.first} | ${step61Item.second} | ${step61Item.third}\n")
        }
        result.append("Total nodes peeled: ${step61PeelingOrder.size}\n")
        result.append("Peeling rule: minimum current degree, ties by node name ascending.\n")
        result.append("Core shell is the previously calculated k-core number.\n")
        result.append("Step 61 note: peeling order is a deterministic structural ordering, not an astrological prediction.\n")


        // STEP 62: CORE-PEELING LAYER STATISTICS
        result.append("\n=============================\n")
        result.append("STEP 62 - CORE-PEELING LAYER STATISTICS\n")
        result.append("=============================\n\n")
        val step62ShellStats = step61PeelingOrder.groupBy { it.third }.toSortedMap()
        result.append("Shell | Peeled Nodes | Average Degree-at-removal | Maximum Degree-at-removal\n")
        step62ShellStats.forEach { (step62Shell, step62Items) ->
            val step62Avg = step62Items.map { it.second }.average()
            val step62Max = step62Items.maxOfOrNull { it.second } ?: 0
            result.append("$step62Shell | ${step62Items.size} | ${String.format(Locale.US, "%.4f", step62Avg)} | $step62Max\n")
        }
        result.append("\nShell-wise peeling count:\n")
        step62ShellStats.forEach { (step62Shell, step62Items) ->
            result.append("Shell $step62Shell: ${step62Items.size} nodes\n")
        }
        result.append("Statistics are based on the Step 61 deterministic peeling order and previously calculated core shell numbers.\n")

        // STEP 63: CORE-PEELING PERSISTENCE & LAYER TRANSITION
        result.append("\n=============================\n")
        result.append("STEP 63 - CORE-PEELING PERSISTENCE & LAYER TRANSITION\n")
        result.append("=============================\n\n")
        val step63Shells = step62ShellStats.keys.sorted()
        result.append("Shell | Nodes | Persistence Share | Transition to Next Shell\n")
        step63Shells.forEachIndexed { step63Index, step63Shell ->
            val step63Count = step62ShellStats[step63Shell]?.size ?: 0
            val step63Share = if (step62ShellStats.values.sumOf { it.size } > 0) step63Count.toDouble() / step62ShellStats.values.sumOf { it.size } else 0.0
            val step63NextShell = step63Shells.getOrNull(step63Index + 1)
            val step63Transition = if (step63NextShell != null) {
                val step63NextCount = step62ShellStats[step63NextShell]?.size ?: 0
                if (step63Count > 0) step63NextCount.toDouble() / step63Count else 0.0
            } else null
            result.append("$step63Shell | $step63Count | ${String.format(Locale.US, "%.4f", step63Share)} | ${step63Transition?.let { String.format(Locale.US, "%.4f", it) } ?: "N/A"}\n")
        }
        val step63ShellNodeSets = step62ShellStats.mapValues { (_, items) -> items.map { it.first }.toSet() }
        result.append("\nLayer-to-layer node comparison (adjacent shell labels):\n")
        step63Shells.forEachIndexed { step63Index, step63Shell ->
            val step63NextShell = step63Shells.getOrNull(step63Index + 1)
            if (step63NextShell != null) {
                val step63CurrentSet = step63ShellNodeSets[step63Shell] ?: emptySet()
                val step63NextSet = step63ShellNodeSets[step63NextShell] ?: emptySet()
                val step63Overlap = step63CurrentSet.intersect(step63NextSet).size
                result.append("Shell $step63Shell -> Shell $step63NextShell: shared nodes=$step63Overlap, current layer size=${step63CurrentSet.size}, next layer size=${step63NextSet.size}\n")
            }
        }
        result.append("Persistence is descriptive shell-wise distribution; adjacent shell groups are not temporal states and may contain different node sets.\n")

        // STEP 64: CORE-PEELING STRUCTURAL STABILITY PROFILE
        result.append("\n=============================\n")
        result.append("STEP 64 - CORE-PEELING STRUCTURAL STABILITY PROFILE\n")
        result.append("=============================\n\n")
        val step64Total = step61PeelingOrder.size
        val step64OriginalEdges = step50Graph.values.sumOf { it.size } / 2
        result.append("Peeling progress | Remaining nodes | Remaining edges | Node retention | Edge retention\n")
        val step64Remaining = step50Graph.keys.toMutableSet()
        val step64Snapshots = mutableListOf<Pair<Int, Set<String>>>()
        step64Snapshots.add(0 to step64Remaining.toSet())
        step61PeelingOrder.forEachIndexed { step64Index, step64Item ->
            step64Remaining.remove(step64Item.first)
            step64Snapshots.add((step64Index + 1) to step64Remaining.toSet())
        }
        val step64SnapshotIndices = if (step64Total > 0) listOf(0, step64Total / 4, step64Total / 2, (step64Total * 3) / 4, step64Total).distinct().sorted() else listOf(0)
        step64SnapshotIndices.forEach { step64Index ->
            val step64Set = step64Snapshots.getOrNull(step64Index)?.second ?: emptySet()
            val step64Edges = step50Graph.entries.sumOf { (node, neighbors) -> neighbors.count { it in step64Set && node in step64Set } } / 2
            val step64NodeRetention = if (step64Total > 0) step64Set.size.toDouble() / step64Total else 0.0
            val step64EdgeRetention = if (step64OriginalEdges > 0) step64Edges.toDouble() / step64OriginalEdges else 0.0
            val step64Progress = if (step64Total > 0) step64Index.toDouble() / step64Total else 0.0
            result.append("${String.format(Locale.US, "%.2f", step64Progress)} | ${step64Set.size} | $step64Edges | ${String.format(Locale.US, "%.4f", step64NodeRetention)} | ${String.format(Locale.US, "%.4f", step64EdgeRetention)}\n")
        }
        result.append("\nNode survival by core shell:\n")
        step62ShellStats.toSortedMap().forEach { (step64Shell, step64Items) ->
            val step64Count = step64Items.size
            val step64ShellShare = if (step64Total > 0) step64Count.toDouble() / step64Total else 0.0
            result.append("Shell $step64Shell: $step64Count nodes; fraction=${String.format(Locale.US, "%.4f", step64ShellShare)}\n")
        }
        val step64DegreeDrops = step61PeelingOrder.map { step64Item ->
            val step64Node = step64Item.first
            val step64OriginalDegree = (step50Graph[step64Node] ?: emptySet()).size
            step64OriginalDegree - step64Item.second
        }
        result.append("\nDegree loss summary (original degree minus degree at removal):\n")
        result.append("Average degree loss: ${String.format(Locale.US, "%.4f", step64DegreeDrops.average())}\n")
        result.append("Maximum degree loss: ${step64DegreeDrops.maxOrNull() ?: 0}\n")
        result.append("Step 64 measures structural retention across deterministic peeling snapshots; it is not temporal data or a predictive stability claim.\n")

        // STEP 65: CORE-PEELING STRUCTURAL BOUNDARY ANALYSIS
        result.append("\n=============================\n")
        result.append("STEP 65 - CORE-PEELING STRUCTURAL BOUNDARY ANALYSIS\n")
        result.append("=============================\n\n")
        val step65ShellLevels = step50CoreNumbers.values.toSet().sorted()
        result.append("Shell | Nodes | Internal edges | Boundary edges | Boundary nodes | Boundary-node share\n")
        step65ShellLevels.forEach { step65Shell ->
            val step65Nodes = step50CoreNumbers.filterValues { it == step65Shell }.keys
            val step65NodeSet = step65Nodes.toSet()
            var step65InternalEdges = 0
            var step65BoundaryEdges = 0
            val step65BoundaryNodes = mutableSetOf<String>()
            step65NodeSet.forEach nodeLoop@{ step65Node ->
                (step50Graph[step65Node] ?: emptySet()).forEach neighborLoop@{ step65Neighbor ->
                    val step65NeighborShell = step50CoreNumbers[step65Neighbor] ?: return@neighborLoop
                    if (step65NeighborShell == step65Shell) {
                        step65InternalEdges++
                    } else {
                        step65BoundaryEdges++
                        step65BoundaryNodes.add(step65Node)
                    }
                }
            }
            step65InternalEdges /= 2
            val step65BoundaryShare = if (step65Nodes.isNotEmpty()) step65BoundaryNodes.size.toDouble() / step65Nodes.size else 0.0
            result.append("$step65Shell | ${step65Nodes.size} | $step65InternalEdges | $step65BoundaryEdges | ${step65BoundaryNodes.size} | ${String.format(Locale.US, "%.4f", step65BoundaryShare)}\n")
        }
        result.append("\nBoundary node list by shell:\n")
        step65ShellLevels.forEach { step65Shell ->
            val step65Nodes = step50CoreNumbers.filterValues { it == step65Shell }.keys
            val step65BoundaryNodes = step65Nodes.filter { step65Node ->
                (step50Graph[step65Node] ?: emptySet()).any { step50CoreNumbers[it] != step65Shell }
            }.sorted()
            result.append("Shell $step65Shell: ${step65BoundaryNodes.joinToString(", ")}\n")
        }
        result.append("Boundary edges count shell-to-other-shell links; boundary nodes have at least one neighbor in another shell.\n")
        result.append("Step 65 is a descriptive graph boundary profile, not a temporal or predictive measure.\n")

        // STEP 66: BOUNDARY CONNECTIVITY & BOUNDARY INFLUENCE ANALYSIS
        result.append("\n=============================\n")
        result.append("STEP 66 - BOUNDARY CONNECTIVITY & BOUNDARY INFLUENCE ANALYSIS\n")
        result.append("=============================\n\n")
        result.append("Shell | Nodes | Boundary nodes | Cross-shell links | Avg cross-shell degree | Boundary influence ratio\n")
        step65ShellLevels.forEach { step66Shell ->
            val step66Nodes = step50CoreNumbers.filterValues { it == step66Shell }.keys
            val step66BoundaryNodes = step66Nodes.filter { step66Node ->
                (step50Graph[step66Node] ?: emptySet()).any { step50CoreNumbers[it] != step66Shell }
            }
            val step66CrossLinks = step66Nodes.sumOf { step66Node ->
                (step50Graph[step66Node] ?: emptySet()).count { step50CoreNumbers[it] != step66Shell }
            }
            val step66AvgCrossDegree = if (step66Nodes.isNotEmpty()) step66CrossLinks.toDouble() / step66Nodes.size else 0.0
            val step66InfluenceRatio = if (step66Nodes.isNotEmpty()) step66BoundaryNodes.size.toDouble() / step66Nodes.size else 0.0
            result.append("$step66Shell | ${step66Nodes.size} | ${step66BoundaryNodes.size} | $step66CrossLinks | ${String.format(Locale.US, "%.4f", step66AvgCrossDegree)} | ${String.format(Locale.US, "%.4f", step66InfluenceRatio)}\n")
        }
        result.append("\nBoundary node cross-shell connectivity ranking:\n")
        val step66BoundaryRank = step50CoreNumbers.keys.map { step66Node ->
            val step66Shell = step50CoreNumbers[step66Node] ?: 0
            val step66CrossNeighbors = (step50Graph[step66Node] ?: emptySet()).filter { step50CoreNumbers[it] != step66Shell }
            Triple(step66Node, step66Shell, step66CrossNeighbors.size)
        }.filter { it.third > 0 }.sortedByDescending { it.third }
        step66BoundaryRank.forEach { (step66Node, step66Shell, step66CrossCount) ->
            result.append("$step66Node (shell $step66Shell): $step66CrossCount cross-shell neighbors\n")
        }
        result.append("Step 66 summarizes cross-shell connectivity and the proportion of shell nodes linked outside their shell; it is descriptive, not causal or predictive.\n")

        // STEP 67: BOUNDARY BRIDGE & STRUCTURAL BOTTLENECK ANALYSIS
        result.append("\n=============================\n")
        result.append("STEP 67 - BOUNDARY BRIDGE & STRUCTURAL BOTTLENECK ANALYSIS\n")
        result.append("=============================\n\n")
        val step67CrossShellEdges = mutableListOf<Pair<String, String>>()
        step50Graph.forEach { (step67Node, step67Neighbors) ->
            step67Neighbors.forEach { step67Neighbor ->
                val step67ShellA = step50CoreNumbers[step67Node] ?: 0
                val step67ShellB = step50CoreNumbers[step67Neighbor] ?: 0
                if (step67ShellA != step67ShellB && step67Node < step67Neighbor) {
                    step67CrossShellEdges.add(step67Node to step67Neighbor)
                }
            }
        }
        result.append("Cross-shell edge list (unique undirected links):\n")
        step67CrossShellEdges.forEach { (step67A, step67B) ->
            result.append("$step67A (shell ${step50CoreNumbers[step67A]}) -- $step67B (shell ${step50CoreNumbers[step67B]})\n")
        }
        val step67BottleneckRanking = step50CoreNumbers.keys.map { step67Node ->
            val step67Shell = step50CoreNumbers[step67Node] ?: 0
            val step67CrossNeighbors = (step50Graph[step67Node] ?: emptySet()).filter { (step50CoreNumbers[it] ?: 0) != step67Shell }
            val step67UniqueShells = step67CrossNeighbors.map { step50CoreNumbers[it] ?: 0 }.toSet().size
            Triple(step67Node, step67CrossNeighbors.size, step67UniqueShells)
        }.filter { it.second > 0 }.sortedWith(compareByDescending<Triple<String, Int, Int>> { it.second }.thenByDescending { it.third })
        result.append("\nBoundary bottleneck ranking (cross-shell neighbor count; distinct adjacent shell count):\n")
        step67BottleneckRanking.forEach { (step67Node, step67Links, step67ShellCount) ->
            result.append("$step67Node: $step67Links cross-shell links; $step67ShellCount adjacent shell levels\n")
        }
        val step67TotalCrossEdges = step67CrossShellEdges.size
        val step67BoundaryNodeCount = step67BottleneckRanking.size
        result.append("\nTotal unique cross-shell edges: $step67TotalCrossEdges\n")
        result.append("Boundary/bottleneck nodes identified: $step67BoundaryNodeCount\n")
        result.append("This descriptive ranking identifies nodes with cross-shell connectivity; it does not establish causal influence or formal graph bridge status.\n")

        // STEP 68: BOUNDARY VULNERABILITY & SHELL SEPARATION ANALYSIS
        result.append("\n=============================\n")
        result.append("STEP 68 - BOUNDARY VULNERABILITY & SHELL SEPARATION ANALYSIS\n")
        result.append("=============================\n\n")
        val step68Shells = step50CoreNumbers.values.toSet().sorted()
        val step68ShellBoundaryEdges = mutableMapOf<Int, Int>()
        val step68ShellNodes = mutableMapOf<Int, Int>()
        step68Shells.forEach { step68Shell ->
            step68ShellNodes[step68Shell] = step50CoreNumbers.count { it.value == step68Shell }
            step68ShellBoundaryEdges[step68Shell] = step67CrossShellEdges.count { (step68A, step68B) ->
                (step50CoreNumbers[step68A] ?: 0) == step68Shell || (step50CoreNumbers[step68B] ?: 0) == step68Shell
            }
        }
        result.append("Shell boundary exposure profile (shell | nodes | incident cross-shell edges | exposure per node):\n")
        step68Shells.forEach { step68Shell ->
            val step68Count = step68ShellNodes[step68Shell] ?: 0
            val step68Exposure = step68ShellBoundaryEdges[step68Shell] ?: 0
            val step68PerNode = if (step68Count > 0) step68Exposure.toDouble() / step68Count else 0.0
            result.append("$step68Shell | $step68Count | $step68Exposure | ${String.format(Locale.US, "%.4f", step68PerNode)}\n")
        }
        val step68ShellPairCounts = step67CrossShellEdges.groupingBy { (step68A, step68B) ->
            val step68Low = minOf(step50CoreNumbers[step68A] ?: 0, step50CoreNumbers[step68B] ?: 0)
            val step68High = maxOf(step50CoreNumbers[step68A] ?: 0, step50CoreNumbers[step68B] ?: 0)
            "$step68Low-$step68High"
        }.eachCount().toSortedMap()
        result.append("\nShell-pair separation profile (shell pair | cross-shell links):\n")
        step68ShellPairCounts.forEach { (step68Pair, step68Count) -> result.append("$step68Pair | $step68Count\n") }
        val step68NodeExposureRanking = step50CoreNumbers.keys.map { step68Node ->
            val step68Shell = step50CoreNumbers[step68Node] ?: 0
            val step68Outside = (step50Graph[step68Node] ?: emptySet()).filter { (step50CoreNumbers[it] ?: 0) != step68Shell }
            val step68DistinctShells = step68Outside.map { step50CoreNumbers[it] ?: 0 }.toSet().size
            Triple(step68Node, step68Outside.size, step68DistinctShells)
        }.filter { it.second > 0 }.sortedWith(compareByDescending<Triple<String, Int, Int>> { it.second }.thenByDescending { it.third })
        result.append("\nBoundary exposure ranking (node | cross-shell degree | distinct shell levels):\n")
        step68NodeExposureRanking.forEach { (step68Node, step68Degree, step68Levels) ->
            result.append("$step68Node | $step68Degree | $step68Levels\n")
        }
        result.append("\nThis analysis describes shell exposure and cross-shell link distribution; it is not a simulated removal test and does not establish causal vulnerability.\n")

        // STEP 69: SHELL BOUNDARY FLOW & STRUCTURAL INTERACTION ANALYSIS
        result.append("\n=============================\n")
        result.append("STEP 69 - SHELL BOUNDARY FLOW & STRUCTURAL INTERACTION ANALYSIS\n")
        result.append("=============================\n\n")
        val step69ShellInteraction = mutableMapOf<Pair<Int, Int>, Int>()
        step67CrossShellEdges.forEach { (step69A, step69B) ->
            val step69ShellA = step50CoreNumbers[step69A] ?: 0
            val step69ShellB = step50CoreNumbers[step69B] ?: 0
            val step69Pair = if (step69ShellA <= step69ShellB) step69ShellA to step69ShellB else step69ShellB to step69ShellA
            step69ShellInteraction[step69Pair] = (step69ShellInteraction[step69Pair] ?: 0) + 1
        }
        result.append("Shell interaction flow (lower shell -> higher shell | links | normalized share):\n")
        val step69TotalInteractions = step69ShellInteraction.values.sum()
        step69ShellInteraction.toSortedMap(compareBy<Pair<Int, Int>> { it.first }.thenBy { it.second }).forEach { (step69Pair, step69Count) ->
            val step69Share = if (step69TotalInteractions > 0) step69Count.toDouble() / step69TotalInteractions else 0.0
            result.append("${step69Pair.first} -> ${step69Pair.second} | $step69Count | ${String.format(Locale.US, "%.4f", step69Share)}\n")
        }
        val step69NodeFlow = step50CoreNumbers.keys.map { step69Node ->
            val step69Shell = step50CoreNumbers[step69Node] ?: 0
            val step69Neighbors = (step50Graph[step69Node] ?: emptySet()).filter { (step50CoreNumbers[it] ?: 0) != step69Shell }
            val step69ShellsReached = step69Neighbors.map { step50CoreNumbers[it] ?: 0 }.toSet().sorted()
            Triple(step69Node, step69Neighbors.size, step69ShellsReached)
        }.filter { it.second > 0 }.sortedWith(compareByDescending<Triple<String, Int, List<Int>>> { it.second }.thenBy { it.first })
        result.append("\nNode boundary-flow profile (node | cross-shell links | shell levels reached):\n")
        step69NodeFlow.forEach { (step69Node, step69Links, step69Reached) ->
            result.append("$step69Node | $step69Links | ${step69Reached.joinToString(", ")}\n")
        }
        val step69ShellTotals = step68Shells.map { step69Shell ->
            val step69Nodes = step50CoreNumbers.filterValues { it == step69Shell }.keys
            val step69Out = step69Nodes.sumOf { step69Node -> (step50Graph[step69Node] ?: emptySet()).count { (step50CoreNumbers[it] ?: 0) != step69Shell } }
            step69Shell to step69Out
        }
        result.append("\nShell boundary interaction totals (shell | incident cross-shell links counted from nodes):\n")
        step69ShellTotals.forEach { (step69Shell, step69Count) -> result.append("$step69Shell | $step69Count\n") }
        result.append("\nThis profile summarizes descriptive cross-shell interactions and normalized link shares; it does not represent causal flow.\n")

        
        return Result(step50CoreNumbers, step67CrossShellEdges)
    }
}
