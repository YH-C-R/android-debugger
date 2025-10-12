package com.android.debugger.ui.features

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Card
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.android.debugger.R
import com.android.debugger.ui.component.EditBar
import com.android.debugger.ui.component.ExportButton
import com.android.debugger.ui.theme.DebuggerTheme

@Composable
fun FileDumpScreen(fileDumpViewModel: FileDumpViewModel = viewModel()) {
    val fileContent by fileDumpViewModel.fileContent.collectAsState()

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        FilePathEdit(fileContent = fileContent, onRunClicked = { filePath ->
            Log.d("FileDumpScreen", "onRunClicked: $filePath")
            fileDumpViewModel.loadFileInfo(filePath)
        })
    }
}

@Composable
fun FilePathEdit(fileContent: String?, onRunClicked: (String) -> Unit) {
    var filePath by remember { mutableStateOf("") } // Default for easy testing
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Card {
            EditBar(
                value = filePath, onValueChange = { filePath = it },
                onRunClick = { onRunClicked(filePath) },
                onHistoryList = {/* not sure*/ },
                hint = stringResource(R.string.edit_file_path_hint),
                Modifier.fillMaxWidth()
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(fileContent ?: "")
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Section 3: QR Code
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(100.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                ExportButton(modifier = Modifier.align(Alignment.CenterEnd), onClick = {})
                Box( // for qrcode
                    modifier = Modifier
                        .size(80.dp)
                        .background(Color.White)
                        .align(Alignment.Center)
                )
            }
        }
    }
}

@Preview(backgroundColor = 0xFFDEEFF8)
@Composable
fun FilePathEditPreview() {
    DebuggerTheme {
        FilePathEdit(fileContent = "Preview content", onRunClicked = {})
    }
}
