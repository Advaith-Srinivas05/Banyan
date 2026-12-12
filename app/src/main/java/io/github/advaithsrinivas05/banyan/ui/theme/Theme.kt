package io.github.advaithsrinivas05.banyan.ui.theme

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

// Mocha pages and lifted, outlined cream cards; the brand role is espresso (see BrandColors).
private val EspressoLight =
    lightColorScheme(
        primary = Color(0xFF6F4E37),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFE7D3BF),
        onPrimaryContainer = Color(0xFF2A1B10),
        secondary = Color(0xFF86705E),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFDCC4AC),
        onSecondaryContainer = Color(0xFF2A1B10),
        tertiary = Color(0xFF4F6B4A),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFDFE7D8),
        onTertiaryContainer = Color(0xFF2F3F2C),
        error = Color(0xFFB4472F),
        background = Color(0xFFEFE3D6),
        onBackground = Color(0xFF2A1B10),
        surface = Color(0xFFEFE3D6),
        onSurface = Color(0xFF2A1B10),
        surfaceVariant = Color(0xFFE5D6C6),
        onSurfaceVariant = Color(0xFF725D4C),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFFFFBF7),
        surfaceContainer = Color(0xFFFFFBF7),
        surfaceContainerHigh = Color(0xFFF9F2EA),
        surfaceContainerHighest = Color(0xFFE5D6C6),
        outline = Color(0xFFB59D88),
        outlineVariant = Color(0xFFDCC9B5),
        // Snackbars and the link-mode bar.
        inverseSurface = Color(0xFF3E2A1C),
        inverseOnSurface = Color(0xFFFFFBF7),
        inversePrimary = Color(0xFFE7D3BF)
    )

// Cocoa pages with lifted cards and a darker brand band. Accent text is white; sage is kept for fills (see Contrast).
private val EspressoDark =
    darkColorScheme(
        primary = Color(0xFFFFFFFF),
        onPrimary = Color(0xFF35251A),
        primaryContainer = Color(0xFFB7CCAE),
        onPrimaryContainer = Color(0xFF22301F),
        secondary = Color(0xFF86705E),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFF3D4A37),
        onSecondaryContainer = Color(0xFFD3E2CB),
        tertiary = Color(0xFFB7CCAE),
        onTertiary = Color(0xFF22301F),
        tertiaryContainer = Color(0xFF33402F),
        onTertiaryContainer = Color(0xFFD3E2CB),
        error = Color(0xFFF6AC9A),
        background = Color(0xFF4A382B),
        onBackground = Color(0xFFFFFAF5),
        surface = Color(0xFF4A382B),
        onSurface = Color(0xFFFFFAF5),
        surfaceVariant = Color(0xFF5F4E41),
        onSurfaceVariant = Color(0xFFDCCFC3),
        surfaceContainerLowest = Color(0xFF2B1D14),
        surfaceContainerLow = Color(0xFF5F4E41),
        surfaceContainer = Color(0xFF6A594C),
        surfaceContainerHigh = Color(0xFF6A594C),
        surfaceContainerHighest = Color(0xFF756457),
        outline = Color(0xFF958577),
        outlineVariant = Color(0xFF756457),
        inverseSurface = Color(0xFFFFFAF5),
        inverseOnSurface = Color(0xFF4A382B),
        inversePrimary = Color(0xFF6F4E37)
    )

/** The brand role: edit page bars, the Home header and the logo tile. [selected] is the edit page's selected tab. */
@Immutable
data class BrandColors(
    val container: Color,
    val content: Color,
    val muted: Color,
    val accent: Color,
    val onAccent: Color,
    val selected: Color = accent
)

private val LightBrand = BrandColors(Color(0xFF3E2A1C), Color(0xFFFFFFFF), Color(0xFFC2AB95), Color(0xFFF1D9BE), Color(0xFF2A1B10))
private val DarkBrand =
    BrandColors(Color(0xFF2B1D14), Color(0xFFFFFAF5), Color(0xFFDCCFC3), Color(0xFFB7CCAE), Color(0xFF22301F), Color(0xFFFFFFFF))

