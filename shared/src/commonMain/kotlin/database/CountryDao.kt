package database

import androidx.room.Dao
import androidx.room.Query

@Dao
interface CountryDao : NameDao {
    @Query("SELECT id, name FROM countries")
    override suspend fun getAll(): List<NameRow>

    @Query(
        "SELECT countries.name FROM countries JOIN countries_fts ON countries_fts.rowid = countries.id JOIN coffee ON coffee.countryId = countries.id " +
            "WHERE countries_fts MATCH :words GROUP BY countries.id ORDER BY COUNT(*) DESC, countries.name"
    )
    override suspend fun search(words: String): List<String>

    @Query("INSERT INTO countries (name) VALUES (:name)")
    override suspend fun insert(name: String): Long

    @Query("UPDATE countries SET name = :name WHERE id = :id")
    override suspend fun rename(id: Int, name: String)

    @Query("DELETE FROM countries WHERE id NOT IN (SELECT countryId FROM coffee WHERE countryId IS NOT NULL)")
    override suspend fun deleteUnused()
}
