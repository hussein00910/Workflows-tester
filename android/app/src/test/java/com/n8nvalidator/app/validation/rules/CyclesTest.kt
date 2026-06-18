package com.n8nvalidator.app.validation.rules

import com.n8nvalidator.app.validation.Severity
import com.n8nvalidator.app.validation.buildGraphInfo
import com.n8nvalidator.app.validation.workflowOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CyclesTest {
    @Test
    fun `produces no issues for an acyclic graph`() {
        val wf = workflowOf("""{"nodes":[{"name":"A"},{"name":"B"}],"connections":{"A":{"main":[[{"node":"B"}]]}}}""")
        assertTrue(validateCycles(buildGraphInfo(wf)).isEmpty())
    }

    @Test
    fun `reports an escapable cycle as info, not an error`() {
        val wf = workflowOf(
            """{"nodes":[{"name":"Loop"},{"name":"Process"},{"name":"Done"}],
                "connections":{
                  "Loop":{"main":[[{"node":"Done"}],[{"node":"Process"}]]},
                  "Process":{"main":[[{"node":"Loop"}]]}
                }}""",
        )
        val issues = validateCycles(buildGraphInfo(wf))
        assertEquals(1, issues.size)
        assertEquals("loop-detected", issues[0].id)
        assertEquals(Severity.INFO, issues[0].severity)
    }

    @Test
    fun `reports a non-escapable cycle as an error`() {
        val wf = workflowOf(
            """{"nodes":[{"name":"A"},{"name":"B"}],
                "connections":{"A":{"main":[[{"node":"B"}]]},"B":{"main":[[{"node":"A"}]]}}}""",
        )
        val issues = validateCycles(buildGraphInfo(wf))
        assertEquals(1, issues.size)
        assertEquals("infinite-loop", issues[0].id)
        assertEquals(Severity.ERROR, issues[0].severity)
    }

    @Test
    fun `reports a self-loop with its own warning id, separate from the generic cycle note`() {
        val wf = workflowOf("""{"nodes":[{"name":"A"}],"connections":{"A":{"main":[[{"node":"A"}]]}}}""")
        val issues = validateCycles(buildGraphInfo(wf))
        assertEquals(1, issues.size)
        assertEquals("self-loop", issues[0].id)
        assertEquals(Severity.WARNING, issues[0].severity)
        assertEquals("A", issues[0].nodeName)
    }
}
