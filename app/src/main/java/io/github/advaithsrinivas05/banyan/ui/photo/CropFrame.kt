package io.github.advaithsrinivas05.banyan.ui.photo

import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Maps the circle the user framed back onto the source image. The image starts scaled so its
 * short side fills the circle ([zoom] = 1), centred, then moved by [offsetX]/[offsetY] screen px.
 */
data class CropFrame(
    val imageWidth: Int,
    val imageHeight: Int,
    val circle: Float,
    val zoom: Float = 1f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f
) {
    /** Screen px per image px. */
    val scale: Float get() = circle / min(imageWidth, imageHeight) * zoom

    /** Keeps zoom at least 1 and the image covering the whole circle. */
    fun clamped(): CropFrame {
        val z = zoom.coerceIn(1f, 8f)
        val k = circle / min(imageWidth, imageHeight) * z
        val maxX = max(0f, (imageWidth * k - circle) / 2)
        val maxY = max(0f, (imageHeight * k - circle) / 2)
        return copy(zoom = z, offsetX = offsetX.coerceIn(-maxX, maxX), offsetY = offsetY.coerceIn(-maxY, maxY))
    }

    /** The square of the source image inside the circle: left, top, size. */
    fun sourceSquare(): Triple<Int, Int, Int> {
        val f = clamped()
        val k = f.scale
        val size = min((circle / k).roundToInt(), min(imageWidth, imageHeight))
        val left = (imageWidth / 2f - (circle / 2 + f.offsetX) / k).roundToInt().coerceIn(0, imageWidth - size)
        val top = (imageHeight / 2f - (circle / 2 + f.offsetY) / k).roundToInt().coerceIn(0, imageHeight - size)
        return Triple(left, top, size)
    }
}
