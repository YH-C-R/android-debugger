package com.android.debugger.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.android.debugger.R
import com.android.debugger.develop.Item
import com.android.debugger.ui.icons.TriangleIcon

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
            Button(onClick = { navController.navigate(Screen.FileDump.route) }) {
                Text(
                    text = stringResource(
                        R.string.button_FileDump
                    )
                )
            }
            Button(onClick = { navController.navigate(Screen.Command.route) }) {
                Text(
                    text = stringResource(
                        R.string.button_Command
                    )
                )
            }
            Button(onClick = { navController.navigate(Screen.Sensor.route) }) {
                Text(
                    text = stringResource(
                        R.string.button_Sensor
                    )
                )
            }
        }
    }
}

@Composable
fun EditBar(
    value: String,
    onValueChange: (String) -> Unit,
    onRunClick: () -> Unit,
    onHistoryList: () -> Unit,
    hint: String,
    modifier: Modifier = Modifier
) {
    val keyboardController = LocalSoftwareKeyboardController.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Default.Create, contentDescription = "Command")
        Spacer(modifier = Modifier.width(8.dp))
        TextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.weight(1f),
            placeholder = { Text(hint) },
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                disabledContainerColor = Color.Transparent,
                focusedIndicatorColor = Color.Black,
                unfocusedIndicatorColor = Color.LightGray,
            ),
            keyboardOptions = KeyboardOptions(
                autoCorrect = false,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(
                onDone = {
                    keyboardController?.hide()
                }
            ),
            singleLine = true
        )
        Spacer(modifier = Modifier.width(8.dp))
        RunButton(modifier = Modifier, onClick = onRunClick)
        IconButton(onClick = onHistoryList) {
            Icon(
                imageVector = TriangleIcon,
                contentDescription = "Show command history"
            )
        }
    }
}

@Composable
fun EditBarMenu(item: Item, onFavorite: () -> Unit, onClear: () -> Unit, onSelected: () -> Unit) {
    DropdownMenuItem(
        text = { Text(item.record) },
        leadingIcon = {
            IconButton(onClick = {
                onFavorite()
            })
            {
                Icon(
                    imageVector = if (item.isFavorite) Icons.Filled.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = if (item.isFavorite) "Unmark as favorite" else "Mark as favorite",
                    tint = if (item.isFavorite) MaterialTheme.colorScheme.primary else Color.Gray
                )
            }
        },
        trailingIcon = {
            IconButton(onClick = {
                onClear()
            }) {
                Icon(
                    imageVector = Icons.Default.Clear,
                    contentDescription = "Delete",
                )
            }
        },
        onClick = onSelected
    )
}
