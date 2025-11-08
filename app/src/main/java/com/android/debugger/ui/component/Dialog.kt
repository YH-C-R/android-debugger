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
    onShareToCloud: () -> Unit,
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
                    Text("Download to Local")
                }
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onShareToCloud,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Download to Cloud")
                }
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onShareToOtherDevice,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Share to Other Device")
                }
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Cancel")
                }
            }
        }
    )
}

@Composable
fun ErrorDialog(hint: String, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Error") },
        text = { Text(hint) },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun QRCordDialog(hint: String, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("QR CODE") },
        text = { Text("scan to download") },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Preview(backgroundColor = 0xFFDEEFF8)
@Composable
fun ExportDialogPreview() {
    ExportDialog({}, {}, {},{})
}
@Preview(backgroundColor = 0xFFDEEFF8)
@Composable
fun ErrorDialogPreview() {
    ErrorDialog("error", onDismiss = {})
}

@Preview(backgroundColor = 0xFFDEEFF8)
@Composable
fun QRCodeDialogPreview() {
    QRCordDialog("qr", onDismiss = {})
}
