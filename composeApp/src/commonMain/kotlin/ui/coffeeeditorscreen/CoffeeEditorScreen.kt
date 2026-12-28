package ui.coffeeeditorscreen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import data.Coffee
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.cacheDir
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberCameraPickerLauncher
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import io.github.vinceglb.filekit.div
import org.koin.core.parameter.parametersOf
import coffeenotes.composeapp.generated.resources.Res
import coffeenotes.composeapp.generated.resources.*
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.koin.mp.KoinPlatform
import ui.EditorState
import ui.LoadingIndicator
import ui.UnsavedChangesGuard
import ui.photo.CoffeePhoto
import ui.photo.PhotoCropDialog

private val PHOTO_SIZE = 160.dp

@Composable
fun CoffeeEditorScreen(
    coffeeId: Int?,
    navigateBack: () -> Unit,
) {
    val screenModel = viewModel {
        KoinPlatform.getKoin().get<CoffeeEditorScreenModel> { parametersOf(coffeeId) }
    }
    val currentNavigateBack by rememberUpdatedState(navigateBack)
    LaunchedEffect(screenModel) {
        screenModel.navigateBack.collect { currentNavigateBack() }
    }

    val state by screenModel.state.collectAsStateWithLifecycle()
    when (val current = state) {
        EditorState.Loading -> LoadingIndicator()
        is EditorState.Ready -> Editor(
            coffee = current.item,
            screenModel = screenModel,
            navigateBack = navigateBack,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Editor(
    coffee: Coffee?,
    screenModel: CoffeeEditorScreenModel,
    navigateBack: () -> Unit,
) {
    val isEditMode = coffee != null

    var title by rememberSaveable { mutableStateOf(coffee?.title ?: "") }
    var origin by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(coffee?.origin ?: ""))
    }
    var roaster by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(coffee?.roaster ?: ""))
    }
    val countrySuggestions by screenModel.countrySuggestions.collectAsStateWithLifecycle()
    val roasterSuggestions by screenModel.roasterSuggestions.collectAsStateWithLifecycle()
    var rating by rememberSaveable { mutableStateOf(coffee?.rating?.toString() ?: "0") }
    val snackbarHostState = remember { SnackbarHostState() }
    val isPhotoProcessing by screenModel.isPhotoProcessing.collectAsStateWithLifecycle()
    val photoToCrop by screenModel.photoToCrop.collectAsStateWithLifecycle()
    val isPhotoChanged by screenModel.isPhotoChanged.collectAsStateWithLifecycle()
    val hasUnsavedChanges = isPhotoChanged || screenModel.isTextChanged(title, origin.text, roaster.text, rating)
    var showUnsavedChanges by rememberSaveable { mutableStateOf(false) }
    val digitsPattern = remember { Regex("^\\d*\$") }

    LaunchedEffect(screenModel) {
        screenModel.messageEvents.collect { snackbarHostState.showSnackbar(getString(it)) }
    }
    val save = { screenModel.saveCoffee(title, origin.text, roaster.text, rating) }
    UnsavedChangesGuard(
        hasUnsavedChanges = hasUnsavedChanges,
        isDialogShown = showUnsavedChanges,
        onDialogShownChange = { showUnsavedChanges = it },
        onSave = save,
        navigateBack = navigateBack,
        isSaveEnabled = !isPhotoProcessing,
    )
    photoToCrop?.let { photo ->
        // The user may have asked to leave while the photo was being opened
        LaunchedEffect(photo) { showUnsavedChanges = false }
        PhotoCropDialog(
            photo = photo,
            enabled = !isPhotoProcessing,
            onConfirm = screenModel::onCropConfirm,
            onDismiss = screenModel::onCropDismiss,
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isEditMode) stringResource(Res.string.edit_coffee) else stringResource(Res.string.add_new_coffee),
                        style = MaterialTheme.typography.headlineSmall
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            if (hasUnsavedChanges) showUnsavedChanges = true else navigateBack()
                        }
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(Res.string.back))
                    }
                },
                actions = {
                    IconButton(
                        enabled = !isPhotoProcessing,
                        onClick = save
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = stringResource(Res.string.save))
                    }
                }
            )
        },
    ) { paddingValues ->
        Column(
            modifier = Modifier.fillMaxSize()
                .padding(
                    top = paddingValues.calculateTopPadding(),
                    start = 16.dp,
                    end = 16.dp,
                    bottom = paddingValues.calculateBottomPadding()
                )
                .consumeWindowInsets(paddingValues)
                .imePadding()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PhotoPicker(
                storedPhotoId = coffee?.photoId,
                title = title,
                isProcessing = isPhotoProcessing,
                screenModel = screenModel,
            )
            TextField(
                modifier = Modifier.fillMaxWidth(),
                value = title,
                onValueChange = { title = it },
                label = { Text(stringResource(Res.string.coffee_name)) }
            )
            SuggestionField(
                value = origin,
                onValueChange = {
                    origin = it
                    screenModel.onCountryChange(it.text)
                },
                label = stringResource(Res.string.country_of_origin),
                suggestions = countrySuggestions,
            )
            SuggestionField(
                value = roaster,
                onValueChange = {
                    roaster = it
                    screenModel.onRoasterChange(it.text)
                },
                label = stringResource(Res.string.roaster_name),
                suggestions = roasterSuggestions,
            )
            TextField(
                modifier = Modifier.fillMaxWidth(),
                value = rating,
                onValueChange = {
                    if (it.matches(digitsPattern)) {
                        rating = it
                    }
                },
                label = { Text(stringResource(Res.string.rating_1_10)) },
                keyboardOptions = KeyboardOptions.Default.copy(
                    keyboardType = KeyboardType.Number
                ),
            )
        }
    }
}

