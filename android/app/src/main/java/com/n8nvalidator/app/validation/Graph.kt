package com.n8nvalidator.app.validation

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject

data class Edge(val from: String, val to: String)

enum class InvalidEdgeReason { UNKNOWN_SOURCE, UNKNOWN_TARGET }

data class InvalidEdge(val from: String, val to: String?, val reason: InvalidEdgeReason)

data class BuiltGraph(
    val nodesByName: Map<String, JsonObject>,
    val adjacency: Map<String, List<String>>,
    val reverseAdjacency: Map<String, List<String>>,
    val edges: List<Edge>,
    val invalidEdges: List<InvalidEdge>,
)

// Flattens `connections[name].main` (array of output slots, each an array of
// `{ node, type, index }`) into a simple adjacency list. Edges pointing at a
// node name that doesn't exist (as source key or target) are collected as
// `invalidEdges` and skipped rather than thrown, so the rest of the graph can
// still be traversed and analyzed.
fun buildGraph(workflow: Workflow): BuiltGraph {
    val nodesByName = LinkedHashMap<String, JsonObject>()
    for (node in workflow.nodes) {
        val name = node["name"].asStringOrNull()
        if (name != null) nodesByName[name] = node
    }

    val adjacency = LinkedHashMap<String, MutableList<String>>()
    val reverseAdjacency = LinkedHashMap<String, MutableList<String>>()
    for (name in nodesByName.keys) {
        adjacency[name] = mutableListOf()
        reverseAdjacency[name] = mutableListOf()
    }

    val edges = mutableListOf<Edge>()
    val invalidEdges = mutableListOf<InvalidEdge>()

    for ((sourceName, sourceConnectionsElement) in workflow.connections) {
        if (!nodesByName.containsKey(sourceName)) {
            invalidEdges.add(InvalidEdge(sourceName, null, InvalidEdgeReason.UNKNOWN_SOURCE))
            continue
        }

        val sourceConnections = sourceConnectionsElement as? JsonObject ?: continue
        val mainSlots = sourceConnections["main"] as? JsonArray ?: continue

        for (slotElement in mainSlots) {
            val slot = slotElement as? JsonArray ?: continue
            for (targetElement in slot) {
                val targetObj = targetElement as? JsonObject
                val targetName = targetObj?.get("node").asStringOrNull()
                if (targetName == null || !nodesByName.containsKey(targetName)) {
                    invalidEdges.add(InvalidEdge(sourceName, targetName, InvalidEdgeReason.UNKNOWN_TARGET))
                    continue
                }
                edges.add(Edge(sourceName, targetName))
                adjacency.getValue(sourceName).add(targetName)
                reverseAdjacency.getValue(targetName).add(sourceName)
            }
        }
    }

    return BuiltGraph(nodesByName, adjacency, reverseAdjacency, edges, invalidEdges)
}

data class TraverseResult(val visited: Set<String>, val order: List<String>)

// Multi-root BFS starting from every trigger node simultaneously. Traverses
// through disabled nodes (n8n still passes data through them at runtime) but
// callers can flag them separately using the node's own `disabled` field.
// `order` is an approximate execution-order preview, not a true
// data-dependency order.
fun traverse(adjacency: Map<String, List<String>>, roots: List<String>): TraverseResult {
    val visited = LinkedHashSet<String>(roots)
    val order = mutableListOf<String>()
    val queue = ArrayDeque<String>()
    queue.addAll(roots)

    while (queue.isNotEmpty()) {
        val current = queue.removeFirst()
        order.add(current)
        for (next in adjacency[current] ?: emptyList()) {
            if (next !in visited) {
                visited.add(next)
                queue.add(next)
            }
        }
    }

    return TraverseResult(visited, order)
}

data class CycleInfo(
    // Strongly connected components of size > 1 (multi-node cycles).
    val sccs: List<List<String>>,
    // Parallel to `sccs`: true if some node in the component has an edge
    // leaving the component (an intentional, escapable loop like
    // SplitInBatches); false if the component has no way out (infinite loop).
    val escapable: List<Boolean>,
    // Node names that have a direct edge to themselves.
    val selfLoops: List<String>,
)

// Tarjan's SCC algorithm to find cycles, then classify each multi-node SCC
// as escapable or not based on whether any member has an outgoing edge that
// leaves the component.
fun detectCycles(adjacency: Map<String, List<String>>): CycleInfo {
    var index = 0
    val indices = HashMap<String, Int>()
    val lowlink = HashMap<String, Int>()
    val onStack = HashSet<String>()
    val stack = ArrayDeque<String>()
    val sccs = mutableListOf<List<String>>()

    fun strongConnect(v: String) {
        indices[v] = index
        lowlink[v] = index
        index++
        stack.addLast(v)
        onStack.add(v)

        for (w in adjacency[v] ?: emptyList()) {
            if (!indices.containsKey(w)) {
                strongConnect(w)
                lowlink[v] = minOf(lowlink.getValue(v), lowlink.getValue(w))
            } else if (onStack.contains(w)) {
                lowlink[v] = minOf(lowlink.getValue(v), indices.getValue(w))
            }
        }

        if (lowlink[v] == indices[v]) {
            val component = mutableListOf<String>()
            var w: String
            do {
                w = stack.removeLast()
                onStack.remove(w)
                component.add(w)
            } while (w != v)
            if (component.size > 1) {
                sccs.add(component)
            }
        }
    }

    for (v in adjacency.keys) {
        if (!indices.containsKey(v)) strongConnect(v)
    }

    val selfLoops = mutableListOf<String>()
    for ((node, targets) in adjacency) {
        if (targets.contains(node)) selfLoops.add(node)
    }

    val escapable = sccs.map { component ->
        val memberSet = component.toHashSet()
        component.any { node -> (adjacency[node] ?: emptyList()).any { target -> target !in memberSet } }
    }

    return CycleInfo(sccs, escapable, selfLoops)
}

// Everything the per-rule functions need about the graph, assembled once by
// `runValidation` and passed to every rule.
data class GraphInfo(
    val nodesByName: Map<String, JsonObject>,
    val adjacency: Map<String, List<String>>,
    val reverseAdjacency: Map<String, List<String>>,
    val edges: List<Edge>,
    val invalidEdges: List<InvalidEdge>,
    val sccs: List<List<String>>,
    val escapable: List<Boolean>,
    val selfLoops: List<String>,
    val triggers: List<String>,
    val visited: Set<String>,
    val order: List<String>,
)
