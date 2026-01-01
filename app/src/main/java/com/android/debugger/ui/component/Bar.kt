package com.android.debugger.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.DpOffset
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
            // Sensor page hidden from navigation bar but still accessible
            // Button(onClick = { navController.navigate(Screen.Sensor.route) }) {
            //     Text(
            //         text = stringResource(
            //             R.string.button_Sensor
            //         )
            //     )
            // }
        }
    }
}

abstract interface EditBarActions {
    fun onEditChanged(newText: String)
    fun onRunClick()
    fun onMenuItemDeleted(item: Item)
    fun onMenuItemSelected(item: Item)
    fun onMenuItemFavorite(item: Item)
    fun getMenuItem(): List<Item> {
        return emptyList()
    }
}

@Composable
fun EditBar(
    hint: String,
    editContent: String,
    editBarActions: EditBarActions,
    modifier: Modifier = Modifier
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    var historyMenuExpanded by remember { mutableStateOf(false) }
    var rowWidth by remember { mutableStateOf(0.dp) }
    val density = LocalDensity.current
    Column(
        modifier = modifier
            .onSizeChanged {
                rowWidth = with(density) { it.width.toDp() }
            })
    {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Create, contentDescription = "Command")
            Spacer(modifier = Modifier.width(8.dp))
            TextField(
                value = editContent,
                onValueChange = { editBarActions.onEditChanged(newText = it) },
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
            RunButton(modifier = Modifier, onClick = {
                editBarActions.onRunClick()
            })
            IconButton(onClick = { historyMenuExpanded = true }) {
                Icon(
                    imageVector = TriangleIcon,
                    contentDescription = "Show command history"
                )
            }
        }
        DropdownMenu(
            modifier = Modifier.width(rowWidth),
            expanded = historyMenuExpanded,
            onDismissRequest = { historyMenuExpanded = false },
            offset = DpOffset(x = 0.dp, y = 4.dp)
        ) {
            val menuItems = editBarActions.getMenuItem()
            if (!menuItems.isEmpty()) {
                menuItems.forEach { item ->
                    EditBarMenu(
                        item,
                        onFavorite = { editBarActions.onMenuItemFavorite(item) },
                        onClear = { editBarActions.onMenuItemDeleted(item) },
                        onSelected = {
                            historyMenuExpanded = false
                            editBarActions.onMenuItemSelected(item)
                        })
                }
            } else {
                DropdownMenuItem(
                    text = { Text("No history") },
                    onClick = { historyMenuExpanded = false }
                )
            }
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

@Composable
fun OneFunctionBar(
    hintResId: Int,
    firstBtnTextResId: Int,
    secondBtnTextResId: Int? = null,
    onClick: (String) -> Unit,
    editContent: String? = null,
    onEditChanged: ((String) -> Unit)? = null
) {
    val keyboardController = LocalSoftwareKeyboardController.current

    // String resources
    val hint = stringResource(hintResId)
    val firstBtnText = stringResource(firstBtnTextResId)
    val secondBtnText = secondBtnTextResId?.let { stringResource(it) }

    // Dimension resources
    val buttonWidth = dimensionResource(R.dimen.button_width_small)
    val buttonHeight = dimensionResource(R.dimen.button_height_compact)
    val spacing = dimensionResource(R.dimen.spacing_tiny)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = spacing, horizontal = spacing),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Show TextField only if editContent is provided
        if (editContent != null && onEditChanged != null) {
            TextField(
                value = editContent,
                onValueChange = { onEditChanged(it) },
                modifier = Modifier.weight(1f),
                placeholder = { Text(hint, style = MaterialTheme.typography.bodyMedium) },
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
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium
            )
            Spacer(modifier = Modifier.width(spacing))
        } else {
            // Show function name as text if no TextField
            Text(
                text = hint,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f)
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(spacing)) {
            OutlinedButton(
                onClick = { onClick(firstBtnText) },
                modifier = Modifier
                    .width(buttonWidth)
                    .height(buttonHeight),
                contentPadding = PaddingValues(
                    horizontal = spacing,
                    vertical = spacing
                )
            ) {
                Text(
                    text = firstBtnText,
                    style = MaterialTheme.typography.labelMedium
                )
            }
            // Show second button only if secondBtnText is provided
            if (secondBtnText != null) {
                OutlinedButton(
                    onClick = { onClick(secondBtnText) },
                    modifier = Modifier
                        .width(buttonWidth)
                        .height(buttonHeight),
                    contentPadding = PaddingValues(
                        horizontal = spacing,
                        vertical = spacing
                    )
                ) {
                    Text(
                        text = secondBtnText,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}

@Composable
fun SystemPropertyBar(
    keyHintResId: Int,
    valueHintResId: Int,
    setBtnTextResId: Int,
    getBtnTextResId: Int,
    keyValue: String,
    propertyValue: String,
    onKeyChanged: (String) -> Unit,
    onValueChanged: (String) -> Unit,
    onSetClick: () -> Unit,
    onGetClick: () -> Unit
) {
    val keyboardController = LocalSoftwareKeyboardController.current

    // String resources
    val keyHint = stringResource(keyHintResId)
    val valueHint = stringResource(valueHintResId)
    val setButtonText = stringResource(setBtnTextResId)
    val getButtonText = stringResource(getBtnTextResId)

    // Dimension resources
    val buttonWidth = dimensionResource(R.dimen.button_width_small)
    val buttonHeight = dimensionResource(R.dimen.button_height_compact)
    val spacing = dimensionResource(R.dimen.spacing_tiny)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = spacing, horizontal = spacing),
        verticalArrangement = Arrangement.spacedBy(spacing)
    ) {
        // First row: Key input + Get button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextField(
                value = keyValue,
                onValueChange = onKeyChanged,
                modifier = Modifier.weight(1f),
                placeholder = { Text(keyHint, style = MaterialTheme.typography.bodyMedium) },
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    disabledContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Black,
                    unfocusedIndicatorColor = Color.LightGray,
                ),
                keyboardOptions = KeyboardOptions(
                    autoCorrect = false,
                    imeAction = ImeAction.Next
                ),
                keyboardActions = KeyboardActions(
                    onNext = {
                        // Move focus to value field
                    }
                ),
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium
            )
            Spacer(modifier = Modifier.width(spacing))
            OutlinedButton(
                onClick = onGetClick,
                modifier = Modifier
                    .width(buttonWidth)
                    .height(buttonHeight),
                contentPadding = PaddingValues(
                    horizontal = spacing,
                    vertical = spacing
                )
            ) {
                Text(
                    text = getButtonText,
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }

        // Second row: Value input + Set button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextField(
                value = propertyValue,
                onValueChange = onValueChanged,
                modifier = Modifier.weight(1f),
                placeholder = { Text(valueHint, style = MaterialTheme.typography.bodyMedium) },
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
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium
            )
            Spacer(modifier = Modifier.width(spacing))
            OutlinedButton(
                onClick = onSetClick,
                modifier = Modifier
                    .width(buttonWidth)
                    .height(buttonHeight),
                contentPadding = PaddingValues(
                    horizontal = spacing,
                    vertical = spacing
                )
            ) {
                Text(
                    text = setButtonText,
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}

@Preview(backgroundColor = 0xFFDEEFF8)
@Composable
fun OneFunctionBarPreview() {
    OneFunctionBar(
        hintResId = R.string.function_system_property,
        firstBtnTextResId = R.string.button_set,
        secondBtnTextResId = R.string.button_get,
        onClick = {},
        editContent = "test value",
        onEditChanged = {}
    )
}