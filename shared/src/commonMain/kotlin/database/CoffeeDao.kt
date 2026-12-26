package database

import androidx.room.Dao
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

    @Query("SELECT * FROM coffee_details WHERE id = :id")
    suspend fun getCoffeeDetailsById(id: Int): CoffeeDetailsView?

    @Query("SELECT * FROM coffee_details ORDER BY id")
    suspend fun getAllCoffeeDetails(): List<CoffeeDetailsView>

    @Query("SELECT * FROM coffee_details WHERE title LIKE '%' || :query || '%' OR country LIKE '%' || :query || '%' OR roaster LIKE '%' || :query || '%' ORDER BY id")
    suspend fun searchCoffeeDetails(query: String): List<CoffeeDetailsView>

    @Query("DELETE FROM coffee WHERE id = :id")
    suspend fun deleteCoffeeById(id: Int)

    @Update
    suspend fun updateCoffee(coffee: CoffeeEntity)

    @RawQuery
    suspend fun checkpoint(rawQuery: RoomRawQuery): Int
}