/**
 * Accent fills plus extra separation: card outlines in both Espresso modes, separate bars in dark only.
 * [bar], [barEdge] and [cardBorder] are null where the scheme's own colours are enough.
 */
@Immutable
data class Contrast(
    val accentFill: Color,
    val onAccentFill: Color,
    val bar: Color? = null,
    val barEdge: Color? = null,
    val cardBorder: BorderStroke? = null
)

private val LightContrast =
    Contrast(
        accentFill = Color(0xFF6F4E37),
        onAccentFill = Color(0xFFFFFFFF),
        cardBorder = BorderStroke(1.dp, Color(0xFFD9C5B1))
    )

private val DarkContrast =
    Contrast(
        accentFill = Color(0xFFB7CCAE),
        onAccentFill = Color(0xFF22301F),
        bar = Color(0xFF2B1D14),
        barEdge = Color(0xFF6E5F53),
        cardBorder = BorderStroke(1.dp, Color(0xFF857466))
    )

val LocalContrast = staticCompositionLocalOf { Contrast(Color.Unspecified, Color.Unspecified) }

@Composable
fun accentButtonColors(): ButtonColors {
    val c = LocalContrast.current
    return ButtonDefaults.buttonColors(containerColor = c.accentFill, contentColor = c.onAccentFill)
}

/** Top bar colours for pages outside the tabs: the page colour, or the separate bar colour in dark. */
@Composable
fun pageTopAppBarColors(): TopAppBarColors =
    TopAppBarDefaults.topAppBarColors(containerColor = LocalContrast.current.bar ?: MaterialTheme.colorScheme.surface)

/** The divider under a top bar or over the bottom bar, dark theme only. */
@Composable
fun BarEdge() {
    LocalContrast.current.barEdge?.let { HorizontalDivider(color = it) }
}

/** The brand colours; espresso in both Espresso modes. */
val LocalBrand = staticCompositionLocalOf { LightBrand }

@Composable
fun barTopAppBarColors(): TopAppBarColors {
    val bars = LocalBrand.current
    return TopAppBarDefaults.topAppBarColors(
        containerColor = bars.container,
        titleContentColor = bars.content,
        navigationIconContentColor = bars.content,
        actionIconContentColor = bars.content
    )
}

/** One mode of a theme: its colour scheme plus the roles Material doesn't have. */
@Immutable
data class PaletteMode(val scheme: ColorScheme, val contrast: Contrast, val brand: BrandColors)

/** A theme: one [Mode] for light and one for dark. Adding a theme means adding one of these. */
@Immutable
data class BanyanPalette(val light: PaletteMode, val dark: PaletteMode)

val Espresso = BanyanPalette(PaletteMode(EspressoLight, LightContrast, LightBrand), PaletteMode(EspressoDark, DarkContrast, DarkBrand))

/** Material You: the wallpaper's scheme, with brand taken from its primary colours. */
private fun materialYou(light: ColorScheme, dark: ColorScheme): BanyanPalette {
    fun mode(s: ColorScheme, container: Color, content: Color) = PaletteMode(
        s,
        Contrast(s.primary, s.onPrimary),
        BrandColors(container, content, content.copy(alpha = 0.7f), s.secondaryContainer, s.onSecondaryContainer)
    )
    return BanyanPalette(mode(light, light.primary, light.onPrimary), mode(dark, dark.primaryContainer, dark.onPrimaryContainer))
}

/**
 * App theme. Espresso is the brand palette; [dynamicColor] switches to the wallpaper-based
 * Material You palette on Android 12+.
 */
@Composable
fun BanyanTheme(darkTheme: Boolean = isSystemInDarkTheme(), dynamicColor: Boolean = false, content: @Composable () -> Unit) {
    val palette =
        if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val context = LocalContext.current
            materialYou(dynamicLightColorScheme(context), dynamicDarkColorScheme(context))
        } else {
            Espresso
        }
    val mode = if (darkTheme) palette.dark else palette.light
    CompositionLocalProvider(LocalBrand provides mode.brand, LocalContrast provides mode.contrast) {
        MaterialTheme(colorScheme = mode.scheme, content = content)
    }
}
