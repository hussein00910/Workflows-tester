package com.n8nvalidator.app.validation.rules

import com.n8nvalidator.app.validation.Severity
import com.n8nvalidator.app.validation.workflowOf
import kotlin.test.Test
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NodesTest {
    @Test
    fun `passes a fully valid node with no issues`() {
        val wf = workflowOf("""{"nodes":[{"id":"1","name":"A","type":"n8n-nodes-base.set","position":[0,0]}],"connections":{}}""")
        assertTrue(validateNodes(wf).isEmpty())
    }

    @Test
    fun `flags a missing id`() {
        val wf = workflowOf("""{"nodes":[{"name":"A","type":"n8n-nodes-base.set"}],"connections":{}}""")
        assertTrue(validateNodes(wf).any { it.id == "missing-node-id" && it.severity == Severity.ERROR })
    }

    @Test
    fun `flags a missing name`() {
        val wf = workflowOf("""{"nodes":[{"id":"1","type":"n8n-nodes-base.set"}],"connections":{}}""")
        assertTrue(validateNodes(wf).any { it.id == "missing-node-name" && it.severity == Severity.ERROR })
    }

    @Test
    fun `flags a missing type`() {
        val wf = workflowOf("""{"nodes":[{"id":"1","name":"A"}],"connections":{}}""")
        assertTrue(validateNodes(wf).any { it.id == "missing-node-type" && it.severity == Severity.ERROR })
    }

    @Test
    fun `flags duplicate node names`() {
        val wf = workflowOf(
            """{"nodes":[{"id":"1","name":"A","type":"n8n-nodes-base.set"},
                {"id":"2","name":"A","type":"n8n-nodes-base.set"}],"connections":{}}""",
        )
        assertTrue(validateNodes(wf).any { it.id == "duplicate-node-name" && it.severity == Severity.ERROR })
    }

    @Test
    fun `flags duplicate node ids`() {
        val wf = workflowOf(
            """{"nodes":[{"id":"1","name":"A","type":"n8n-nodes-base.set"},
                {"id":"1","name":"B","type":"n8n-nodes-base.set"}],"connections":{}}""",
        )
        assertTrue(validateNodes(wf).any { it.id == "duplicate-node-id" && it.severity == Severity.ERROR })
    }

    @Test
    fun `flags a malformed position as a warning only`() {
        val wf = workflowOf("""{"nodes":[{"id":"1","name":"A","type":"n8n-nodes-base.set","position":[0]}],"connections":{}}""")
        assertTrue(validateNodes(wf).any { it.id == "malformed-position" && it.severity == Severity.WARNING })
    }

    @Test
    fun `does not flag a missing position at all`() {
        val wf = workflowOf("""{"nodes":[{"id":"1","name":"A","type":"n8n-nodes-base.set"}],"connections":{}}""")
        assertNull(validateNodes(wf).find { it.id == "malformed-position" })
    }
}
