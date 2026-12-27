package ui.photo

import androidx.compose.ui.geometry.Offset

private const val MAX_ZOOM = 5f

/** The square part of a photo that the user keeps, in pixels of the photo. */
data class CropArea(
    val left: Float,
    val top: Float,
    val side: Float,
) {
    /**
     * Follows a gesture on the crop frame, whose side is [frameSide] on the screen.
     * The point of the photo under [centroid] moves by [pan] and the photo grows by [zoom] around it.
     * [centroid] is relative to the top left corner of the frame.
     */
    fun transform(
        photoWidth: Int,
        photoHeight: Int,
        frameSide: Float,
        centroid: Offset,
        pan: Offset,
        zoom: Float,
    ): CropArea {
        val maxSide = minOf(photoWidth, photoHeight).toFloat()
        val newSide = (side / zoom).coerceIn(maxSide / MAX_ZOOM, maxSide)
        val point = Offset(left, top) + centroid * (side / frameSide)
        val topLeft = point - (centroid + pan) * (newSide / frameSide)
        return CropArea(
            left = topLeft.x.coerceIn(0f, photoWidth - newSide),
            top = topLeft.y.coerceIn(0f, photoHeight - newSide),
            side = newSide,
        )
    }

    companion object {
        /** The biggest square in the middle of the photo. */
        fun centered(photoWidth: Int, photoHeight: Int): CropArea {
            val side = minOf(photoWidth, photoHeight).toFloat()
            return CropArea(left = (photoWidth - side) / 2, top = (photoHeight - side) / 2, side = side)
        }
    }
}
