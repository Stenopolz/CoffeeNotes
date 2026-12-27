package database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

@Dao
interface PhotoDao {
    @Insert
    suspend fun insert(photo: PhotoEntity): Long

    @Query("SELECT * FROM photos WHERE id = :id")
    suspend fun getById(id: Int): PhotoEntity?

    /** Deletes the photos that no coffee refers to. */
    @Query("DELETE FROM photos WHERE id NOT IN (SELECT photoId FROM coffee WHERE photoId IS NOT NULL)")
    suspend fun deleteUnused()
}
