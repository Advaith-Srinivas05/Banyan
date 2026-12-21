package io.github.advaithsrinivas05.banyan.widget

import android.annotation.SuppressLint
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.MotionEvent
import android.widget.FrameLayout
import android.widget.RemoteViews
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.glance.appwidget.ExperimentalGlanceRemoteViewsApi
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceRemoteViews
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.lifecycle.lifecycleScope
import io.github.advaithsrinivas05.banyan.data.ThemeColors
import io.github.advaithsrinivas05.banyan.data.ThemeMode
import io.github.advaithsrinivas05.banyan.ui.theme.BanyanPalette
import io.github.advaithsrinivas05.banyan.ui.theme.BanyanTheme
import io.github.advaithsrinivas05.banyan.ui.theme.LocalContrast
import io.github.advaithsrinivas05.banyan.ui.theme.Plain
import io.github.advaithsrinivas05.banyan.ui.theme.accentButtonColors
import io.github.advaithsrinivas05.banyan.ui.theme.paletteFor
import io.github.advaithsrinivas05.banyan.work.Reminders
import java.time.YearMonth
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/**
 * A widget's settings page. The launcher opens it when a widget is placed and from the widget's own menu (Android 12 on);
 * before that, the widget's gear opens it. Shows the widget with made-up people over the phone's wallpaper.
 */
class WidgetSettingsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Until Done, so leaving the page while placing a widget leaves it off the home screen.
        setResult(RESULT_CANCELED)
        val widgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        val manager = AppWidgetManager.getInstance(this)
        // Exported for the launcher, so it only ever changes a widget that is Banyan's.
        val provider = manager.getAppWidgetInfo(widgetId)?.provider
        val widget = Widgets.all.entries.firstOrNull { provider?.packageName == packageName && it.value.name == provider.className }?.key
        if (widget == null) return finish()
        val glanceId = GlanceAppWidgetManager(this).getGlanceIdBy(widgetId)
        val title = manager.getAppWidgetInfo(widgetId).loadLabel(packageManager) + " widget"
        val size = previewSize(manager, widgetId)
        val settings = Reminders.deps(this).settings()
        enableEdgeToEdge()
        setContent {
            val mode by settings.themeMode.collectAsState(ThemeMode.LIGHT)
            val colors by settings.themeColors.collectAsState(ThemeColors.ESPRESSO)
            var look by remember { mutableStateOf<WidgetLook?>(null) }
            LaunchedEffect(Unit) {
                look =
                    WidgetLook.from(getAppWidgetState(this@WidgetSettingsActivity, PreferencesGlanceStateDefinition, glanceId))
            }
            BanyanTheme(darkTheme = mode != ThemeMode.LIGHT, colors = colors, pureBlack = mode == ThemeMode.BLACK) {
                look?.let { current ->
                    WidgetSettings(title, widget, size, current, { look = it }, ::finish) {
                        lifecycleScope.launch {
                            updateAppWidgetState(this@WidgetSettingsActivity, glanceId) { current.saveTo(it) }
                            widget.update(this@WidgetSettingsActivity, glanceId)
                            Widgets.atMidnight(this@WidgetSettingsActivity)
                            setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId))
                            finish()
                        }
                    }
                }
            }
        }
    }

    /** The widget's size in portrait, or the size it is placed at while it is being placed. */
    private fun previewSize(manager: AppWidgetManager, widgetId: Int): DpSize {
        val options = manager.getAppWidgetOptions(widgetId)
        val width = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH)
        val height = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT)
        if (width > 0 && height > 0) return DpSize(width.dp, height.dp)
        val info = manager.getAppWidgetInfo(widgetId)
        val tall = if (Build.VERSION.SDK_INT >= 31) info.targetCellHeight.coerceAtLeast(1) else 2
        return DpSize(348.dp, (tall * 100 - 20).dp)
    }

    companion object {
        fun intent(context: Context, widgetId: Int): Intent =
            Intent(context, WidgetSettingsActivity::class.java).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
    }
}

