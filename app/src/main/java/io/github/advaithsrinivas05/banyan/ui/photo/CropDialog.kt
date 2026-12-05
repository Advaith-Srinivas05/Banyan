package io.github.advaithsrinivas05.banyan.ui.photo

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.advaithsrinivas05.banyan.ui.theme.accentButtonColors

/** Full-screen pinch-and-drag cropper; returns the square of [source] inside the circle. */
@Composable
fun CropDialog(source: Bitmap, onDismiss: () -> Unit, onCropped: (Bitmap) -> Unit) {
    val image = remember(source) { source.asImageBitmap() }
    Dialog(onDismiss, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Column(Modifier.fillMaxSize().background(Color.Black).safeDrawingPadding()) {
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                val circle = with(LocalDensity.current) { (minOf(maxWidth, maxHeight) - 48.dp).toPx() }
                var frame by remember(source, circle) { mutableStateOf(CropFrame(source.width, source.height, circle)) }
                Canvas(
                    Modifier.fillMaxSize().pointerInput(source, circle) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            frame =
                                frame.copy(
                                    zoom = frame.zoom * zoom,
                                    offsetX = frame.offsetX + pan.x,
                                    offsetY = frame.offsetY + pan.y
                                ).clamped()
                        }
                    }
                ) {
                    val k = frame.scale
                    val w = source.width * k
                    val h = source.height * k
                    withTransform({
                        translate(center.x - w / 2 + frame.offsetX, center.y - h / 2 + frame.offsetY)
                    }) {
                        drawImage(image, dstSize = IntSize(w.toInt(), h.toInt()), dstOffset = IntOffset.Zero)
                    }
                    val hole =
                        Path().apply {
                            fillType = PathFillType.EvenOdd
                            addRect(Rect(Offset.Zero, size))
                            addOval(Rect(center, circle / 2))
                        }
                    drawPath(hole, Color.Black.copy(alpha = 0.6f))
                    drawCircle(Color.White, circle / 2, center, style = Stroke(2.dp.toPx()))
                }
                Row(
                    Modifier.fillMaxWidth().padding(16.dp).align(Alignment.BottomCenter),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(onDismiss, Modifier.weight(1f)) { Text("Cancel", color = Color.White) }
                    Button({
                        val (left, top, size) = frame.sourceSquare()
                        onCropped(Bitmap.createBitmap(source, left, top, size, size))
                    }, Modifier.weight(1f), colors = accentButtonColors()) { Text("Use photo") }
                }
            }
        }
    }
}
