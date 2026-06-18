package com.n8nvalidator.app.validation.rules

import com.n8nvalidator.app.validation.Severity
import com.n8nvalidator.app.validation.ValidationIssue
import com.n8nvalidator.app.validation.Workflow
import com.n8nvalidator.app.validation.asStringOrNull
import kotlinx.serialization.json.JsonObject

fun hasCredentials(node: JsonObject): Boolean {
    val credentials = node["credentials"] as? JsonObject ?: return false
    return credentials.isNotEmpty()
}

// This tool can't validate credentials (they're stripped/re-mapped on
// import), so a node referencing them is only ever an info note reminding
// the user to reconnect after import.
fun validateCredentials(workflow: Workflow): List<ValidationIssue> {
    val issues = mutableListOf<ValidationIssue>()

    workflow.nodes.forEachIndexed { index, node ->
        if (!hasCredentials(node)) return@forEachIndexed
        val name = node["name"].asStringOrNull()
        val label = if (name != null && name.isNotBlank()) name else "#${index + 1}"
        issues.add(
            ValidationIssue(
                id = "requires-credentials",
                severity = Severity.INFO,
                message = "\"$label\" requires credentials; this tool doesn't validate them. Reconnect credentials after import.",
                nodeName = label,
            ),
        )
    }

    return issues
}
