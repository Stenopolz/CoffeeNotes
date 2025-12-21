package ui.coffeeeditorscreen

import cafe.adriel.voyager.core.model.ScreenModel
import cafe.adriel.voyager.core.model.screenModelScope
import data.Coffee
import domain.CoffeeRepository
import kotlinx.coroutines.launch

class CoffeeEditorScreenModel(
    private val coffee: Coffee?,
    private val repository: CoffeeRepository,
    private val navigateBack: () -> Unit,
) : ScreenModel {

    fun saveCoffee(
        title: String,
        origin: String,
        roaster: String,
        rating: String,
    ) {
        screenModelScope.launch {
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

            navigateBack()
        }
    }
}

