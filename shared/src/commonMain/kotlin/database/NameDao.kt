package database

/** A row of a table that stores each name once, such as roasters or countries. */
data class NameRow(
    val id: Int,
    val name: String,
)

/** What the tables of unique names have in common. */
interface NameDao {
    suspend fun getAll(): List<NameRow>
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
