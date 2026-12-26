package database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = CoffeeDatabase.ROASTER_TABLE_NAME,
    indices = [Index(value = ["name"], unique = true)],
)
data class RoasterEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
)
