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
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.savedstate.read
import co.touchlab.kermit.Logger
import com.example.compose.AppTheme
import data.Coffee
import data.Recipe
import domain.CoffeeRepository
import org.koin.mp.KoinPlatform
import ui.coffeedetailsscreen.CoffeeDetailsScreen
import ui.coffeeeditorscreen.CoffeeEditorScreen
import ui.homescreen.HomeScreen
import ui.recipeeditorscreen.RecipeEditorScreen
import ui.settingsscreen.SettingsScreen

private const val HOME = "home"
private const val SETTINGS = "settings"
private const val NEW_COFFEE = "coffee/new"
private const val DETAILS = "coffee/{coffeeId}"
private const val EDIT_COFFEE = "coffee/{coffeeId}/edit"
private const val EDIT_RECIPE = "coffee/{coffeeId}/recipe/{recipeId}"
private const val NEW_RECIPE_ID = -1

private fun recipeRoute(coffeeId: Int, recipeId: Int = NEW_RECIPE_ID) =
    "coffee/$coffeeId/recipe/$recipeId"

internal data class RecipeEditorData(val coffee: Coffee, val recipe: Recipe?)

internal suspend fun CoffeeRepository.loadRecipeEditorData(coffeeId: Int, recipeId: Int): RecipeEditorData? {
    val coffee = getCoffee(coffeeId) ?: return null
    val recipe = if (recipeId == NEW_RECIPE_ID) null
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
        NavHost(navigator, startDestination = HOME) {
            composable(HOME) { entry ->
                HomeScreen.Content(
                    navigateToDetails = { navigator.ifCurrent(entry) { navigate("coffee/${it.id}") } },
                    navigateToAddNewCoffee = { navigator.ifCurrent(entry) { navigate(NEW_COFFEE) } },
                    navigateToSettings = { navigator.ifCurrent(entry) { navigate(SETTINGS) } },
                )
            }
            composable(SETTINGS) { entry ->
                SettingsScreen(navigateBack = { navigator.ifCurrent(entry) { popBackStack() } }).Content()
            }
            composable(NEW_COFFEE) { entry ->
                CoffeeEditorScreen(navigateBack = { navigator.ifCurrent(entry) { popBackStack() } }).Content()
            }
            composable(DETAILS, arguments = listOf(navArgument("coffeeId") { type = NavType.IntType })) { entry ->
                val coffeeId = requireNotNull(entry.arguments).read { getInt("coffeeId") }
                RequiredData(entry, navigator, load = { repository.getCoffee(coffeeId) }) {
                    CoffeeDetailsScreen(
                        coffee = it,
                        navigateBack = { navigator.ifCurrent(entry) { popBackStack() } },
                        editCoffee = { item -> navigator.ifCurrent(entry) { navigate("coffee/${item.id}/edit") } },
                        editRecipe = { item, recipe ->
                            navigator.ifCurrent(entry) { navigate(recipeRoute(item.id, recipe?.id ?: NEW_RECIPE_ID)) }
                        },
                    ).Content()
                }
            }
            composable(EDIT_COFFEE, arguments = listOf(navArgument("coffeeId") { type = NavType.IntType })) { entry ->
                val coffeeId = requireNotNull(entry.arguments).read { getInt("coffeeId") }
                RequiredData(entry, navigator, load = { repository.getCoffee(coffeeId) }) {
                    CoffeeEditorScreen(it, navigateBack = { navigator.ifCurrent(entry) { popBackStack() } }).Content()
                }
            }
            composable(
                EDIT_RECIPE,
                arguments = listOf(
                    navArgument("coffeeId") { type = NavType.IntType },
                    navArgument("recipeId") { type = NavType.IntType },
                ),
            ) { entry ->
                val arguments = requireNotNull(entry.arguments)
                val coffeeId = arguments.read { getInt("coffeeId") }
                val recipeId = arguments.read { getInt("recipeId") }
                RequiredData(entry, navigator, load = { repository.loadRecipeEditorData(coffeeId, recipeId) }) {
                    RecipeEditorScreen(
                        coffee = it.coffee,
                        recipe = it.recipe,
                        navigateBack = { navigator.ifCurrent(entry) { popBackStack() } },
                        replaceRecipe = { recipe ->
                            navigator.ifCurrent(entry) {
                                navigate(recipeRoute(coffeeId, recipe.id)) {
                                    popUpTo(entry.destination.id) { inclusive = true }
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
