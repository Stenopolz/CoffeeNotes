package ui.homescreen

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import data.Coffee
import domain.CoffeeRepository
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch
import ui.photo.loadPhoto
import kotlin.time.Duration.Companion.milliseconds

class HomeScreenModel(
    private val repository: CoffeeRepository,
) : ViewModel() {
    val searchFieldState = TextFieldState()

    private val coffeeList = MutableStateFlow<List<Coffee>>(emptyList())
    private var searchJob: Job? = null

    @OptIn(FlowPreview::class)
    fun onStart() {
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            snapshotFlow { searchFieldState.text }
                .debounce(200.milliseconds)
                .collect {
                    searchCoffee(it.toString())
                }
        }
    }

    fun getCoffee(): StateFlow<List<Coffee>> = coffeeList

    suspend fun loadPhoto(photoId: Int): ImageBitmap? = repository.loadPhoto(photoId)

    fun searchCoffee(query: String) {
        viewModelScope.launch {
            if (query.isNotBlank()) {
                coffeeList.value = repository.searchCoffee(query)
            } else {
                coffeeList.value = repository.getCoffeeList()
            }
        }
    }
}
