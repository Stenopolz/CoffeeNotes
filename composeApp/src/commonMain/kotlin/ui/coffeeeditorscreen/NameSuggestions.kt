package ui.coffeeeditorscreen

import co.touchlab.kermit.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn

/** Keeps the [names] that [load] suggests for the latest text of one form field. */
internal class NameSuggestions(
    scope: CoroutineScope,
    private val load: suspend (text: String) -> List<String>,
) {
    private val text = MutableStateFlow("")

    @OptIn(ExperimentalCoroutinesApi::class)
    val names: StateFlow<List<String>> = text
        .mapLatest { loadOrEmpty(it) }
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    fun onTextChange(newText: String) {
        text.value = newText
    }

    private suspend fun loadOrEmpty(text: String): List<String> =
        try {
            if (text.isBlank()) emptyList() else load(text)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Suggestions are optional, the form works without them
            Logger.w("Cannot load suggestions", e)
            emptyList()
        }
}
