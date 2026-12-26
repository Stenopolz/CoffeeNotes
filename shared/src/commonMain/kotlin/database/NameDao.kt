package database

/** A row of a table that stores each name once, such as roasters or countries. */
data class NameRow(
    val id: Int,
    val name: String,
)

internal const val MAX_NAME_SUGGESTIONS = 5

/** What the tables of unique names have in common. */
interface NameDao {
    suspend fun getAll(): List<NameRow>

    /** Names with all the [words], which are [searchWords] joined with spaces, most used first. */
    suspend fun search(words: String): List<String>
    suspend fun insert(name: String): Long
    suspend fun rename(id: Int, name: String)

    /** Deletes the names that no coffee refers to. */
    suspend fun deleteUnused()
}

/** SQLite ignores case only for ASCII letters, so names are compared in Kotlin. */
internal fun List<NameRow>.findByName(name: String): NameRow? =
    firstOrNull { it.name.equals(name, ignoreCase = true) }

/**
 * Returns the id of [name], adding it when it is new, or null when it is blank.
 * Names that differ only in case are the same name. The stored spelling is kept, unless the name
 * is already the [currentId] of the edited coffee: then the user is correcting the spelling.
 *
 * Call it in a transaction together with the write that uses the id.
 */
internal suspend fun NameDao.getOrInsertId(name: String, currentId: Int? = null): Int? {
    val trimmedName = name.trim()
    if (trimmedName.isEmpty()) return null

    val existing = getAll().findByName(trimmedName) ?: return insert(trimmedName).toInt()
    if (existing.id == currentId && existing.name != trimmedName) rename(existing.id, trimmedName)
    return existing.id
}

/**
 * Returns the stored names to offer when the user has typed [text]: those where each typed word
 * starts a word of the name. Names starting with the whole text come first, then the most used.
 */
internal suspend fun NameDao.suggest(text: String, limit: Int = MAX_NAME_SUGGESTIONS): List<String> {
    val words = searchWords(text)
    if (words.isEmpty()) return emptyList()

    val typed = text.trim()
    val names = search(words.joinToString(" "))
    // Nothing left to complete
    if (names.singleOrNull() == typed) return emptyList()

    return names
        .sortedByDescending { it.startsWith(typed, ignoreCase = true) }
        .take(limit)
}
