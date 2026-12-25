package navigation

import kotlinx.serialization.Serializable

@Serializable
internal data object Home

@Serializable
internal data object Settings

@Serializable
internal data class CoffeeDetails(val coffeeId: Int)

/** Without a [coffeeId] the editor creates a new coffee. */
@Serializable
internal data class CoffeeEditor(val coffeeId: Int? = null)

/** Without a [recipeId] the editor creates a new recipe. [isDuplicate] tells the user that they are editing a copy. */
@Serializable
internal data class RecipeEditor(
    val coffeeId: Int,
    val recipeId: Int? = null,
    val isDuplicate: Boolean = false,
)
