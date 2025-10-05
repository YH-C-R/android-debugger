package com.android.debugger.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavController
import com.android.debugger.R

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
            Button(onClick = { navController.navigate(Screen.FileDump.route) }) { Text(text = stringResource(
                R.string.button_FileDump)) }
            Button(onClick = { navController.navigate(Screen.Command.route) }) { Text(text = stringResource(
                R.string.button_Command)) }
            Button(onClick = { navController.navigate(Screen.Sensor.route) }) { Text(text = stringResource(
                R.string.button_Sensor)) }
        }
    }
}