@Composable
private fun PhotoPicker(
    storedPhotoId: Int?,
    title: String,
    isProcessing: Boolean,
    screenModel: CoffeeEditorScreenModel,
) {
    val newPhoto by screenModel.newPhoto.collectAsStateWithLifecycle()
    val isStoredPhotoRemoved by screenModel.isStoredPhotoRemoved.collectAsStateWithLifecycle()
    val photoId = storedPhotoId.takeUnless { isStoredPhotoRemoved }
    // Always the same file, so it can be deleted by its path. On Android the launcher returns a content URI,
    // which cannot be deleted, and the app may have been restarted while the camera was open.
    val cameraFile = remember { FileKit.cacheDir / "camera_photo.jpg" }
    val camera = rememberCameraPickerLauncher(
        onError = { screenModel.onPickerError(Res.string.camera_error) },
    ) { file -> if (file != null) screenModel.onCameraPhoto(cameraFile) }
    val gallery = rememberFilePickerLauncher(
        type = FileKitType.Image,
        onError = { screenModel.onPickerError(Res.string.photo_error) },
    ) { file -> file?.let(screenModel::onGalleryPhoto) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(contentAlignment = Alignment.Center) {
            val photoModifier = Modifier.size(PHOTO_SIZE).clip(MaterialTheme.shapes.medium)
            val preview = newPhoto?.preview
            if (preview != null) {
                CoffeePhoto(preview, photoModifier)
            } else {
                CoffeePhoto(photoId, title, screenModel::loadPhoto, photoModifier)
            }
            if (isProcessing) CircularProgressIndicator()
        }
        // Wraps, because all three buttons do not fit next to each other on a narrow screen
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
            PhotoButton(Icons.Filled.PhotoCamera, stringResource(Res.string.camera), !isProcessing) { camera.launch(destinationFile = cameraFile) }
            PhotoButton(Icons.Filled.PhotoLibrary, stringResource(Res.string.gallery), !isProcessing) { gallery.launch() }
            if (newPhoto != null || photoId != null) {
                PhotoButton(Icons.Filled.Delete, stringResource(Res.string.remove), !isProcessing) { screenModel.onPhotoRemove() }
            }
        }
    }
}

@Composable
private fun PhotoButton(icon: ImageVector, text: String, enabled: Boolean, onClick: () -> Unit) {
    TextButton(onClick = onClick, enabled = enabled) {
        Icon(icon, contentDescription = null)
        Text(modifier = Modifier.padding(start = 8.dp), text = text)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SuggestionField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    label: String,
    suggestions: List<String>,
) {
    // Opens only when the user types, not when an existing coffee is shown or the cursor moves
    var expanded by remember { mutableStateOf(false) }
    val showSuggestions = expanded && suggestions.isNotEmpty()

    ExposedDropdownMenuBox(
        expanded = showSuggestions,
        onExpandedChange = { if (!it) expanded = false },
    ) {
        TextField(
            modifier = Modifier.fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable),
            value = value,
            onValueChange = {
                if (it.text != value.text) expanded = true
                onValueChange(it)
            },
            label = { Text(label) }
        )
        ExposedDropdownMenu(
            expanded = showSuggestions,
            onDismissRequest = { expanded = false },
        ) {
            suggestions.forEach { name ->
                DropdownMenuItem(
                    text = { Text(name) },
                    onClick = {
                        // Put the cursor after the name so that typing continues from there
                        onValueChange(TextFieldValue(name, selection = TextRange(name.length)))
                        expanded = false
                    },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                )
            }
        }
    }
}
