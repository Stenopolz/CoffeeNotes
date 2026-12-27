package ui.photo

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import co.touchlab.kermit.Logger
import domain.CoffeeRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.decodeToImageBitmap

private sealed interface PhotoState {
    data object Loading : PhotoState
    data object Missing : PhotoState
    data class Loaded(val photo: ImageBitmap) : PhotoState
}

/** Shows the stored photo with [photoId], or a placeholder made from [title] when there is none. */
@Composable
internal fun CoffeePhoto(
    photoId: Int?,
    title: String,
    size: Dp,
    loadPhoto: suspend (photoId: Int) -> ImageBitmap?,
    modifier: Modifier = Modifier,
) {
    // The key drops the previous photo as soon as another one has to be shown
    key(photoId) {
        val state by produceState(if (photoId == null) PhotoState.Missing else PhotoState.Loading) {
            if (photoId != null) {
                value = loadPhoto(photoId)?.let { PhotoState.Loaded(it) } ?: PhotoState.Missing
            }
        }
        when (val current = state) {
            PhotoState.Loading -> PhotoFrame(size, modifier) {}
            PhotoState.Missing -> PhotoPlaceholder(title, size, modifier)
            is PhotoState.Loaded -> CoffeePhoto(current.photo, size, modifier)
        }
    }
}

/** The name of the coffee is always next to the photo, so the photo itself has no description. */
@Composable
internal fun CoffeePhoto(photo: ImageBitmap, size: Dp, modifier: Modifier = Modifier) {
    PhotoFrame(size, modifier) {
        Image(
            bitmap = photo,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
        )
    }
}

@Composable
private fun PhotoPlaceholder(title: String, size: Dp, modifier: Modifier) {
    PhotoFrame(size, modifier) {
        val letter = firstLetter(title)
        if (letter == null) {
            Icon(
                imageVector = Icons.Filled.Coffee,
                contentDescription = null,
                modifier = Modifier.size(size / 2),
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        } else {
            Text(
                text = letter,
                modifier = Modifier.clearAndSetSemantics {},
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                // Follows the frame and not the font scale, like the photo it stands for
                style = with(LocalDensity.current) {
                    MaterialTheme.typography.displayLarge.copy(
                        fontSize = (size / 2).toSp(),
                        lineHeight = (size / 2).toSp(),
                    )
                },
            )
        }
    }
}

@Composable
private fun PhotoFrame(size: Dp, modifier: Modifier, content: @Composable () -> Unit) {
    Box(
        modifier = modifier
            .size(size)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

/** The first letter of [title] in upper case, or null when it is blank. */
internal fun firstLetter(title: String): String? {
    val text = title.trim()
    val first = text.firstOrNull() ?: return null
    // An emoji takes two chars, and half of it cannot be shown
    return text.take(if (first.isHighSurrogate()) 2 else 1).uppercase()
}

/** Returns null when the photo is missing or damaged. */
internal suspend fun CoffeeRepository.loadPhoto(photoId: Int): ImageBitmap? = try {
    val jpeg = getPhotoJpeg(photoId)
    withContext(Dispatchers.Default) { jpeg?.decodeToImageBitmap() }
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    Logger.e("Cannot load the photo $photoId", e)
    null
}
