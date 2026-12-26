package database

import androidx.room.Dao
import androidx.room.Query

@Dao
interface CountryDao : NameDao {
    @Query("SELECT id, name FROM countries")
    override suspend fun getAll(): List<NameRow>

    @Query("INSERT INTO countries (name) VALUES (:name)")
    override suspend fun insert(name: String): Long

    @Query("UPDATE countries SET name = :name WHERE id = :id")
    override suspend fun rename(id: Int, name: String)

    @Query("DELETE FROM countries WHERE id NOT IN (SELECT countryId FROM coffee WHERE countryId IS NOT NULL)")
    override suspend fun deleteUnused()
}
