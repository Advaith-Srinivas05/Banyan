package io.github.advaithsrinivas05.banyan.ui.common

import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.core.graphics.createBitmap
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.ui.theme.LocalContrast
import java.io.File
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest

/** Where a pannable canvas is looked at from: [ox], [oy] is the screen position of the content's origin. */
class Camera {
    var scale by mutableFloatStateOf(1f)
    var ox by mutableFloatStateOf(Float.NaN)
    var oy by mutableFloatStateOf(0f)

    fun set(s: Float, x: Float, y: Float) {
        scale = s
        ox = x
        oy = y
    }

    suspend fun glide(s: Float, x: Float, y: Float) {
        val (s0, x0, y0) = Triple(scale, ox, oy)
        animate(0f, 1f, animationSpec = tween(450)) { t, _ -> set(s0 + (s - s0) * t, x0 + (x - x0) * t, y0 + (y - y0) * t) }
    }

    companion object {
        val Saver = listSaver<Camera, Float>({ listOf(it.scale, it.ox, it.oy) }, { (s, x, y) -> Camera().apply { set(s, x, y) } })
    }
}

/** Photos of [people] cut to circles, keyed by person id, loaded once each at 128 px. */
@Composable
fun rememberCirclePhotos(people: Collection<Person>): SnapshotStateMap<String, ImageBitmap> {
    val photos = remember { mutableStateMapOf<String, ImageBitmap>() }
    val context = LocalContext.current
    LaunchedEffect(people) {
        val loader = SingletonImageLoader.get(context)
        // shortcut: loads every photo up front at 128 px; switch to loading only visible bubbles if large trees use too much memory.
        people.filter { it.photoPath != null && it.id !in photos }.forEach { p ->
            // Software bitmaps: circle() redraws the photo on a plain Canvas, which can't read hardware bitmaps.
            val request = ImageRequest.Builder(context).data(File(p.photoPath!!)).size(128).allowHardware(false).build()
            (loader.execute(request) as? SuccessResult)?.image?.toBitmap()?.let { photos[p.id] = it.circle() }
        }
    }
    return photos
}

/** Draws [text] centred horizontally under [top] on a page-coloured pill that hides the lines behind it. */
fun DrawScope.pill(text: TextLayoutResult, top: Offset, background: Color, pad: Float, alpha: Float) {
    // Wrapped text fills its whole box, so size the pill to the lines actually drawn.
    val left = (0 until text.lineCount).minOf(text::getLineLeft)
    val right = (0 until text.lineCount).maxOf(text::getLineRight)
    val w = right - left + pad * 2
    val h = text.size.height.toFloat()
    drawRoundRect(background, Offset(top.x - w / 2, top.y), Size(w, h), CornerRadius(h / 2), alpha = 0.92f)
    drawText(text, topLeft = Offset(top.x - (left + right) / 2, top.y), alpha = alpha)
}

fun DrawScope.centred(text: TextLayoutResult, at: Offset, alpha: Float) =
    drawText(text, topLeft = at - Offset(text.size.width / 2f, text.size.height / 2f), alpha = alpha)

/** A square copy of the photo cut to a circle, drawn as is in place of a clip on every frame. */
private fun Bitmap.circle(): ImageBitmap {
    val side = min(width, height)
    val out = createBitmap(side, side)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    android.graphics.Canvas(out).apply {
        drawCircle(side / 2f, side / 2f, side / 2f, paint)
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        drawBitmap(this@circle, ((side - width) / 2).toFloat(), ((side - height) / 2).toFloat(), paint)
    }
    return out.asImageBitmap()
}

/** A floating toolbar item: when [selected] it shows its name beside the icon, otherwise only the icon. */
@Composable
fun ToolItem(
    selected: Boolean,
    icon: ImageVector,
    label: String,
    closable: Boolean = false,
    clickLabel: String? = null,
    onClick: () -> Unit
) {
    if (!selected) return IconButton(onClick) { Icon(icon, label) }
    Row(
        Modifier.height(48.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer)
            .clickable(onClickLabel = clickLabel, role = Role.Button, onClick = onClick)
            .semantics { this.selected = true }
            .padding(start = 12.dp, end = if (closable) 12.dp else 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
        Text(
            label,
            Modifier.widthIn(max = 120.dp),
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (closable) Icon(Icons.Default.Close, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer)
    }
}

/** A view option in a peek sheet, like showing only someone's descendants; [on] means it's in effect and tapping undoes it. */
class Tile(val icon: ImageVector, val label: String, val on: Boolean, val run: () -> Unit)

@Composable
fun RowScope.TileButton(t: Tile, onClick: () -> Unit) = Surface(
    onClick,
    Modifier.weight(1f).height(84.dp).semantics { selected = t.on },
    shape = RoundedCornerShape(16.dp),
    color = if (t.on) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
    border = if (t.on) BorderStroke(2.dp, LocalContrast.current.accentFill) else null
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Icon(t.icon, null)
        Text(
            t.label,
            Modifier.padding(top = 6.dp),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (t.on) FontWeight.SemiBold else null,
            textAlign = TextAlign.Center
        )
    }
}

/**
 * Invisible stand-ins for the people drawn on a canvas, so TalkBack, Switch Access and Voice Access can reach and open
 * them. They hold no pointer input, so every touch still reaches the canvas underneath. [people] maps an id to its
 * spoken label and its centre in canvas pixels before the [camera] is applied; [radius] is a bubble's, in the same units.
 */
@Composable
fun CanvasPeople(camera: Camera, radius: Float, people: Map<String, Pair<String, Offset>>, onOpen: (String) -> Unit) {
    // They follow the camera once it stops, rather than being laid out again on every frame of a pan.
    val settled = remember { Camera() }
    LaunchedEffect(camera) {
        snapshotFlow { Triple(camera.scale, camera.ox, camera.oy) }.collectLatest { (s, x, y) ->
            if (!settled.ox.isNaN()) delay(200)
            settled.set(s, x, y)
        }
    }
    Box(Modifier.fillMaxSize().semantics { isTraversalGroup = true }) {
        people.forEach { (id, v) ->
            val (label, at) = v
            key(id) {
                // Read in layout, so moving these doesn't recompose them.
                Box(
                    Modifier
                        .layout { m, _ ->
                            val s = settled.scale
                            val d = (radius * 2 * s).roundToInt().coerceAtLeast(1)
                            val p = m.measure(Constraints.fixed(d, d))
                            layout(0, 0) {
                                if (settled.ox.isNaN()) return@layout
                                p.place((at.x * s + settled.ox - d / 2f).roundToInt(), (at.y * s + settled.oy - d / 2f).roundToInt())
                            }
                        }
                        .semantics {
                            contentDescription = label
                            role = Role.Button
                            onClick {
                                onOpen(id)
                                true
                            }
                        }
                )
            }
        }
    }
}

/** The smallest box around both. */
fun Rect.union(o: Rect) = Rect(min(left, o.left), min(top, o.top), max(right, o.right), max(bottom, o.bottom))
