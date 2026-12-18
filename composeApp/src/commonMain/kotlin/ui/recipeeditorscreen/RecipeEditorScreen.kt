package ui.recipeeditorscreen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CopyAll
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.koin.getScreenModel
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import coffeenotes.composeapp.generated.resources.Res
import coffeenotes.composeapp.generated.resources.back
import coffeenotes.composeapp.generated.resources.cancel
import coffeenotes.composeapp.generated.resources.coffee_weight
import coffeenotes.composeapp.generated.resources.delete
import coffeenotes.composeapp.generated.resources.delete_recipe
import coffeenotes.composeapp.generated.resources.delete_recipe_confirmation
import coffeenotes.composeapp.generated.resources.duplicate
import coffeenotes.composeapp.generated.resources.edit_recipe
import coffeenotes.composeapp.generated.resources.editing_duplicated_recipe
import coffeenotes.composeapp.generated.resources.grind_size
import coffeenotes.composeapp.generated.resources.more
import coffeenotes.composeapp.generated.resources.new_recipe
import coffeenotes.composeapp.generated.resources.notes
import coffeenotes.composeapp.generated.resources.rating_1_10
import coffeenotes.composeapp.generated.resources.save
import coffeenotes.composeapp.generated.resources.temperature_celsius
import coffeenotes.composeapp.generated.resources.total_brew_time
import coffeenotes.composeapp.generated.resources.water_amount
import data.Coffee
import data.Recipe
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.core.parameter.parametersOf

