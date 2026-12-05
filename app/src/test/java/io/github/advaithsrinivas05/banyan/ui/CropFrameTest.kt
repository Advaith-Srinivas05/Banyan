package io.github.advaithsrinivas05.banyan.ui

import io.github.advaithsrinivas05.banyan.ui.photo.CropFrame
import org.junit.Assert.assertEquals
import org.junit.Test

class CropFrameTest {
    @Test
    fun unzoomedLandscapeCropsTheCentreSquare() {
        assertEquals(Triple(200, 0, 600), CropFrame(1000, 600, circle = 300f).sourceSquare())
    }

    @Test
    fun zoomShrinksTheSquareAndPanningMovesIt() {
        // At zoom 2 the 600px short side fills twice the 300px circle, so one screen px is one image px.
        val frame = CropFrame(1000, 600, circle = 300f, zoom = 2f)
        assertEquals(Triple(350, 150, 300), frame.sourceSquare())
        // Dragging the image right by 100 screen px shows 100 image px further left.
        assertEquals(Triple(250, 150, 300), frame.copy(offsetX = 100f).sourceSquare())
    }

    @Test
    fun panningIsClampedSoTheCircleStaysFilled() {
        val frame = CropFrame(1000, 600, circle = 300f, offsetX = 10_000f, offsetY = -10_000f).clamped()
        assertEquals(100f, frame.offsetX, 0.01f)
        assertEquals(0f, frame.offsetY, 0.01f)
        assertEquals(Triple(0, 0, 600), frame.sourceSquare())
    }
}
