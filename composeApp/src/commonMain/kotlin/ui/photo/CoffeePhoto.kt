package ui.photo

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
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

/**
 * Shows the stored photo with [photoId], or a placeholder made from [title] when there is none.
 * The [modifier] has to set the size.
 */
@Composable
internal fun CoffeePhoto(
    photoId: Int?,
    title: String,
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
            PhotoState.Loading -> PhotoFrame(modifier) {}
            PhotoState.Missing -> PhotoPlaceholder(title, modifier)
            is PhotoState.Loaded -> CoffeePhoto(current.photo, modifier)
        }
    }
}

/** The name of the coffee is always next to the photo, so the photo itself has no description. */
@Composable
internal fun CoffeePhoto(photo: ImageBitmap, modifier: Modifier = Modifier) {
    PhotoFrame(modifier) {
        Image(
            bitmap = photo,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
        )
    }
}

@Composable
private fun PhotoPlaceholder(title: String, modifier: Modifier) {
    PhotoFrame(modifier) {
        val symbolSize = minOf(maxWidth, maxHeight) / 2
        val letter = firstLetter(title)
        if (letter == null) {
            Icon(
                imageVector = Icons.Filled.Coffee,
                contentDescription = null,
                modifier = Modifier.size(symbolSize),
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
                        fontSize = symbolSize.toSp(),
                        lineHeight = symbolSize.toSp(),
                    )
                },
            )
        }
    }
}

@Composable
private fun PhotoFrame(modifier: Modifier, content: @Composable BoxWithConstraintsScope.() -> Unit) {
    BoxWithConstraints(
        modifier = modifier.background(MaterialTheme.colorScheme.primaryContainer),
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
