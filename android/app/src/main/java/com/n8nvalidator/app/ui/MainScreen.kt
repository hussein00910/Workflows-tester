package com.n8nvalidator.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.n8nvalidator.app.validation.ValidationReport
import kotlinx.coroutines.flow.StateFlow

@Composable
fun MainScreen(
    state: ScreenState,
    selectedFile: FileResult?,
    detailReportState: StateFlow<ValidationReport?>,
    onPickFolder: () -> Unit,
    onFileSelected: (FileResult) -> Unit,
    onDetailDismissed: () -> Unit,
    onReset: () -> Unit,
) {
    val detailReport by detailReportState.collectAsState()

    Box(modifier = Modifier.fillMaxSize()) {
        when (state) {
            is ScreenState.Idle -> IdleScreen(onPickFolder = onPickFolder)
            is ScreenState.Scanning -> ScanningScreen(scanned = state.scanned, total = state.total)
            is ScreenState.Results -> ResultsScreen(
                files = state.files,
                onFileClick = onFileSelected,
                onReset = onReset,
            )
        }

        if (selectedFile != null) {
            DetailScreen(
                fileName = selectedFile.entry.displayName,
                report = detailReport,
                onDismiss = onDetailDismissed,
            )
        }
    }
}
