package ui.settingsscreen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coffeenotes.composeapp.generated.resources.Res
import coffeenotes.composeapp.generated.resources.*
import org.jetbrains.compose.resources.stringResource
import org.koin.mp.KoinPlatform

@OptIn(ExperimentalMaterial3Api::class)
class SettingsScreen(private val navigateBack: () -> Unit) {
    @OptIn(ExperimentalComposeUiApi::class)
    @Composable
    fun Content() {
        val snackbarHostState = remember { SnackbarHostState() }
        val screenModel = viewModel {
            KoinPlatform.getKoin().get<SettingsScreenModel>()
        }
        val isLoading by screenModel.isLoading.collectAsState()

        LaunchedEffect(screenModel, snackbarHostState) {
            screenModel.messageEvents.collect { snackbarHostState.showSnackbar(it) }
        }

        // Keep the user here until the import or export is finished
        BackHandler(isLoading) { }

        Scaffold(
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState)
            },
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = stringResource(Res.string.settings),
                            style = MaterialTheme.typography.headlineSmall
                        )
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = { if (!isLoading) navigateBack() }
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(Res.string.back)
                            )
                        }
                    },
                )
            },
        ) { paddingValues ->

            if (isLoading) {
                Column(
                    modifier = Modifier.fillMaxSize()
                        .padding(
                            top = paddingValues.calculateTopPadding(),
                            bottom = paddingValues.calculateBottomPadding(),
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    CircularProgressIndicator()
                    Text(
                        modifier = Modifier.padding(top = 8.dp),
                        text = stringResource(Res.string.processing),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            top = paddingValues.calculateTopPadding(),
                            bottom = paddingValues.calculateBottomPadding(),
                            start = 16.dp,
                            end = 16.dp
                        ),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SettingsRow(
                        icon = Icons.Default.Backup,
                        iconDescription = stringResource(Res.string.backup),
                        text = stringResource(Res.string.export_database),
                        onClick = { screenModel.exportDatabase() }
                    )
                    HorizontalDivider()
                    SettingsRow(
                        icon = Icons.Default.Restore,
                        iconDescription = stringResource(Res.string.restore),
                        text = stringResource(Res.string.import_database),
                        onClick = { screenModel.importDatabase() }
                    )
                }
            }
        }
    }

    @Composable
    private fun SettingsRow(
        icon: ImageVector,
        iconDescription: String,
        text: String,
        onClick: () -> Unit
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start
        ) {
            Icon(
                modifier = Modifier.padding(end = 16.dp),
                imageVector = icon,
                tint = MaterialTheme.colorScheme.primary,
                contentDescription = iconDescription,
            )
            Text(
                modifier = Modifier,
                text = text,
                style = MaterialTheme.typography.headlineSmall
            )
        }
    }
}
