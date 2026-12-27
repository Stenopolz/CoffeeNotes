package ui.photo

import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.ImageFormat
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.compressImage
import io.github.vinceglb.filekit.dialogs.compose.util.encodeToByteArray
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.decodeToImageBitmap
import kotlin.math.roundToInt

/** Turns a file from the camera or the gallery into the small photo that is stored with a coffee. */
interface PhotoProcessor {
    /** Opens [file] upright and small enough to crop on the screen. */
    suspend fun open(file: PlatformFile): ImageBitmap

    /** Cuts [area] out of [photo] and returns it as a downsized JPEG. */
    suspend fun crop(photo: ImageBitmap, area: CropArea): ByteArray

    suspend fun decode(jpeg: ByteArray): ImageBitmap
}

class PhotoProcessorImpl : PhotoProcessor {
    override suspend fun open(file: PlatformFile): ImageBitmap {
        val jpeg = FileKit.compressImage(
            file = file,
            quality = OPENED_QUALITY,
            maxWidth = OPENED_SIDE,
            maxHeight = OPENED_SIDE,
        )
        return decode(jpeg)
    }

    override suspend fun crop(photo: ImageBitmap, area: CropArea): ByteArray = withContext(Dispatchers.Default) {
        val sourceSide = area.side.roundToInt()
        val side = minOf(sourceSide, STORED_SIDE)
        val cropped = ImageBitmap(side, side)
        Canvas(cropped).drawImageRect(
            image = photo,
            srcOffset = IntOffset(
                x = area.left.roundToInt().coerceIn(0, photo.width - sourceSide),
                y = area.top.roundToInt().coerceIn(0, photo.height - sourceSide),
            ),
            srcSize = IntSize(sourceSide, sourceSide),
            dstSize = IntSize(side, side),
            paint = Paint().apply { filterQuality = FilterQuality.High },
        )
        cropped.encodeToByteArray(ImageFormat.JPEG, STORED_QUALITY)
    }

    override suspend fun decode(jpeg: ByteArray): ImageBitmap =
        withContext(Dispatchers.Default) { jpeg.decodeToImageBitmap() }

    private companion object {
        const val OPENED_SIDE = 2048
        const val OPENED_QUALITY = 95

        /** Sharp at the size of the details screen, at roughly 100 KB for each photo. */
        const val STORED_SIDE = 800
        const val STORED_QUALITY = 80
    }
}
