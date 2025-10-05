package com.android.debugger

import android.content.pm.PackageInfo
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi

import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo

import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.window.core.layout.WindowWidthSizeClass
import com.android.debugger.ui.theme.DebugerTheme

class MainActivity : ComponentActivity() {
    @OptIn(ExperimentalMaterial3AdaptiveApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val version = try {
            val packageInfo: PackageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getPackageInfo(packageName, 0)
            } else {
                @Suppress("DEPRECATION")
                packageManager.getPackageInfo(packageName, 0)
            }
            packageInfo.versionName
        } catch (ignore: Exception) { }

        setContent {
            DebugerTheme {
                // This function requires the Activity context, which `this` provides.
                val adaptiveInfo = currentWindowAdaptiveInfo()

                // Pass the calculated width class to your main screen.
                DebuggerScreen(
                    widthSizeClass = adaptiveInfo.windowSizeClass.windowWidthSizeClass,
                    appVersion = version as String
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebuggerScreen(widthSizeClass: WindowWidthSizeClass, appVersion: String) { // This now uses the correct WindowWidthSizeClass

    // This `when` statement uses the widthSizeClass to choose the right spacing
    // for phones (Compact), tablets (Expanded), and other sizes.
    val spacingBetweenText = when (widthSizeClass) {
        WindowWidthSizeClass.COMPACT -> 16.dp
        WindowWidthSizeClass.MEDIUM -> 24.dp
        WindowWidthSizeClass.EXPANDED -> 32.dp
        else -> 16.dp // A sensible default
    }

    Scaffold(
        bottomBar = {
            BottomAppBar {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(onClick = { /* TODO: Implement Function 1 */ }) { Text(text = stringResource(R.string.button_FileDump)) }
                    Button(onClick = { /* TODO: Implement Function 2 */ }) { Text(text = stringResource(R.string.button_Command)) }
                    Button(onClick = { /* TODO: Implement Function 3 */ }) { Text(text = stringResource(R.string.button_Sensor)) }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.onboarding_slogan),
                style = MaterialTheme.typography.headlineSmall
            )

            // The flexible spacer that uses the value calculated above.
            Spacer(modifier = Modifier.height(spacingBetweenText))

            Text(
                text = "v.$appVersion",
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }
}

// Preview for a standard phone layout
@Preview(showBackground = true, device = "spec:shape=Normal,width=360,height=640,unit=dp,dpi=480")
@Composable
fun DebuggerScreenPhonePreview() {
    DebugerTheme {
        DebuggerScreen(widthSizeClass = WindowWidthSizeClass.COMPACT, "1.0")
    }
}

// Preview for a standard tablet layout
@Preview(showBackground = true, device = "spec:shape=Normal,width=1280,height=800,unit=dp,dpi=480")
@Composable
fun DebuggerScreenTabletPreview() {
    DebugerTheme {
        DebuggerScreen(widthSizeClass = WindowWidthSizeClass.EXPANDED, "1.0")
    }
}

