package ui.coffeeeditorscreen

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import data.Coffee
import domain.CoffeeRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

class CoffeeEditorScreenModel(
    private val coffee: Coffee?,
    private val repository: CoffeeRepository,
) : ViewModel() {
    private val backEvents = Channel<Unit>(Channel.BUFFERED)
    val navigateBack = backEvents.receiveAsFlow()
    private var saving = false

    fun saveCoffee(
        title: String,
        origin: String,
        roaster: String,
        rating: String,
    ) {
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

