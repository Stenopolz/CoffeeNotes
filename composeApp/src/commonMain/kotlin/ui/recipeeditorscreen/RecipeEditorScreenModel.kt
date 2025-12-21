package ui.recipeeditorscreen

import cafe.adriel.voyager.core.model.ScreenModel
import cafe.adriel.voyager.core.model.screenModelScope
import data.Coffee
import data.Recipe
import domain.CoffeeRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class RecipeEditorScreenModel(
    private val coffee: Coffee,
    private val recipe: Recipe?,
    private val repository: CoffeeRepository,
    private val navigateBack: () -> Unit,
    private val navigateForward: (Recipe) -> Unit,
) : ScreenModel {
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
        screenModelScope.launch {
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

            navigateBack()
        }
    }

    fun onDeleteClick() {
        showDeleteConfirmationDialog.value = true
    }

    fun onConfirmDeleteClick() {
        screenModelScope.launch {
            recipe?.let {
                repository.removeRecipe(it)
            }
            navigateBack()
        }
    }

    fun onDismissDeleteClick() {
        showDeleteConfirmationDialog.value = false
    }

    fun onDuplicateClick() {
        screenModelScope.launch {
            recipe?.let {
                val newRecipe = repository.addRecipe(
                    recipe = it.copy(
                        id = 0
                    )
                )
                navigateForward(newRecipe)
            }
        }
    }

    fun getShowDeleteConfirmationDialog(): StateFlow<Boolean> = showDeleteConfirmationDialog
}

