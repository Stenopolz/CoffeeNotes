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

    /** Finds the coffees with [word], one of the [searchWords], in the title, country or roaster. */
    @Query(
        "SELECT * FROM coffee_details WHERE id IN (SELECT rowid FROM coffee_fts WHERE coffee_fts MATCH :word) " +
            "OR id IN (SELECT id FROM coffee WHERE countryId IN (SELECT rowid FROM countries_fts WHERE countries_fts MATCH :word)) " +
            "OR id IN (SELECT id FROM coffee WHERE roasterId IN (SELECT rowid FROM roasters_fts WHERE roasters_fts MATCH :word)) " +
            "ORDER BY id"
    )
    suspend fun searchCoffeeDetails(word: String): List<CoffeeDetailsView>

    @Query("DELETE FROM coffee WHERE id = :id")
    suspend fun deleteCoffeeById(id: Int)

    @Update
    suspend fun updateCoffee(coffee: CoffeeEntity)

    @RawQuery
    suspend fun checkpoint(rawQuery: RoomRawQuery): Int
}
