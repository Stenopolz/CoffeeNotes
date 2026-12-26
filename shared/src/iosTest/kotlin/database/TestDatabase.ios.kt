package database

import androidx.room.Room
import androidx.room.RoomDatabase

actual fun testDatabaseBuilder(path: String): RoomDatabase.Builder<CoffeeDatabase> =
    Room.databaseBuilder<CoffeeDatabase>(name = path)
