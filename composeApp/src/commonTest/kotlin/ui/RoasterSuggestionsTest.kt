package ui

import ui.coffeeeditorscreen.suggestRoasters
import kotlin.test.Test
import kotlin.test.assertEquals

class RoasterSuggestionsTest {
    @Test
    fun blankQueryHasNoSuggestions() {
        assertEquals(emptyList(), suggestRoasters("", listOf("Drop")))
        assertEquals(emptyList(), suggestRoasters("  ", listOf("Drop")))
    }

    @Test
    fun matchIgnoresCaseAndSurroundingSpaces() {
        assertEquals(listOf("Drop"), suggestRoasters(" dR", listOf("Drop", "Koppi")))
        assertEquals(listOf("Кава"), suggestRoasters("кав", listOf("Кава", "Koppi")))
    }

    @Test
    fun prefixMatchesComeFirstAndKeepTheirOrder() {
        assertEquals(
            listOf("Coffee Lab", "Coffee Collective", "Drop Coffee", "April Coffee"),
            suggestRoasters("coffee", listOf("Drop Coffee", "Coffee Lab", "April Coffee", "Coffee Collective")),
        )
    }

    @Test
    fun suggestionsAreLimitedAfterSorting() {
        assertEquals(listOf("ab", "ba"), suggestRoasters("a", listOf("ba", "ca", "ab"), limit = 2))
    }

    @Test
    fun onlyMatchIsHiddenOnceTypedExactly() {
        assertEquals(emptyList(), suggestRoasters("Drop", listOf("Drop", "Koppi")))
        assertEquals(listOf("Drop"), suggestRoasters("drop", listOf("Drop", "Koppi")))
        assertEquals(listOf("Drop", "Drop Coffee"), suggestRoasters("Drop", listOf("Drop", "Drop Coffee")))
    }

    @Test
    fun unknownRoasterHasNoSuggestions() {
        assertEquals(emptyList(), suggestRoasters("xyz", listOf("Drop")))
    }
}
