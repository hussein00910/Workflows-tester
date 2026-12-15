package com.n8nvalidator.app.validation.rules

import com.n8nvalidator.app.validation.workflowOf
import kotlin.test.Test
import kotlin.test.assertTrue

class NodeTypesTest {
    @Test
    fun `produces no issues for a known type with a typeVersion`() {
        val wf = workflowOf("""{"nodes":[{"name":"A","type":"n8n-nodes-base.set","typeVersion":1}],"connections":{}}""")
        assertTrue(validateNodeTypes(wf).isEmpty())
    }

    @Test
    fun `warns (not errors) on an unrecognized node type`() {
        val wf = workflowOf(
            """{"nodes":[{"name":"A","type":"n8n-nodes-community.something","typeVersion":1}],"connections":{}}""",
        )
        assertTrue(validateNodeTypes(wf).any { it.id == "unrecognized-node-type" })
    }

    @Test
    fun `warns (not errors) on a missing typeVersion`() {
        val wf = workflowOf("""{"nodes":[{"name":"A","type":"n8n-nodes-base.set"}],"connections":{}}""")
        assertTrue(validateNodeTypes(wf).any { it.id == "missing-type-version" })
    }
}
