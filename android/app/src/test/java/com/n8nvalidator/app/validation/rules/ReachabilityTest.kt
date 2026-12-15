package com.n8nvalidator.app.validation.rules

import com.n8nvalidator.app.validation.Severity
import com.n8nvalidator.app.validation.buildGraphInfo
import com.n8nvalidator.app.validation.workflowOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ReachabilityTest {
    @Test
    fun `produces no issues when every node is reachable from a trigger`() {
        val wf = workflowOf("""{"nodes":[{"name":"Trigger"},{"name":"A"}],"connections":{"Trigger":{"main":[[{"node":"A"}]]}}}""")
        assertTrue(validateReachability(wf, buildGraphInfo(wf, listOf("Trigger"))).isEmpty())
    }

    @Test
    fun `flags a node with edges that is unreachable from any trigger as unreachable-node`() {
        val wf = workflowOf(
            """{"nodes":[{"name":"Trigger"},{"name":"A"},{"name":"B"}],
                "connections":{"Trigger":{"main":[[{"node":"A"}]]},"B":{"main":[[{"node":"A"}]]}}}""",
        )
        val issues = validateReachability(wf, buildGraphInfo(wf, listOf("Trigger")))
        assertTrue(issues.any { it.id == "unreachable-node" && it.nodeName == "B" && it.severity == Severity.WARNING })
    }

    @Test
    fun `flags a node with no edges at all as isolated-node, not unreachable-node`() {
        val wf = workflowOf(
            """{"nodes":[{"name":"Trigger"},{"name":"A"},{"name":"Orphan"}],
                "connections":{"Trigger":{"main":[[{"node":"A"}]]}}}""",
        )
        val issues = validateReachability(wf, buildGraphInfo(wf, listOf("Trigger")))
        assertEquals(1, issues.size)
        assertEquals("isolated-node", issues[0].id)
        assertEquals("Orphan", issues[0].nodeName)
        assertEquals(Severity.WARNING, issues[0].severity)
    }
}
