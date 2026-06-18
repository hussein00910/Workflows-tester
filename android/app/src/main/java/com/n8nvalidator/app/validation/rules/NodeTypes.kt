package com.n8nvalidator.app.validation.rules

import com.n8nvalidator.app.validation.Severity
import com.n8nvalidator.app.validation.ValidationIssue
import com.n8nvalidator.app.validation.Workflow
import com.n8nvalidator.app.validation.asStringOrNull

// A non-exhaustive set of common built-in n8n node types. Anything not in
// this list is treated as a soft warning, not an error - community, custom,
// and newer nodes are expected to miss it.
val KNOWN_NODE_TYPES: Set<String> = setOf(
    "n8n-nodes-base.manualTrigger",
    "n8n-nodes-base.webhook",
    "n8n-nodes-base.scheduleTrigger",
    "n8n-nodes-base.cron",
    "n8n-nodes-base.errorTrigger",
    "n8n-nodes-base.executeWorkflowTrigger",
    "n8n-nodes-base.respondToWebhook",
    "n8n-nodes-base.set",
    "n8n-nodes-base.function",
    "n8n-nodes-base.functionItem",
    "n8n-nodes-base.code",
    "n8n-nodes-base.if",
    "n8n-nodes-base.switch",
    "n8n-nodes-base.merge",
    "n8n-nodes-base.splitInBatches",
    "n8n-nodes-base.splitOut",
    "n8n-nodes-base.itemLists",
    "n8n-nodes-base.filter",
    "n8n-nodes-base.aggregate",
    "n8n-nodes-base.sort",
    "n8n-nodes-base.limit",
    "n8n-nodes-base.removeDuplicates",
    "n8n-nodes-base.renameKeys",
    "n8n-nodes-base.dateTime",
    "n8n-nodes-base.noOp",
    "n8n-nodes-base.wait",
    "n8n-nodes-base.stopAndError",
    "n8n-nodes-base.executeWorkflow",
    "n8n-nodes-base.httpRequest",
    "n8n-nodes-base.graphql",
    "n8n-nodes-base.html",
    "n8n-nodes-base.xml",
    "n8n-nodes-base.markdown",
    "n8n-nodes-base.moveBinaryData",
    "n8n-nodes-base.readBinaryFile",
    "n8n-nodes-base.writeBinaryFile",
    "n8n-nodes-base.spreadsheetFile",
    "n8n-nodes-base.compression",
    "n8n-nodes-base.crypto",
    "n8n-nodes-base.emailSend",
    "n8n-nodes-base.emailReadImap",
    "n8n-nodes-base.slack",
    "n8n-nodes-base.gmail",
    "n8n-nodes-base.googleSheets",
    "n8n-nodes-base.googleDrive",
    "n8n-nodes-base.googleCalendar",
    "n8n-nodes-base.postgres",
    "n8n-nodes-base.mySql",
    "n8n-nodes-base.mongoDb",
    "n8n-nodes-base.redis",
    "n8n-nodes-base.ftp",
    "n8n-nodes-base.ssh",
    "n8n-nodes-base.s3",
    "n8n-nodes-base.telegram",
    "n8n-nodes-base.discord",
    "n8n-nodes-base.notion",
    "n8n-nodes-base.airtable",
    "n8n-nodes-base.hubspot",
    "n8n-nodes-base.openWeatherMap",
)

// Soft warnings, not errors: an unrecognized type or missing typeVersion is
// common for community/custom/newer nodes and shouldn't block readiness.
fun validateNodeTypes(workflow: Workflow): List<ValidationIssue> {
    val issues = mutableListOf<ValidationIssue>()

    workflow.nodes.forEachIndexed { index, node ->
        val name = node["name"].asStringOrNull()
        val label = if (name != null && name.isNotBlank()) name else "#${index + 1}"

        val type = node["type"].asStringOrNull()
        if (type != null && type.isNotBlank() && type !in KNOWN_NODE_TYPES) {
            issues.add(
                ValidationIssue(
                    id = "unrecognized-node-type",
                    severity = Severity.WARNING,
                    message = "\"$label\" uses node type \"$type\", which isn't in this tool's known list. It may be a community or custom node.",
                    nodeName = label,
                ),
            )
        }

        if (node["typeVersion"] == null) {
            issues.add(
                ValidationIssue(
                    id = "missing-type-version",
                    severity = Severity.WARNING,
                    message = "\"$label\" is missing a \"typeVersion\".",
                    nodeName = label,
                ),
            )
        }
    }

    return issues
}
