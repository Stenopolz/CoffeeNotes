package ui.coffeeeditorscreen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import data.Coffee
import org.koin.core.parameter.parametersOf
import coffeenotes.composeapp.generated.resources.Res
import coffeenotes.composeapp.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.koin.mp.KoinPlatform
import ui.EditorState
import ui.LoadingIndicator

@Composable
fun CoffeeEditorScreen(
    coffeeId: Int?,
    navigateBack: () -> Unit,
) {
    val screenModel = viewModel {
        KoinPlatform.getKoin().get<CoffeeEditorScreenModel> { parametersOf(coffeeId) }
    }
    val currentNavigateBack by rememberUpdatedState(navigateBack)
    LaunchedEffect(screenModel) {
        screenModel.navigateBack.collect { currentNavigateBack() }
    }

    val state by screenModel.state.collectAsState()
    when (val current = state) {
        EditorState.Loading -> LoadingIndicator()
        is EditorState.Ready -> Editor(
            coffee = current.item,
            screenModel = screenModel,
            navigateBack = navigateBack,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Editor(
    coffee: Coffee?,
    screenModel: CoffeeEditorScreenModel,
    navigateBack: () -> Unit,
) {
    val isEditMode = coffee != null

    var title by rememberSaveable { mutableStateOf(coffee?.title ?: "") }
    var origin by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(coffee?.origin ?: ""))
    }
    var roaster by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(coffee?.roaster ?: ""))
    }
    val countrySuggestions by screenModel.countrySuggestions.collectAsState()
    val roasterSuggestions by screenModel.roasterSuggestions.collectAsState()
    var rating by rememberSaveable { mutableStateOf(coffee?.rating?.toString() ?: "0") }
    val digitsPattern = remember { Regex("^\\d*\$") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isEditMode) stringResource(Res.string.edit_coffee) else stringResource(Res.string.add_new_coffee),
                        style = MaterialTheme.typography.headlineSmall
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            navigateBack()
                        }
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(Res.string.back))
                    }
                },
                actions = {
                    IconButton(
                        modifier = Modifier,
                        onClick = {
                            screenModel.saveCoffee(title, origin.text, roaster.text, rating)
                        }
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = stringResource(Res.string.save))
                    }
                }
            )
        },
    ) { paddingValues ->
        Column(
            modifier = Modifier.fillMaxSize()
                .padding(
                    top = paddingValues.calculateTopPadding(),
                    start = 16.dp,
                    end = 16.dp,
                    bottom = paddingValues.calculateBottomPadding()
                )
                .consumeWindowInsets(paddingValues)
                .imePadding()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TextField(
                modifier = Modifier.fillMaxWidth(),
                value = title,
                onValueChange = { title = it },
                label = { Text(stringResource(Res.string.coffee_name)) }
            )
            SuggestionField(
                value = origin,
                onValueChange = {
                    origin = it
                    screenModel.onCountryChange(it.text)
                },
                label = stringResource(Res.string.country_of_origin),
                suggestions = countrySuggestions,
            )
            SuggestionField(
                value = roaster,
                onValueChange = {
                    roaster = it
                    screenModel.onRoasterChange(it.text)
                },
                label = stringResource(Res.string.roaster_name),
                suggestions = roasterSuggestions,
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
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SuggestionField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    label: String,
    suggestions: List<String>,
) {
    // Opens only when the user types, not when an existing coffee is shown or the cursor moves
    var expanded by remember { mutableStateOf(false) }
    val showSuggestions = expanded && suggestions.isNotEmpty()

    ExposedDropdownMenuBox(
        expanded = showSuggestions,
        onExpandedChange = { if (!it) expanded = false },
    ) {
        TextField(
            modifier = Modifier.fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable),
            value = value,
            onValueChange = {
                if (it.text != value.text) expanded = true
                onValueChange(it)
            },
            label = { Text(label) }
        )
        ExposedDropdownMenu(
            expanded = showSuggestions,
            onDismissRequest = { expanded = false },
        ) {
            suggestions.forEach { name ->
                DropdownMenuItem(
                    text = { Text(name) },
                    onClick = {
                        // Put the cursor after the name so that typing continues from there
                        onValueChange(TextFieldValue(name, selection = TextRange(name.length)))
                        expanded = false
                    },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                )
            }
        }
    }
}
