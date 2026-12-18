package io.github.advaithsrinivas05.banyan.ui.home

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.provider.Settings
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.github.advaithsrinivas05.banyan.ui.common.BanyanLogo
import io.github.advaithsrinivas05.banyan.ui.common.enters
import io.github.advaithsrinivas05.banyan.ui.theme.LocalBrand
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

/** The art is drawn on a 390 wide, 340 tall board and scaled to the screen's width. */
private const val BOARD_W = 390f
private const val BOARD_H = 340f

/** The banner's height on a screen [width] wide with [room] to fill: the whole board, or less on a short screen. */
internal fun canopyHeight(width: Dp, room: Dp) = minOf(width * (BOARD_H / BOARD_W), room * 0.44f)

/** How far the phone is tilted, each from -0.5 to 0.5. Up and down drifts back to how the phone is held. */
private class Tilt {
    var x by mutableFloatStateOf(0f)
    var y by mutableFloatStateOf(0f)
    private var restY = Float.NaN

    fun feed(gx: Float, gy: Float) {
        if (restY.isNaN()) restY = gy
        restY += (gy - restY) * 0.02f
        x += ((-gx / SensorManager.GRAVITY_EARTH * 1.5f).coerceIn(-0.5f, 0.5f) - x) * 0.2f
        y += (((gy - restY) / SensorManager.GRAVITY_EARTH * 2f).coerceIn(-0.5f, 0.5f) - y) * 0.2f
    }
}

private fun animationsOff(context: Context) =
    Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f

@Composable
private fun rememberTilt(on: Boolean): Tilt {
    val tilt = remember { Tilt() }
    if (!on) return tilt
    val context = LocalContext.current
    LifecycleResumeEffect(Unit) {
        val sensors = context.getSystemService(SensorManager::class.java)
        val sensor = sensors?.getDefaultSensor(Sensor.TYPE_GRAVITY) ?: sensors?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) = tilt.feed(e.values[0], e.values[1])

            override fun onAccuracyChanged(s: Sensor?, accuracy: Int) = Unit
        }
        sensor?.let { sensors.registerListener(listener, it, SensorManager.SENSOR_DELAY_GAME) }
        onPauseOrDispose { sensors?.unregisterListener(listener) }
    }
    return tilt
}

@Composable
private fun pulse(still: Boolean, from: Float, to: Float, ms: Int, delay: Int = 0): State<Float> = if (still) {
    remember { mutableFloatStateOf((from + to) / 2) }
} else {
    rememberInfiniteTransition("canopy").animateFloat(
        from,
        to,
        infiniteRepeatable(tween(ms, easing = EaseInOut), RepeatMode.Reverse, StartOffset(delay)),
        "pulse"
    )
}

private val trunkPath = Path().apply {
    moveTo(282f, 360f)
    cubicTo(286f, 300f, 280f, 250f, 292f, 205f)
    lineTo(312f, 205f)
    cubicTo(318f, 250f, 312f, 300f, 318f, 360f)
    close()
}
private val rootLines = listOf(
    230f to (170f to 330f),
    248f to (180f to 300f),
    352f to (175f to 320f),
    372f to (168f to 290f),
    206f to (160f to 280f),
    396f to (158f to 260f)
)

private fun DrawScope.oval(color: Color, cx: Float, cy: Float, rx: Float, ry: Float, alpha: Float = 1f) =
    drawOval(color, Offset(cx - rx, cy - ry), Size(rx * 2, ry * 2), alpha)

/** Draws one parallax layer: [left] and [top] place it on the board, [depth] is how far it moves with the tilt. */
private fun DrawScope.layer(scale: Float, left: Float, top: Float, depth: Float, tilt: Tilt, block: DrawScope.() -> Unit) = withTransform({
    translate((left + tilt.x * depth) * scale, (top + tilt.y * depth * 0.6f) * scale)
    scale(scale, scale, Offset.Zero)
}, block)

