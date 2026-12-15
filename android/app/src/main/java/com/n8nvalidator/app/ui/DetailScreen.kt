package com.n8nvalidator.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.n8nvalidator.app.validation.NodeBadge
import com.n8nvalidator.app.validation.NodeRow
import com.n8nvalidator.app.validation.Severity
import com.n8nvalidator.app.validation.ValidationIssue
import com.n8nvalidator.app.validation.ValidationReport
import com.n8nvalidator.app.validation.Verdict

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
    fileName: String,
    report: ValidationReport?,
    onDismiss: () -> Unit,
) {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                title = { Text(fileName, maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = onDismiss) {
                        Text("←", style = MaterialTheme.typography.titleLarge)
                    }
                },
            )

            if (report == null) {
                Text(
                    text = "Validating...",
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodyMedium,
                )
                return@Column
            }

            val isReady = report.verdict == Verdict.READY
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (isReady) Color(0xFFE8F5E9) else Color(0xFFFDECEA))
                    .padding(16.dp),
            ) {
                Text(
                    text = if (isReady) "Ready to import" else "Has issues",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isReady) Color(0xFF2E7D32) else Color(0xFFC62828),
                )
                Text(
                    text = "${report.summary.errorCount} errors, ${report.summary.warningCount} warnings, ${report.summary.infoCount} notes",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            LazyColumn(modifier = Modifier.fillMaxSize()) {
                item { IssueSection(severity = Severity.ERROR, label = "Errors", issues = report.issues, openByDefault = true) }
                item { IssueSection(severity = Severity.WARNING, label = "Warnings", issues = report.issues, openByDefault = false) }
                item { IssueSection(severity = Severity.INFO, label = "Notes", issues = report.issues, openByDefault = false) }

                if (report.nodes.isNotEmpty()) {
                    item {
                        Text(
                            text = "Nodes",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                    items(report.nodes, key = { it.id }) { node ->
                        NodeRowItem(node)
                        HorizontalDivider()
                    }
                }
            }
        }
    }
}

@Composable
private fun IssueSection(severity: Severity, label: String, issues: List<ValidationIssue>, openByDefault: Boolean) {
    val group = issues.filter { it.severity == severity }
    if (group.isEmpty()) return

    var expanded by remember(severity) { mutableStateOf(openByDefault) }

    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded }
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(text = "$label (${group.size})", style = MaterialTheme.typography.titleSmall)
            Text(text = if (expanded) "−" else "+")
        }
        if (expanded) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                for (issue in group) {
                    Text(
                        text = "• ${issue.message}",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }
            }
        }
    }
}

private val BADGE_LABELS: Map<NodeBadge, String> = mapOf(
    NodeBadge.TRIGGER to "▶ Trigger",
    NodeBadge.REACHABLE to "✓ Reachable",
    NodeBadge.UNREACHABLE to "⚠ Unreachable",
    NodeBadge.DISABLED to "⏸ Disabled",
    NodeBadge.HAS_CREDENTIALS to "🔑 Credentials",
    NodeBadge.UNRECOGNIZED_TYPE to "? Unrecognized type",
)

@Composable
private fun NodeRowItem(node: NodeRow) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Text(text = node.name, style = MaterialTheme.typography.bodyLarge)
        Text(text = node.type, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (node.badges.isNotEmpty()) {
            Text(
                text = node.badges.joinToString("   ") { BADGE_LABELS[it] ?: it.name },
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}
