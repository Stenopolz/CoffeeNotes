package ui.coffeeeditorscreen

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import data.Coffee
import domain.CoffeeRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import ui.EditorState

class CoffeeEditorScreenModel(
    private val coffeeId: Int?,
    private val repository: CoffeeRepository,
) : ViewModel() {
    private val backEvents = Channel<Unit>(Channel.BUFFERED)
    val navigateBack = backEvents.receiveAsFlow()
    private var saving = false
    private val editorState = MutableStateFlow<EditorState<Coffee>>(
        if (coffeeId == null) EditorState.Ready(null) else EditorState.Loading
    )
    val state = editorState.asStateFlow()

    private val loadedRoasterNames = MutableStateFlow<List<String>>(emptyList())
    val roasterNames = loadedRoasterNames.asStateFlow()

    init {
        loadRoasterNames()
        if (coffeeId != null) load(coffeeId)
    }

    private fun load(coffeeId: Int) {
        viewModelScope.launch {
            val coffee = repository.getCoffee(coffeeId)
            if (coffee == null) {
                Logger.w("Cannot edit coffee: coffee is missing")
                backEvents.send(Unit)
            } else {
                editorState.value = EditorState.Ready(coffee)
            }
        }
    }

    private fun loadRoasterNames() {
        viewModelScope.launch {
            try {
                loadedRoasterNames.value = repository.getRoasterNames()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Suggestions are optional, the form works without them
                Logger.w("Cannot load roaster names", e)
            }
        }
    }

    fun saveCoffee(
        title: String,
        origin: String,
        roaster: String,
        rating: String,
    ) {
        val coffee = (editorState.value as? EditorState.Ready ?: return).item
        if (saving) return
        saving = true
        viewModelScope.launch {
            if (coffee != null) {
                // Edit mode - update existing coffee
                repository.updateCoffee(
                    coffee = coffee.copy(
                        title = title,
                        origin = origin,
                        roaster = roaster,
                        rating = rating.toIntOrNull() ?: 0,
                    )
                )
            } else {
                // Add mode - create new coffee
                repository.addCoffee(
                    Coffee(
                        id = 0,
                        title = title,
                        origin = origin,
                        roaster = roaster,
                        rating = rating.toIntOrNull() ?: 0,
                    )
                )
            }

            backEvents.send(Unit)
        }
    }
}

