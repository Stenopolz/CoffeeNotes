package ui.coffeedetailsscreen

import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import data.Coffee
import data.Recipe
import domain.CoffeeRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import ui.photo.loadPhoto

class CoffeeDetailsScreenModel(
    private val coffeeId: Int,
    private val repository: CoffeeRepository,
) : ViewModel() {
    private val backEvents = Channel<Unit>(Channel.BUFFERED)
    val navigateBack = backEvents.receiveAsFlow()
    private val recipeList = MutableStateFlow<List<Recipe>>(emptyList())
    private val displayedCoffee = MutableStateFlow<Coffee?>(null)
    private val showDeleteConfirmationDialog = MutableStateFlow(false)
    private var leaving = false

    fun onStart() {
        viewModelScope.launch {
            val currentCoffee = repository.getCoffee(coffeeId)
            if (currentCoffee == null) {
                Logger.w("Cannot show coffee details: coffee is missing")
                requestBack()
                return@launch
            }
            displayedCoffee.value = currentCoffee
            recipeList.value = repository.getRecipes(coffeeId)
        }
    }

    fun getRecipes(): StateFlow<List<Recipe>> = recipeList

    fun getCoffee(): StateFlow<Coffee?> = displayedCoffee

    suspend fun loadPhoto(photoId: Int): ImageBitmap? = repository.loadPhoto(photoId)

    fun onDeleteClick() {
        showDeleteConfirmationDialog.value = true
    }

    fun onConfirmDeleteClick() {
        val coffee = displayedCoffee.value ?: return
        viewModelScope.launch {
            repository.removeCoffee(coffee)
            requestBack()
        }
    }

    private suspend fun requestBack() {
        if (!leaving) {
            leaving = true
            backEvents.send(Unit)
        }
    }

    fun onDismissDeleteClick() {
        showDeleteConfirmationDialog.value = false
    }

    fun getShowDeleteConfirmationDialog(): StateFlow<Boolean> = showDeleteConfirmationDialog
}
