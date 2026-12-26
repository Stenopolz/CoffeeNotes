package database

import androidx.room.RoomDatabase

expect fun testDatabaseBuilder(path: String): RoomDatabase.Builder<CoffeeDatabase>
