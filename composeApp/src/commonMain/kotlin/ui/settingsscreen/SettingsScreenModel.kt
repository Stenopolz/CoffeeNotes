package ui.settingsscreen

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import database.DatabaseBackupManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import coffeenotes.composeapp.generated.resources.Res
import coffeenotes.composeapp.generated.resources.*
import org.jetbrains.compose.resources.getString

class SettingsScreenModel(
    private val databaseBackupManager: DatabaseBackupManager,
): ViewModel() {
    private val loading = MutableStateFlow(false)
    private val messages = Channel<String>(Channel.BUFFERED)

    val isLoading = loading.asStateFlow()
    val messageEvents = messages.receiveAsFlow()

    fun exportDatabase() {
        viewModelScope.launch {
            loading.value = true
            val result = databaseBackupManager.exportDatabase()
            loading.value = false
            result.fold(
                onSuccess = {
                    messages.send(getString(Res.string.database_exported))
                },
                onFailure = { error ->
                    messages.send(getString(Res.string.error_format, error.message ?: ""))
                }
            )
        }
    }

    fun importDatabase() {
        viewModelScope.launch {
            loading.value = true
            val result = databaseBackupManager.importDatabase()
            loading.value = false
            result.fold(
                onSuccess = {
                    messages.send(getString(Res.string.database_restored))
                },
                onFailure = { error ->
                    messages.send(getString(Res.string.error_format, error.message ?: ""))
                }
            )
        }
    }
}
