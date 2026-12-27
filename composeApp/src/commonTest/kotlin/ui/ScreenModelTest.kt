package ui

import data.Coffee
import data.Recipe
import di.screenViewModels
import domain.CoffeeRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.koin.core.parameter.parametersOf
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import ui.coffeedetailsscreen.CoffeeDetailsScreenModel
import ui.coffeeeditorscreen.CoffeeEditorScreenModel
import ui.recipeeditorscreen.RecipeEditorScreenModel
import ui.recipeeditorscreen.RecipeEditorScreenModel.NavigationEvent
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class ScreenModelTest {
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
    private val repository = TestRepository(listOf(coffee), listOf(recipe))

    @BeforeTest
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun existingRecipeIsLoaded() = runTest {
        val model = RecipeEditorScreenModel(coffeeId = 1, recipeId = 2, repository = repository)
        assertEquals(EditorState.Loading, model.state.value)
        advanceUntilIdle()
        assertEquals(EditorState.Ready(recipe), model.state.value)
    }

    @Test
    fun newRecipeStartsEmpty() = runTest {
        val model = RecipeEditorScreenModel(coffeeId = 1, recipeId = null, repository = repository)
        advanceUntilIdle()
        assertEquals(EditorState.Ready(null), model.state.value)
    }

    @Test
    fun recipeEditorGoesBackWhenDataIsMissing() = runTest {
        val missingRecipe = RecipeEditorScreenModel(coffeeId = 1, recipeId = 3, repository = repository)
        assertEquals(NavigationEvent.Back, missingRecipe.navigation.first())
        val missingCoffee = RecipeEditorScreenModel(coffeeId = 5, recipeId = null, repository = repository)
        assertEquals(NavigationEvent.Back, missingCoffee.navigation.first())
    }

    @Test
    fun repeatedDuplicateAddsOneRecipeAndOpensIt() = runTest {
        val model = RecipeEditorScreenModel(coffeeId = 1, recipeId = 2, repository = repository)
        advanceUntilIdle()
        model.onDuplicateClick()
        model.onDuplicateClick()
        assertEquals(NavigationEvent.Replace(TestRepository.NEW_ID), model.navigation.first())
        advanceUntilIdle()
        assertEquals(listOf(recipe.copy(id = 0)), repository.addedRecipes)
    }

    @Test
    fun coffeeEditorLoadsExistingCoffee() = runTest {
        val model = CoffeeEditorScreenModel(coffeeId = 1, repository = repository)
        assertEquals(EditorState.Loading, model.state.value)
        advanceUntilIdle()
        assertEquals(EditorState.Ready(coffee), model.state.value)
    }

    @Test
    fun coffeeEditorGoesBackWhenCoffeeIsMissing() = runTest {
        CoffeeEditorScreenModel(coffeeId = 5, repository = repository).navigateBack.first()
    }

    @Test
    fun repeatedSaveAddsOneCoffee() = runTest {
        val model = CoffeeEditorScreenModel(coffeeId = null, repository = repository)
        repeat(2) { model.saveCoffee(title = "New", origin = "", roaster = "", rating = "7") }
        advanceUntilIdle()
        assertEquals(listOf(Coffee(title = "New", origin = "", roaster = "", rating = 7)), repository.addedCoffees)
    }

    @Test
    fun coffeeEditorSuggestsRoastersForTheLatestText() = runTest {
        val repository = TestRepository(listOf(coffee), emptyList(), suggestRoasters = { listOf("$it 1", "$it 2") })
        val model = CoffeeEditorScreenModel(coffeeId = 1, repository = repository)
        advanceUntilIdle()
        assertEquals(emptyList(), model.roasterSuggestions.value)
        model.onRoasterChange("D")
        model.onRoasterChange("Dr")
        advanceUntilIdle()
        assertEquals(listOf("Dr 1", "Dr 2"), model.roasterSuggestions.value)
        model.onRoasterChange("")
        advanceUntilIdle()
        assertEquals(emptyList(), model.roasterSuggestions.value)
    }

    @Test
    fun coffeeEditorSuggestsCountriesAndRoastersSeparately() = runTest {
        val repository = TestRepository(
            listOf(coffee),
            emptyList(),
            suggestRoasters = { listOf("Koppi") },
            suggestCountries = { listOf("Kenya") },
        )
        val model = CoffeeEditorScreenModel(coffeeId = null, repository = repository)
        model.onCountryChange("K")
        advanceUntilIdle()
        assertEquals(listOf("Kenya"), model.countrySuggestions.value)
        assertEquals(emptyList(), model.roasterSuggestions.value)
        model.onRoasterChange("K")
        advanceUntilIdle()
        assertEquals(listOf("Koppi"), model.roasterSuggestions.value)
    }

    @Test
    fun coffeeEditorWorksWhenSuggestionsFailToLoad() = runTest {
        val repository = TestRepository(
            listOf(coffee),
            emptyList(),
            suggestRoasters = { if (it == "D") error("Broken database") else listOf("Drop") },
        )
        val model = CoffeeEditorScreenModel(coffeeId = 1, repository = repository)
        model.onRoasterChange("D")
        advanceUntilIdle()
        assertEquals(EditorState.Ready(coffee), model.state.value)
        assertEquals(emptyList(), model.roasterSuggestions.value)
        model.onRoasterChange("Dr")
        advanceUntilIdle()
        assertEquals(listOf("Drop"), model.roasterSuggestions.value)
    }

    @Test
    fun detailsLoadCoffeeAndRecipes() = runTest {
        val model = CoffeeDetailsScreenModel(coffeeId = 1, repository = repository)
        model.onStart()
        advanceUntilIdle()
        assertEquals(coffee, model.getCoffee().value)
        assertEquals(listOf(recipe), model.getRecipes().value)
    }

    @Test
    fun detailsGoBackWhenCoffeeIsMissing() = runTest {
        val model = CoffeeDetailsScreenModel(coffeeId = 5, repository = repository)
        model.onStart()
        model.navigateBack.first()
    }

    @Test
    fun koinPassesIdsToTheModels() = runTest {
        val koin = koinApplication {
            modules(screenViewModels, module { single<CoffeeRepository> { repository } })
        }.koin
        val existing = koin.get<RecipeEditorScreenModel> { parametersOf(1, 2) }
        val new = koin.get<RecipeEditorScreenModel> { parametersOf(1, null) }
        val newCoffee = koin.get<CoffeeEditorScreenModel> { parametersOf(null) }
        advanceUntilIdle()
        assertEquals(EditorState.Ready(recipe), existing.state.value)
        assertEquals(EditorState.Ready(null), new.state.value)
        assertEquals(EditorState.Ready(null), newCoffee.state.value)
    }
}

