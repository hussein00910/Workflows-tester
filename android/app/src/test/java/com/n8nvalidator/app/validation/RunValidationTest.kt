package com.n8nvalidator.app.validation

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RunValidationTest {
    @Test
    fun `short-circuits on invalid JSON with a single issue`() {
        val report = runValidation("{ not json")
        assertEquals(Verdict.HAS_ISSUES, report.verdict)
        assertEquals(listOf("invalid-json"), report.issues.map { it.id })
        assertTrue(report.nodes.isEmpty())
    }

    @Test
    fun `short-circuits on a structural error without running graph rules`() {
        val report = runValidation("""{"nodes":[]}""")
        assertEquals(Verdict.HAS_ISSUES, report.verdict)
        assertEquals(listOf("empty-nodes"), report.issues.map { it.id })
    }

    @Test
    fun `returns a ready verdict with zero errors for a clean workflow`() {
        val report = runValidation(
            """{"name":"Clean","nodes":[
                {"id":"1","name":"Trigger","type":"n8n-nodes-base.manualTrigger","typeVersion":1},
                {"id":"2","name":"Set","type":"n8n-nodes-base.set","typeVersion":1}
              ],"connections":{"Trigger":{"main":[[{"node":"Set","type":"main","index":0}]]}}}""",
        )
        assertEquals(Verdict.READY, report.verdict)
        assertEquals(0, report.summary.errorCount)
    }

    @Test
    fun `returns has-issues when any rule produces an error, even with valid JSON structure`() {
        val report = runValidation(
            """{"name":"No trigger","nodes":[{"id":"1","name":"Set","type":"n8n-nodes-base.set","typeVersion":1}],"connections":{}}""",
        )
        assertEquals(Verdict.HAS_ISSUES, report.verdict)
        assertTrue(report.issues.any { it.id == "no-trigger-node" })
    }

    @Test
    fun `never lets warnings or info issues alone affect the verdict`() {
        val report = runValidation(
            """{"nodes":[{"id":"1","name":"Trigger","type":"n8n-nodes-base.manualTrigger","typeVersion":1}],"connections":{}}""",
        )
        assertTrue(report.issues.all { it.severity != Severity.ERROR })
        assertEquals(Verdict.READY, report.verdict)
    }

    @Test
    fun `builds a node row with the trigger and reachable badges`() {
        val report = runValidation(
            """{"name":"Clean","nodes":[
                {"id":"1","name":"Trigger","type":"n8n-nodes-base.manualTrigger","typeVersion":1},
                {"id":"2","name":"Set","type":"n8n-nodes-base.set","typeVersion":1}
              ],"connections":{"Trigger":{"main":[[{"node":"Set","type":"main","index":0}]]}}}""",
        )
        assertEquals(listOf(NodeBadge.TRIGGER), report.nodes.find { it.name == "Trigger" }?.badges)
        assertEquals(listOf(NodeBadge.REACHABLE), report.nodes.find { it.name == "Set" }?.badges)
    }
}
