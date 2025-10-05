package com.android.debugger

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview

// This is the main container for your three sections
//@OptIn(ExperimentalMaterial3Api::class)
//@Composable
//fun DebuggerScreen() {
//    // Scaffold provides a layout structure with slots for top bar, bottom bar, etc.
//    Scaffold(
//        bottomBar = {
//            BottomAppBar {
//                // In a real app, you'd use Navigation here.
//                // For now, we'll just show placeholders.
//                Button(onClick = { /* TODO: Navigate to Section 1 */ }) { Text("Func 1") }
//                Button(onClick = { /* TODO: Navigate to Section 2 */ }) { Text("Func 2") }
//                Button(onClick = { /* TODO: Navigate to Section 3 */ }) { Text("Func 3") }
//            }
//        }
//    ) { innerPadding ->
//        // This is where the content for your sections will go
//        // The `innerPadding` is provided by the Scaffold to avoid overlapping with the bars
//        Column(
//            modifier = Modifier
//                .fillMaxSize()
//                .padding(innerPadding),
//            verticalArrangement = Arrangement.Center,
//            horizontalAlignment = Alignment.CenterHorizontally
//        ) {
//            // We'll add the logic to switch between sections here later
//            Text("Content for a section will appear here.")
//        }
//    }
//}

