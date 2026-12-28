package ui.recipeeditorscreen

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import data.Recipe
import domain.CoffeeRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import ui.EditorState

class RecipeEditorScreenModel(
    private val coffeeId: Int,
    private val recipeId: Int?,
    private val repository: CoffeeRepository,
) : ViewModel() {
    sealed interface NavigationEvent {
        data object Back : NavigationEvent
        data class Replace(val recipeId: Int) : NavigationEvent
    }

    private val navigationEvents = Channel<NavigationEvent>(Channel.BUFFERED)
    val navigation = navigationEvents.receiveAsFlow()
    private val showDeleteConfirmationDialog = MutableStateFlow(false)
    private var leaving = false
    private val editorState = MutableStateFlow<EditorState<Recipe>>(EditorState.Loading)
    val state = editorState.asStateFlow()

    private val newRecipe = Recipe(
        coffeeId = coffeeId,
        temperature = 0,
        totalTimeSeconds = 0,
        grindSize = 0,
        waterAmountGrams = "",
        weightGrams = "",
        notes = "",
        rating = 0,
    )

    private val recipe: Recipe?
        get() = (editorState.value as? EditorState.Ready)?.item

    init {
        viewModelScope.launch {
            val recipe = recipeId?.let { id -> repository.getRecipes(coffeeId).firstOrNull { it.id == id } }
            val isMissing = if (recipeId == null) repository.getCoffee(coffeeId) == null else recipe == null
            if (isMissing) {
                Logger.w("Cannot edit recipe: required data is missing")
                navigationEvents.send(NavigationEvent.Back)
            } else {
                editorState.value = EditorState.Ready(recipe)
            }
        }
    }

    fun isChanged(
        temperature: Int,
        totalTime: Int,
        grindSize: Int,
        waterAmount: String,
        weight: String,
        notes: String,
        rating: Int,
    ): Boolean {
        if (editorState.value == EditorState.Loading) return false
        val recipe = recipe ?: newRecipe
        return recipe.withInput(temperature, totalTime, grindSize, waterAmount, weight, notes, rating) != recipe
    }

    fun saveRecipe(
        temperature: Int,
        totalTime: Int,
        grindSize: Int,
        waterAmount: String,
        weight: String,
        notes: String,
        rating: Int,
    ) {
        val recipe = recipe
        leaveAfter {
            if (recipe != null) {
                // Edit mode - update existing recipe
                repository.updateRecipe(
                    recipe = recipe.withInput(temperature, totalTime, grindSize, waterAmount, weight, notes, rating)
                )
            } else {
                // Add mode - create new recipe
                repository.addRecipe(
                    recipe = newRecipe.withInput(temperature, totalTime, grindSize, waterAmount, weight, notes, rating)
                )
            }

            NavigationEvent.Back
        }
    }

    fun onDeleteClick() {
        showDeleteConfirmationDialog.value = true
    }

    fun onConfirmDeleteClick() {
        leaveAfter {
            recipe?.let {
                repository.removeRecipe(it)
            }
            NavigationEvent.Back
        }
    }

    fun onDismissDeleteClick() {
        showDeleteConfirmationDialog.value = false
    }

    fun onDuplicateClick() {
        val recipe = recipe ?: return
        leaveAfter {
            NavigationEvent.Replace(repository.addRecipe(recipe.copy(id = 0)).id)
        }
    }

    /** Every action here closes the editor, so only the first one runs and repeated taps are ignored. */
    private fun leaveAfter(action: suspend () -> NavigationEvent) {
        if (leaving || editorState.value == EditorState.Loading) return
        leaving = true
        viewModelScope.launch { navigationEvents.send(action()) }
    }

    fun getShowDeleteConfirmationDialog(): StateFlow<Boolean> = showDeleteConfirmationDialog

    private fun Recipe.withInput(
        temperature: Int,
        totalTime: Int,
        grindSize: Int,
        waterAmount: String,
        weight: String,
        notes: String,
        rating: Int,
    ) = copy(
        temperature = temperature,
        totalTimeSeconds = totalTime,
        grindSize = grindSize,
        waterAmountGrams = waterAmount,
        weightGrams = weight,
        notes = notes,
        rating = rating,
    )
}

