package com.android.debugger.ui.features

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

// NOTE: FileDumpScreen() should be defined in its own file, like `DebugDump.kt`.
// Example placeholder:
@Composable
fun CommandScreen() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text("This is the Command Page")
    }
}