package database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** [countryId], [roasterId] and [photoId] are null when the user did not set them. */
@Entity(
    tableName = CoffeeDatabase.COFFEE_TABLE_NAME,
    foreignKeys = [
        ForeignKey(entity = CountryEntity::class, parentColumns = ["id"], childColumns = ["countryId"]),
        ForeignKey(entity = RoasterEntity::class, parentColumns = ["id"], childColumns = ["roasterId"]),
        ForeignKey(entity = PhotoEntity::class, parentColumns = ["id"], childColumns = ["photoId"]),
    ],
    indices = [Index("countryId"), Index("roasterId"), Index("photoId")],
)
data class CoffeeEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val countryId: Int?,
    val roasterId: Int?,
    val rating: Int,
    val photoId: Int?,
)
