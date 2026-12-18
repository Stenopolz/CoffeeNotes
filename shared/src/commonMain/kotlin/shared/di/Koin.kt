package shared.di

import androidx.room.RoomDatabase
import database.CoffeeDatabase
import database.CoffeeDatabase.Companion.getCoffeeDatabase
import database.DatabaseBackupManager
import database.DatabaseBackupManagerImpl
import domain.CoffeeRepository
import domain.CoffeeRepositoryImpl
import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.dsl.KoinAppDeclaration
import org.koin.dsl.module

expect fun platformModule(): Module

fun initKoin(
    config: KoinAppDeclaration? = null,
    appModules: List<Module> = emptyList(),
) =
    startKoin {
        config?.invoke(this)
        modules(
            platformModule(),
            repositoryModule,
            *appModules.toTypedArray(),
        )
    }

val repositoryModule = module {
    single<CoffeeRepository> {
        CoffeeRepositoryImpl(
            getDatabase = {
                getCoffeeDatabase(get<RoomDatabase.Builder<CoffeeDatabase>>())
            },
        )
    }

    single<DatabaseBackupManager> {
        DatabaseBackupManagerImpl(
            coffeeRepository = get(),
        )
    }
}
