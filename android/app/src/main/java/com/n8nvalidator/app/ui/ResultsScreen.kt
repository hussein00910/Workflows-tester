package com.n8nvalidator.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.n8nvalidator.app.validation.Verdict

@Composable
fun ResultsScreen(
    files: List<FileResult>,
    onFileClick: (FileResult) -> Unit,
    onReset: () -> Unit,
) {
    val readyCount = files.count { it.verdict == Verdict.READY }
    val issuesCount = files.size - readyCount

    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = "${files.size} files checked", style = MaterialTheme.typography.titleLarge)
            Text(
                text = "$readyCount ready to import, $issuesCount with issues",
                style = MaterialTheme.typography.bodyMedium,
            )
            Button(onClick = onReset, modifier = Modifier.padding(top = 12.dp)) {
                Text("Choose another folder")
            }
        }
        HorizontalDivider()
        LazyColumn(modifier = Modifier.fillMaxWidth()) {
            items(files, key = { it.entry.documentId }) { file ->
                FileRow(file = file, onClick = { onFileClick(file) })
                HorizontalDivider()
            }
        }
    }
}

@Composable
private fun FileRow(file: FileResult, onClick: () -> Unit) {
    val isReady = file.verdict == Verdict.READY
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isReady) Color(0xFFE8F5E9) else Color(0xFFFDECEA),
        ),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(text = file.entry.displayName, style = MaterialTheme.typography.bodyLarge)
            Row(
                modifier = Modifier.padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = if (isReady) "Ready to import" else "Has issues",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isReady) Color(0xFF2E7D32) else Color(0xFFC62828),
                )
                Text(
                    text = "${file.errorCount} errors, ${file.warningCount} warnings, ${file.infoCount} notes",
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}
