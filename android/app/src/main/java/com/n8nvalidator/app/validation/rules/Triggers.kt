package com.n8nvalidator.app.validation.rules

import com.n8nvalidator.app.validation.GraphInfo
import com.n8nvalidator.app.validation.Severity
import com.n8nvalidator.app.validation.ValidationIssue
import com.n8nvalidator.app.validation.Workflow
import com.n8nvalidator.app.validation.asStringOrNull
import kotlinx.serialization.json.JsonObject

// Explicit hints catch trigger-like nodes whose type string doesn't contain
// "trigger" (e.g. the legacy Cron node, or webhook).
private val TRIGGER_TYPE_HINTS = listOf("webhook", "cron")

fun isTriggerNode(node: JsonObject): Boolean {
    val type = node["type"].asStringOrNull() ?: return false
    val lower = type.lowercase()
    return lower.contains("trigger") || TRIGGER_TYPE_HINTS.any { lower.contains(it) }
}

fun findTriggerNodes(workflow: Workflow): List<JsonObject> = workflow.nodes.filter(::isTriggerNode)

// Multiple triggers are valid in n8n (each starts its own execution) but
// worth flagging since a beginner may not expect it. Zero triggers means the
// workflow can never start on its own.
fun validateTriggers(graphInfo: GraphInfo): List<ValidationIssue> {
    if (graphInfo.triggers.isEmpty()) {
        return listOf(
            ValidationIssue(
                id = "no-trigger-node",
                severity = Severity.ERROR,
                message = "No trigger node was found, so this workflow cannot start on its own.",
            ),
        )
    }

    if (graphInfo.triggers.size > 1) {
        return listOf(
            ValidationIssue(
                id = "multiple-trigger-nodes",
                severity = Severity.WARNING,
                message = "Found ${graphInfo.triggers.size} trigger nodes (${graphInfo.triggers.joinToString(", ")}). This is valid, but worth double-checking.",
            ),
        )
    }

    return emptyList()
}
