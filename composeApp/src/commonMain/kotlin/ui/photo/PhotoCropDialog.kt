package ui.photo

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coffeenotes.composeapp.generated.resources.Res
import coffeenotes.composeapp.generated.resources.*
import org.jetbrains.compose.resources.stringResource

internal const val CROP_CANVAS_TAG = "cropCanvas"

/** Lets the user move and zoom [photo] under a square frame. */
@Composable
internal fun PhotoCropDialog(
    photo: ImageBitmap,
    enabled: Boolean,
    onConfirm: (CropArea) -> Unit,
    onDismiss: () -> Unit,
) {
    var area by remember(photo) { mutableStateOf(CropArea.centered(photo.width, photo.height)) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(Modifier.fillMaxSize()) {
            Column(Modifier.safeDrawingPadding()) {
                Text(
                    modifier = Modifier.padding(16.dp),
                    text = stringResource(Res.string.crop_photo),
                    style = MaterialTheme.typography.headlineSmall,
                )
                CropCanvas(
                    photo = photo,
                    area = area,
                    onAreaChange = { area = it(area) },
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(Res.string.cancel))
                    }
                    Button(onClick = { onConfirm(area) }, enabled = enabled) {
                        Text(stringResource(Res.string.use_photo))
                    }
                }
            }
        }
    }
}

@Composable
private fun CropCanvas(
    photo: ImageBitmap,
    area: CropArea,
    onAreaChange: ((CropArea) -> CropArea) -> Unit,
    modifier: Modifier,
) {
    val scrim = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
    val border = MaterialTheme.colorScheme.primary
    Canvas(
        modifier = modifier
            .testTag(CROP_CANVAS_TAG)
            .clipToBounds()
            .pointerInput(photo) {
                detectTransformGestures { centroid, pan, zoom, _ ->
                    val frame = cropFrame(size.toSize(), margin = 16.dp.toPx())
                    if (frame.width <= 0f) return@detectTransformGestures
                    onAreaChange {
                        it.transform(photo.width, photo.height, frame.width, centroid - frame.topLeft, pan, zoom)
                    }
                }
            }
    ) {
        val frame = cropFrame(size, margin = 16.dp.toPx())
        if (frame.width <= 0f) return@Canvas
        drawPhoto(photo, area, frame)
        clipRect(frame.left, frame.top, frame.right, frame.bottom, ClipOp.Difference) { drawRect(scrim) }
        drawRect(border, frame.topLeft, frame.size, style = Stroke(2.dp.toPx()))
    }
}

/** Draws the whole [photo] so that its [area] fills the [frame]. */
private fun DrawScope.drawPhoto(photo: ImageBitmap, area: CropArea, frame: Rect) {
    val scale = frame.width / area.side
    withTransform({
        translate(frame.left - area.left * scale, frame.top - area.top * scale)
        scale(scale, scale, pivot = Offset.Zero)
    }) {
        drawImage(photo)
    }
}

/** The biggest square in the middle of the canvas. */
private fun cropFrame(canvas: Size, margin: Float): Rect {
    val side = canvas.minDimension - 2 * margin
    return Rect(Offset((canvas.width - side) / 2, (canvas.height - side) / 2), Size(side, side))
}
