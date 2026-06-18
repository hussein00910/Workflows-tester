package com.n8nvalidator.app.validation.rules

import com.n8nvalidator.app.validation.GraphInfo
import com.n8nvalidator.app.validation.InvalidEdgeReason
import com.n8nvalidator.app.validation.Severity
import com.n8nvalidator.app.validation.ValidationIssue
import com.n8nvalidator.app.validation.asBooleanOrNull

// Dangling edges were already detected (and skipped) while building the
// graph; here we just turn them into issues. Edges touching a disabled node
// are flagged once per node, not once per edge, since the point is to warn
// about the node's behavior, not enumerate every connection.
fun validateConnections(graphInfo: GraphInfo): List<ValidationIssue> {
    val issues = mutableListOf<ValidationIssue>()

    for (invalid in graphInfo.invalidEdges) {
        if (invalid.reason == InvalidEdgeReason.UNKNOWN_SOURCE) {
            issues.add(
                ValidationIssue(
                    id = "dangling-connection-source",
                    severity = Severity.ERROR,
                    message = "Connections reference a node named \"${invalid.from}\", which does not exist.",
                ),
            )
        } else {
            issues.add(
                ValidationIssue(
                    id = "dangling-connection-target",
                    severity = Severity.ERROR,
                    message = "The connection from \"${invalid.from}\" points to \"${invalid.to ?: "an unknown node"}\", which does not exist.",
                ),
            )
        }
    }

    val flagged = mutableSetOf<String>()
    fun flagDisabled(name: String) {
        val node = graphInfo.nodesByName[name]
        val isDisabled = node?.get("disabled").asBooleanOrNull() == true
        if (isDisabled && name !in flagged) {
            flagged.add(name)
            issues.add(
                ValidationIssue(
                    id = "connection-through-disabled-node",
                    severity = Severity.WARNING,
                    message = "\"$name\" is disabled, but n8n still passes data through disabled nodes at runtime.",
                    nodeName = name,
                ),
            )
        }
    }

    for (edge in graphInfo.edges) {
        flagDisabled(edge.from)
        flagDisabled(edge.to)
    }

    return issues
}
