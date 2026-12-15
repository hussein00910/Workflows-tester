package com.n8nvalidator.app.validation.rules

import com.n8nvalidator.app.validation.Severity
import com.n8nvalidator.app.validation.ValidationIssue
import com.n8nvalidator.app.validation.Workflow
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

private val json = Json { ignoreUnknownKeys = true }

data class ParseResult(val data: JsonElement? = null, val issue: ValidationIssue? = null)

fun parseJsonText(text: String): ParseResult {
    return try {
        ParseResult(data = json.parseToJsonElement(text))
    } catch (error: Exception) {
        ParseResult(
            issue = ValidationIssue(
                id = "invalid-json",
                severity = Severity.ERROR,
                message = "The file is not valid JSON: ${error.message}",
            ),
        )
    }
}

data class StructureResult(val workflow: Workflow? = null, val issue: ValidationIssue? = null)

// Hard structural checks that must pass before any graph analysis can run.
// Returns the first failure found (root/nodes/connections checks are
// mutually exclusive failure modes, so there is no benefit in collecting
// more than one) and short-circuits the rest of validation when present.
fun validateStructure(data: JsonElement?): StructureResult {
    if (data !is JsonObject) {
        return StructureResult(
            issue = ValidationIssue(
                id = "invalid-root",
                severity = Severity.ERROR,
                message = "The workflow file must contain a JSON object at the root.",
            ),
        )
    }

    val nodesElement = data["nodes"]
    if (nodesElement !is JsonArray) {
        return StructureResult(
            issue = ValidationIssue(
                id = "missing-nodes",
                severity = Severity.ERROR,
                message = "The workflow is missing a \"nodes\" array.",
            ),
        )
    }

    if (nodesElement.isEmpty()) {
        return StructureResult(
            issue = ValidationIssue(
                id = "empty-nodes",
                severity = Severity.ERROR,
                message = "The workflow has no nodes.",
            ),
        )
    }

    val connectionsElement = data["connections"]
    if (connectionsElement !is JsonObject) {
        return StructureResult(
            issue = ValidationIssue(
                id = "missing-connections",
                severity = Severity.ERROR,
                message = "The workflow is missing a \"connections\" object.",
            ),
        )
    }

    val nodes = nodesElement.map { it as? JsonObject ?: JsonObject(emptyMap()) }

    return StructureResult(
        workflow = Workflow(
            raw = data,
            nodes = nodes,
            connections = connectionsElement,
        ),
    )
}
