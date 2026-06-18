package com.n8nvalidator.app.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.n8nvalidator.app.scan.FileScanner
import com.n8nvalidator.app.scan.JsonFileEntry
import com.n8nvalidator.app.validation.Severity
import com.n8nvalidator.app.validation.ValidationIssue
import com.n8nvalidator.app.validation.ValidationReport
import com.n8nvalidator.app.validation.ValidationSummary
import com.n8nvalidator.app.validation.Verdict
import com.n8nvalidator.app.validation.runValidation
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

data class FileResult(
    val entry: JsonFileEntry,
    val verdict: Verdict,
    val errorCount: Int,
    val warningCount: Int,
    val infoCount: Int,
)

sealed interface ScreenState {
    data object Idle : ScreenState
    data class Scanning(val scanned: Int, val total: Int) : ScreenState
    data class Results(val files: List<FileResult>) : ScreenState
}

class WorkflowValidatorViewModel(application: Application) : AndroidViewModel(application) {
    private val _state = MutableStateFlow<ScreenState>(ScreenState.Idle)
    val state: StateFlow<ScreenState> = _state.asStateFlow()

    private val _selectedFile = MutableStateFlow<FileResult?>(null)
    val selectedFile: StateFlow<FileResult?> = _selectedFile.asStateFlow()

    private val _detailReport = MutableStateFlow<ValidationReport?>(null)
    val detailReport: StateFlow<ValidationReport?> = _detailReport.asStateFlow()

    fun onFolderPicked(treeUri: Uri) {
        val context = getApplication<Application>()
        try {
            context.contentResolver.takePersistableUriPermission(
                treeUri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        } catch (_: SecurityException) {
            // Best-effort; scanning still works for the current process lifetime.
        }

        viewModelScope.launch {
            _state.value = ScreenState.Scanning(0, 0)
            val entries = withContext(Dispatchers.IO) { FileScanner.scan(context, treeUri) }
            _state.value = ScreenState.Scanning(0, entries.size)

            val results = arrayOfNulls<FileResult>(entries.size)
            val scannedCount = AtomicInteger(0)
            val concurrency = maxOf(2, Runtime.getRuntime().availableProcessors())
            val semaphore = Semaphore(concurrency)

            withContext(Dispatchers.IO) {
                entries.mapIndexed { index, entry ->
                    async {
                        semaphore.withPermit {
                            val report = validateEntry(context, entry)
                            results[index] = FileResult(
                                entry = entry,
                                verdict = report.verdict,
                                errorCount = report.summary.errorCount,
                                warningCount = report.summary.warningCount,
                                infoCount = report.summary.infoCount,
                            )
                            val done = scannedCount.incrementAndGet()
                            _state.value = ScreenState.Scanning(done, entries.size)
                        }
                    }
                }.awaitAll()
            }

            @Suppress("UNCHECKED_CAST")
            _state.value = ScreenState.Results((results as Array<FileResult>).toList())
        }
    }

    fun onFileSelected(fileResult: FileResult) {
        _selectedFile.value = fileResult
        val context = getApplication<Application>()
        viewModelScope.launch {
            val report = withContext(Dispatchers.IO) { validateEntry(context, fileResult.entry) }
            _detailReport.value = report
        }
    }

    fun onDetailDismissed() {
        _selectedFile.value = null
        _detailReport.value = null
    }

    fun onReset() {
        _state.value = ScreenState.Idle
        _selectedFile.value = null
        _detailReport.value = null
    }

    private fun validateEntry(context: Application, entry: JsonFileEntry): ValidationReport {
        val text = try {
            context.contentResolver.openInputStream(entry.uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
        } catch (e: Exception) {
            null
        }

        if (text == null) {
            return ValidationReport(
                verdict = Verdict.HAS_ISSUES,
                issues = listOf(
                    ValidationIssue(
                        id = "read-error",
                        severity = Severity.ERROR,
                        message = "Could not read this file.",
                    ),
                ),
                nodes = emptyList(),
                summary = ValidationSummary(errorCount = 1, warningCount = 0, infoCount = 0),
            )
        }

        return runValidation(text)
    }
}
