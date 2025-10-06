package com.android.debugger.ui.features

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.android.debugger.ui.component.ExportButton
import com.android.debugger.ui.theme.DebuggerTheme

@Composable
fun SensorScreen() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        SensorView()
    }
}

@Composable
fun SensorView() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Section 1: Google Map
        Card {
            MapView(Modifier.fillMaxSize())
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Section 2: Satellite log
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(100.dp)
        ) {

        }

        Spacer(modifier = Modifier.height(16.dp))

        // Section 3: QR Code
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                ExportButton(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(16.dp),
                    onClick = {})
                SatelliteView(modifier = Modifier.align(Alignment.Center))
            }
        }
    }
}

@Composable
fun MapView(modifier: Modifier) {
    Box(modifier = Modifier
        .size(400.dp)
        .background(Color.Gray))
}

@Composable
fun SatelliteView(modifier: Modifier) {
    Box(
        modifier = modifier
            .size(150.dp)
            .clip(CircleShape)
            .background(Color.Black)
    )
}

@Preview(backgroundColor = 0xFFDEEFF8)
@Composable
fun SensorPagePreview() {
    DebuggerTheme {
        SensorScreen()
    }
}
