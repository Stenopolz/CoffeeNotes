package di

import org.koin.dsl.module
import org.koin.dsl.KoinAppDeclaration
import shared.di.initKoin
import ui.coffeedetailsscreen.CoffeeDetailsScreenModel
import ui.coffeeeditorscreen.CoffeeEditorScreenModel
import ui.homescreen.HomeScreenModel
import ui.recipeeditorscreen.RecipeEditorScreenModel
import ui.settingsscreen.SettingsScreenModel

val screenViewModels = module {
    factory {
        HomeScreenModel(
            repository = get(),
        )
    }
    factory { params ->
        CoffeeDetailsScreenModel(
            coffee = params.get(),
            repository = get(),
            navigateBack = params.get(),
        )
    }
    factory { params ->
        RecipeEditorScreenModel(
            coffee = params.get(),
            recipe = params.getOrNull(),
            repository = get(),
            navigateBack = params.get(),
            navigateForward = params.get(),
        )
    }
    factory { params ->
        CoffeeEditorScreenModel(
            coffee = params.getOrNull(),
            repository = get(),
            navigateBack = params.get(),
        )
    }
    factory { params ->
        SettingsScreenModel(
            databaseBackupManager = get(),
            navigateBack = params.get(),
            showMessage = params.get(),
        )
    }
}

fun initAppKoin(config: KoinAppDeclaration? = null) {
    initKoin(config = config, appModules = listOf(screenViewModels))
}
