package com.android.debugger.ui.component

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.android.debugger.R
import com.android.debugger.ui.theme.RectangleWithHalfCircleShape

@Composable
fun ExportButton(modifier: Modifier = Modifier, onClick: () -> Unit) {
    Button(
        onClick = { /* TODO: Generate QR code */ },
        shape = RectangleWithHalfCircleShape(),
        modifier = modifier
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = "Export"
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Export")
        }
    }
}

@Composable
fun RunButton(modifier: Modifier, onClick: () -> Unit) {
    Button(onClick = onClick) {
        Text(text = stringResource(R.string.button_run))
    }
}
