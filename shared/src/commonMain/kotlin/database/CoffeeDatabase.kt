package database

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO

@Database(
    entities = [
        CoffeeEntity::class,
        RecipeEntity::class,
        RoasterEntity::class,
        CountryEntity::class,
        PhotoEntity::class,
        CoffeeFtsEntity::class,
        RoasterFtsEntity::class,
        CountryFtsEntity::class,
    ],
    views = [CoffeeDetailsView::class],
    version = 4,
)
@ConstructedBy(AppDatabaseConstructor::class)
abstract class CoffeeDatabase : RoomDatabase() {
    abstract fun getCoffeeDao(): CoffeeDao
    abstract fun getRecipeDao(): RecipeDao
    abstract fun getRoasterDao(): RoasterDao
    abstract fun getCountryDao(): CountryDao
    abstract fun getPhotoDao(): PhotoDao

    companion object {
        fun getCoffeeDatabase(
            builder: Builder<CoffeeDatabase>
        ): CoffeeDatabase {
            return builder
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                .setDriver(BundledSQLiteDriver())
                .setQueryCoroutineContext(Dispatchers.IO)
                .build()
        }

        const val DATABASE_NAME = "coffee_room.db"
        const val COFFEE_TABLE_NAME = "coffee"
        const val RECIPE_TABLE_NAME = "recipes"
        const val ROASTER_TABLE_NAME = "roasters"
        const val COUNTRY_TABLE_NAME = "countries"
        const val PHOTO_TABLE_NAME = "photos"
        const val COFFEE_FTS_TABLE_NAME = "coffee_fts"
        const val ROASTER_FTS_TABLE_NAME = "roasters_fts"
        const val COUNTRY_FTS_TABLE_NAME = "countries_fts"
        const val COFFEE_DETAILS_VIEW_NAME = "coffee_details"
    }
}

// The Room compiler generates the `actual` implementations.
@Suppress("KotlinNoActualForExpect", "EXPECT_ACTUAL_CLASSIFIERS_ARE_IN_BETA_WARNING")
expect object AppDatabaseConstructor : RoomDatabaseConstructor<CoffeeDatabase> {
    override fun initialize(): CoffeeDatabase
}
