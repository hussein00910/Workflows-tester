package com.n8nvalidator.app.validation.rules

import com.n8nvalidator.app.validation.Severity
import com.n8nvalidator.app.validation.workflowOf
import kotlin.test.Test
import kotlin.test.assertTrue

class MetadataTest {
    @Test
    fun `produces no issues for a named, inactive workflow`() {
        val wf = workflowOf("""{"name":"My workflow","active":false,"nodes":[{"name":"A"}],"connections":{}}""")
        assertTrue(validateMetadata(wf).isEmpty())
    }

    @Test
    fun `warns when the workflow name is missing`() {
        val wf = workflowOf("""{"nodes":[{"name":"A"}],"connections":{}}""")
        assertTrue(validateMetadata(wf).any { it.id == "missing-workflow-name" && it.severity == Severity.WARNING })
    }

    @Test
    fun `warns when the workflow name is an empty string`() {
        val wf = workflowOf("""{"name":"   ","nodes":[{"name":"A"}],"connections":{}}""")
        assertTrue(validateMetadata(wf).any { it.id == "missing-workflow-name" && it.severity == Severity.WARNING })
    }

    @Test
    fun `notes (info only) when the workflow is marked active`() {
        val wf = workflowOf("""{"name":"My workflow","active":true,"nodes":[{"name":"A"}],"connections":{}}""")
        assertTrue(validateMetadata(wf).any { it.id == "workflow-active" && it.severity == Severity.INFO })
    }
}