private class TestRepository(
    private val coffees: List<Coffee>,
    private val recipes: List<Recipe>,
    private val suggestRoasters: (String) -> List<String> = { emptyList() },
    private val suggestCountries: (String) -> List<String> = { emptyList() },
) : CoffeeRepository {
    val addedCoffees = mutableListOf<Coffee>()
    val addedRecipes = mutableListOf<Recipe>()

    override suspend fun getCoffee(coffeeId: Int): Coffee? = coffees.firstOrNull { it.id == coffeeId }
    override suspend fun suggestRoasters(text: String): List<String> = suggestRoasters.invoke(text)
    override suspend fun suggestCountries(text: String): List<String> = suggestCountries.invoke(text)
    override suspend fun getRecipes(coffeeId: Int): List<Recipe> = recipes.filter { it.coffeeId == coffeeId }

    override suspend fun addCoffee(coffee: Coffee) {
        addedCoffees += coffee
    }

    override suspend fun addRecipe(recipe: Recipe): Recipe {
        addedRecipes += recipe
        return recipe.copy(id = NEW_ID)
    }

    override suspend fun getCoffeeList(): List<Coffee> = error("Unexpected call")
    override suspend fun searchCoffee(query: String): List<Coffee> = error("Unexpected call")
    override suspend fun updateCoffee(coffee: Coffee): Unit = error("Unexpected call")
    override suspend fun removeCoffee(coffee: Coffee): Unit = error("Unexpected call")
    override suspend fun updateRecipe(recipe: Recipe): Unit = error("Unexpected call")
    override suspend fun removeRecipe(recipe: Recipe): Unit = error("Unexpected call")
    override suspend fun checkpoint(): Unit = error("Unexpected call")
    override suspend fun close(): Unit = error("Unexpected call")
    override suspend fun reinitialize(): Unit = error("Unexpected call")

    companion object {
        const val NEW_ID = 10
    }
}
