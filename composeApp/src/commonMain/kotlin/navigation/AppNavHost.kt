package navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import ui.coffeedetailsscreen.CoffeeDetailsScreen
import ui.coffeeeditorscreen.CoffeeEditorScreen
import ui.homescreen.HomeScreen
import ui.recipeeditorscreen.RecipeEditorScreen
import ui.settingsscreen.SettingsScreen

@Composable
internal fun AppNavHost() {
    val navigator = rememberNavController()
    NavHost(navigator, startDestination = Home) {
        composable<Home> { entry ->
            HomeScreen.Content(
                navigateToDetails = { navigator.ifCurrent(entry) { navigate(CoffeeDetails(it)) } },
                navigateToAddNewCoffee = { navigator.ifCurrent(entry) { navigate(CoffeeEditor()) } },
                navigateToSettings = { navigator.ifCurrent(entry) { navigate(Settings) } },
            )
        }
        composable<Settings> { entry ->
            SettingsScreen(navigateBack = { navigator.ifCurrent(entry) { popBackStack() } }).Content()
        }
        composable<CoffeeDetails> { entry ->
            CoffeeDetailsScreen(
                coffeeId = entry.toRoute<CoffeeDetails>().coffeeId,
                navigateBack = { navigator.ifCurrent(entry) { popBackStack() } },
                editCoffee = { navigator.ifCurrent(entry) { navigate(CoffeeEditor(it)) } },
                editRecipe = { coffeeId, recipeId ->
                    navigator.ifCurrent(entry) { navigate(RecipeEditor(coffeeId, recipeId)) }
                },
            ).Content()
        }
        composable<CoffeeEditor> { entry ->
            CoffeeEditorScreen(
                coffeeId = entry.toRoute<CoffeeEditor>().coffeeId,
                navigateBack = { navigator.ifCurrent(entry) { popBackStack() } },
            ).Content()
        }
        composable<RecipeEditor> { entry ->
            val route = entry.toRoute<RecipeEditor>()
            RecipeEditorScreen(
                coffeeId = route.coffeeId,
                recipeId = route.recipeId,
                isDuplicate = route.isDuplicate,
                navigateBack = { navigator.ifCurrent(entry) { popBackStack() } },
                replaceRecipe = { recipeId ->
                    navigator.ifCurrent(entry) {
                        navigate(RecipeEditor(route.coffeeId, recipeId, isDuplicate = true)) {
                            popUpTo<RecipeEditor> { inclusive = true }
                        }
                    }
                },
            ).Content()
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
