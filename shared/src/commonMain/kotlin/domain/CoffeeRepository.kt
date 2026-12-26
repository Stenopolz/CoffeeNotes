package domain

import androidx.room.RoomRawQuery
import androidx.room.immediateTransaction
import androidx.room.useWriterConnection
import co.touchlab.kermit.Logger
import data.Coffee
import data.Recipe
import database.CoffeeDao
import database.CoffeeDatabase
import database.CoffeeDetailsView
import database.CoffeeEntity
import database.CountryDao
import database.RecipeDao
import database.RecipeEntity
import database.RoasterDao
import database.getOrInsertId
import database.searchWords
import database.suggest

interface CoffeeRepository {
    suspend fun getCoffeeList(): List<Coffee>
    suspend fun getCoffee(coffeeId: Int): Coffee?

    /** Coffees where each word of [query] starts a word of the title, country or roaster. */
    suspend fun searchCoffee(query: String): List<Coffee>

    /** Saved roaster names that complete [text], best match first. */
    suspend fun suggestRoasters(text: String): List<String>

    /** Saved country names that complete [text], best match first. */
    suspend fun suggestCountries(text: String): List<String>
    suspend fun addCoffee(coffee: Coffee)
    suspend fun updateCoffee(coffee: Coffee)
    suspend fun removeCoffee(coffee: Coffee)
    suspend fun getRecipes(coffeeId: Int): List<Recipe>
    suspend fun addRecipe(recipe: Recipe): Recipe
    suspend fun updateRecipe(recipe: Recipe)
    suspend fun removeRecipe(recipe: Recipe)
    suspend fun checkpoint()
    suspend fun close()
    suspend fun reinitialize()
}

class CoffeeRepositoryImpl(
    private val getDatabase: () -> CoffeeDatabase
) : CoffeeRepository {

    private var database = getDatabase()
    private var coffeeDao: CoffeeDao = database.getCoffeeDao()
    private var recipeDao: RecipeDao = database.getRecipeDao()
    private var roasterDao: RoasterDao = database.getRoasterDao()
    private var countryDao: CountryDao = database.getCountryDao()

    override suspend fun getCoffeeList(): List<Coffee> {
        return coffeeDao.getAllCoffeeDetails().map { it.toAppData() }
    }

    override suspend fun searchCoffee(query: String): List<Coffee> {
        val matchesByWord = searchWords(query).map { coffeeDao.searchCoffeeDetails(it) }
        if (matchesByWord.isEmpty()) return emptyList()
        return matchesByWord
            .reduce { found, matches -> found.filter(matches.toSet()::contains) }
            .map { it.toAppData() }
    }

    override suspend fun suggestRoasters(text: String): List<String> {
        return roasterDao.suggest(text)
    }

    override suspend fun suggestCountries(text: String): List<String> {
        return countryDao.suggest(text)
    }

    override suspend fun getCoffee(coffeeId: Int): Coffee? =
        coffeeDao.getCoffeeDetailsById(coffeeId)?.toAppData()

    override suspend fun addCoffee(coffee: Coffee) = inTransaction {
        coffeeDao.insertCoffee(
            coffee.toEntity(
                countryId = countryDao.getOrInsertId(coffee.origin),
                roasterId = roasterDao.getOrInsertId(coffee.roaster),
            )
        )
    }

    override suspend fun updateCoffee(coffee: Coffee) = inTransaction {
        val current = coffeeDao.getCoffeeById(coffee.id)
        coffeeDao.updateCoffee(
            coffee.toEntity(
                countryId = countryDao.getOrInsertId(coffee.origin, current?.countryId),
                roasterId = roasterDao.getOrInsertId(coffee.roaster, current?.roasterId),
            )
        )
        deleteUnusedNames()
    }

    override suspend fun removeCoffee(coffee: Coffee) = inTransaction {
        recipeDao.deleteRecipesByCoffeeId(coffee.id)
        coffeeDao.deleteCoffeeById(coffee.id)
        deleteUnusedNames()
    }

    override suspend fun getRecipes(coffeeId: Int): List<Recipe> {
        return recipeDao.getRecipesByCoffeeId(coffeeId).map { it.toAppData() }
    }

    override suspend fun addRecipe(recipe: Recipe): Recipe {
        val recipeId = recipeDao.insertRecipe(recipe.toEntity())
        val recipe = recipeDao.getRecipeById(recipeId.toInt())!! // Should never be null
        return recipe.toAppData()
    }

    override suspend fun updateRecipe(recipe: Recipe) {
        recipeDao.updateRecipe(recipe.toEntity())
    }

    override suspend fun removeRecipe(recipe: Recipe) {
        recipeDao.deleteRecipe(recipe.toEntity())
    }

    override suspend fun checkpoint() {
        coffeeDao.checkpoint(RoomRawQuery("PRAGMA wal_checkpoint(TRUNCATE)"))
    }

    override suspend fun close() {
        database.close()
    }

    override suspend fun reinitialize() {
        Logger.e("Reinitializing database")
        database = getDatabase()
        coffeeDao = database.getCoffeeDao()
        recipeDao = database.getRecipeDao()
        roasterDao = database.getRoasterDao()
        countryDao = database.getCountryDao()
    }

    private suspend fun inTransaction(block: suspend () -> Unit) {
        database.useWriterConnection { connection ->
            connection.immediateTransaction { block() }
        }
    }

    private suspend fun deleteUnusedNames() {
        roasterDao.deleteUnused()
        countryDao.deleteUnused()
    }

    fun CoffeeDetailsView.toAppData(): Coffee {
        return Coffee(
            id = this.id,
            title = this.title,
            origin = this.country,
            roaster = this.roaster,
            rating = this.rating
        )
    }

    fun Coffee.toEntity(countryId: Int?, roasterId: Int?): CoffeeEntity {
        return CoffeeEntity(
            id = this.id,
            title = this.title,
            countryId = countryId,
            roasterId = roasterId,
            rating = this.rating
        )
    }

    fun RecipeEntity.toAppData(): Recipe {
        return Recipe(
            id = this.id,
            coffeeId = this.coffeeId,
            temperature = this.temperature,
            totalTimeSeconds = this.totalTimeSeconds,
            grindSize = this.grindSize,
            waterAmountGrams = this.waterAmountGrams,
            weightGrams = this.weightGrams,
            notes = this.notes,
            rating = this.rating
        )
    }

    fun Recipe.toEntity(): RecipeEntity {
        return RecipeEntity(
            id = this.id,
            coffeeId = this.coffeeId,
            temperature = this.temperature,
            totalTimeSeconds = this.totalTimeSeconds,
            grindSize = this.grindSize,
            waterAmountGrams = this.waterAmountGrams,
            weightGrams = this.weightGrams,
            notes = this.notes,
            rating = this.rating
        )
    }
}
