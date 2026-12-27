package di

import org.koin.dsl.module
import org.koin.dsl.KoinAppDeclaration
import shared.di.initKoin
import ui.coffeedetailsscreen.CoffeeDetailsScreenModel
import ui.coffeeeditorscreen.CoffeeEditorScreenModel
import ui.homescreen.HomeScreenModel
import ui.photo.PhotoProcessor
import ui.photo.PhotoProcessorImpl
import ui.recipeeditorscreen.RecipeEditorScreenModel
import ui.settingsscreen.SettingsScreenModel

val screenViewModels = module {
    factory<PhotoProcessor> { PhotoProcessorImpl() }
    factory {
        HomeScreenModel(
            repository = get(),
        )
    }
    factory { (coffeeId: Int) ->
        CoffeeDetailsScreenModel(
            coffeeId = coffeeId,
            repository = get(),
        )
    }
    factory { (coffeeId: Int, recipeId: Int?) ->
        RecipeEditorScreenModel(
            coffeeId = coffeeId,
            recipeId = recipeId,
            repository = get(),
        )
    }
    factory { (coffeeId: Int?) ->
        CoffeeEditorScreenModel(
            coffeeId = coffeeId,
            repository = get(),
            photoProcessor = get(),
        )
    }
    factory {
        SettingsScreenModel(
            databaseBackupManager = get(),
        )
    }
}

fun initAppKoin(config: KoinAppDeclaration? = null) {
    initKoin(config = config, appModules = listOf(screenViewModels))
}
