package com.n8nvalidator.app.validation.rules

import com.n8nvalidator.app.validation.GraphInfo
import com.n8nvalidator.app.validation.Severity
import com.n8nvalidator.app.validation.ValidationIssue
import com.n8nvalidator.app.validation.Workflow
import com.n8nvalidator.app.validation.asStringOrNull

// Isolated nodes (no edges at all) get a more direct message than the
// generic "unreachable" one, since the cause is obvious and worth calling
// out distinctly for a beginner.
fun validateReachability(workflow: Workflow, graphInfo: GraphInfo): List<ValidationIssue> {
    val issues = mutableListOf<ValidationIssue>()

    for (node in workflow.nodes) {
        val name = node["name"].asStringOrNull() ?: continue
        if (graphInfo.visited.contains(name)) continue

        val hasOutgoing = (graphInfo.adjacency[name]?.size ?: 0) > 0
        val hasIncoming = (graphInfo.reverseAdjacency[name]?.size ?: 0) > 0

        if (!hasOutgoing && !hasIncoming) {
            issues.add(
                ValidationIssue(
                    id = "isolated-node",
                    severity = Severity.WARNING,
                    message = "\"$name\" has no connections at all and will never run.",
                    nodeName = name,
                ),
            )
        } else {
            issues.add(
                ValidationIssue(
                    id = "unreachable-node",
                    severity = Severity.WARNING,
                    message = "\"$name\" can't be reached from any trigger node.",
                    nodeName = name,
                ),
            )
        }
    }

    return issues
}
