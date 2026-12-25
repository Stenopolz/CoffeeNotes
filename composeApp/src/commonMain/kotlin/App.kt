import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import co.touchlab.kermit.Logger
import com.example.compose.AppTheme
import data.Coffee
import data.Recipe
import domain.CoffeeRepository
import kotlinx.serialization.Serializable
import org.koin.mp.KoinPlatform
import ui.coffeedetailsscreen.CoffeeDetailsScreen
import ui.coffeeeditorscreen.CoffeeEditorScreen
import ui.homescreen.HomeScreen
import ui.recipeeditorscreen.RecipeEditorScreen
import ui.settingsscreen.SettingsScreen

@Serializable
private data object Home

@Serializable
private data object Settings

@Serializable
private data class CoffeeDetails(val coffeeId: Int)

/** Without a [coffeeId] the editor creates a new coffee. */
@Serializable
private data class CoffeeEditor(val coffeeId: Int? = null)

/** Without a [recipeId] the editor creates a new recipe. [isDuplicate] tells the user that they are editing a copy. */
@Serializable
private data class RecipeEditor(
    val coffeeId: Int,
    val recipeId: Int? = null,
    val isDuplicate: Boolean = false,
)

internal data class RecipeEditorData(val coffee: Coffee, val recipe: Recipe?)

internal suspend fun CoffeeRepository.loadRecipeEditorData(coffeeId: Int, recipeId: Int?): RecipeEditorData? {
    val coffee = getCoffee(coffeeId) ?: return null
    val recipe = if (recipeId == null) null
    else getRecipes(coffeeId).firstOrNull { it.id == recipeId } ?: return null
    return RecipeEditorData(coffee, recipe)
}

private sealed interface DestinationData<out T> {
    data object Loading : DestinationData<Nothing>
    data object Missing : DestinationData<Nothing>
    data class Ready<T>(val value: T) : DestinationData<T>
}

@Composable
fun App() {
    AppTheme {
        val navigator = rememberNavController()
        val repository = KoinPlatform.getKoin().get<CoffeeRepository>()
        NavHost(navigator, startDestination = Home) {
            composable<Home> { entry ->
                HomeScreen.Content(
                    navigateToDetails = { navigator.ifCurrent(entry) { navigate(CoffeeDetails(it.id)) } },
                    navigateToAddNewCoffee = { navigator.ifCurrent(entry) { navigate(CoffeeEditor()) } },
                    navigateToSettings = { navigator.ifCurrent(entry) { navigate(Settings) } },
                )
            }
            composable<Settings> { entry ->
                SettingsScreen(navigateBack = { navigator.ifCurrent(entry) { popBackStack() } }).Content()
            }
            composable<CoffeeDetails> { entry ->
                val route = entry.toRoute<CoffeeDetails>()
                RequiredData(entry, navigator, load = { repository.getCoffee(route.coffeeId) }) {
                    CoffeeDetailsScreen(
                        coffee = it,
                        navigateBack = { navigator.ifCurrent(entry) { popBackStack() } },
                        editCoffee = { item -> navigator.ifCurrent(entry) { navigate(CoffeeEditor(item.id)) } },
                        editRecipe = { item, recipe ->
                            navigator.ifCurrent(entry) { navigate(RecipeEditor(item.id, recipe?.id)) }
                        },
                    ).Content()
                }
            }
            composable<CoffeeEditor> { entry ->
                val navigateBack: () -> Unit = { navigator.ifCurrent(entry) { popBackStack() } }
                val coffeeId = entry.toRoute<CoffeeEditor>().coffeeId
                if (coffeeId == null) {
                    CoffeeEditorScreen(navigateBack = navigateBack).Content()
                } else {
                    RequiredData(entry, navigator, load = { repository.getCoffee(coffeeId) }) {
                        CoffeeEditorScreen(it, navigateBack = navigateBack).Content()
                    }
                }
            }
            composable<RecipeEditor> { entry ->
                val route = entry.toRoute<RecipeEditor>()
                RequiredData(entry, navigator, load = { repository.loadRecipeEditorData(route.coffeeId, route.recipeId) }) {
                    RecipeEditorScreen(
                        coffee = it.coffee,
                        recipe = it.recipe,
                        isDuplicate = route.isDuplicate,
                        navigateBack = { navigator.ifCurrent(entry) { popBackStack() } },
                        replaceRecipe = { recipe ->
                            navigator.ifCurrent(entry) {
                                navigate(RecipeEditor(route.coffeeId, recipe.id, isDuplicate = true)) {
                                    popUpTo<RecipeEditor> { inclusive = true }
                                }
                            }
                        },
                    ).Content()
                }
            }
        }
    }
}

/**
 * Runs [action] only while [entry] is the current destination. A screen stays clickable while it animates out,
 * so without this check a double tap would navigate twice and could even pop the start destination.
 */
private inline fun NavHostController.ifCurrent(entry: NavBackStackEntry, action: NavHostController.() -> Unit) {
    if (currentBackStackEntry?.id == entry.id) action()
}

@Composable
private fun <T : Any> RequiredData(
    entry: NavBackStackEntry,
    navigator: NavHostController,
    load: suspend () -> T?,
    content: @Composable (T) -> Unit,
) {
    val data by produceState<DestinationData<T>>(DestinationData.Loading, entry.id) {
        val loaded = load()
        value = if (loaded == null) DestinationData.Missing else DestinationData.Ready(loaded)
    }
    val currentEntry by navigator.currentBackStackEntryAsState()
    when (val state = data) {
        DestinationData.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        DestinationData.Missing -> LaunchedEffect(entry, currentEntry) {
            if (currentEntry?.id == entry.id) {
                Logger.w("Cannot show destination ${entry.destination.route}: required data is missing")
                check(navigator.popBackStack()) { "Cannot navigate back from a destination with missing data" }
            }
        }
        is DestinationData.Ready -> content(state.value)
    }
}
