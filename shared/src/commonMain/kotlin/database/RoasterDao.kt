package database

import androidx.room.Dao
import androidx.room.Query

@Dao
interface RoasterDao : NameDao {
    @Query("SELECT id, name FROM roasters")
    override suspend fun getAll(): List<NameRow>

    @Query("SELECT roasters.name FROM roasters JOIN coffee ON coffee.roasterId = roasters.id GROUP BY roasters.id ORDER BY COUNT(*) DESC, roasters.name")
    suspend fun getNamesByUsage(): List<String>

    @Query("INSERT INTO roasters (name) VALUES (:name)")
    override suspend fun insert(name: String): Long

    @Query("UPDATE roasters SET name = :name WHERE id = :id")
    override suspend fun rename(id: Int, name: String)

    @Query("DELETE FROM roasters WHERE id NOT IN (SELECT roasterId FROM coffee WHERE roasterId IS NOT NULL)")
    override suspend fun deleteUnused()
}
