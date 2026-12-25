package navigation

import data.Coffee
import data.Recipe
import domain.CoffeeRepository
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class RecipeEditorDataTest {
    private val coffee = Coffee(id = 1, title = "Coffee", origin = "", roaster = "", rating = 0)
    private val recipe = Recipe(
        id = 2,
        coffeeId = 1,
        temperature = 90,
        totalTimeSeconds = 120,
        grindSize = 1,
        waterAmountGrams = "200",
        weightGrams = "15",
        notes = "",
        rating = 5,
    )

    @Test
    fun newRecipeRequiresCoffeeButNotAnExistingRecipe() = runBlocking {
        val repository = TestRepository(coffee, emptyList())
        assertEquals(RecipeEditorData(coffee, null), repository.loadRecipeEditorData(1, null))
        assertEquals(0, repository.recipeQueries)
    }

    @Test
    fun existingRecipeMustBelongToCoffee() = runBlocking {
        val repository = TestRepository(coffee, listOf(recipe))
        assertEquals(RecipeEditorData(coffee, recipe), repository.loadRecipeEditorData(1, 2))
        assertNull(repository.loadRecipeEditorData(1, 3))
    }

    @Test
    fun missingCoffeeDoesNotQueryRecipes() = runBlocking {
        val repository = TestRepository(null, listOf(recipe))
        assertNull(repository.loadRecipeEditorData(1, 2))
        assertEquals(0, repository.recipeQueries)
    }
}

private class TestRepository(
    private val coffee: Coffee?,
    private val recipes: List<Recipe>,
) : CoffeeRepository {
    var recipeQueries = 0

    override suspend fun getCoffee(coffeeId: Int): Coffee? = coffee?.takeIf { it.id == coffeeId }
    override suspend fun getRecipes(coffeeId: Int): List<Recipe> {
        recipeQueries++
        return recipes.filter { it.coffeeId == coffeeId }
    }

    override suspend fun getCoffeeList(): List<Coffee> = error("Unexpected call")
    override suspend fun searchCoffee(query: String): List<Coffee> = error("Unexpected call")
    override suspend fun addCoffee(coffee: Coffee): Unit = error("Unexpected call")
    override suspend fun updateCoffee(coffee: Coffee): Unit = error("Unexpected call")
    override suspend fun removeCoffee(coffee: Coffee): Unit = error("Unexpected call")
    override suspend fun addRecipe(recipe: Recipe): Recipe = error("Unexpected call")
    override suspend fun updateRecipe(recipe: Recipe): Unit = error("Unexpected call")
    override suspend fun removeRecipe(recipe: Recipe): Unit = error("Unexpected call")
    override suspend fun checkpoint(): Unit = error("Unexpected call")
    override suspend fun close(): Unit = error("Unexpected call")
    override suspend fun reinitialize(): Unit = error("Unexpected call")
}
