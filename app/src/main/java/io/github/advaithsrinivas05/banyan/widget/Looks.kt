package io.github.advaithsrinivas05.banyan.widget

import android.content.Context
import android.content.res.Configuration
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.color.ColorProvider
import io.github.advaithsrinivas05.banyan.data.ThemeColors
import io.github.advaithsrinivas05.banyan.ui.theme.Plain
import io.github.advaithsrinivas05.banyan.ui.theme.paletteFor

enum class WidgetMode(val label: String) { LIGHT("Light"), DARK("Dark"), PHONE("System") }

/**
 * How one placed widget looks, picked on its settings page: a Banyan theme or [plain], and a [background] from 0 (none)
 * to 100 percent. Kept in the widget's own Glance state, which Glance deletes along with the widget.
 */
data class WidgetLook(
    val plain: Boolean = false,
    val colors: ThemeColors = ThemeColors.ESPRESSO,
    val mode: WidgetMode = WidgetMode.LIGHT,
    val background: Int = 100
) {
    fun shades(context: Context, soft: Boolean): WidgetShades {
        val palette = if (plain) Plain else paletteFor(colors, context)
        val day = if (mode == WidgetMode.DARK) palette.dark else palette.light
        val night = if (mode == WidgetMode.LIGHT) palette.light else palette.dark
        return if (soft) {
            WidgetShades(day.softColors(), night.softColors(), background)
        } else {
            WidgetShades(day.cardColors(), night.cardColors(), background)
        }
    }

    fun saveTo(p: MutablePreferences) {
        p[PLAIN] = plain
        p[COLORS] = colors.name
        p[MODE] = mode.name
        p[BACKGROUND] = background
    }

    companion object {
        /** The Banyan themes a widget can take; Material You is left out. */
        val themes = ThemeColors.entries - ThemeColors.MATERIAL_YOU

        private val PLAIN = booleanPreferencesKey("look_plain")
        private val COLORS = stringPreferencesKey("look_colors")
        private val MODE = stringPreferencesKey("look_mode")
        private val BACKGROUND = intPreferencesKey("look_background")

        fun from(p: Preferences) = WidgetLook(
            p[PLAIN] ?: false,
            themes.firstOrNull { it.name == p[COLORS] } ?: ThemeColors.ESPRESSO,
            WidgetMode.entries.firstOrNull { it.name == p[MODE] } ?: WidgetMode.LIGHT,
            (p[BACKGROUND] ?: 100).coerceIn(0, 100)
        )
    }
}

internal val LocalLook = staticCompositionLocalOf { WidgetLook() }

/** A colour for the phone's light and dark modes. From Android 12 the launcher switches between them by itself. */
data class Shade(val day: Color, val night: Color) {
    val provider get() = ColorProvider(day, night)

    /** Half see-through, for what's there but beside the point. */
    val faded get() = Shade(day.copy(alpha = day.alpha / 2), night.copy(alpha = night.alpha / 2))

    /** The colour for the mode the phone is in now, for pictures, which can't switch by themselves. */
    fun now(context: Context) = if (context.isNight()) night else day
}

private fun Context.isNight() = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES

/** Below this much background, grey and coloured text take the main text colour, or the wallpaper swallows them. */
internal const val SOLID_TEXT_BELOW = 60

/** A widget's colours in both modes, with the card [background] percent opaque. */
data class WidgetShades(private val day: WidgetColors, private val night: WidgetColors, val background: Int) {
    private val alpha = background / 100f
    private fun pick(see: Boolean = false, role: WidgetColors.() -> Color) =
        Shade(day.role().let { if (see) it.copy(alpha = alpha) else it }, night.role().let { if (see) it.copy(alpha = alpha) else it })

    val solid = background == 100
    val card = pick(true) { card }
    val edge = pick { edge }
    val ink = pick { ink }
    val muted = if (background < SOLID_TEXT_BELOW) ink else pick { muted }
    val accent = if (background < SOLID_TEXT_BELOW) ink else pick { accent }
    val fill = pick { fill }
    val onFill = pick { onFill }
    val panel = pick(true) { panel }
    val line = pick { line }
    val soft = pick { soft }
    val onSoft = pick { onSoft }

    /** The colours for the mode the phone is in now, for pictures, which can't switch by themselves. */
    fun now(context: Context) = if (context.isNight()) night else day
}
