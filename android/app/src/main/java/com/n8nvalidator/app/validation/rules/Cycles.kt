package com.n8nvalidator.app.validation.rules

import com.n8nvalidator.app.validation.GraphInfo
import com.n8nvalidator.app.validation.Severity
import com.n8nvalidator.app.validation.ValidationIssue

// A cycle where every node in its SCC has some edge leading outside it is an
// intentional loop pattern (e.g. SplitInBatches) - info only. A cycle with
// no escape edge anywhere in the SCC would run forever - an error.
// Self-loops are reported separately with a clearer, beginner-friendly
// message rather than folding them into the generic cycle note.
fun validateCycles(graphInfo: GraphInfo): List<ValidationIssue> {
    val issues = mutableListOf<ValidationIssue>()

    graphInfo.sccs.forEachIndexed { i, component ->
        if (graphInfo.escapable[i]) {
            issues.add(
                ValidationIssue(
                    id = "loop-detected",
                    severity = Severity.INFO,
                    message = "Nodes ${component.joinToString(", ")} form a loop with a way out - this looks like an intentional loop (e.g. batching), not a bug.",
                ),
            )
        } else {
            issues.add(
                ValidationIssue(
                    id = "infinite-loop",
                    severity = Severity.ERROR,
                    message = "Nodes ${component.joinToString(", ")} form a cycle with no way out - this would run forever.",
                ),
            )
        }
    }

    for (name in graphInfo.selfLoops) {
        issues.add(
            ValidationIssue(
                id = "self-loop",
                severity = Severity.WARNING,
                message = "\"$name\" connects to itself.",
                nodeName = name,
            ),
        )
    }

    return issues
}
