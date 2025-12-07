package com.android.debugger.ui.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.android.debugger.R
import com.android.debugger.ui.features.WifiShareData
import com.android.debugger.util.formatFileSize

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
fun QRCodeDialog(wifiShareData: WifiShareData, onDismiss: () -> Unit) {
    val qrCodeSize = dimensionResource(R.dimen.qr_code_size)
    val qrCornerRadius = dimensionResource(R.dimen.qr_code_corner_radius)
    val qrTextPadding = dimensionResource(R.dimen.qr_code_text_padding)
    val spacingMedium = dimensionResource(R.dimen.spacing_medium)
    val spacingSmall = dimensionResource(R.dimen.spacing_small)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.wifi_sharing_title),
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // QR Code
                Image(
                    bitmap = wifiShareData.qrCode.asImageBitmap(),
                    contentDescription = stringResource(R.string.content_desc_qr_code),
                    modifier = Modifier
                        .size(qrCodeSize)
                        .background(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(spacingSmall)
                        )
                        .padding(spacingSmall)
                )

                Spacer(modifier = Modifier.height(spacingMedium))

                // File info
                Text(
                    text = wifiShareData.fileName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = formatFileSize(wifiShareData.fileSize),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(spacingMedium))

                // Instructions
                Text(
                    text = stringResource(R.string.wifi_sharing_instruction),
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(spacingSmall))

                // URL
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(qrCornerRadius)
                ) {
                    Text(
                        text = wifiShareData.url,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(qrTextPadding),
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(spacingSmall))

                Text(
                    text = stringResource(R.string.wifi_sharing_warning),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.button_stop_sharing))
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
