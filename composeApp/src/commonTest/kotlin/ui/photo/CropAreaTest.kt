package ui.photo

import androidx.compose.ui.geometry.Offset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CropAreaTest {
    private val start = CropArea.centered(photoWidth = 400, photoHeight = 200)

    @Test
    fun startsWithTheBiggestSquareInTheMiddle() {
        assertEquals(CropArea(left = 100f, top = 0f, side = 200f), start)
    }

    @Test
    fun photoFollowsTheFingerAndStopsAtItsEdges() {
        // The frame shows the photo at half size, so 10 px on the screen are 20 px of the photo
        assertEquals(CropArea(80f, 0f, 200f), start.move(pan = Offset(10f, 5f)))
        assertEquals(CropArea(0f, 0f, 200f), start.move(pan = Offset(500f, 0f)))
        assertEquals(CropArea(200f, 0f, 200f), start.move(pan = Offset(-500f, 0f)))
    }

    @Test
    fun zoomKeepsThePointBetweenTheFingers() {
        assertEquals(CropArea(100f, 0f, 100f), start.move(centroid = Offset.Zero, zoom = 2f))
        assertEquals(CropArea(150f, 50f, 100f), start.move(centroid = Offset(50f, 50f), zoom = 2f))
    }

    @Test
    fun zoomIsLimited() {
        assertEquals(start, start.move(zoom = 0.1f))
        assertEquals(40f, start.move(zoom = 100f).side)
    }

    @Test
    fun placeholderUsesTheFirstLetter() {
        assertEquals("K", firstLetter(" kenya"))
        assertEquals("К", firstLetter("кава"))
        assertEquals("☕", firstLetter("☕ Blend"))
        assertEquals("🍒", firstLetter("🍒 Red"))
        assertNull(firstLetter(" "))
    }

    private fun CropArea.move(centroid: Offset = Offset(50f, 50f), pan: Offset = Offset.Zero, zoom: Float = 1f) =
        transform(photoWidth = 400, photoHeight = 200, frameSide = 100f, centroid = centroid, pan = pan, zoom = zoom)
}
