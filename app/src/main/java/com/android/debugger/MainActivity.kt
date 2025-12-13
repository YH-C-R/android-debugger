package com.android.debugger

import android.content.pm.PackageInfo
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.window.core.layout.WindowWidthSizeClass
import com.android.debugger.develop.FileDump
import com.android.debugger.ui.component.PageBottomBar
import com.android.debugger.ui.component.Screen
import com.android.debugger.ui.features.CommandScreen
import com.android.debugger.ui.features.FileDumpScreen
import com.android.debugger.ui.features.OnboardingPage
import com.android.debugger.ui.features.SensorScreen
import com.android.debugger.ui.theme.DebuggerTheme
import com.android.debugger.util.PermissionHelper

class MainActivity : ComponentActivity() {
    private lateinit var permissionHelper: PermissionHelper

    @OptIn(ExperimentalMaterial3AdaptiveApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Initialize permission helper
        permissionHelper = PermissionHelper(this)

        // Request storage permissions if not granted
        if (!permissionHelper.hasStoragePermission()) {
            permissionHelper.requestStoragePermission { granted ->
                if (granted) {
                    // Permissions granted, continue with app
                } else {
                    // Permissions denied, show message or handle accordingly
                }
            }
        }

        FileDump.createFakeFile(this, "test.txt")
        FileDump.createFakeFile(this, "test2.txt")
        val version = try {
            val packageInfo: PackageInfo =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    packageManager.getPackageInfo(packageName, 0)
                } else {
                    @Suppress("DEPRECATION") packageManager.getPackageInfo(packageName, 0)
                }
            packageInfo.versionName
        } catch (ignore: Exception) {
        }

        setContent {
            DebuggerTheme {
                // This function requires the Activity context, which `this` provides.
                val adaptiveInfo = currentWindowAdaptiveInfo()

                // Pass the calculated width class to your main screen.
                DebuggerApp(
                    widthSizeClass = adaptiveInfo.windowSizeClass.windowWidthSizeClass,
                    appVersion = (version ?: "0") as String
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebuggerApp(widthSizeClass: WindowWidthSizeClass, appVersion: String) {
    // Create the NavController, which manages the app's navigation state.
    val navController = rememberNavController()

    // Calculate the spacing based on the screen width. This will be passed down.
    val spacingBetweenText = remember(widthSizeClass) {
        when (widthSizeClass) {
            WindowWidthSizeClass.COMPACT -> 8.dp
            WindowWidthSizeClass.MEDIUM -> 16.dp
            WindowWidthSizeClass.EXPANDED -> 32.dp
            else -> 16.dp
        }
    }

    // Create the SINGLE Scaffold that provides the overall layout.
    Scaffold(
        // The bottom bar is part of this permanent structure.
        bottomBar = {
            PageBottomBar(navController = navController)
        }) { innerPadding ->
        NavHost(
            navController = navController,
            modifier = Modifier.padding(innerPadding),
            startDestination = Screen.Main.route
        ) {
            composable(Screen.Main.route) {
                OnboardingPage(spacingBetweenText, appVersion)
            }
            composable(Screen.FileDump.route) {
                FileDumpScreen()
            }
            composable(Screen.Sensor.route) {
                SensorScreen()
            }
            composable(Screen.Command.route) {
                CommandScreen()
            }
        }
    }
}

// Preview for a standard phone layout
@Preview(showBackground = true)
@Composable
fun DebuggerScreenPhonePreview() {
    DebuggerTheme {
        DebuggerApp(widthSizeClass = WindowWidthSizeClass.COMPACT, "1.0")
    }
}
