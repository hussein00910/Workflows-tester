package com.n8nvalidator.app.validation.rules

import com.n8nvalidator.app.validation.Severity
import com.n8nvalidator.app.validation.ValidationIssue
import com.n8nvalidator.app.validation.Workflow
import com.n8nvalidator.app.validation.asBooleanOrNull
import com.n8nvalidator.app.validation.asStringOrNull

fun validateMetadata(workflow: Workflow): List<ValidationIssue> {
    val issues = mutableListOf<ValidationIssue>()

    val name = workflow.name.asStringOrNull()
    if (name == null || name.isBlank()) {
        issues.add(
            ValidationIssue(
                id = "missing-workflow-name",
                severity = Severity.WARNING,
                message = "This workflow does not have a name.",
            ),
        )
    }

    if (workflow.active.asBooleanOrNull() == true) {
        issues.add(
            ValidationIssue(
                id = "workflow-active",
                severity = Severity.INFO,
                message = "This workflow is marked active in the export. It will need to be re-activated after import.",
            ),
        )
    }

    return issues
}
