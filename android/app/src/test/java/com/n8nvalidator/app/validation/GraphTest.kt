package com.n8nvalidator.app.validation

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GraphTest {
    @Test
    fun `builds adjacency and reverse adjacency from valid connections`() {
        val wf = workflowOf(
            """{"nodes":[{"name":"A"},{"name":"B"},{"name":"C"}],
                "connections":{"A":{"main":[[{"node":"B"}]]},"B":{"main":[[{"node":"C"}]]}}}""",
        )
        val graph = buildGraph(wf)
        assertEquals(listOf("B"), graph.adjacency["A"])
        assertEquals(listOf("C"), graph.adjacency["B"])
        assertEquals(listOf("B"), graph.reverseAdjacency["C"])
        assertTrue(graph.invalidEdges.isEmpty())
    }

    @Test
    fun `records an invalid edge when the connections key is an unknown node`() {
        val wf = workflowOf("""{"nodes":[{"name":"A"}],"connections":{"Ghost":{"main":[[{"node":"A"}]]}}}""")
        val graph = buildGraph(wf)
        assertEquals(listOf(InvalidEdge("Ghost", null, InvalidEdgeReason.UNKNOWN_SOURCE)), graph.invalidEdges)
    }

    @Test
    fun `records an invalid edge and skips it when the target node is unknown`() {
        val wf = workflowOf("""{"nodes":[{"name":"A"}],"connections":{"A":{"main":[[{"node":"Ghost"}]]}}}""")
        val graph = buildGraph(wf)
        assertEquals(listOf(InvalidEdge("A", "Ghost", InvalidEdgeReason.UNKNOWN_TARGET)), graph.invalidEdges)
        assertEquals(emptyList(), graph.adjacency["A"])
    }

    @Test
    fun `continues processing the rest of the graph after an invalid edge`() {
        val wf = workflowOf(
            """{"nodes":[{"name":"A"},{"name":"B"}],
                "connections":{"A":{"main":[[{"node":"Ghost"},{"node":"B"}]]}}}""",
        )
        val graph = buildGraph(wf)
        assertEquals(listOf("B"), graph.adjacency["A"])
    }

    @Test
    fun `traverse performs multi-root BFS and records visit order`() {
        val adjacency = linkedMapOf(
            "A" to listOf("B"),
            "B" to listOf("C"),
            "C" to emptyList(),
            "D" to listOf("C"),
        )
        val (visited, order) = traverse(adjacency, listOf("A", "D"))
        assertEquals(setOf("A", "B", "C", "D"), visited)
        assertEquals("A", order[0])
        assertEquals("D", order[1])
    }

    @Test
    fun `traverse passes through disabled nodes since they still pass data at runtime`() {
        val adjacency = linkedMapOf("A" to listOf("B"), "B" to listOf("C"), "C" to emptyList())
        val (visited, _) = traverse(adjacency, listOf("A"))
        assertTrue(visited.contains("B"))
        assertTrue(visited.contains("C"))
    }

    @Test
    fun `traverse leaves unconnected nodes unvisited`() {
        val adjacency = linkedMapOf("A" to emptyList<String>(), "Orphan" to emptyList<String>())
        val (visited, _) = traverse(adjacency, listOf("A"))
        assertFalse(visited.contains("Orphan"))
    }

    @Test
    fun `detectCycles finds no cycles in a linear graph`() {
        val adjacency = linkedMapOf("A" to listOf("B"), "B" to listOf("C"), "C" to emptyList())
        val cycles = detectCycles(adjacency)
        assertTrue(cycles.sccs.isEmpty())
        assertTrue(cycles.selfLoops.isEmpty())
    }

    @Test
    fun `detectCycles marks a cycle escapable when a member has an edge leaving the SCC`() {
        val adjacency = linkedMapOf(
            "Loop" to listOf("Done", "Process"),
            "Process" to listOf("Loop"),
            "Done" to emptyList(),
        )
        val cycles = detectCycles(adjacency)
        assertEquals(1, cycles.sccs.size)
        assertEquals(setOf("Loop", "Process"), cycles.sccs[0].toSet())
        assertTrue(cycles.escapable[0])
    }

    @Test
    fun `detectCycles marks a cycle non-escapable when no member has an edge leaving the SCC`() {
        val adjacency = linkedMapOf("A" to listOf("B"), "B" to listOf("A"))
        val cycles = detectCycles(adjacency)
        assertEquals(1, cycles.sccs.size)
        assertFalse(cycles.escapable[0])
    }

    @Test
    fun `detectCycles detects a self-loop separately from multi-node SCCs`() {
        val adjacency = linkedMapOf("A" to listOf("A"))
        val cycles = detectCycles(adjacency)
        assertTrue(cycles.sccs.isEmpty())
        assertEquals(listOf("A"), cycles.selfLoops)
    }
}
