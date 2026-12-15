package com.n8nvalidator.app.validation.rules

import com.n8nvalidator.app.validation.Severity
import com.n8nvalidator.app.validation.asStringOrNull
import com.n8nvalidator.app.validation.buildGraphInfo
import com.n8nvalidator.app.validation.workflowOf
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TriggersTest {
    private fun node(type: String?): JsonObject {
        val json = if (type != null) """{"type":"$type"}""" else "{}"
        return Json.parseToJsonElement(json) as JsonObject
    }

    @Test
    fun `isTriggerNode recognizes known trigger types`() {
        val knownTriggerTypes = listOf(
            "n8n-nodes-base.manualTrigger",
            "n8n-nodes-base.webhook",
            "n8n-nodes-base.scheduleTrigger",
            "n8n-nodes-base.cron",
            "n8n-nodes-base.errorTrigger",
            "n8n-nodes-base.executeWorkflowTrigger",
            "someCustomNamespace.someTrigger",
        )
        for (type in knownTriggerTypes) {
            assertTrue(isTriggerNode(node(type)), "expected $type to be recognized as a trigger")
        }
    }

    @Test
    fun `isTriggerNode does not treat a regular node as a trigger`() {
        assertFalse(isTriggerNode(node("n8n-nodes-base.set")))
    }

    @Test
    fun `isTriggerNode handles a missing type gracefully`() {
        assertFalse(isTriggerNode(node(null)))
    }

    @Test
    fun `findTriggerNodes returns all trigger-like nodes`() {
        val wf = workflowOf(
            """{"nodes":[{"name":"A","type":"n8n-nodes-base.manualTrigger"},
                {"name":"B","type":"n8n-nodes-base.set"},
                {"name":"C","type":"n8n-nodes-base.webhook"}],"connections":{}}""",
        )
        assertEquals(listOf("A", "C"), findTriggerNodes(wf).map { it["name"].asStringOrNull() })
    }

    @Test
    fun `validateTriggers errors when there is no trigger node`() {
        val wf = workflowOf("""{"nodes":[{"name":"A"}],"connections":{}}""")
        val issues = validateTriggers(buildGraphInfo(wf, emptyList()))
        assertEquals(1, issues.size)
        assertEquals("no-trigger-node", issues[0].id)
        assertEquals(Severity.ERROR, issues[0].severity)
    }

    @Test
    fun `validateTriggers warns when there are multiple trigger nodes`() {
        val wf = workflowOf("""{"nodes":[{"name":"A"},{"name":"B"}],"connections":{}}""")
        val issues = validateTriggers(buildGraphInfo(wf, listOf("A", "B")))
        assertEquals(1, issues.size)
        assertEquals("multiple-trigger-nodes", issues[0].id)
        assertEquals(Severity.WARNING, issues[0].severity)
    }

    @Test
    fun `validateTriggers produces no issues for exactly one trigger`() {
        val wf = workflowOf("""{"nodes":[{"name":"A"}],"connections":{}}""")
        assertTrue(validateTriggers(buildGraphInfo(wf, listOf("A"))).isEmpty())
    }
}