@Composable
private fun WidgetSettings(
    title: String,
    widget: GlanceAppWidget,
    size: DpSize,
    look: WidgetLook,
    onLook: (WidgetLook) -> Unit,
    onBack: () -> Unit,
    onDone: () -> Unit
) {
    val page = MaterialTheme.colorScheme.background
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().background(page).statusBarsPadding().padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
            Text(title, style = MaterialTheme.typography.titleLarge)
        }
        // Left clear, so the wallpaper shows behind the widget as it does on the home screen. Takes the room the
        // settings leave, and shrinks a widget that is bigger than that, so the whole page fits on one screen.
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).padding(16.dp), Alignment.Center) {
            val scale = minOf(1f, maxWidth / size.width, maxHeight / size.height)
            Box(Modifier.size(size * scale), Alignment.Center) { Preview(widget, size, scale, look) }
        }
        Column(Modifier.fillMaxWidth().background(page).navigationBarsPadding().padding(horizontal = 16.dp)) {
            Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(24.dp))) {
                Heading("Background", "${look.background}%", Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp))
                val accent = LocalContrast.current.accentFill
                Slider(
                    look.background.toFloat(),
                    { onLook(look.copy(background = (it / 5).roundToInt() * 5)) },
                    Modifier.padding(horizontal = 12.dp).semantics { contentDescription = "Background" },
                    valueRange = 0f..100f,
                    steps = 19,
                    colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent, activeTickColor = accent)
                )
                Rule()
                Heading(
                    "Colours",
                    if (look.plain) "Plain" else look.colors.label,
                    Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp)
                )
                // Plain is the first dot, so picking a style and a theme is one choice.
                Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp)) {
                    Swatch("Plain", Plain, look.plain) { onLook(look.copy(plain = true)) }
                    val context = LocalContext.current
                    WidgetLook.themes.forEach {
                        Swatch(it.label, paletteFor(it, context), !look.plain && it == look.colors) {
                            onLook(look.copy(plain = false, colors = it))
                        }
                    }
                }
                Rule()
                Modes(look.mode) { onLook(look.copy(mode = it)) }
            }
            Button(onDone, Modifier.fillMaxWidth().padding(vertical = 12.dp).height(48.dp), colors = accentButtonColors()) { Text("Done") }
        }
    }
}

@Composable
private fun Heading(label: String, value: String, modifier: Modifier) =
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
        Text(value, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
    }

@Composable
private fun Rule() = HorizontalDivider(Modifier.padding(horizontal = 20.dp), color = MaterialTheme.colorScheme.outlineVariant)

/** Light, Dark and System as one bar, the words centred and the picked one filled. */
@Composable
private fun Modes(picked: WidgetMode, onPick: (WidgetMode) -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Row(
        Modifier.fillMaxWidth().padding(
            16.dp
        ).height(40.dp).clip(shape).border(1.dp, MaterialTheme.colorScheme.outline, shape).selectableGroup()
    ) {
        WidgetMode.entries.forEach { mode ->
            Box(
                Modifier.weight(1f).fillMaxHeight()
                    .background(if (mode == picked) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
                    .selectable(mode == picked, onClick = { onPick(mode) }, role = Role.RadioButton),
                Alignment.Center
            ) { Text(mode.label, style = MaterialTheme.typography.labelLarge, maxLines = 1) }
        }
    }
}

/** A theme as a dot, its light accent on the left and its dark one on the right. */
@Composable
private fun RowScope.Swatch(label: String, palette: BanyanPalette, picked: Boolean, onPick: () -> Unit) {
    val ring = if (picked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outlineVariant
    Box(
        Modifier.weight(1f).height(44.dp).selectable(picked, onClick = onPick, role = Role.RadioButton).semantics {
            contentDescription =
                label
        },
        Alignment.Center
    ) {
        Row(
            Modifier.size(
                34.dp
            ).border(if (picked) 2.5.dp else 1.dp, ring, CircleShape).padding(if (picked) 4.dp else 3.dp).clip(CircleShape)
        ) {
            Box(Modifier.weight(1f).fillMaxHeight().background(palette.light.contrast.accentFill))
            Box(Modifier.weight(1f).fillMaxHeight().background(palette.dark.contrast.accentFill))
        }
    }
}

/** The widget drawn as the launcher would at [size], with made-up people, then shrunk by [scale]. Taps on it do nothing. */
@OptIn(ExperimentalGlanceRemoteViewsApi::class)
@Composable
private fun Preview(widget: GlanceAppWidget, size: DpSize, scale: Float, look: WidgetLook) {
    val context = LocalContext.current
    var views by remember { mutableStateOf<RemoteViews?>(null) }
    LaunchedEffect(look, size) {
        views = GlanceRemoteViews().compose(context, size) {
            CompositionLocalProvider(LocalLook provides look) {
                when (widget) {
                    CalendarWidget -> Calendar(sample(), YearMonth.from(SUNDAY))
                    KeepInTouchWidget -> Keep(sample())
                    else -> ComingUp(sample())
                }
            }
        }.remoteViews
    }
    AndroidView(
        factory = { Untouchable(it) },
        update = { frame ->
            views?.let {
                frame.removeAllViews()
                frame.addView(it.apply(frame.context, frame))
            }
        },
        // Laid out at full size so the widget picks the same layout as on the home screen, then drawn smaller.
        modifier = Modifier.requiredSize(size).graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
    )
}

@SuppressLint("ViewConstructor")
private class Untouchable(context: Context) : FrameLayout(context) {
    override fun onInterceptTouchEvent(ev: MotionEvent) = true

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent) = true
}
