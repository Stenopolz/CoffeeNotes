package ui.homescreen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import data.Coffee
import coffeenotes.composeapp.generated.resources.Res
import coffeenotes.composeapp.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.koin.mp.KoinPlatform
import ui.photo.CoffeePhoto

/** Makes the photo about square on a card with one line for each text. */
private val PHOTO_WIDTH = 124.dp

@Composable
fun HomeScreen(
    navigateToDetails: (coffeeId: Int) -> Unit,
    navigateToAddNewCoffee: () -> Unit,
    navigateToSettings: () -> Unit,
) {
    val screenModel = viewModel { KoinPlatform.getKoin().get<HomeScreenModel>() }
    val coffeeList by screenModel.getCoffee().collectAsStateWithLifecycle()

    LifecycleEventEffect(Lifecycle.Event.ON_START) { screenModel.onStart() }

    MainContent(
        navigateToDetails = navigateToDetails,
        navigateToAddNewCoffee = navigateToAddNewCoffee,
        navigateToSettings = navigateToSettings,
        screenModel = screenModel,
        coffeeList = coffeeList,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainContent(
    navigateToDetails: (coffeeId: Int) -> Unit,
    navigateToAddNewCoffee: () -> Unit,
    navigateToSettings: () -> Unit,
    screenModel: HomeScreenModel,
    coffeeList: List<Coffee>,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(Res.string.app_name),
                        style = MaterialTheme.typography.headlineSmall
                    )
                },
                actions = {
                    IconButton(
                        onClick = navigateToSettings,
                    ) {
                        Icon(
                            Icons.Filled.Settings,
                            contentDescription = stringResource(Res.string.settings)
                        )
                    }
                }
            )
        },
        bottomBar = {
            Box(
                modifier = Modifier.fillMaxWidth().navigationBarsPadding(),
                contentAlignment = Alignment.Center
            ) {
                Button(
                    modifier = Modifier.padding(vertical = 8.dp),
                    onClick = navigateToAddNewCoffee
                ) {
                    Text(
                        text = stringResource(Res.string.add_new_coffee),
                        style = MaterialTheme.typography.titleLarge
                    )
                }
            }
        }
    ) { paddingValues ->
        val searchFieldState = screenModel.searchFieldState


        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .consumeWindowInsets(paddingValues)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            stickyHeader {
                // The background hides the cards that scroll under the field
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.background)
                        .padding(top = 8.dp, bottom = 16.dp)
                ) {
                    SearchField(searchFieldState)
                }
            }
            items(coffeeList, key = { it.id }) { coffee ->
                CoffeeRow(coffee, screenModel::loadPhoto) {
                    navigateToDetails(coffee.id)
                }
            }
        }
    }
}

/**
 * The list below is the search result, so the field never expands. The Material `SearchBar` does not fit here:
 * it blocks the on-screen keyboard until it is expanded.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SearchField(searchFieldState: TextFieldState) {
    val label = stringResource(Res.string.search_coffee_placeholder)
    val containerColor = SearchBarDefaults.colors().containerColor

    TextField(
        state = searchFieldState,
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentDescription = label },
        placeholder = { Text(label) },
        trailingIcon = {
            if (searchFieldState.text.isNotEmpty()) {
                IconButton(
                    // Keeps the icon clear of the rounded end of the field
                    modifier = Modifier.offset(x = (-4).dp),
                    onClick = {
                        searchFieldState.clearText()
                    }
                ) {
                    Icon(Icons.Filled.Clear, contentDescription = stringResource(Res.string.clear))
                }
            }
        },
        lineLimits = TextFieldLineLimits.SingleLine,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        shape = SearchBarDefaults.inputFieldShape,
        colors = SearchBarDefaults.inputFieldColors(
            focusedContainerColor = containerColor,
            unfocusedContainerColor = containerColor,
        ).copy(
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
        ),
    )
}

@Composable
private fun CoffeeRow(
    coffee: Coffee,
    loadPhoto: suspend (photoId: Int) -> ImageBitmap?,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Box {
            // The text sets the height of the card, and the photo fills it
            Box(Modifier.matchParentSize()) {
                CoffeePhoto(
                    photoId = coffee.photoId,
                    title = coffee.title,
                    loadPhoto = loadPhoto,
                    modifier = Modifier.width(PHOTO_WIDTH).fillMaxHeight(),
                )
            }
            Column(
                modifier = Modifier.padding(
                    start = PHOTO_WIDTH + 16.dp,
                    top = 8.dp,
                    end = 16.dp,
                    bottom = 8.dp,
                )
            ) {
                Text(
                    text = coffee.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    modifier = Modifier.padding(
                        top = 8.dp
                    ),
                    text = coffee.origin,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = coffee.roaster,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = stringResource(Res.string.rating_format, coffee.rating),
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}
