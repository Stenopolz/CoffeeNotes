package ui.coffeeeditorscreen

import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import data.Coffee
import domain.CoffeeRepository
import coffeenotes.composeapp.generated.resources.Res
import coffeenotes.composeapp.generated.resources.*
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.delete
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.StringResource
import ui.EditorState
import ui.photo.CropArea
import ui.photo.PhotoProcessor
import ui.photo.loadPhoto

/** A photo that is ready to be stored, with the [preview] to show until then. */
class CroppedPhoto(val jpeg: ByteArray, val preview: ImageBitmap)

class CoffeeEditorScreenModel(
    private val coffeeId: Int?,
    private val repository: CoffeeRepository,
    private val photoProcessor: PhotoProcessor,
) : ViewModel() {
    private val backEvents = Channel<Unit>(Channel.BUFFERED)
    val navigateBack = backEvents.receiveAsFlow()
    private var saving = false
    private val editorState = MutableStateFlow<EditorState<Coffee>>(
        if (coffeeId == null) EditorState.Ready(null) else EditorState.Loading
    )
    val state = editorState.asStateFlow()

    private val countries = NameSuggestions(viewModelScope, repository::suggestCountries)
    val countrySuggestions = countries.names
    private val roasters = NameSuggestions(viewModelScope, repository::suggestRoasters)
    val roasterSuggestions = roasters.names

    private val croppedPhoto = MutableStateFlow<CroppedPhoto?>(null)

    /** The photo that replaces the stored one when the coffee is saved. */
    val newPhoto = croppedPhoto.asStateFlow()
    private val storedPhotoRemoved = MutableStateFlow(false)

    /** The stored photo is deleted only when the coffee is saved. */
    val isStoredPhotoRemoved = storedPhotoRemoved.asStateFlow()
    private val openedPhoto = MutableStateFlow<ImageBitmap?>(null)

    /** Not null while the user is cropping a photo. */
    val photoToCrop = openedPhoto.asStateFlow()
    private val photoProcessing = MutableStateFlow(false)
    val isPhotoProcessing = photoProcessing.asStateFlow()

    /** A photo that is still being opened counts too: the user has already picked it. */
    val isPhotoChanged = combine(
        editorState, croppedPhoto, storedPhotoRemoved, photoProcessing,
    ) { state, newPhoto, isRemoved, isProcessing ->
        val storedPhotoId = (state as? EditorState.Ready)?.item?.photoId
        isProcessing || newPhoto != null || (isRemoved && storedPhotoId != null)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, false)
    private var photoJob: Job? = null
    private val messages = Channel<StringResource>(Channel.BUFFERED)
    val messageEvents = messages.receiveAsFlow()

    init {
        if (coffeeId != null) load(coffeeId)
    }

    private fun load(coffeeId: Int) {
        viewModelScope.launch {
            val coffee = repository.getCoffee(coffeeId)
            if (coffee == null) {
                Logger.w("Cannot edit coffee: coffee is missing")
                backEvents.send(Unit)
            } else {
                editorState.value = EditorState.Ready(coffee)
            }
        }
    }

    fun onCountryChange(text: String) = countries.onTextChange(text)

    fun onRoasterChange(text: String) = roasters.onTextChange(text)

    suspend fun loadPhoto(photoId: Int): ImageBitmap? = repository.loadPhoto(photoId)

    fun onGalleryPhoto(file: PlatformFile) = processPhoto {
        openedPhoto.value = photoProcessor.open(file)
    }

    /** Unlike a photo from the gallery, [file] was created for the app, so it is deleted after use. */
    fun onCameraPhoto(file: PlatformFile) = processPhoto {
        try {
            openedPhoto.value = photoProcessor.open(file)
        } finally {
            withContext(NonCancellable) {
                runCatching { file.delete(mustExist = false) }
                    .onFailure { Logger.w("Cannot delete the camera file", it) }
            }
        }
    }

    fun onPickerError(message: StringResource) {
        messages.trySend(message)
    }

    fun onCropConfirm(area: CropArea) {
        val photo = openedPhoto.value ?: return
        processPhoto {
            val jpeg = photoProcessor.crop(photo, area)
            croppedPhoto.value = CroppedPhoto(jpeg, photoProcessor.decode(jpeg))
            openedPhoto.value = null
        }
    }

    fun onCropDismiss() {
        photoJob?.cancel()
        openedPhoto.value = null
    }

    fun onPhotoRemove() {
        croppedPhoto.value = null
        storedPhotoRemoved.value = true
    }

    private fun processPhoto(block: suspend () -> Unit) {
        if (photoProcessing.value) return
        photoProcessing.value = true
        photoJob = viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                // Not only exceptions: a huge photo can run out of memory
                Logger.e("Cannot process the photo", e)
                openedPhoto.value = null
                messages.send(Res.string.photo_error)
            } finally {
                photoProcessing.value = false
            }
        }
    }

    /** Does not include the photo, see [isPhotoChanged]. */
    fun isTextChanged(title: String, origin: String, roaster: String, rating: String): Boolean {
        val coffee = (editorState.value as? EditorState.Ready ?: return false).item ?: newCoffee
        return coffee.withText(title, origin, roaster, rating) != coffee
    }

    fun saveCoffee(
        title: String,
        origin: String,
        roaster: String,
        rating: String,
    ) {
        val coffee = (editorState.value as? EditorState.Ready ?: return).item
        // Without the photo that is being opened or cropped the coffee is not complete
        if (saving || photoProcessing.value || openedPhoto.value != null) return
        saving = true
        val newPhotoJpeg = croppedPhoto.value?.jpeg
        val photoRemoved = storedPhotoRemoved.value
        viewModelScope.launch {
            if (coffee != null) {
                // Edit mode - update existing coffee
                repository.updateCoffee(
                    coffee = coffee.withText(title, origin, roaster, rating)
                        .copy(photoId = coffee.photoId.takeUnless { photoRemoved }),
                    newPhotoJpeg = newPhotoJpeg,
                )
            } else {
                // Add mode - create new coffee
                repository.addCoffee(
                    newCoffee.withText(title, origin, roaster, rating),
                    newPhotoJpeg = newPhotoJpeg,
                )
            }

            backEvents.send(Unit)
        }
    }

    private fun Coffee.withText(title: String, origin: String, roaster: String, rating: String) = copy(
        title = title,
        origin = origin,
        roaster = roaster,
        rating = rating.toIntOrNull() ?: 0,
    )

    private companion object {
        val newCoffee = Coffee(title = "", origin = "", roaster = "", rating = 0)
    }
}

