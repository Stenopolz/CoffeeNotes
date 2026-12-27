package database

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A coffee photo, already cropped and downsized. Photos are kept in the database, so that the
 * exported backup contains them, and in their own table, so that loading coffees does not read them.
 *
 * A stored photo never changes: replacing it adds a new row.
 */
@Entity(tableName = CoffeeDatabase.PHOTO_TABLE_NAME)
class PhotoEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val jpeg: ByteArray,
)
