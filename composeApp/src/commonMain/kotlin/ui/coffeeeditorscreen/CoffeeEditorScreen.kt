package ui.coffeeeditorscreen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.text.input.KeyboardType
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

@OptIn(ExperimentalMaterial3Api::class)
class CoffeeEditorScreen(
    private val coffeeId: Int? = null,
    private val navigateBack: () -> Unit,
) {

    @Composable
    fun Content() {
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
            is EditorState.Ready -> Editor(coffee = current.item, screenModel = screenModel)
        }
    }

    @Composable
    private fun Editor(coffee: Coffee?, screenModel: CoffeeEditorScreenModel) {
        val isEditMode = coffee != null

        var title by rememberSaveable { mutableStateOf(coffee?.title ?: "") }
        var origin by rememberSaveable { mutableStateOf(coffee?.origin ?: "") }
        var roaster by rememberSaveable { mutableStateOf(coffee?.roaster ?: "") }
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
                                screenModel.saveCoffee(title, origin, roaster, rating)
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
                    ),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(stringResource(Res.string.coffee_name)) }
                )
                TextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = origin,
                    onValueChange = { origin = it },
                    label = { Text(stringResource(Res.string.country_of_origin)) }
                )
                TextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = roaster,
                    onValueChange = { roaster = it },
                    label = { Text(stringResource(Res.string.roaster_name)) }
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
}

