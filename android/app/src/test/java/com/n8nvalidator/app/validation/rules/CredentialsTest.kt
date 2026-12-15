package com.n8nvalidator.app.validation.rules

import com.n8nvalidator.app.validation.Severity
import com.n8nvalidator.app.validation.workflowOf
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CredentialsTest {
    @Test
    fun `hasCredentials is false when there is no credentials field`() {
        assertFalse(hasCredentials(JsonObject(emptyMap())))
    }

    @Test
    fun `hasCredentials is false for an empty credentials object`() {
        val node = Json.parseToJsonElement("""{"credentials":{}}""") as JsonObject
        assertFalse(hasCredentials(node))
    }

    @Test
    fun `hasCredentials is true when credentials are present`() {
        val node = Json.parseToJsonElement("""{"credentials":{"slackApi":{"id":"1","name":"Slack"}}}""") as JsonObject
        assertTrue(hasCredentials(node))
    }

    @Test
    fun `validateCredentials produces an info note, not an error or warning, for a node with credentials`() {
        val wf = workflowOf(
            """{"nodes":[{"name":"Slack","credentials":{"slackApi":{"id":"1","name":"Slack"}}}],"connections":{}}""",
        )
        val issues = validateCredentials(wf)
        assertEquals(1, issues.size)
        assertEquals("requires-credentials", issues[0].id)
        assertEquals(Severity.INFO, issues[0].severity)
        assertEquals("Slack", issues[0].nodeName)
    }

    @Test
    fun `validateCredentials produces no issues when no node has credentials`() {
        val wf = workflowOf("""{"nodes":[{"name":"Set"}],"connections":{}}""")
        assertTrue(validateCredentials(wf).isEmpty())
    }
}
