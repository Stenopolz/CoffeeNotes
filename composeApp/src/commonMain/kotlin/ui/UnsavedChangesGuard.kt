package ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import coffeenotes.composeapp.generated.resources.Res
import coffeenotes.composeapp.generated.resources.cancel
import coffeenotes.composeapp.generated.resources.no
import coffeenotes.composeapp.generated.resources.unsaved_changes
import coffeenotes.composeapp.generated.resources.yes
import org.jetbrains.compose.resources.stringResource

/**
 * Asks what to do with unsaved changes before the user leaves an editor with the system back button or gesture.
 * The editor's own back button must show the dialog itself when there are unsaved changes.
 * [onSave] is expected to leave the editor when the changes are saved.
 */
@Composable
internal fun UnsavedChangesGuard(
    hasUnsavedChanges: Boolean,
    isDialogShown: Boolean,
    onDialogShownChange: (Boolean) -> Unit,
    onSave: () -> Unit,
    navigateBack: () -> Unit,
    isSaveEnabled: Boolean = true,
) {
    // A closed editor stays on the screen while it animates out, and must not ask again
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val isOpen = lifecycleState.isAtLeast(Lifecycle.State.STARTED)

    // Disabled without changes, so that the usual back gesture animation is kept
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = isOpen && hasUnsavedChanges,
        onBackCompleted = { onDialogShownChange(true) },
    )

    // The changes can disappear while the dialog is open, for example when the picked photo cannot be opened
    LaunchedEffect(hasUnsavedChanges) {
        if (!hasUnsavedChanges) onDialogShownChange(false)
    }

    if (isOpen && isDialogShown) {
        UnsavedChangesDialog(
            isSaveEnabled = isSaveEnabled,
            onSave = {
                onDialogShownChange(false)
                onSave()
            },
            onDiscard = {
                onDialogShownChange(false)
                navigateBack()
            },
            onDismiss = { onDialogShownChange(false) },
        )
    }
}

@Composable
private fun UnsavedChangesDialog(
    isSaveEnabled: Boolean,
    onSave: () -> Unit,
    onDiscard: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        text = { Text(stringResource(Res.string.unsaved_changes)) },
        confirmButton = {
            Button(onClick = onSave, enabled = isSaveEnabled) { Text(stringResource(Res.string.yes)) }
        },
        dismissButton = {
            // The dialog would place two separate buttons in the reverse order
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) }
                Button(onClick = onDiscard) { Text(stringResource(Res.string.no)) }
            }
        },
    )
}
