package com.android.debugger

import android.content.Intent
import android.content.pm.PackageInfo
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import android.widget.Toast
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
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.window.core.layout.WindowWidthSizeClass
import com.android.debugger.develop.FileDump
import com.android.debugger.service.FloatingButtonService
import com.android.debugger.ui.component.PageBottomBar
import com.android.debugger.ui.component.Screen
import com.android.debugger.ui.features.CommandScreen
import com.android.debugger.ui.features.CommandViewModel
import com.android.debugger.ui.features.FileDumpScreen
import com.android.debugger.ui.features.OnboardingPage
import com.android.debugger.ui.features.SensorScreen
import com.android.debugger.ui.theme.DebuggerTheme
import com.android.debugger.util.PermissionHelper
import com.android.debugger.util.ScreenRecordHelper
import com.android.debugger.util.ScreenRecordResultHandler

class MainActivity : ComponentActivity() {
    private lateinit var permissionHelper: PermissionHelper
    lateinit var screenRecordHelper: ScreenRecordHelper
        private set
    var isFloatingButtonActive = false
        private set

    @OptIn(ExperimentalMaterial3AdaptiveApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Initialize permission helper
        permissionHelper = PermissionHelper(this)
        screenRecordHelper = ScreenRecordHelper(this)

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

        // Set up floating button screenshot callback
        setupFloatingButtonCallback()

        // Set up screen recording result callback
        setupScreenRecordCallback()

        // Eagerly create CommandViewModel so it can receive screen recording results
        ViewModelProvider(this)[CommandViewModel::class.java]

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

    private fun setupFloatingButtonCallback() {
        // Set callback for when floating button is clicked
        FloatingButtonService.instance?.setScreenshotCallback {
            // Toggle: start or stop
            if (screenRecordHelper.isRecording()) {
                screenRecordHelper.stopRecording()
            } else {
                screenRecordHelper.startRecordFlow()
            }
        }
    }

    private fun setupScreenRecordCallback() {
        // Set callback for when recording stops
        screenRecordHelper.setOnRecordingStoppedCallback { file ->
            ScreenRecordResultHandler.onRecordingStopped(file)
        }
    }

    fun toggleFloatingButton() {
        Log.d("MainActivity", "toggleFloatingButton called, isActive=$isFloatingButtonActive")
        if (isFloatingButtonActive) {
            stopFloatingButton()
        } else {
            startFloatingButton()
        }
    }

    fun startFloatingButton() {
        Log.d("MainActivity", "startFloatingButton called")
        // Check if overlay permission is granted
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            // Request overlay permission
            Log.d("MainActivity", "Overlay permission not granted, requesting...")
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            startActivity(intent)
            Toast.makeText(this, "Please grant overlay permission", Toast.LENGTH_LONG).show()
            return
        }

        Log.d("MainActivity", "Overlay permission granted, starting service")

        // Start the floating button service
        val intent = Intent(this, FloatingButtonService::class.java).apply {
            action = FloatingButtonService.ACTION_START
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }

        // Wait a bit for service to start, then set callback
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
            setupFloatingButtonCallback()
        }, 500)

        isFloatingButtonActive = true
        Toast.makeText(this, "Floating screenshot button activated", Toast.LENGTH_SHORT).show()
    }

    fun stopFloatingButton() {
        val intent = Intent(this, FloatingButtonService::class.java).apply {
            action = FloatingButtonService.ACTION_STOP
        }
        stopService(intent)
        isFloatingButtonActive = false
        Toast.makeText(this, "Floating screenshot button stopped", Toast.LENGTH_SHORT).show()
    }

    override fun onResume() {
        super.onResume()
        // Reconnect callback if service is still running
        if (FloatingButtonService.instance != null) {
            isFloatingButtonActive = true
            setupFloatingButtonCallback()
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
