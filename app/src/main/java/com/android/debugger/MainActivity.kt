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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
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
                OnboardingPage(
                    widthSizeClass = adaptiveInfo.windowSizeClass.windowWidthSizeClass,
                    appVersion = version as String
                )
            }
        }
    }
}

sealed class Screen(val route: String) {
    object Main : Screen("main")
    object FileDump : Screen("file_dump")
    object Command : Screen("command")
    object Sensor : Screen("sensor")
}

@Composable
fun PageBottomBar(navController: NavController) {
    BottomAppBar {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // These buttons now use the NavController to change the page
            Button(onClick = { navController.navigate(Screen.FileDump.route) }) { Text(text = stringResource(R.string.button_FileDump)) }
            Button(onClick = { navController.navigate(Screen.Command.route) }) { Text(text = stringResource(R.string.button_Command)) }
            Button(onClick = { navController.navigate(Screen.Sensor.route) }) { Text(text = stringResource(R.string.button_Sensor)) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnboardingPage(widthSizeClass: WindowWidthSizeClass, appVersion: String) { // This now uses the correct WindowWidthSizeClass
    // This `when` statement uses the widthSizeClass to choose the right spacing
    // for phones (Compact), tablets (Expanded), and other sizes.
    val spacingBetweenText = when (widthSizeClass) {
        WindowWidthSizeClass.COMPACT -> 16.dp
        WindowWidthSizeClass.MEDIUM -> 24.dp
        WindowWidthSizeClass.EXPANDED -> 32.dp
        else -> 16.dp // A sensible default
    }
    val navController = rememberNavController()

    Scaffold(
        bottomBar = {
            PageBottomBar(navController =  navController)
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Main.route, // The app starts on the Main screen
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Main.route) {
                OnboardingPage(spacingBetweenText, appVersion)
            }
            composable(Screen.FileDump.route) {
                FileDumpScreen()
            }
            composable(Screen.Command.route) {
//                CommandScreen()
            }
            composable(Screen.Sensor.route) {
//                SensorScreen()
            }
        }
    }
}

@Composable
fun OnboardingPage(textInterval: Dp, appVersion: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(textInterval),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(R.string.onboarding_slogan),
            style = MaterialTheme.typography.headlineSmall
        )

        // The flexible spacer that uses the value calculated above.
        Spacer(modifier = Modifier.height(textInterval))

        Text(
            text = "v.$appVersion",
            style = MaterialTheme.typography.bodyLarge
        )
    }
}

// NOTE: FileDumpScreen() should be defined in its own file, like `DebugDump.kt`.
// Example placeholder:
@Composable
fun FileDumpScreen() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text("This is the File Dump Page")
    }
}

// Preview for a standard phone layout
@Preview(showBackground = true, device = "spec:shape=Normal,width=360,height=640,unit=dp,dpi=480")
@Composable
fun DebuggerScreenPhonePreview() {
    DebugerTheme {
        OnboardingPage(widthSizeClass = WindowWidthSizeClass.COMPACT, "1.0")
    }
}
