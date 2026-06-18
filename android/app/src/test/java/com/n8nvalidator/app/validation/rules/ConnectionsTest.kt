package com.n8nvalidator.app.validation.rules

import com.n8nvalidator.app.validation.Severity
import com.n8nvalidator.app.validation.buildGraphInfo
import com.n8nvalidator.app.validation.workflowOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ConnectionsTest {
    @Test
    fun `produces no issues for a fully valid graph`() {
        val wf = workflowOf("""{"nodes":[{"name":"A"},{"name":"B"}],"connections":{"A":{"main":[[{"node":"B"}]]}}}""")
        assertTrue(validateConnections(buildGraphInfo(wf, listOf("A"))).isEmpty())
    }

    @Test
    fun `flags a dangling connection key referencing an unknown source node`() {
        val wf = workflowOf("""{"nodes":[{"name":"A"}],"connections":{"Ghost":{"main":[[{"node":"A"}]]}}}""")
        val issues = validateConnections(buildGraphInfo(wf))
        assertTrue(issues.any { it.id == "dangling-connection-source" && it.severity == Severity.ERROR })
    }

    @Test
    fun `flags a dangling connection target referencing an unknown node, but keeps the rest of the graph intact`() {
        val wf = workflowOf(
            """{"nodes":[{"name":"A"},{"name":"B"}],"connections":{"A":{"main":[[{"node":"B"},{"node":"Ghost"}]]}}}""",
        )
        val graphInfo = buildGraphInfo(wf, listOf("A"))
        val issues = validateConnections(graphInfo)
        assertTrue(issues.any { it.id == "dangling-connection-target" && it.severity == Severity.ERROR })
        assertEquals(listOf("B"), graphInfo.adjacency["A"])
    }

    @Test
    fun `warns once when a connection touches a disabled node`() {
        val wf = workflowOf(
            """{"nodes":[{"name":"A"},{"name":"B","disabled":true},{"name":"C"}],
                "connections":{"A":{"main":[[{"node":"B"}]]},"B":{"main":[[{"node":"C"}]]}}}""",
        )
        val issues = validateConnections(buildGraphInfo(wf, listOf("A")))
        val warnings = issues.filter { it.id == "connection-through-disabled-node" }
        assertEquals(1, warnings.size)
        assertEquals("B", warnings[0].nodeName)
    }
}
