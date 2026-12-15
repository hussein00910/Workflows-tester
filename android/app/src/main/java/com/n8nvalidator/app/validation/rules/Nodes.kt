package com.n8nvalidator.app.validation.rules

import com.n8nvalidator.app.validation.Severity
import com.n8nvalidator.app.validation.ValidationIssue
import com.n8nvalidator.app.validation.Workflow
import com.n8nvalidator.app.validation.asStringOrNull
import com.n8nvalidator.app.validation.isJsonNumber
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

fun describeNode(node: JsonObject, index: Int): String {
    val name = node["name"].asStringOrNull()
    return if (name != null && name.isNotBlank()) "\"$name\"" else "#${index + 1}"
}

private fun isValidPositionTuple(position: JsonElement?): Boolean {
    return position is JsonArray && position.size == 2 && position.all { it.isJsonNumber() }
}

// Per-node field checks plus duplicate name/id detection across the whole
// node list. Duplicate names are an error because n8n itself forbids them
// (connections key on node name, so a duplicate is ambiguous); duplicate ids
// are an error for the same reason. Malformed position is cosmetic only.
fun validateNodes(workflow: Workflow): List<ValidationIssue> {
    val issues = mutableListOf<ValidationIssue>()
    val namesSeen = LinkedHashMap<String, Int>()
    val idsSeen = LinkedHashMap<String, Int>()

    workflow.nodes.forEachIndexed { index, node ->
        val label = describeNode(node, index)

        val id = node["id"].asStringOrNull()
        if (id == null || id.isBlank()) {
            issues.add(ValidationIssue("missing-node-id", Severity.ERROR, "Node $label is missing an \"id\"."))
        }
        val name = node["name"].asStringOrNull()
        if (name == null || name.isBlank()) {
            issues.add(ValidationIssue("missing-node-name", Severity.ERROR, "Node $label is missing a \"name\"."))
        }
        val type = node["type"].asStringOrNull()
        if (type == null || type.isBlank()) {
            issues.add(ValidationIssue("missing-node-type", Severity.ERROR, "Node $label is missing a \"type\"."))
        }
        val position = node["position"]
        if (position != null && !isValidPositionTuple(position)) {
            issues.add(
                ValidationIssue(
                    "malformed-position",
                    Severity.WARNING,
                    "Node $label has a malformed \"position\" value; this is cosmetic and won't affect import.",
                ),
            )
        }

        if (name != null) {
            namesSeen[name] = (namesSeen[name] ?: 0) + 1
        }
        if (id != null) {
            idsSeen[id] = (idsSeen[id] ?: 0) + 1
        }
    }

    for ((name, count) in namesSeen) {
        if (count > 1) {
            issues.add(
                ValidationIssue(
                    id = "duplicate-node-name",
                    severity = Severity.ERROR,
                    message = "Multiple nodes are named \"$name\". Node names must be unique.",
                    nodeName = name,
                ),
            )
        }
    }

    for ((id, count) in idsSeen) {
        if (count > 1) {
            issues.add(
                ValidationIssue(
                    id = "duplicate-node-id",
                    severity = Severity.ERROR,
                    message = "Multiple nodes share the id \"$id\".",
                ),
            )
        }
    }

    return issues
}