/**
 * Home's banner: a banyan tree in the brand's colours, with the date and greeting over it and [footer] along the
 * bottom, clear of a card overlapping it by 24dp. It shifts as the phone tilts, and its words come in with [entrance].
 */
@Composable
internal fun CanopyHeader(
    today: LocalDate,
    greeting: String,
    width: Dp,
    height: Dp,
    entrance: State<Float>,
    footer: @Composable () -> Unit
) {
    val brand = LocalBrand.current
    val context = LocalContext.current
    val still = remember { animationsOff(context) }
    val tilt = rememberTilt(!still)
    val sway by pulse(still, -1.2f, 1.2f, 6000)
    val glows = listOf(0, 800, 1600).map { pulse(still, 0.25f, 0.9f, 2400, it) }
    val c = brand.container
    val art = listOf(lerp(c, brand.muted, 0.1f)) + brand.leaves
    val trunk = lerp(c, Color.Black, 0.35f)
    val roots = lerp(c, brand.muted, 0.3f)
    val scale = width / BOARD_W
    Column(
        Modifier
            .fillMaxWidth()
            .heightIn(min = height)
            .clipToBounds()
            .background(c)
            .drawBehind {
                val s = size.width / BOARD_W
                layer(s, -25f, -10f, -6f, tilt) {
                    oval(art[0], 300f, 300f, 260f, 90f)
                    oval(art[0], 60f, 330f, 180f, 70f, 0.7f)
                    listOf(Triple(380f, 70f, 2f), Triple(250f, 40f, 1.5f), Triple(420f, 150f, 1.5f))
                        .forEach { (x, y, r) -> drawCircle(brand.accent, r, Offset(x, y)) }
                }
                layer(s, 35f, -10f, 10f, tilt) {
                    withTransform({ rotate(sway, Offset(308f, 360f)) }) {
                        drawPath(trunkPath, trunk)
                        rootLines.forEach { (x, ys) -> drawLine(roots, Offset(x, ys.first), Offset(x, ys.second), 2.5f) }
                        oval(art[1], 300f, 150f, 150f, 62f)
                        oval(art[2], 230f, 130f, 80f, 48f)
                        oval(art[2], 350f, 118f, 96f, 54f)
                        oval(art[3], 292f, 96f, 70f, 42f)
                    }
                }
                layer(s, -25f, -10f, 26f, tilt) {
                    oval(art[3], 440f, 40f, 90f, 60f)
                    oval(art[4], 410f, 10f, 60f, 40f)
                    oval(trunk, 200f, 370f, 70f, 28f)
                    listOf(Triple(230f, 210f, 3f), Triple(330f, 250f, 2.5f), Triple(400f, 200f, 2f)).forEachIndexed { i, (x, y, r) ->
                        drawCircle(brand.accent, r, Offset(x, y), glows[i].value)
                    }
                }
            }
            .statusBarsPadding()
            .offset { IntOffset((tilt.x * -4 * scale.toPx()).roundToInt(), (tilt.y * -2.4f * scale.toPx()).roundToInt()) }
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(Modifier.padding(horizontal = 4.dp)) {
            Row(Modifier.enters(entrance, 0f, 0.48f), verticalAlignment = Alignment.CenterVertically) {
                BanyanLogo(28.dp, tile = brand.content, mark = c)
                Text(
                    "Banyan",
                    Modifier.padding(start = 10.dp),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = brand.content
                )
            }
            Text(
                today.format(DateTimeFormatter.ofPattern("EEEE, d MMMM")),
                Modifier.padding(top = 20.dp).enters(entrance, 0.07f, 0.55f),
                style = MaterialTheme.typography.bodyMedium,
                color = brand.muted
            )
            Text(
                greeting,
                Modifier.fillMaxWidth(0.55f).enters(entrance, 0.13f, 0.61f),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                color = brand.content
            )
        }
        footer()
    }
}