@OptIn(ExperimentalMaterial3Api::class)
class RecipeEditorScreen(
    private val coffee: Coffee,
    private val recipe: Recipe? = null,
) : Screen {
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val screenModel = getScreenModel<RecipeEditorScreenModel> {
            parametersOf(
                coffee,
                recipe,
                { navigator.pop() },
                { recipe: Recipe -> navigator.replace(RecipeEditorScreen(coffee, recipe)) }
            )
        }

        val isEditMode = recipe != null
        val showConfirmationDialog by screenModel.getShowDeleteConfirmationDialog().collectAsState()
        var showMenu by remember(recipe?.id) { mutableStateOf(false) }
        val snackbarHostState = remember { SnackbarHostState() }
        val scope = rememberCoroutineScope()

        var temperature by remember { mutableStateOf(recipe?.temperature?.toString() ?: "") }
        var totalTime by remember { mutableStateOf(recipe?.totalTimeSeconds?.toString() ?: "") }
        var grindSize by remember { mutableStateOf(recipe?.grindSize?.toString() ?: "") }
        var waterAmount by remember { mutableStateOf(recipe?.waterAmountGrams ?: "") }
        var coffeeWeight by remember { mutableStateOf(recipe?.weightGrams ?: "") }
        var notes by remember { mutableStateOf(recipe?.notes ?: "") }
        var rating by remember { mutableStateOf(recipe?.rating?.toString() ?: "") }
        val digitsPattern = remember { Regex("^\\d*\$") }

        Scaffold(
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState)
            },
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = if (isEditMode) stringResource(Res.string.edit_recipe) else stringResource(
                                Res.string.new_recipe
                            ),
                            style = MaterialTheme.typography.headlineSmall
                        )
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = {
                                navigator.pop()
                            }
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(Res.string.back)
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            modifier = Modifier,
                            onClick = {
                                screenModel.saveRecipe(
                                    temperature = temperature.toIntOrNull() ?: 0,
                                    totalTime = totalTime.toIntOrNull() ?: 0,
                                    grindSize = grindSize.toIntOrNull() ?: 0,
                                    waterAmount = waterAmount,
                                    weight = coffeeWeight,
                                    notes = notes,
                                    rating = rating.toIntOrNull() ?: 0,
                                )
                            }
                        ) {
                            Icon(
                                Icons.Filled.Save,
                                contentDescription = stringResource(Res.string.save)
                            )
                        }
                        if (isEditMode) {
                            IconButton(
                                modifier = Modifier,
                                onClick = {
                                    showMenu = true
                                }
                            ) {
                                Icon(
                                    Icons.Filled.MoreVert,
                                    contentDescription = stringResource(Res.string.more)
                                )
                            }
                            DropdownMenu(
                                expanded = showMenu,
                                onDismissRequest = { showMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = stringResource(Res.string.delete),
                                            modifier = Modifier.padding(start = 8.dp)
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Filled.Delete,
                                            contentDescription = stringResource(Res.string.delete)
                                        )
                                    },
                                    onClick = screenModel::onDeleteClick
                                )
                                val snackbarMessage =
                                    stringResource(Res.string.editing_duplicated_recipe)
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = stringResource(Res.string.duplicate),
                                            modifier = Modifier.padding(start = 8.dp)
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Filled.CopyAll,
                                            contentDescription = stringResource(Res.string.duplicate)
                                        )
                                    },
                                    onClick = {
                                        screenModel.onDuplicateClick()
                                        scope.launch {
                                            snackbarHostState.showSnackbar(
                                                message = snackbarMessage,
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    }
                )
            },
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        top = paddingValues.calculateTopPadding(),
                        start = 16.dp,
                        end = 16.dp,
                        bottom = paddingValues.calculateBottomPadding()
                    ),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = temperature,
                    onValueChange = {
                        if (it.matches(digitsPattern)) {
                            temperature = it
                        }
                    },
                    label = { Text(stringResource(Res.string.temperature_celsius)) },
                    keyboardOptions = KeyboardOptions.Default.copy(
                        keyboardType = KeyboardType.Number
                    ),
                )
                TextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = totalTime,
                    onValueChange = {
                        if (it.matches(digitsPattern)) {
                            totalTime = it
                        }
                    },
                    label = { Text(stringResource(Res.string.total_brew_time)) },
                    keyboardOptions = KeyboardOptions.Default.copy(
                        keyboardType = KeyboardType.Number
                    ),
                )
                TextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = grindSize,
                    onValueChange = {
                        if (it.matches(digitsPattern)) {
                            grindSize = it
                        }
                    },
                    label = { Text(stringResource(Res.string.grind_size)) },
                    keyboardOptions = KeyboardOptions.Default.copy(
                        keyboardType = KeyboardType.Number
                    ),
                )
                TextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = waterAmount,
                    onValueChange = { waterAmount = it },
                    label = { Text(stringResource(Res.string.water_amount)) }
                )
                TextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = coffeeWeight,
                    onValueChange = { coffeeWeight = it },
                    label = { Text(stringResource(Res.string.coffee_weight)) }
                )
                TextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(stringResource(Res.string.notes)) }
                )
                TextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = rating,
                    onValueChange = {
                        if (it.matches(digitsPattern)) {
                            rating = it
                        }
                    },
                    label = { Text(stringResource(Res.string.rating_1_10)) },
                    keyboardOptions = KeyboardOptions.Default.copy(
                        keyboardType = KeyboardType.Number
                    ),
                )
            }
        }

        if (showConfirmationDialog) {
            DeleteConfirmationDialog(
                onConfirm = screenModel::onConfirmDeleteClick,
                onDismiss = screenModel::onDismissDeleteClick
            )
        }
    }

    @Composable
    private fun DeleteConfirmationDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = {
                Text(text = stringResource(Res.string.delete_recipe))
            },
            text = {
                Text(stringResource(Res.string.delete_recipe_confirmation))
            },
            confirmButton = {
                Button(
                    onClick = {
                        onConfirm()
                    }
                ) {
                    Text(stringResource(Res.string.delete))
                }
            },
            dismissButton = {
                Button(
                    onClick = onDismiss
                ) {
                    Text(stringResource(Res.string.cancel))
                }
            }
        )
    }
}

