package com.n8nvalidator.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxSize
import com.n8nvalidator.app.ui.MainScreen
import com.n8nvalidator.app.ui.WorkflowValidatorViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: WorkflowValidatorViewModel by viewModels()

    private val pickFolder = registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            viewModel.onFolderPicked(uri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    val state by viewModel.state.collectAsState()
                    val selectedFile by viewModel.selectedFile.collectAsState()

                    MainScreen(
                        state = state,
                        selectedFile = selectedFile,
                        detailReportState = viewModel.detailReport,
                        onPickFolder = { pickFolder.launch(null) },
                        onFileSelected = viewModel::onFileSelected,
                        onDetailDismissed = viewModel::onDetailDismissed,
                        onReset = viewModel::onReset,
                    )
                }
            }
        }
    }
}
