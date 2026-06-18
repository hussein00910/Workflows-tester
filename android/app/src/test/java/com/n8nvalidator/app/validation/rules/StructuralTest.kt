package com.n8nvalidator.app.validation.rules

import com.n8nvalidator.app.validation.Severity
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class StructuralTest {
    @Test
    fun `parseJsonText parses valid JSON`() {
        val (data, issue) = parseJsonText("""{"a": 1}""")
        assertNull(issue)
        assertEquals(Json.parseToJsonElement("""{"a": 1}"""), data)
    }

    @Test
    fun `parseJsonText returns an invalid-json error for malformed text`() {
        val (data, issue) = parseJsonText("""{ "a": """)
        assertNull(data)
        assertEquals("invalid-json", issue?.id)
        assertEquals(Severity.ERROR, issue?.severity)
    }

    @Test
    fun `validateStructure rejects a non-object root`() {
        val (workflow, issue) = validateStructure(Json.parseToJsonElement("[1, 2, 3]"))
        assertNull(workflow)
        assertEquals("invalid-root", issue?.id)
    }

    @Test
    fun `validateStructure rejects null root`() {
        val (workflow, issue) = validateStructure(Json.parseToJsonElement("null"))
        assertNull(workflow)
        assertEquals("invalid-root", issue?.id)
    }

    @Test
    fun `validateStructure rejects a missing nodes array`() {
        val (workflow, issue) = validateStructure(Json.parseToJsonElement("""{"connections":{}}"""))
        assertNull(workflow)
        assertEquals("missing-nodes", issue?.id)
    }

    @Test
    fun `validateStructure rejects a non-array nodes field`() {
        val (workflow, issue) = validateStructure(Json.parseToJsonElement("""{"nodes":"oops","connections":{}}"""))
        assertNull(workflow)
        assertEquals("missing-nodes", issue?.id)
    }

    @Test
    fun `validateStructure rejects an empty nodes array`() {
        val (workflow, issue) = validateStructure(Json.parseToJsonElement("""{"nodes":[],"connections":{}}"""))
        assertNull(workflow)
        assertEquals("empty-nodes", issue?.id)
    }

    @Test
    fun `validateStructure rejects a missing connections object`() {
        val (workflow, issue) = validateStructure(Json.parseToJsonElement("""{"nodes":[{"name":"A"}]}"""))
        assertNull(workflow)
        assertEquals("missing-connections", issue?.id)
    }

    @Test
    fun `validateStructure rejects a non-object connections field`() {
        val (workflow, issue) = validateStructure(Json.parseToJsonElement("""{"nodes":[{"name":"A"}],"connections":[]}"""))
        assertNull(workflow)
        assertEquals("missing-connections", issue?.id)
    }

    @Test
    fun `validateStructure accepts a minimally valid shape with no issue`() {
        val (workflow, issue) = validateStructure(Json.parseToJsonElement("""{"nodes":[{"name":"A"}],"connections":{}}"""))
        assertNull(issue)
        assertEquals(listOf(Json.parseToJsonElement("""{"name":"A"}""") as JsonObject), workflow?.nodes)
    }
}
