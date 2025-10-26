package com.android.debugger.ui.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

@Composable
fun ExportDialog(
    onDismiss: () -> Unit,
    onDownloadToLocal: () -> Unit,
    onShareToOtherDevice: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Export Files") },
        text = { Text("Choose how you want to export the files:") },
        confirmButton = {
            Column {
                Button(
                    onClick = onDownloadToLocal,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Download to Local Storage")
                }
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = onShareToOtherDevice,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Share to Other Device")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Preview(backgroundColor = 0xFFDEEFF8)
@Composable
fun DialogPreview() {
    ExportDialog({}, {}, {})
}
