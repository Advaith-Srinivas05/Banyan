package io.github.advaithsrinivas05.banyan.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import io.github.advaithsrinivas05.banyan.ui.edit.tagPalette
import io.github.advaithsrinivas05.banyan.ui.theme.Berry
import io.github.advaithsrinivas05.banyan.ui.theme.Espresso
import io.github.advaithsrinivas05.banyan.ui.theme.Forest
import io.github.advaithsrinivas05.banyan.ui.theme.Graphite
import io.github.advaithsrinivas05.banyan.ui.theme.Lavender
import io.github.advaithsrinivas05.banyan.ui.theme.PaletteMode
import io.github.advaithsrinivas05.banyan.ui.theme.Plain
import io.github.advaithsrinivas05.banyan.ui.theme.Slate
import io.github.advaithsrinivas05.banyan.ui.theme.Sunset
import io.github.advaithsrinivas05.banyan.ui.theme.pureBlack
import io.github.advaithsrinivas05.banyan.ui.theme.readableOn
import io.github.advaithsrinivas05.banyan.widget.WidgetColors
import io.github.advaithsrinivas05.banyan.widget.cardColors
import io.github.advaithsrinivas05.banyan.widget.softColors
import org.junit.Assert.assertTrue
import org.junit.Test

/** Every built-in palette keeps text readable (WCAG AA: 4.5 for text, 3 for large text and icons). */
class ThemeContrastTest {
    private fun ratio(a: Color, b: Color): Double {
        val (hi, lo) = listOf(a.luminance() + 0.05, b.luminance() + 0.05).sortedDescending()
        return hi / lo
    }

    private val palettes = listOf(
        "Espresso" to Espresso,
        "Graphite" to Graphite,
        "Slate" to Slate,
        "Forest" to Forest,
        "Berry" to Berry,
        "Lavender" to Lavender,
        "Sunset" to Sunset,
        "Plain" to Plain
    )

    private val modes = palettes.flatMap { (name, p) ->
        listOf("$name light" to p.light, "$name dark" to p.dark, "$name black" to p.dark.pureBlack())
    }

    private val failures = mutableListOf<String>()

    private fun check(what: String, min: Double, pick: PaletteMode.() -> Pair<Color, Color>) {
        modes.forEach { (name, mode) ->
            val (a, b) = mode.pick()
            ratio(a, b).takeIf { it < min }?.let { failures += "$what, $name: %.2f".format(it) }
        }
    }

    @Test
    fun text() {
        check("text on page", 4.5) { scheme.onBackground to scheme.background }
        check("muted on page", 4.5) { scheme.onSurfaceVariant to scheme.background }
        check("muted on card", 4.5) { scheme.onSurfaceVariant to scheme.surfaceContainerLow }
        check("accent text on page", 4.5) { scheme.primary to scheme.background }
        check("accent text on card", 4.5) { scheme.primary to scheme.surfaceContainerLow }
        check("muted on bar", 4.5) { scheme.onSurfaceVariant to (contrast.bar ?: scheme.surfaceContainerHigh) }
        check("accent text on bar", 4.5) { scheme.primary to (contrast.bar ?: scheme.surfaceContainerHigh) }
        check("error on card", 4.5) { scheme.error to scheme.surfaceContainerLow }
        check("selected text", 4.5) { scheme.onSecondaryContainer to scheme.secondaryContainer }
        check("dates tile", 4.5) { scheme.onTertiaryContainer to scheme.tertiaryContainer }
        check("dates tile on page", 1.15) { scheme.tertiaryContainer to scheme.background }
        assertTrue(failures.joinToString("\n"), failures.isEmpty())
    }

    @Test
    fun fillsAndBrand() {
        check("text on accent fill", 4.5) { contrast.onAccentFill to contrast.accentFill }
        check("brand text", 4.5) { brand.content to brand.container }
        check("brand muted", 3.0) { brand.muted to brand.container }
        check("muted on sunken brand", 4.5) { brand.muted to brand.sunken }
        check("accent on sunken brand", 4.5) { brand.accent to brand.sunken }
        check("initials on avatar", 3.0) { scheme.onSecondary to scheme.secondary }
        check("highlight on card", 3.0) { scheme.tertiary to scheme.surfaceContainerLow }
        assertTrue(failures.joinToString("\n"), failures.isEmpty())
    }

    @Test
    fun groupNames() {
        (tagPalette.map { Color(it) } + Color.Black + Color.White).forEach { tag ->
            check("group $tag on card", 4.5) { tag.readableOn(scheme.surfaceContainerLow) to scheme.surfaceContainerLow }
        }
        assertTrue(failures.joinToString("\n"), failures.isEmpty())
    }

    @Test
    fun widgets() {
        fun look(name: String, colors: PaletteMode.() -> WidgetColors) {
            check("$name text", 4.5) { colors().run { ink to card } }
            check("$name muted text", 4.5) { colors().run { muted to card } }
            check("$name muted text on panel", 4.5) { colors().run { muted to panel } }
            check("$name headings", 4.5) { colors().run { accent to card } }
            check("$name filled button and today", 4.5) { colors().run { onFill to fill } }
            check("$name quiet button", 4.5) { colors().run { onSoft to soft } }
            check("$name initials", 3.0) { colors().run { onAvatar to avatar } }
        }
        look("card widget") { cardColors() }
        look("soft widget") { softColors() }
        assertTrue(failures.joinToString("\n"), failures.isEmpty())
    }
}
