package ui.recipeeditorscreen

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import data.Coffee
import data.Recipe
import domain.CoffeeRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

class RecipeEditorScreenModel(
    private val coffee: Coffee,
    private val recipe: Recipe?,
    private val repository: CoffeeRepository,
) : ViewModel() {
    sealed interface NavigationEvent {
        data object Back : NavigationEvent
        data class Replace(val recipe: Recipe) : NavigationEvent
    }

    private val navigationEvents = Channel<NavigationEvent>(Channel.BUFFERED)
    val navigation = navigationEvents.receiveAsFlow()
    private val showDeleteConfirmationDialog = MutableStateFlow(false)

    fun saveRecipe(
        temperature: Int,
        totalTime: Int,
        grindSize: Int,
        waterAmount: String,
        weight: String,
        notes: String,
        rating: Int,
    ) {
        viewModelScope.launch {
            if (recipe != null) {
                // Edit mode - update existing recipe
                repository.updateRecipe(
                    recipe = recipe.copy(
                        temperature = temperature,
                        totalTimeSeconds = totalTime,
                        grindSize = grindSize,
                        waterAmountGrams = waterAmount,
                        weightGrams = weight,
                        notes = notes,
                        rating = rating,
                    )
                )
            } else {
                // Add mode - create new recipe
                repository.addRecipe(
                    recipe = Recipe(
                        coffeeId = coffee.id,
                        temperature = temperature,
                        totalTimeSeconds = totalTime,
                        grindSize = grindSize,
                        waterAmountGrams = waterAmount,
                        weightGrams = weight,
                        notes = notes,
                        rating = rating,
                    )
                )
            }

            navigationEvents.send(NavigationEvent.Back)
        }
    }

    fun onDeleteClick() {
        showDeleteConfirmationDialog.value = true
    }

    fun onConfirmDeleteClick() {
        viewModelScope.launch {
            recipe?.let {
                repository.removeRecipe(it)
            }
            navigationEvents.send(NavigationEvent.Back)
        }
    }

    fun onDismissDeleteClick() {
        showDeleteConfirmationDialog.value = false
    }

    fun onDuplicateClick() {
        viewModelScope.launch {
            recipe?.let {
                val newRecipe = repository.addRecipe(
                    recipe = it.copy(
                        id = 0
                    )
                )
                navigationEvents.send(NavigationEvent.Replace(newRecipe))
            }
        }
    }

    fun getShowDeleteConfirmationDialog(): StateFlow<Boolean> = showDeleteConfirmationDialog
}

