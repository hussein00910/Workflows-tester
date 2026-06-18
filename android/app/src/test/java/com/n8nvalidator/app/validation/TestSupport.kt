package com.n8nvalidator.app.validation

import com.n8nvalidator.app.validation.rules.parseJsonText
import com.n8nvalidator.app.validation.rules.validateStructure

// Parses a full workflow JSON document the same way runValidation does, so
// rule unit tests can build a `Workflow` from a literal JSON string instead
// of hand-constructing JsonObject trees.
fun workflowOf(json: String): Workflow {
    val (data, parseIssue) = parseJsonText(json)
    check(parseIssue == null) { "invalid JSON in test fixture: ${parseIssue?.message}" }
    val (workflow, structuralIssue) = validateStructure(data)
    check(structuralIssue == null) { "structural issue in test fixture: ${structuralIssue?.message}" }
    return workflow!!
}

// Assembles a full GraphInfo the same way runValidation does, mirroring
// tests/helpers/buildGraphInfo.ts, so individual rule tests can exercise a
// rule against a realistic graph without going through the whole pipeline.
fun buildGraphInfo(workflow: Workflow, triggers: List<String> = emptyList()): GraphInfo {
    val built = buildGraph(workflow)
    val (visited, order) = traverse(built.adjacency, triggers)
    val cycles = detectCycles(built.adjacency)
    return GraphInfo(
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
}
