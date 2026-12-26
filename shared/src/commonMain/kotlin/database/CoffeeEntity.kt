package database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** [countryId] and [roasterId] are null when the user left the field empty. */
@Entity(
    tableName = CoffeeDatabase.COFFEE_TABLE_NAME,
    foreignKeys = [
        ForeignKey(entity = CountryEntity::class, parentColumns = ["id"], childColumns = ["countryId"]),
        ForeignKey(entity = RoasterEntity::class, parentColumns = ["id"], childColumns = ["roasterId"]),
    ],
    indices = [Index("countryId"), Index("roasterId")],
)
data class CoffeeEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val countryId: Int?,
    val roasterId: Int?,
    val rating: Int,
)
