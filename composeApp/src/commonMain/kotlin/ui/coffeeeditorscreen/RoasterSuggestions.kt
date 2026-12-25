package ui.coffeeeditorscreen

internal const val MAX_ROASTER_SUGGESTIONS = 5

/**
 * Returns the [roasters] that contain [query], ignoring case.
 * Names starting with the query come first, otherwise the order of [roasters] is kept.
 */
internal fun suggestRoasters(
    query: String,
    roasters: List<String>,
    limit: Int = MAX_ROASTER_SUGGESTIONS,
): List<String> {
    val text = query.trim()
    if (text.isEmpty()) return emptyList()

    val matches = roasters.filter { it.contains(text, ignoreCase = true) }
    // Nothing left to complete
    if (matches.singleOrNull() == text) return emptyList()

    return matches
        .sortedByDescending { it.startsWith(text, ignoreCase = true) }
        .take(limit)
}
