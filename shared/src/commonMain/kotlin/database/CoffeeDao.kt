package database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.RawQuery
import androidx.room.RoomRawQuery
import androidx.room.Update

@Dao
interface CoffeeDao {
    @Insert
    suspend fun insertCoffee(coffee: CoffeeEntity)

    @Query("SELECT * FROM coffee WHERE id = :id")
    suspend fun getCoffeeById(id: Int): CoffeeEntity?

    @Query("SELECT * FROM coffee")
    suspend fun getAllCoffee(): List<CoffeeEntity>

    @Query("SELECT * FROM coffee WHERE title LIKE '%' || :query || '%' OR origin LIKE '%' || :query || '%' OR roaster LIKE '%' || :query || '%'")
    suspend fun searchCoffee(query: String): List<CoffeeEntity>

    @Query("SELECT roaster FROM coffee GROUP BY roaster ORDER BY COUNT(*) DESC, roaster")
    suspend fun getRoasterNames(): List<String>

    @Delete
    suspend fun deleteCoffee(coffee: CoffeeEntity)

    @Update
    suspend fun updateCoffee(coffee: CoffeeEntity)

    @RawQuery
    suspend fun checkpoint(rawQuery: RoomRawQuery): Int
}
