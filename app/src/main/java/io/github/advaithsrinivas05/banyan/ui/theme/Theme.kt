package io.github.advaithsrinivas05.banyan.ui.theme

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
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

// Mocha pages and lifted, outlined cream cards; the edit page bars are espresso (see BarColors).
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

// Cocoa pages with lifted cards. Accent text is white; sage is kept for fills (see Contrast).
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
        background = Color(0xFF35251A),
        onBackground = Color(0xFFFFFAF5),
        surface = Color(0xFF35251A),
        onSurface = Color(0xFFFFFAF5),
        surfaceVariant = Color(0xFF4D3E32),
        onSurfaceVariant = Color(0xFFDCCFC3),
        surfaceContainerLowest = Color(0xFF2B1D14),
        surfaceContainerLow = Color(0xFF4D3E32),
        surfaceContainer = Color(0xFF57483D),
        surfaceContainerHigh = Color(0xFF57483D),
        surfaceContainerHighest = Color(0xFF65564B),
        outline = Color(0xFF86776C),
        outlineVariant = Color(0xFF65564B),
        inverseSurface = Color(0xFFFFFAF5),
        inverseOnSurface = Color(0xFF35251A),
        inversePrimary = Color(0xFF6F4E37)
    )

@Immutable
data class BarColors(
    val container: Color,
    val content: Color,
    val muted: Color,
    val accent: Color,
    val onAccent: Color,
    val selected: Color = accent
)

private val LightBars = BarColors(Color(0xFF3E2A1C), Color(0xFFFFFFFF), Color(0xFFC2AB95), Color(0xFFF1D9BE), Color(0xFF2A1B10))
private val DarkBars =
    BarColors(Color(0xFF3E2A1C), Color(0xFFFFFAF5), Color(0xFFDCCFC3), Color(0xFFB7CCAE), Color(0xFF22301F), Color(0xFFFFFFFF))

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
        cardBorder = BorderStroke(1.dp, Color(0xFF726357))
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

/** The edit page's top bar and tabs: espresso in both modes. */
val LocalBarColors = staticCompositionLocalOf { LightBars }

@Composable
fun barTopAppBarColors(): TopAppBarColors {
    val bars = LocalBarColors.current
    return TopAppBarDefaults.topAppBarColors(
        containerColor = bars.container,
        titleContentColor = bars.content,
        navigationIconContentColor = bars.content,
        actionIconContentColor = bars.content
    )
}

/**
 * App theme. Espresso is the brand palette; [dynamicColor] switches to the wallpaper-based
 * Material You palette on Android 12+.
 */
@Composable
fun BanyanTheme(darkTheme: Boolean = isSystemInDarkTheme(), dynamicColor: Boolean = false, content: @Composable () -> Unit) {
    val colorScheme =
        when {
            dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                val context = LocalContext.current
                if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            }
            darkTheme -> EspressoDark
            else -> EspressoLight
        }
    val contrast =
        when {
            colorScheme === EspressoDark -> DarkContrast
            colorScheme === EspressoLight -> LightContrast
            else -> Contrast(colorScheme.primary, colorScheme.onPrimary)
        }
    CompositionLocalProvider(LocalBarColors provides if (darkTheme) DarkBars else LightBars, LocalContrast provides contrast) {
        MaterialTheme(colorScheme = colorScheme, content = content)
    }
}
