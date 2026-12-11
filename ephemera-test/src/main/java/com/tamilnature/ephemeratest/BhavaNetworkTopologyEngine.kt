package com.tamilnature.ephemeratest

import java.util.Locale

/**
 * Descriptive Bhava network topology analysis (Steps 27–49).
 * Preserves the existing report wording and topology calculations.
 */
object BhavaNetworkTopologyEngine {
    data class Result(
        val blockCutAdjacency: MutableMap<String, MutableSet<String>>
    )

    fun appendReport(
        result: StringBuilder,
        lagnaSign: Int,
        lagnaSidereal: Double,
        rasiNames: Array<String>,
        signLords: Array<String>,
        planetPositions: Map<String, Double>,
        step24FactorsByHouse: MutableMap<Int, MutableSet<String>>,
        step26LinksByDestination: MutableMap<Int, MutableList<Int>>,
        houseNumber: (Double, Double) -> Int
    ): Result {
// STEP 27: BHAVA NETWORK SUMMARY (DESCRIPTIVE)
        result.append("\n=============================\n")
        result.append("STEP 27 - BHAVA NETWORK SUMMARY\n")
        result.append("=============================\n\n")
        result.append("Overview of house-lord links and factor associations as a descriptive network. No scoring or prediction is applied.\n\n")

        for (house in 1..12) {
            val signForNetwork = (lagnaSign + house - 1) % 12
            val lordForNetwork = signLords[signForNetwork]
            val lordLongForNetwork = planetPositions[lordForNetwork]
            val destinationForNetwork = lordLongForNetwork?.let { houseNumber(it, lagnaSidereal) }
            val factorsForNetwork = step24FactorsByHouse[house] ?: emptySet()
            val occupantsForNetwork = planetPositions.filter { houseNumber(it.value, lagnaSidereal) == house }.keys
            val incomingForNetwork = step26LinksByDestination[house] ?: emptyList()

            result.append("HOUSE $house NETWORK NODE\n")
            result.append("House sign: ${rasiNames[signForNetwork]}\n")
            result.append("Occupants: ${if (occupantsForNetwork.isEmpty()) "None" else occupantsForNetwork.joinToString()}\n")
            result.append("House lord: $lordForNetwork\n")
            result.append("Lord destination: ${destinationForNetwork?.let { "House $it" } ?: "Unavailable"}\n")
            result.append("Incoming lord-links from: ${if (incomingForNetwork.isEmpty()) "None" else incomingForNetwork.joinToString { "House $it" }}\n")
            result.append("Associated factors: ${if (factorsForNetwork.isEmpty()) "None" else factorsForNetwork.joinToString()}\n")
            result.append("Network description: House $house lord links to ${destinationForNetwork?.let { "House $it" } ?: "an unavailable destination"}; ${incomingForNetwork.size} incoming link(s).\n\n")
        }
        result.append("Step 27 note: this is a structural relationship summary only. It does not imply beneficial/adverse effects, severity, or predictive certainty.\n")

        // STEP 28: BHAVA NETWORK PATTERN ANALYSIS (DESCRIPTIVE)
        result.append("\n=============================\n")
        result.append("STEP 28 - BHAVA NETWORK PATTERN ANALYSIS\n")
        result.append("=============================\n\n")
        result.append("Patterns are grouped from the existing house-lord links and factor associations. This is descriptive only; no scoring is applied.\n\n")

        val step28HighIncomingNodes = (1..12).filter { (step26LinksByDestination[it] ?: emptyList()).size >= 2 }
        val step28FactorClusters = (1..12).filter { (step24FactorsByHouse[it] ?: emptySet()).isNotEmpty() }
        val step28OccupiedHouses = (1..12).filter { house -> planetPositions.any { houseNumber(it.value, lagnaSidereal) == house } }

        result.append("NETWORK HUB PATTERN (2 or more incoming lord-links)\n")
        result.append(if (step28HighIncomingNodes.isEmpty()) "No house has 2 or more incoming lord-links.\n\n" else step28HighIncomingNodes.joinToString { "House $it (${(step26LinksByDestination[it] ?: emptyList()).size} incoming)" } + "\n\n")

        result.append("FACTOR ASSOCIATION CLUSTER\n")
        result.append(if (step28FactorClusters.isEmpty()) "No houses have listed factor associations.\n\n" else step28FactorClusters.joinToString { house -> "House $house: ${(step24FactorsByHouse[house] ?: emptySet()).joinToString()}" } + "\n\n")

        result.append("OCCUPIED HOUSE GROUP\n")
        result.append(if (step28OccupiedHouses.isEmpty()) "No occupied houses identified.\n\n" else step28OccupiedHouses.joinToString { "House $it" } + "\n\n")

        result.append("HOUSE-LORD DESTINATION PATTERN\n")
        for (sourceHouse in 1..12) {
            val sourceSign = (lagnaSign + sourceHouse - 1) % 12
            val sourceLord = signLords[sourceSign]
            val sourceLordLongitude = planetPositions[sourceLord]
            val targetHouse = sourceLordLongitude?.let { houseNumber(it, lagnaSidereal) }
            result.append("House $sourceHouse lord ($sourceLord) -> ${targetHouse?.let { "House $it" } ?: "Unavailable"}\n")
        }
        result.append("\nStep 28 note: these are organizational patterns derived from Steps 24, 26, and 27. They do not establish strength, outcomes, or predictive certainty.\n")

        // STEP 29: BHAVA NETWORK CONNECTIVITY ANALYSIS (DESCRIPTIVE)
        result.append("\n=============================\n")
        result.append("STEP 29 - BHAVA NETWORK CONNECTIVITY ANALYSIS\n")
        result.append("=============================\n\n")
        result.append("Direct house-lord connectivity, incoming links, and isolated nodes are summarized descriptively. No scoring is applied.\n\n")

        val step29OutgoingTargets = mutableMapOf<Int, Int>()
        val step29IncomingCounts = (1..12).associateWith { (step26LinksByDestination[it] ?: emptyList()).size }
        for (sourceHouse in 1..12) {
            val sourceSign = (lagnaSign + sourceHouse - 1) % 12
            val sourceLord = signLords[sourceSign]
            val sourceLongitude = planetPositions[sourceLord]
            val targetHouse = sourceLongitude?.let { houseNumber(it, lagnaSidereal) }
            if (targetHouse != null && targetHouse in 1..12) step29OutgoingTargets[sourceHouse] = targetHouse
        }

        result.append("DIRECT CONNECTIVITY (SOURCE -> DESTINATION)\n")
        for (sourceHouse in 1..12) {
            val target = step29OutgoingTargets[sourceHouse]
            result.append("House $sourceHouse -> ${target?.let { "House $it" } ?: "Unavailable"}\n")
        }
        result.append("\nMULTI-LINK DESTINATION HOUSES (2 or more incoming)\n")
        val step29MultiLinkHouses = (1..12).filter { (step29IncomingCounts[it] ?: 0) >= 2 }
        result.append(if (step29MultiLinkHouses.isEmpty()) "None identified\n\n" else step29MultiLinkHouses.joinToString { "House $it (${step29IncomingCounts[it]} incoming)" } + "\n\n")

        result.append("ISOLATED HOUSE NODES (no incoming links and no available outgoing link)\n")
        val step29IsolatedHouses = (1..12).filter { house -> (step29IncomingCounts[house] ?: 0) == 0 && !step29OutgoingTargets.containsKey(house) }
        result.append(if (step29IsolatedHouses.isEmpty()) "None identified\n\n" else step29IsolatedHouses.joinToString { "House $it" } + "\n\n")

        result.append("CONNECTIVITY SUMMARY\n")
        result.append("Available direct lord-links: ${step29OutgoingTargets.size} of 12\n")
        result.append("Houses receiving 2 or more links: ${step29MultiLinkHouses.size}\n")
        result.append("Isolated nodes under the defined criteria: ${step29IsolatedHouses.size}\n")
        result.append("Step 29 note: connectivity is a structural description only; it does not indicate beneficence, maleficence, strength, or predictive certainty.\n")

        // STEP 30: BHAVA NETWORK STRUCTURAL CLASSIFICATION (DESCRIPTIVE)
        result.append("\n=============================\n")
        result.append("STEP 30 - BHAVA NETWORK STRUCTURAL CLASSIFICATION\n")
        result.append("=============================\n\n")
        result.append("Classifies houses by incoming lord-link count. These labels are organizational only.\n\n")

        val step30IncomingCounts = (1..12).associateWith { (step26LinksByDestination[it] ?: emptyList()).size }
        val step30HighConnectivity = (1..12).filter { (step30IncomingCounts[it] ?: 0) >= 3 }
        val step30ModerateConnectivity = (1..12).filter { (step30IncomingCounts[it] ?: 0) in 2..2 }
        val step30LowConnectivity = (1..12).filter { (step30IncomingCounts[it] ?: 0) == 1 }
        val step30NoIncoming = (1..12).filter { (step30IncomingCounts[it] ?: 0) == 0 }

        result.append("HIGH CONNECTIVITY (3 or more incoming links)\n")
        result.append(if (step30HighConnectivity.isEmpty()) "None identified\n\n" else step30HighConnectivity.joinToString { "House $it (${step30IncomingCounts[it]} links)" } + "\n\n")
        result.append("MODERATE CONNECTIVITY (2 incoming links)\n")
        result.append(if (step30ModerateConnectivity.isEmpty()) "None identified\n\n" else step30ModerateConnectivity.joinToString { "House $it (2 links)" } + "\n\n")
        result.append("LOW CONNECTIVITY (1 incoming link)\n")
        result.append(if (step30LowConnectivity.isEmpty()) "None identified\n\n" else step30LowConnectivity.joinToString { "House $it (1 link)" } + "\n\n")
        result.append("NO INCOMING LINK (0 incoming links)\n")
        result.append(if (step30NoIncoming.isEmpty()) "None identified\n\n" else step30NoIncoming.joinToString { "House $it" } + "\n\n")
        result.append("Step 30 note: this classification is based only on incoming-link counts and is not an astrological strength score or prediction.\n")

        // STEP 31: BHAVA NETWORK TOPOLOGY ANALYSIS (DESCRIPTIVE)
        result.append("\n=============================\n")
        result.append("STEP 31 - BHAVA NETWORK TOPOLOGY ANALYSIS\n")
        result.append("=============================\n\n")
        result.append("Source nodes, destination nodes, reciprocal links, and directed loops are summarized structurally. No scoring or prediction is applied.\n\n")

        val step31Edges = step29OutgoingTargets.filter { (source, target) -> source in 1..12 && target in 1..12 }
        val step31Sources = step31Edges.keys.sorted()
        val step31Destinations = step31Edges.values.toSet().sorted()

        result.append("SOURCE NODES (houses with available outgoing lord-links)\n")
        result.append(if (step31Sources.isEmpty()) "None identified\n\n" else step31Sources.joinToString { "House $it -> House ${step31Edges[it]}" } + "\n\n")

        result.append("DESTINATION NODES (houses receiving outgoing lord-links)\n")
        result.append(if (step31Destinations.isEmpty()) "None identified\n\n" else step31Destinations.joinToString { "House $it" } + "\n\n")

        val step31Bidirectional = mutableListOf<String>()
        for (a in 1..12) {
            val b = step31Edges[a] ?: continue
            if (b != a && step31Edges[b] == a && a < b) step31Bidirectional.add("House $a <-> House $b")
        }
        result.append("BIDIRECTIONAL LINKS (reciprocal direct connections)\n")
        result.append(if (step31Bidirectional.isEmpty()) "None identified\n\n" else step31Bidirectional.joinToString("\n") + "\n\n")

        // Find directed cycles in the single-outgoing-edge network, avoiding duplicate cycle reports.
        val step31Cycles = mutableListOf<List<Int>>()
        val step31CycleKeys = mutableSetOf<String>()
        for (startNode in 1..12) {
            val path = mutableListOf<Int>()
            val indexInPath = mutableMapOf<Int, Int>()
            var current: Int? = startNode
            while (current != null && current in 1..12 && !indexInPath.containsKey(current)) {
                indexInPath[current] = path.size
                path.add(current)
                current = step31Edges[current]
            }
            if (current != null && indexInPath.containsKey(current)) {
                val cycle = path.subList(indexInPath[current]!!, path.size).toList()
                if (cycle.isNotEmpty()) {
                    val canonical = cycle.indices.map { offset -> cycle.drop(offset) + cycle.take(offset) }.minBy { it.joinToString(",") }
                    val key = canonical.joinToString(",")
                    if (step31CycleKeys.add(key)) step31Cycles.add(canonical)
                }
            }
        }
        result.append("DIRECTED NETWORK LOOPS (cycles in house-lord destinations)\n")
        result.append(if (step31Cycles.isEmpty()) "None identified\n\n" else step31Cycles.joinToString("\n") { cycle -> cycle.joinToString(" -> ") { "House $it" } + " -> House ${cycle.first()}" } + "\n\n")

        result.append("TOPOLOGY SUMMARY\n")
        result.append("Source nodes: ${step31Sources.size}\n")
        result.append("Distinct destination nodes: ${step31Destinations.size}\n")
        result.append("Reciprocal link pairs: ${step31Bidirectional.size}\n")
        result.append("Directed loop patterns: ${step31Cycles.size}\n")
        result.append("Step 31 note: topology labels describe connection structure only and do not imply astrological strength, outcomes, or predictive certainty.\n")

        // STEP 32: BHAVA NETWORK PATH ANALYSIS (DESCRIPTIVE)
        result.append("\n=============================\n")
        result.append("STEP 32 - BHAVA NETWORK PATH ANALYSIS\n")
        result.append("=============================\n\n")
        result.append("Direct paths, two-step paths, and reachability are summarized from the house-lord network. No scoring or prediction is applied.\n\n")

        val step32Edges = step29OutgoingTargets.filter { (source, target) -> source in 1..12 && target in 1..12 }
        result.append("DIRECT PATHS (one-step connections)\n")
        result.append(if (step32Edges.isEmpty()) "None identified\n\n" else step32Edges.entries.sortedBy { it.key }.joinToString("\n") { "House ${it.key} -> House ${it.value}" } + "\n\n")

        val step32TwoStepPaths = mutableListOf<String>()
        for (source in 1..12) {
            val intermediate = step32Edges[source] ?: continue
            val destination = step32Edges[intermediate] ?: continue
            step32TwoStepPaths.add("House $source -> House $intermediate -> House $destination")
        }
        result.append("TWO-STEP PATHS (one intermediate house)\n")
        result.append(if (step32TwoStepPaths.isEmpty()) "None identified\n\n" else step32TwoStepPaths.distinct().joinToString("\n") + "\n\n")

        val step32Reachability = mutableMapOf<Int, List<Int>>()
        for (source in 1..12) {
            val reached = mutableListOf<Int>()
            val visited = mutableSetOf<Int>()
            var current = step32Edges[source]
            while (current != null && current in 1..12 && visited.add(current)) {
                reached.add(current)
                current = step32Edges[current]
            }
            step32Reachability[source] = reached
        }
        result.append("REACHABILITY (houses reachable by following lord-links)\n")
        for (source in 1..12) {
            val reached = step32Reachability[source] ?: emptyList()
            result.append("House $source reaches: ${if (reached.isEmpty()) "None" else reached.joinToString { "House $it" }}\n")
        }
        result.append("\nPATH SUMMARY\n")
        result.append("Direct paths: ${step32Edges.size}\n")
        result.append("Two-step paths: ${step32TwoStepPaths.distinct().size}\n")
        result.append("Reachability rows: ${step32Reachability.size}\n")
        result.append("Step 32 note: path and reachability descriptions reflect the directed house-lord network only; they do not imply astrological strength, outcomes, or predictive certainty.\n")

        // STEP 33: BHAVA NETWORK INFLUENCE PROPAGATION (STRUCTURAL ONLY)
        result.append("\n=============================\n")
        result.append("STEP 33 - BHAVA NETWORK INFLUENCE PROPAGATION\n")
        result.append("=============================\n\n")
        result.append("Direct and indirect propagation chains are described by traversing house-lord links. No influence strength, positive/negative interpretation, score, or prediction is applied.\n\n")

        val step33PropagationChains = mutableMapOf<Int, List<Int>>()
        val step33Termination = mutableMapOf<Int, String>()
        for (source in 1..12) {
            val chain = mutableListOf<Int>()
            val visited = mutableSetOf<Int>()
            visited.add(source)
            var current = step32Edges[source]
            var termination = "No outgoing link"
            while (current != null && current in 1..12) {
                if (!visited.add(current)) {
                    chain.add(current)
                    termination = "Loop detected at House $current"
                    break
                }
                chain.add(current)
                if (chain.size >= 12) {
                    termination = "Traversal limit reached"
                    break
                }
                val next = step32Edges[current]
                if (next == null) {
                    termination = "Chain ends at House $current"
                    break
                }
                current = next
            }
            if (chain.isEmpty() && source in step32Edges) termination = "Invalid or unavailable destination"
            step33PropagationChains[source] = chain
            step33Termination[source] = termination
        }

        result.append("LEVEL 1 - DIRECT LINKS\n")
        result.append(if (step32Edges.isEmpty()) "None identified\n\n" else step32Edges.entries.sortedBy { it.key }.joinToString("\n") { "House ${it.key} -> House ${it.value}" } + "\n\n")

        result.append("PROPAGATION CHAINS (direct and indirect structural links)\n")
        for (source in 1..12) {
            val chain = step33PropagationChains[source] ?: emptyList()
            result.append("House $source: ${if (chain.isEmpty()) "No propagation chain" else (listOf(source) + chain).joinToString(" -> ") { "House $it" }}\n")
        }
        result.append("\nCHAIN TERMINATION\n")
        for (source in 1..12) {
            result.append("House $source: ${step33Termination[source] ?: "Unavailable"}\n")
        }
        result.append("\nPROPAGATION SUMMARY\n")
        result.append("Chains analyzed: ${step33PropagationChains.size}\n")
        result.append("Chains with at least one indirect step: ${step33PropagationChains.values.count { it.size >= 2 }}\n")
        result.append("Chains with loop detection: ${step33Termination.values.count { it.contains("Loop detected") }}\n")
        result.append("Step 33 note: propagation is a graph traversal of house-lord links only and does not establish astrological strength, causation, outcomes, or predictive certainty.\n")

        // STEP 34: BHAVA NETWORK DEPENDENCY ANALYSIS (STRUCTURAL ONLY)
        result.append("\n=============================\n")
        result.append("STEP 34 - BHAVA NETWORK DEPENDENCY ANALYSIS\n")
        result.append("=============================\n\n")
        result.append("Dependency is summarized from the directed house-lord link network. This is structural only; no strength, outcome, or prediction is inferred.\n\n")

        val step34PrimaryDependency = mutableMapOf<Int, Int?>()
        val step34DependencyChains = mutableMapOf<Int, List<Int>>()
        val step34TerminalNodes = mutableMapOf<Int, Int?>()
        for (source in 1..12) {
            val direct = step32Edges[source]
            step34PrimaryDependency[source] = direct
            val chain = mutableListOf<Int>()
            val visited = mutableSetOf(source)
            var current = direct
            while (current != null && current in 1..12 && visited.add(current) && chain.size < 12) {
                chain.add(current)
                current = step32Edges[current]
            }
            step34DependencyChains[source] = chain
            step34TerminalNodes[source] = chain.lastOrNull()
        }

        result.append("PRIMARY DEPENDENCY (direct link)\n")
        for (source in 1..12) {
            val direct = step34PrimaryDependency[source]
            result.append("House $source: ${direct?.let { "depends structurally on House $it" } ?: "No direct link"}\n")
        }

        result.append("\nSECONDARY DEPENDENCY (indirect chain)\n")
        for (source in 1..12) {
            val chain = step34DependencyChains[source] ?: emptyList()
            val indirect = chain.drop(1)
            result.append("House $source: ${if (indirect.isEmpty()) "No secondary dependency identified" else indirect.joinToString(" -> ") { "House $it" }}\n")
        }

        result.append("\nDEPENDENCY CHAINS\n")
        for (source in 1..12) {
            val chain = step34DependencyChains[source] ?: emptyList()
            result.append("House $source: ${if (chain.isEmpty()) "No chain" else (listOf(source) + chain).joinToString(" -> ") { "House $it" }}\n")
        }

        val step34SharedDependencies = step34TerminalNodes.entries
            .filter { it.value != null }
            .groupBy { it.value!! }
            .filterValues { it.size > 1 }
        result.append("\nSHARED DEPENDENCY (common terminal nodes)\n")
        if (step34SharedDependencies.isEmpty()) {
            result.append("No shared terminal dependency groups identified\n")
        } else {
            for ((destination, sources) in step34SharedDependencies.toSortedMap()) {
                result.append("House $destination is a common terminal node for: ${sources.map { it.key }.sorted().joinToString { "House $it" }}\n")
            }
        }

        result.append("\nDEPENDENCY SUMMARY\n")
        result.append("House nodes analyzed: 12\n")
        result.append("Direct dependencies identified: ${step34PrimaryDependency.values.count { it != null }}\n")
        result.append("Chains with indirect dependency: ${step34DependencyChains.values.count { it.size >= 2 }}\n")
        result.append("Shared terminal groups: ${step34SharedDependencies.size}\n")
        result.append("Step 34 note: dependency labels describe directed graph relationships only and do not imply causal, beneficial/adverse, or predictive effects.\n")

        // STEP 35: BHAVA NETWORK CENTRALITY ANALYSIS (STRUCTURAL ONLY)
        result.append("\n=============================\n")
        result.append("STEP 35 - BHAVA NETWORK CENTRALITY ANALYSIS\n")
        result.append("=============================\n\n")
        result.append("Centrality measures describe connectivity in the directed house-link network only.\n\n")

        val step35InDegree = (1..12).associateWith { house ->
            step32Edges.values.count { destination -> destination == house }
        }
        val step35OutDegree = (1..12).associateWith { house ->
            if (step32Edges[house] != null && step32Edges[house] in 1..12) 1 else 0
        }
        val step35MaximumInDegree = step35InDegree.values.maxOrNull() ?: 0
        val step35CentralHouses = step35InDegree.entries
            .filter { it.value == step35MaximumInDegree && it.value > 0 }
            .map { it.key }
            .sorted()
        val step35NoIncomingLinks = step35InDegree.entries
            .filter { it.value == 0 }
            .map { it.key }
            .sorted()

        result.append("IN-DEGREE (incoming direct links)\n")
        for (house in 1..12) {
            result.append("House $house: ${step35InDegree[house] ?: 0} incoming link(s)\n")
        }

        result.append("\nOUT-DEGREE (outgoing direct links)\n")
        for (house in 1..12) {
            result.append("House $house: ${step35OutDegree[house] ?: 0} outgoing link(s)\n")
        }

        result.append("\nNETWORK HUB(S) - MAXIMUM IN-DEGREE\n")
        result.append(if (step35CentralHouses.isEmpty()) {
            "No incoming-link hub identified\n"
        } else {
            step35CentralHouses.joinToString(", ") { "House $it" } + " with $step35MaximumInDegree incoming link(s)\n"
        })

        result.append("\nHOUSES WITH ZERO INCOMING LINKS\n")
        result.append(if (step35NoIncomingLinks.isEmpty()) {
            "None\n"
        } else {
            step35NoIncomingLinks.joinToString(", ") { "House $it" } + "\n"
        })

        result.append("\nCENTRALITY SUMMARY\n")
        result.append("House nodes analyzed: 12\n")
        result.append("Valid direct links: ${step32Edges.count { it.value != null && it.value in 1..12 }}\n")
        result.append("Maximum incoming links for any house: $step35MaximumInDegree\n")
        result.append("Hub house(s): ${if (step35CentralHouses.isEmpty()) "None" else step35CentralHouses.joinToString(", ") { "House $it" }}\n")
        result.append("Zero-incoming house count: ${step35NoIncomingLinks.size}\n")
        result.append("Step 35 note: centrality is a descriptive network-connectivity measure only; it does not imply astrological strength, causation, outcomes, or predictive certainty.\n")

        // STEP 36: BHAVA NETWORK CLUSTER ANALYSIS (STRUCTURAL ONLY)
        result.append("\n=============================\n")
        result.append("STEP 36 - BHAVA NETWORK CLUSTER ANALYSIS\n")
        result.append("=============================\n\n")
        result.append("Clusters are weakly connected groups in the house-link network, treating links as undirected for grouping only. No score or prediction is applied.\n\n")

        val step36Adjacency = (1..12).associateWith { mutableSetOf<Int>() }.toMutableMap()
        for ((source, destination) in step32Edges) {
            if (source in 1..12 && destination in 1..12) {
                step36Adjacency[source]?.add(destination)
                step36Adjacency[destination]?.add(source)
            }
        }
        val step36Visited = mutableSetOf<Int>()
        val step36Clusters = mutableListOf<List<Int>>()
        for (start in 1..12) {
            if (start in step36Visited) continue
            val queue = mutableListOf(start)
            val cluster = mutableListOf<Int>()
            step36Visited.add(start)
            while (queue.isNotEmpty()) {
                val node = queue.removeAt(0)
                cluster.add(node)
                for (neighbor in (step36Adjacency[node] ?: emptySet()).sorted()) {
                    if (step36Visited.add(neighbor)) queue.add(neighbor)
                }
            }
            step36Clusters.add(cluster.sorted())
        }

        result.append("WEAKLY CONNECTED CLUSTERS\n")
        for ((index, cluster) in step36Clusters.withIndex()) {
            result.append("Cluster ${index + 1}: ${cluster.joinToString { "House $it" }}\n")
        }

        val step36Isolated = step36Clusters.filter { cluster ->
            cluster.size == 1 && (step36Adjacency[cluster.first()]?.isEmpty() ?: true)
        }.map { it.first() }
        result.append("\nISOLATED HOUSE NODES\n")
        result.append(if (step36Isolated.isEmpty()) "None\n" else step36Isolated.joinToString { "House $it" } + "\n")

        result.append("CLUSTER SUMMARY\n")
        result.append("Cluster count: ${step36Clusters.size}\n")
        result.append("Largest cluster size: ${step36Clusters.maxOfOrNull { it.size } ?: 0}\n")
        result.append("Isolated nodes: ${step36Isolated.size}\n")
        result.append("Step 36 note: cluster grouping reflects undirected connectivity only; it does not imply astrological strength, causation, outcomes, or predictive certainty.\n")

        // STEP 37: BHAVA NETWORK CLUSTER COHESION ANALYSIS (STRUCTURAL ONLY)
        result.append("\n=============================\n")
        result.append("STEP 37 - BHAVA NETWORK CLUSTER COHESION ANALYSIS\n")
        result.append("=============================\n\n")
        result.append("Descriptive assessment of within-cluster and between-cluster links; no scoring or prediction is applied.\n\n")

        val step37ClusterOfHouse = mutableMapOf<Int, Int>()
        for ((clusterIndex, cluster) in step36Clusters.withIndex()) {
            for (house in cluster) step37ClusterOfHouse[house] = clusterIndex
        }
        val step37UniqueEdges = step32Edges.mapNotNull { (source, destination) ->
            if (source in 1..12 && destination in 1..12 && source != destination) {
                Pair(minOf(source, destination), maxOf(source, destination))
            } else null
        }.toSet()
        var step37InterClusterEdges = 0
        for ((a, b) in step37UniqueEdges) {
            if (step37ClusterOfHouse[a] != step37ClusterOfHouse[b]) step37InterClusterEdges++
        }
        result.append("CLUSTER COHESION DETAILS\n")
        for ((index, cluster) in step36Clusters.withIndex()) {
            val members = cluster.toSet()
            val internalEdges = step37UniqueEdges.count { (a, b) -> a in members && b in members }
            val possibleEdges = cluster.size * (cluster.size - 1) / 2
            val density = if (possibleEdges > 0) internalEdges.toDouble() / possibleEdges else 0.0
            result.append("Cluster ${index + 1}: ${cluster.joinToString { "House $it" }}\n")
            result.append("  Internal unique links: $internalEdges\n")
            result.append("  Possible undirected links: $possibleEdges\n")
            result.append("  Link density: ${String.format(Locale.US, "%.3f", density)}\n")
        }
        result.append("\nINTER-CLUSTER LINKS\n")
        result.append("Unique links crossing cluster boundaries: $step37InterClusterEdges\n")
        result.append("Step 37 note: cluster cohesion and density are descriptive graph properties only; they do not indicate astrological strength, causation, outcomes, or predictive certainty.\n")

        // STEP 38: BHAVA NETWORK BRIDGE / ARTICULATION NODE ANALYSIS (STRUCTURAL ONLY)
        result.append("\n=============================\n")
        result.append("STEP 38 - BHAVA NETWORK BRIDGE / ARTICULATION NODE ANALYSIS\n")
        result.append("=============================\n\n")
        result.append("Identifies house nodes whose removal would increase the number of connected components in the undirected network.\n\n")

        val step38Discovery = mutableMapOf<Int, Int>()
        val step38Low = mutableMapOf<Int, Int>()
        val step38Parent = mutableMapOf<Int, Int>()
        val step38Articulation = mutableSetOf<Int>()
        var step38Time = 0
        fun step38Dfs(node: Int) {
            step38Time++
            step38Discovery[node] = step38Time
            step38Low[node] = step38Time
            var children = 0
            for (neighbor in (step36Adjacency[node] ?: emptySet()).sorted()) {
                if (neighbor !in step38Discovery) {
                    children++
                    step38Parent[neighbor] = node
                    step38Dfs(neighbor)
                    step38Low[node] = minOf(step38Low[node] ?: step38Time, step38Low[neighbor] ?: step38Time)
                    if (node !in step38Parent && children > 1) step38Articulation.add(node)
                    if (node in step38Parent && (step38Low[neighbor] ?: step38Time) >= (step38Discovery[node] ?: step38Time)) step38Articulation.add(node)
                } else if (neighbor != step38Parent[node]) {
                    step38Low[node] = minOf(step38Low[node] ?: step38Time, step38Discovery[neighbor] ?: step38Time)
                }
            }
        }
        for (node in 1..12) if (node !in step38Discovery) step38Dfs(node)

        result.append("ARTICULATION / BRIDGE-NODE HOUSES\n")
        result.append(if (step38Articulation.isEmpty()) "None identified\n" else step38Articulation.sorted().joinToString { "House $it" } + "\n")
        result.append("\nSTRUCTURAL SUMMARY\n")
        result.append("Articulation-node count: ${step38Articulation.size}\n")
        result.append("These nodes are structural connectors in the undirected graph under this model.\n")
        result.append("Step 38 note: graph separation properties are descriptive only and do not indicate astrological strength, causation, outcomes, or predictive certainty.\n")


        // STEP 39: BHAVA NETWORK BRIDGE-LINK ANALYSIS (STRUCTURAL ONLY)
        result.append("\n=============================\n")
        result.append("STEP 39 - BHAVA NETWORK BRIDGE-LINK ANALYSIS\n")
        result.append("=============================\n\n")
        result.append("Identifies undirected connections whose removal would increase the number of connected components.\n\n")

        val step39Discovery = mutableMapOf<Int, Int>()
        val step39Low = mutableMapOf<Int, Int>()
        val step39Parent = mutableMapOf<Int, Int>()
        val step39Bridges = mutableListOf<Pair<Int, Int>>()
        var step39Time = 0

        fun step39Dfs(node: Int) {
            step39Time++
            step39Discovery[node] = step39Time
            step39Low[node] = step39Time
            for (neighbor in (step36Adjacency[node] ?: emptySet()).sorted()) {
                if (neighbor !in step39Discovery) {
                    step39Parent[neighbor] = node
                    step39Dfs(neighbor)
                    step39Low[node] = minOf(step39Low[node] ?: step39Time, step39Low[neighbor] ?: step39Time)
                    if ((step39Low[neighbor] ?: step39Time) > (step39Discovery[node] ?: step39Time)) {
                        step39Bridges.add(minOf(node, neighbor) to maxOf(node, neighbor))
                    }
                } else if (neighbor != step39Parent[node]) {
                    step39Low[node] = minOf(step39Low[node] ?: step39Time, step39Discovery[neighbor] ?: step39Time)
                }
            }
        }

        for (node in 1..12) if (node !in step39Discovery) step39Dfs(node)
        val step39UniqueBridges = step39Bridges.distinct().sortedWith(compareBy<Pair<Int, Int>> { it.first }.thenBy { it.second })

        result.append("BRIDGE LINKS\n")
        result.append(if (step39UniqueBridges.isEmpty()) "None identified\n" else step39UniqueBridges.joinToString("\n") { "House ${it.first} <-> House ${it.second}" } + "\n")
        result.append("\nSTRUCTURAL SUMMARY\n")
        result.append("Bridge-link count: ${step39UniqueBridges.size}\n")
        result.append("Bridge links are connections whose removal separates part of this undirected graph.\n")
        result.append("Step 39 note: this is descriptive graph structure only; it does not indicate astrological strength, causation, outcomes, or predictive certainty.\n")

        // STEP 40: BHAVA NETWORK LINK REDUNDANCY ANALYSIS (STRUCTURAL ONLY)
        result.append("\n=============================\n")
        result.append("STEP 40 - BHAVA NETWORK LINK REDUNDANCY ANALYSIS\n")
        result.append("=============================\n\n")
        result.append("Classifies each unique undirected network link by whether it is a bridge-link or has an alternate route in the graph.\n\n")

        val step40AllLinks = mutableListOf<Pair<Int, Int>>()
        for (node in 1..12) {
            for (neighbor in (step36Adjacency[node] ?: emptySet()).sorted()) {
                if (node < neighbor) step40AllLinks.add(node to neighbor)
            }
        }
        val step40UniqueLinks = step40AllLinks.distinct().sortedWith(compareBy<Pair<Int, Int>> { it.first }.thenBy { it.second })
        val step40RedundantLinks = step40UniqueLinks.filter { it !in step39UniqueBridges }
        val step40BridgeLinks = step40UniqueLinks.filter { it in step39UniqueBridges }

        result.append("LINKS WITH ALTERNATE ROUTES (NON-BRIDGE)\n")
        result.append(if (step40RedundantLinks.isEmpty()) "None identified\n" else step40RedundantLinks.joinToString("\n") { "House ${it.first} <-> House ${it.second}" } + "\n")
        result.append("\nBRIDGE LINKS (NO ALTERNATE ROUTE)\n")
        result.append(if (step40BridgeLinks.isEmpty()) "None identified\n" else step40BridgeLinks.joinToString("\n") { "House ${it.first} <-> House ${it.second}" } + "\n")
        result.append("\nSTRUCTURAL SUMMARY\n")
        result.append("Unique undirected link count: ${step40UniqueLinks.size}\n")
        result.append("Links with alternate routes: ${step40RedundantLinks.size}\n")
        result.append("Bridge links: ${step40BridgeLinks.size}\n")
        result.append("Alternate-route links are not bridges in this undirected graph; this is a graph-topology description only, not astrological strength, causation, outcome, or prediction.\n")

        // STEP 41: BHAVA NETWORK BICONNECTED COMPONENT ANALYSIS (STRUCTURAL ONLY)
        result.append("\n=============================\n")
        result.append("STEP 41 - BHAVA NETWORK BICONNECTED COMPONENT ANALYSIS\n")
        result.append("=============================\n\n")
        result.append("Identifies vertex-biconnected blocks in the undirected graph using DFS low-link values and an edge stack.\n\n")

        val step41Discovery = mutableMapOf<Int, Int>()
        val step41Low = mutableMapOf<Int, Int>()
        val step41EdgeStack = mutableListOf<Pair<Int, Int>>()
        val step41Blocks = mutableListOf<Set<Int>>()
        var step41Time = 0

        fun step41Dfs(node: Int, parent: Int) {
            step41Time++
            step41Discovery[node] = step41Time
            step41Low[node] = step41Time
            var step41Children = 0
            for (neighbor in (step36Adjacency[node] ?: emptySet()).sorted()) {
                if (neighbor !in step41Discovery) {
                    step41Children++
                    step41EdgeStack.add(node to neighbor)
                    step41Dfs(neighbor, node)
                    step41Low[node] = minOf(step41Low[node] ?: step41Time, step41Low[neighbor] ?: step41Time)
                    if ((step41Low[neighbor] ?: step41Time) >= (step41Discovery[node] ?: step41Time)) {
                        val step41BlockEdges = mutableListOf<Pair<Int, Int>>()
                        while (step41EdgeStack.isNotEmpty()) {
                            val edge = step41EdgeStack.removeAt(step41EdgeStack.lastIndex)
                            step41BlockEdges.add(edge)
                            if (edge.first == node && edge.second == neighbor) break
                            if (edge.first == neighbor && edge.second == node) break
                        }
                        val step41BlockNodes = step41BlockEdges.flatMap { listOf(it.first, it.second) }.toSet()
                        if (step41BlockNodes.isNotEmpty()) step41Blocks.add(step41BlockNodes)
                    }
                } else if (neighbor != parent && (step41Discovery[neighbor] ?: 0) < (step41Discovery[node] ?: 0)) {
                    step41EdgeStack.add(node to neighbor)
                    step41Low[node] = minOf(step41Low[node] ?: step41Time, step41Discovery[neighbor] ?: step41Time)
                }
            }
        }

        for (node in 1..12) {
            if (node !in step41Discovery) {
                if ((step36Adjacency[node] ?: emptySet()).isEmpty()) {
                    step41Blocks.add(setOf(node))
                } else {
                    step41Dfs(node, -1)
                    if (step41EdgeStack.isNotEmpty()) {
                        val step41RemainingEdges = step41EdgeStack.toList()
                        step41EdgeStack.clear()
                        val step41RemainingNodes = step41RemainingEdges.flatMap { listOf(it.first, it.second) }.toSet()
                        if (step41RemainingNodes.isNotEmpty()) step41Blocks.add(step41RemainingNodes)
                    }
                }
            }
        }

        val step41UniqueBlocks = step41Blocks.distinct().sortedBy { it.minOrNull() ?: 0 }
        result.append("BICONNECTED BLOCKS\n")
        result.append(if (step41UniqueBlocks.isEmpty()) "None identified\n" else step41UniqueBlocks.mapIndexed { index, block ->
            "Block ${index + 1}: " + block.sorted().joinToString(", ") { "House $it" }
        }.joinToString("\n") + "\n")
        result.append("\nSTRUCTURAL SUMMARY\n")
        result.append("Biconnected block count: ${step41UniqueBlocks.size}\n")
        result.append("Largest block size: ${step41UniqueBlocks.maxOfOrNull { it.size } ?: 0} houses\n")
        result.append("This block decomposition describes graph topology only; it does not indicate astrological strength, causation, outcome, or prediction.\n")

        // STEP 42: BHAVA BLOCK-CUT TREE ANALYSIS (STRUCTURAL ONLY)
        result.append("\n=============================\n")
        result.append("STEP 42 - BHAVA BLOCK-CUT TREE ANALYSIS\n")
        result.append("=============================\n\n")
        result.append("Constructs the block-cut representation linking biconnected blocks to articulation houses. This is a structural graph representation only.\n\n")

        val step42ArticulationHouses = step38Articulation.sorted()
        val step42BlockCutLinks = mutableListOf<Pair<Int, Int>>()
        for (articulationHouse in step42ArticulationHouses) {
            for (blockIndex in step41UniqueBlocks.indices) {
                if (articulationHouse in step41UniqueBlocks[blockIndex]) {
                    step42BlockCutLinks.add((blockIndex + 1) to articulationHouse)
                }
            }
        }

        result.append("ARTICULATION HOUSE NODES\n")
        result.append(if (step42ArticulationHouses.isEmpty()) "None identified\n" else step42ArticulationHouses.joinToString { "House $it" } + "\n")

        result.append("BLOCK-CUT CONNECTIONS (BLOCK -> ARTICULATION HOUSE)\n")
        result.append(if (step42BlockCutLinks.isEmpty()) "None identified\n" else step42BlockCutLinks.distinct().joinToString("\n") { (blockId, house) -> "Block $blockId <-> House $house" } + "\n")

        val step42BlocksConnectedToArticulation = step42BlockCutLinks.map { it.first }.toSet().size
        val step42BlockCutNodeCount = step41UniqueBlocks.size + step42ArticulationHouses.size
        result.append("BLOCK-CUT SUMMARY\n")
        result.append("Biconnected blocks: ${step41UniqueBlocks.size}\n")
        result.append("Articulation-house nodes: ${step42ArticulationHouses.size}\n")
        result.append("Block-articulation incidences: ${step42BlockCutLinks.distinct().size}\n")
        result.append("Blocks linked to articulation houses: $step42BlocksConnectedToArticulation\n")
        result.append("Total block-cut representation nodes: $step42BlockCutNodeCount\n")
        result.append("Step 42 note: block-cut representation describes connectivity structure only and does not indicate astrological strength, causation, outcome, or prediction.\n")

        // STEP 43: BLOCK-CUT REPRESENTATION TOPOLOGY METRICS (STRUCTURAL ONLY)
        result.append("\n=============================\n")
        result.append("STEP 43 - BLOCK-CUT REPRESENTATION TOPOLOGY METRICS\n")
        result.append("=============================\n\n")
        result.append("Measures degree, leaf nodes, branching nodes, and connected components in the block-cut representation. Structural graph metrics only.\n\n")

        val step43BlockCutAdjacency = mutableMapOf<String, MutableSet<String>>()
        for (blockIndex in step41UniqueBlocks.indices) {
            step43BlockCutAdjacency["B${blockIndex + 1}"] = mutableSetOf()
        }
        for (house in step42ArticulationHouses) {
            step43BlockCutAdjacency["H$house"] = mutableSetOf()
        }
        for ((blockId, house) in step42BlockCutLinks.distinct()) {
            val blockNode = "B$blockId"
            val houseNode = "H$house"
            step43BlockCutAdjacency[blockNode]?.add(houseNode)
            step43BlockCutAdjacency[houseNode]?.add(blockNode)
        }

        val step43Degrees = step43BlockCutAdjacency.mapValues { it.value.size }
        val step43Leaves = step43Degrees.filterValues { it == 1 }.keys.sorted()
        val step43BranchingNodes = step43Degrees.filterValues { it >= 3 }.keys.sorted()
        val step43Visited = mutableSetOf<String>()
        val step43Components = mutableListOf<Set<String>>()
        for (node in step43BlockCutAdjacency.keys.sorted()) {
            if (node !in step43Visited) {
                val queue = ArrayDeque<String>()
                val component = mutableSetOf<String>()
                queue.add(node)
                step43Visited.add(node)
                while (queue.isNotEmpty()) {
                    val current = queue.removeFirst()
                    component.add(current)
                    for (neighbor in (step43BlockCutAdjacency[current] ?: emptySet()).sorted()) {
                        if (neighbor !in step43Visited) {
                            step43Visited.add(neighbor)
                            queue.add(neighbor)
                        }
                    }
                }
                step43Components.add(component)
            }
        }
        val step43MaximumDegree = step43Degrees.values.maxOrNull() ?: 0
        val step43DegreeOneCount = step43Leaves.size
        val step43DegreeZeroCount = step43Degrees.count { it.value == 0 }

        result.append("BLOCK-CUT NODE DEGREES\n")
        result.append(if (step43Degrees.isEmpty()) "No nodes\n" else step43Degrees.toSortedMap().entries.joinToString("\n") { "${it.key}: degree ${it.value}" } + "\n")
        result.append("\nLEAF NODES (DEGREE 1)\n")
        result.append(if (step43Leaves.isEmpty()) "None identified\n" else step43Leaves.joinToString(", ") + "\n")
        result.append("\nBRANCHING NODES (DEGREE >= 3)\n")
        result.append(if (step43BranchingNodes.isEmpty()) "None identified\n" else step43BranchingNodes.joinToString(", ") + "\n")
        result.append("\nBLOCK-CUT COMPONENTS\n")
        result.append(if (step43Components.isEmpty()) "None\n" else step43Components.mapIndexed { index, component -> "Component ${index + 1}: " + component.sorted().joinToString(", ") }.joinToString("\n") + "\n")
        result.append("\nSTEP 43 SUMMARY\n")
        result.append("Representation node count: ${step43BlockCutAdjacency.size}\n")
        result.append("Connected component count: ${step43Components.size}\n")
        result.append("Degree-1 leaf count: $step43DegreeOneCount\n")
        result.append("Degree-0 isolated node count: $step43DegreeZeroCount\n")
        result.append("Branching node count (degree >= 3): ${step43BranchingNodes.size}\n")
        result.append("Maximum representation-node degree: $step43MaximumDegree\n")
        result.append("Step 43 note: these are descriptive graph-topology metrics only; they do not indicate astrological strength, causation, outcome, or prediction.\n")

        // STEP 44: BLOCK-CUT GRAPH DISTANCE AND CENTRALITY METRICS (STRUCTURAL ONLY)
        result.append("\n=============================\n")
        result.append("STEP 44 - BLOCK-CUT GRAPH DISTANCE AND CENTRALITY METRICS\n")
        result.append("=============================\n\n")
        result.append("Calculates shortest-path distances, graph diameter within connected components, and descriptive closeness values for block-cut representation nodes. Structural graph metrics only.\n\n")

        val step44DistanceMaps = mutableMapOf<String, Map<String, Int>>()
        for (sourceNode in step43BlockCutAdjacency.keys.sorted()) {
            val distances = mutableMapOf(sourceNode to 0)
            val queue = ArrayDeque<String>()
            queue.add(sourceNode)
            while (queue.isNotEmpty()) {
                val current = queue.removeFirst()
                for (neighbor in (step43BlockCutAdjacency[current] ?: emptySet()).sorted()) {
                    if (neighbor !in distances) {
                        distances[neighbor] = distances[current]!! + 1
                        queue.add(neighbor)
                    }
                }
            }
            step44DistanceMaps[sourceNode] = distances
        }

        var step44Diameter = 0
        var step44LongestPair = "None"
        var step44ReachablePairCount = 0
        for ((sourceNode, distances) in step44DistanceMaps) {
            for ((targetNode, distance) in distances) {
                if (sourceNode < targetNode) {
                    step44ReachablePairCount++
                    if (distance > step44Diameter) {
                        step44Diameter = distance
                        step44LongestPair = "$sourceNode - $targetNode"
                    }
                }
            }
        }

        val step44Closeness = step44DistanceMaps.mapValues { (_, distances) ->
            val reachable = distances.size - 1
            val distanceSum = distances.values.sum()
            if (reachable <= 0 || distanceSum <= 0) 0.0 else reachable.toDouble() / distanceSum.toDouble()
        }
        val step44RankedCloseness = step44Closeness.entries.sortedWith(
            compareByDescending<Map.Entry<String, Double>> { it.value }.thenBy { it.key }
        )
        val step44AverageDistance = if (step44ReachablePairCount > 0) {
            step44DistanceMaps.values.sumOf { distances -> distances.values.sum() }.toDouble() / (step44ReachablePairCount * 2).toDouble()
        } else 0.0

        result.append("SHORTEST-PATH / DISTANCE SUMMARY\n")
        result.append("Reachable unordered node pairs: $step44ReachablePairCount\n")
        result.append("Maximum shortest-path distance (diameter across components): $step44Diameter\n")
        result.append("Longest-distance node pair: $step44LongestPair\n")
        result.append("Average shortest-path distance across reachable pairs: ${String.format(Locale.US, "%.4f", step44AverageDistance)}\n")
        result.append("\nNODE CLOSENESS (REACHABLE-NODE NORMALIZED)\n")
        result.append(if (step44RankedCloseness.isEmpty()) "No nodes\n" else step44RankedCloseness.joinToString("\n") { "${it.key}: ${String.format(Locale.US, "%.4f", it.value)}" } + "\n")
        result.append("\nSTEP 44 SUMMARY\n")
        result.append("Nodes evaluated: ${step44DistanceMaps.size}\n")
        result.append("Reachable unordered node pairs: $step44ReachablePairCount\n")
        result.append("Graph diameter metric: $step44Diameter\n")
        result.append("Step 44 note: shortest paths and closeness are descriptive graph-topology metrics only; they do not indicate astrological strength, causation, outcome, or prediction.\n")

        // STEP 45: COMPONENT ECCENTRICITY, RADIUS, CENTER AND PERIPHERY (STRUCTURAL ONLY)
        result.append("\n=============================\n")
        result.append("STEP 45 - COMPONENT ECCENTRICITY, RADIUS, CENTER AND PERIPHERY\n")
        result.append("=============================\n\n")
        result.append("Computes each representation node's eccentricity within its reachable component, and identifies component radius, center and periphery. Structural-only metrics.\n\n")

        val step45Eccentricity = step44DistanceMaps.mapValues { (_, distances) ->
            if (distances.isEmpty()) 0 else distances.values.maxOrNull() ?: 0
        }
        val step45RankedEccentricity = step45Eccentricity.entries.sortedWith(
            compareBy<Map.Entry<String, Int>> { it.value }.thenBy { it.key }
        )
        val step45Unassigned = step44DistanceMaps.keys.toMutableSet()
        val step45ComponentSummaries = mutableListOf<String>()
        var step45ComponentIndex = 0
        while (step45Unassigned.isNotEmpty()) {
            val seed = step45Unassigned.sorted().first()
            val componentNodes = (step44DistanceMaps[seed]?.keys ?: setOf(seed)).toSet()
            step45Unassigned.removeAll(componentNodes)
            step45ComponentIndex++
            val componentEcc = componentNodes.mapNotNull { node -> step45Eccentricity[node]?.let { node to it } }.toMap()
            val radius = componentEcc.values.minOrNull() ?: 0
            val peripheralEcc = componentEcc.values.maxOrNull() ?: 0
            val centers = componentEcc.filterValues { it == radius }.keys.sorted()
            val periphery = componentEcc.filterValues { it == peripheralEcc }.keys.sorted()
            step45ComponentSummaries.add(
                "Component $step45ComponentIndex: nodes=${componentNodes.size}, radius=$radius, center=${centers.joinToString(", ")}, periphery=${periphery.joinToString(", ")}, maximum eccentricity=$peripheralEcc"
            )
        }

        result.append("NODE ECCENTRICITY (WITHIN REACHABLE COMPONENT)\n")
        result.append(if (step45RankedEccentricity.isEmpty()) "No nodes\n" else step45RankedEccentricity.joinToString("\n") { "${it.key}: ${it.value}" } + "\n")
        result.append("\nCOMPONENT RADIUS / CENTER / PERIPHERY\n")
        result.append(if (step45ComponentSummaries.isEmpty()) "No components\n" else step45ComponentSummaries.joinToString("\n") + "\n")
        result.append("\nSTEP 45 SUMMARY\n")
        result.append("Nodes evaluated: ${step45Eccentricity.size}\n")
        result.append("Connected components summarized: $step45ComponentIndex\n")
        result.append("Step 45 note: eccentricity, radius, center and periphery are descriptive graph-topology measures only; they do not indicate astrological strength, causation, outcome, or prediction.\n")

        // STEP 46: CONNECTED-COMPONENT DIAMETER AND DISTANCE PROFILE (STRUCTURAL ONLY)
        result.append("\n=============================\n")
        result.append("STEP 46 - CONNECTED-COMPONENT DIAMETER AND DISTANCE PROFILE\n")
        result.append("=============================\n\n")
        result.append("Reports component-wise diameter, average shortest-path distance, and reachable pair totals using the STEP 44 distance maps. Structural measures only.\n\n")

        val step46Unassigned = step44DistanceMaps.keys.toMutableSet()
        val step46Profiles = mutableListOf<String>()
        var step46ComponentIndex = 0
        while (step46Unassigned.isNotEmpty()) {
            val seed = step46Unassigned.sorted().first()
            val componentNodes = (step44DistanceMaps[seed]?.keys ?: setOf(seed)).toSet()
            step46Unassigned.removeAll(componentNodes)
            step46ComponentIndex++
            var componentDiameter = 0
            var componentPairCount = 0
            var componentDistanceSum = 0L
            var componentLongestPair = "None"
            for (source in componentNodes.sorted()) {
                val distances = step44DistanceMaps[source] ?: emptyMap()
                for ((target, distance) in distances) {
                    if (source < target && target in componentNodes) {
                        componentPairCount++
                        componentDistanceSum += distance.toLong()
                        if (distance > componentDiameter) {
                            componentDiameter = distance
                            componentLongestPair = "$source - $target"
                        }
                    }
                }
            }
            val componentAverage = if (componentPairCount > 0) componentDistanceSum.toDouble() / componentPairCount.toDouble() else 0.0
            step46Profiles.add(
                "Component $step46ComponentIndex: nodes=${componentNodes.size}, pairs=$componentPairCount, diameter=$componentDiameter, longest pair=$componentLongestPair, average distance=${String.format(Locale.US, "%.4f", componentAverage)}"
            )
        }

        result.append("COMPONENT DISTANCE PROFILES\n")
        result.append(if (step46Profiles.isEmpty()) "No components\n" else step46Profiles.joinToString("\n") + "\n")
        result.append("\nSTEP 46 SUMMARY\n")
        result.append("Components profiled: $step46ComponentIndex\n")
        result.append("Step 46 note: component-wise diameter and average distance are descriptive graph-topology measures only; they do not indicate astrological strength, causation, outcome, or prediction.\n")


        // STEP 47: COMPONENT-WISE DISTANCE DISTRIBUTION AND GLOBAL EFFICIENCY (STRUCTURAL ONLY)
        result.append("\n=============================\n")
        result.append("STEP 47 - COMPONENT DISTANCE DISTRIBUTION AND GLOBAL EFFICIENCY\n")
        result.append("=============================\n\n")
        result.append("Summarizes shortest-path distance frequencies and inverse-distance efficiency within reachable node pairs. Structural measures only.\n\n")

        val step47DistanceFrequency = sortedMapOf<Int, Int>()
        var step47ReachablePairs = 0
        var step47EfficiencySum = 0.0
        var step47ComponentIndex = 0
        val step47Unassigned = step44DistanceMaps.keys.toMutableSet()
        val step47ComponentLines = mutableListOf<String>()
        while (step47Unassigned.isNotEmpty()) {
            val seed = step47Unassigned.sorted().first()
            val componentNodes = (step44DistanceMaps[seed]?.keys ?: setOf(seed)).toSet()
            step47Unassigned.removeAll(componentNodes)
            step47ComponentIndex++
            var localPairs = 0
            var localEfficiency = 0.0
            val localFrequency = sortedMapOf<Int, Int>()
            for (source in componentNodes.sorted()) {
                val distances = step44DistanceMaps[source] ?: emptyMap()
                for ((target, distance) in distances) {
                    if (source < target && target in componentNodes && distance > 0) {
                        localPairs++
                        localFrequency[distance] = (localFrequency[distance] ?: 0) + 1
                        localEfficiency += 1.0 / distance.toDouble()
                    }
                }
            }
            step47ReachablePairs += localPairs
            step47EfficiencySum += localEfficiency
            for ((distance, count) in localFrequency) {
                step47DistanceFrequency[distance] = (step47DistanceFrequency[distance] ?: 0) + count
            }
            val componentEfficiency = if (localPairs > 0) localEfficiency / localPairs.toDouble() else 0.0
            step47ComponentLines.add("Component $step47ComponentIndex: nodes=${componentNodes.size}, reachable pairs=$localPairs, average inverse-distance efficiency=${String.format(Locale.US, "%.4f", componentEfficiency)}")
        }
        val step47AverageEfficiency = if (step47ReachablePairs > 0) step47EfficiencySum / step47ReachablePairs.toDouble() else 0.0
        result.append("COMPONENT EFFICIENCY PROFILES\n")
        result.append(if (step47ComponentLines.isEmpty()) "No components\n" else step47ComponentLines.joinToString("\n") + "\n")
        result.append("\nSHORTEST-PATH DISTANCE FREQUENCY (UNORDERED PAIRS)\n")
        result.append(if (step47DistanceFrequency.isEmpty()) "No reachable pairs\n" else step47DistanceFrequency.entries.joinToString("\n") { "Distance ${it.key}: ${it.value} pair(s)" } + "\n")
        result.append("\nSTEP 47 SUMMARY\n")
        result.append("Components evaluated: $step47ComponentIndex\n")
        result.append("Reachable unordered pairs: $step47ReachablePairs\n")
        result.append("Average inverse-distance efficiency across reachable pairs: ${String.format(Locale.US, "%.4f", step47AverageEfficiency)}\n")
        result.append("Step 47 note: distance frequency and inverse-distance efficiency are descriptive graph-topology measures only; they do not indicate astrological strength, causation, outcome, or prediction.\n")

        // STEP 48: DEGREE DISTRIBUTION AND DEGREE ASSORTATIVITY (STRUCTURAL ONLY)
        result.append("\n=============================\n")
        result.append("STEP 48 - DEGREE DISTRIBUTION AND DEGREE ASSORTATIVITY\n")
        result.append("=============================\n\n")
        result.append("Summarizes node-degree frequencies and Pearson degree correlation across undirected edges. Structural measures only.\n\n")

        val step48DegreeFrequency = sortedMapOf<Int, Int>()
        val step48Degrees = step43BlockCutAdjacency.mapValues { (_, neighbors) -> neighbors.size }
        for (degree in step48Degrees.values) {
            step48DegreeFrequency[degree] = (step48DegreeFrequency[degree] ?: 0) + 1
        }
        val step48NodeCount = step48Degrees.size
        val step48DegreeSum = step48Degrees.values.sum().toLong()
        val step48MeanDegree = if (step48NodeCount > 0) step48DegreeSum.toDouble() / step48NodeCount.toDouble() else 0.0
        val step48Edges = mutableListOf<Pair<Int, Int>>()
        for ((node, neighbors) in step43BlockCutAdjacency) {
            for (neighbor in neighbors) {
                if (node < neighbor && neighbor in step48Degrees) {
                    step48Edges.add((step48Degrees[node] ?: 0) to (step48Degrees[neighbor] ?: 0))
                }
            }
        }
        val step48EdgeCount = step48Edges.size
        var step48Assortativity = Double.NaN
        if (step48EdgeCount > 0) {
            val xValues = step48Edges.map { it.first.toDouble() }
            val yValues = step48Edges.map { it.second.toDouble() }
            val xMean = xValues.average()
            val yMean = yValues.average()
            var covarianceSum = 0.0
            var xVarianceSum = 0.0
            var yVarianceSum = 0.0
            for (i in step48Edges.indices) {
                val dx = xValues[i] - xMean
                val dy = yValues[i] - yMean
                covarianceSum += dx * dy
                xVarianceSum += dx * dx
                yVarianceSum += dy * dy
            }
            val denominator = kotlin.math.sqrt(xVarianceSum * yVarianceSum)
            if (denominator > 0.0) step48Assortativity = covarianceSum / denominator
        }
        result.append("NODE DEGREE FREQUENCY\n")
        result.append(if (step48DegreeFrequency.isEmpty()) "No nodes\n" else step48DegreeFrequency.entries.joinToString("\n") { "Degree ${it.key}: ${it.value} node(s)" } + "\n")
        result.append("\nSTEP 48 SUMMARY\n")
        result.append("Nodes evaluated: $step48NodeCount\n")
        result.append("Undirected edges evaluated: $step48EdgeCount\n")
        result.append("Mean degree: ${String.format(Locale.US, "%.4f", step48MeanDegree)}\n")
        result.append("Degree assortativity (Pearson correlation across edge endpoints): ${if (step48Assortativity.isNaN()) "Undefined" else String.format(Locale.US, "%.4f", step48Assortativity)}\n")
        result.append("Step 48 note: degree distribution and degree assortativity are descriptive graph-topology measures only; they do not indicate astrological strength, causation, outcome, or prediction.\n")

        // STEP 49: LOCAL CLUSTERING COEFFICIENT AND GRAPH TRANSITIVITY (STRUCTURAL ONLY)
        result.append("\n=============================\n")
        result.append("STEP 49 - LOCAL CLUSTERING COEFFICIENT AND GRAPH TRANSITIVITY\n")
        result.append("=============================\n\n")
        result.append("Measures neighbor connectivity using triangle relationships. Structural measures only.\n\n")

        var step49TriangleCount = 0L
        var step49ConnectedTriples = 0L
        val step49LocalCoefficients = mutableMapOf<String, Double>()
        for ((step49Node, step49NeighborsRaw) in step43BlockCutAdjacency) {
            val step49Neighbors = step49NeighborsRaw.filter { it in step43BlockCutAdjacency.keys }.toSet()
            val step49Degree = step49Neighbors.size
            if (step49Degree < 2) {
                step49LocalCoefficients[step49Node] = 0.0
                continue
            }
            val step49PossiblePairs = step49Degree.toLong() * (step49Degree - 1L) / 2L
            step49ConnectedTriples += step49PossiblePairs
            var step49LinksAmongNeighbors = 0L
            val step49SortedNeighbors = step49Neighbors.sorted()
            for (i in step49SortedNeighbors.indices) {
                for (j in i + 1 until step49SortedNeighbors.size) {
                    if (step49SortedNeighbors[j] in (step43BlockCutAdjacency[step49SortedNeighbors[i]] ?: emptySet())) {
                        step49LinksAmongNeighbors++
                    }
                }
            }
            step49TriangleCount += step49LinksAmongNeighbors
            step49LocalCoefficients[step49Node] = step49LinksAmongNeighbors.toDouble() / step49PossiblePairs.toDouble()
        }
        val step49MeanLocal = if (step49LocalCoefficients.isNotEmpty()) step49LocalCoefficients.values.average() else 0.0
        val step49Transitivity = if (step49ConnectedTriples > 0L) step49TriangleCount.toDouble() / step49ConnectedTriples.toDouble() else 0.0
        result.append("LOCAL CLUSTERING COEFFICIENTS\n")
        result.append(if (step49LocalCoefficients.isEmpty()) "No nodes\n" else step49LocalCoefficients.entries.sortedBy { it.key }.joinToString("\n") { "Node ${it.key}: ${String.format(Locale.US, "%.4f", it.value)}" } + "\n")
        result.append("\nSTEP 49 SUMMARY\n")
        result.append("Nodes evaluated: ${step49LocalCoefficients.size}\n")
        result.append("Triangle relationships counted: $step49TriangleCount\n")
        result.append("Connected neighbor-pairs (triples): $step49ConnectedTriples\n")
        result.append("Mean local clustering coefficient: ${String.format(Locale.US, "%.4f", step49MeanLocal)}\n")
        result.append("Graph transitivity: ${String.format(Locale.US, "%.4f", step49Transitivity)}\n")
        result.append("Step 49 note: clustering and transitivity are descriptive graph-topology measures only; they do not indicate astrological strength, causation, outcome, or prediction.\n")

        
        return Result(step43BlockCutAdjacency)
    }
}
