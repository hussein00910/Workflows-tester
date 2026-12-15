package com.n8nvalidator.app.validation

import com.n8nvalidator.app.validation.rules.hasCredentials
import com.n8nvalidator.app.validation.rules.KNOWN_NODE_TYPES
import com.n8nvalidator.app.validation.rules.findTriggerNodes
import com.n8nvalidator.app.validation.rules.parseJsonText
import com.n8nvalidator.app.validation.rules.validateConnections
import com.n8nvalidator.app.validation.rules.validateCredentials
import com.n8nvalidator.app.validation.rules.validateCycles
import com.n8nvalidator.app.validation.rules.validateMetadata
import com.n8nvalidator.app.validation.rules.validateNodeTypes
import com.n8nvalidator.app.validation.rules.validateNodes
import com.n8nvalidator.app.validation.rules.validateReachability
import com.n8nvalidator.app.validation.rules.validateStructure
import com.n8nvalidator.app.validation.rules.validateTriggers

private fun buildNodeRows(workflow: Workflow, graphInfo: GraphInfo): List<NodeRow> {
    return workflow.nodes.mapIndexed { index, node ->
        val rawName = node["name"].asStringOrNull()
        val name = if (rawName != null && rawName.isNotBlank()) rawName else "#${index + 1}"
        val badges = mutableListOf<NodeBadge>()

        val isTrigger = graphInfo.triggers.contains(name)
        if (isTrigger) badges.add(NodeBadge.TRIGGER)
        if (node["disabled"].asBooleanOrNull() == true) badges.add(NodeBadge.DISABLED)
        if (graphInfo.visited.contains(name)) {
            if (!isTrigger) badges.add(NodeBadge.REACHABLE)
        } else {
            badges.add(NodeBadge.UNREACHABLE)
        }
        if (hasCredentials(node)) badges.add(NodeBadge.HAS_CREDENTIALS)
        val type = node["type"].asStringOrNull()
        if (type != null && type !in KNOWN_NODE_TYPES) badges.add(NodeBadge.UNRECOGNIZED_TYPE)

        val rawId = node["id"].asStringOrNull()
        val id = if (rawId != null && rawId.isNotBlank()) rawId else "unknown-$index"
        val typeLabel = if (type != null && type.isNotBlank()) type else "unknown"

        NodeRow(id = id, name = name, type = typeLabel, badges = badges)
    }
}

private fun finalize(issues: List<ValidationIssue>, nodes: List<NodeRow>): ValidationReport {
    val errorCount = issues.count { it.severity == Severity.ERROR }
    val warningCount = issues.count { it.severity == Severity.WARNING }
    val infoCount = issues.count { it.severity == Severity.INFO }

    return ValidationReport(
        verdict = if (errorCount == 0) Verdict.READY else Verdict.HAS_ISSUES,
        issues = issues,
        nodes = nodes,
        summary = ValidationSummary(errorCount, warningCount, infoCount),
    )
}

// Entry point: takes the raw text of a workflow file and runs the full
// validation pipeline. Hard structural failures (invalid JSON, missing
// nodes/connections, etc.) short-circuit immediately with just that one
// issue; everything past that point runs every rule and merges the results.
fun runValidation(text: String): ValidationReport {
    val (data, parseIssue) = parseJsonText(text)
    if (parseIssue != null) {
        return finalize(listOf(parseIssue), emptyList())
    }

    val (workflow, structuralIssue) = validateStructure(data)
    if (workflow == null) {
        return finalize(listOf(structuralIssue!!), emptyList())
    }

    val built = buildGraph(workflow)
    val triggers = findTriggerNodes(workflow).mapNotNull { it["name"].asStringOrNull() }
    val (visited, order) = traverse(built.adjacency, triggers)
    val cycles = detectCycles(built.adjacency)

    val graphInfo = GraphInfo(
        nodesByName = built.nodesByName,
        adjacency = built.adjacency,
        reverseAdjacency = built.reverseAdjacency,
        edges = built.edges,
        invalidEdges = built.invalidEdges,
        sccs = cycles.sccs,
        escapable = cycles.escapable,
        selfLoops = cycles.selfLoops,
        triggers = triggers,
        visited = visited,
        order = order,
    )

    val issues = buildList {
        addAll(validateNodes(workflow))
        addAll(validateConnections(graphInfo))
        addAll(validateTriggers(graphInfo))
        addAll(validateReachability(workflow, graphInfo))
        addAll(validateCycles(graphInfo))
        addAll(validateCredentials(workflow))
        addAll(validateNodeTypes(workflow))
        addAll(validateMetadata(workflow))
    }

    return finalize(issues, buildNodeRows(workflow, graphInfo))
}
