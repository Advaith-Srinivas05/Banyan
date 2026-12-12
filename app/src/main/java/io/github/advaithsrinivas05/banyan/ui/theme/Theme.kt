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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import io.github.advaithsrinivas05.banyan.data.ThemeColors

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
        error = Color(0xFFFFB8A6),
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

/**
 * A light mode laid out like Espresso light: [accent] is the accent text and fill, [card] the lifted cards, [brand] the
 * dark band. Every other role is derived from these.
 */
private fun lightMode(
    accent: Long,
    accentSoft: Long,
    onAccentSoft: Long,
    avatar: Long,
    selected: Long,
    onSelected: Long,
    positive: Long,
    positiveSoft: Long,
    onPositiveSoft: Long,
    page: Long,
    card: Long,
    cardHigh: Long,
    sunk: Long,
    ink: Long,
    muted: Long,
    outline: Long,
    outlineSoft: Long,
    border: Long,
    brand: Long,
    brandMuted: Long,
    brandAccent: Long,
    error: Long = 0xFFB4472F
): PaletteMode {
    val white = Color.White
    val scheme = lightColorScheme(
        primary = Color(accent),
        onPrimary = white,
        primaryContainer = Color(accentSoft),
        onPrimaryContainer = Color(onAccentSoft),
        secondary = Color(avatar),
        onSecondary = white,
        secondaryContainer = Color(selected),
        onSecondaryContainer = Color(onSelected),
        tertiary = Color(positive),
        onTertiary = white,
        tertiaryContainer = Color(positiveSoft),
        onTertiaryContainer = Color(onPositiveSoft),
        error = Color(error),
        background = Color(page),
        onBackground = Color(ink),
        surface = Color(page),
        onSurface = Color(ink),
        surfaceVariant = Color(sunk),
        onSurfaceVariant = Color(muted),
        surfaceContainerLowest = white,
        surfaceContainerLow = Color(card),
        surfaceContainer = Color(card),
        surfaceContainerHigh = Color(cardHigh),
        surfaceContainerHighest = Color(sunk),
        outline = Color(outline),
        outlineVariant = Color(outlineSoft),
        inverseSurface = Color(brand),
        inverseOnSurface = Color(card),
        inversePrimary = Color(accentSoft)
    )
    return PaletteMode(
        scheme,
        Contrast(Color(accent), white, cardBorder = BorderStroke(1.dp, Color(border))),
        BrandColors(Color(brand), white, Color(brandMuted), Color(brandAccent), Color(ink))
    )
}

/** A dark mode laid out like Espresso dark: accent text is white, [fill] is the accent fill, bars take [brand]. */
private fun darkMode(
    fill: Long,
    onFill: Long,
    avatar: Long,
    selected: Long,
    onSelected: Long,
    positiveSoft: Long,
    onPositiveSoft: Long,
    page: Long,
    card: Long,
    cardHigh: Long,
    sunk: Long,
    ink: Long,
    muted: Long,
    outline: Long,
    border: Long,
    barEdge: Long,
    brand: Long,
    lightAccent: Long,
    error: Long = 0xFFFFB8A6
): PaletteMode {
    val scheme = darkColorScheme(
        primary = Color.White,
        onPrimary = Color(page),
        primaryContainer = Color(fill),
        onPrimaryContainer = Color(onFill),
        secondary = Color(avatar),
        onSecondary = Color.White,
        secondaryContainer = Color(selected),
        onSecondaryContainer = Color(onSelected),
        tertiary = Color(fill),
        onTertiary = Color(onFill),
        tertiaryContainer = Color(positiveSoft),
        onTertiaryContainer = Color(onPositiveSoft),
        error = Color(error),
        background = Color(page),
        onBackground = Color(ink),
        surface = Color(page),
        onSurface = Color(ink),
        surfaceVariant = Color(card),
        onSurfaceVariant = Color(muted),
        surfaceContainerLowest = Color(brand),
        surfaceContainerLow = Color(card),
        surfaceContainer = Color(cardHigh),
        surfaceContainerHigh = Color(cardHigh),
        surfaceContainerHighest = Color(sunk),
        outline = Color(outline),
        outlineVariant = Color(sunk),
        inverseSurface = Color(ink),
        inverseOnSurface = Color(page),
        inversePrimary = Color(lightAccent)
    )
    return PaletteMode(
        scheme,
        Contrast(Color(fill), Color(onFill), Color(brand), Color(barEdge), BorderStroke(1.dp, Color(border))),
        BrandColors(Color(brand), Color(ink), Color(muted), Color(fill), Color(onFill), Color.White)
    )
}

/** Moss green with a pine band; amber marks favourites and highlights. Mint fills in dark. */
val Forest = BanyanPalette(
    lightMode(
        accent = 0xFF2E5E3E, accentSoft = 0xFFCFE2D0, onAccentSoft = 0xFF0E2416,
        avatar = 0xFF5F7560, selected = 0xFFCBDCC4, onSelected = 0xFF142414,
        positive = 0xFF8A5A12, positiveSoft = 0xFFF1E2C6, onPositiveSoft = 0xFF3A2706,
        page = 0xFFE4EBE1, card = 0xFFFAFCF8, cardHigh = 0xFFF0F5EE, sunk = 0xFFD6E0D3,
        ink = 0xFF15231A, muted = 0xFF4F6354, outline = 0xFF93A894, outlineSoft = 0xFFC9D7C7, border = 0xFFC3D2C1,
        brand = 0xFF1F3D2A, brandMuted = 0xFFA9C2AE, brandAccent = 0xFFD2E6C9
    ),
    darkMode(
        fill = 0xFFB4DDB5, onFill = 0xFF0E2A17,
        avatar = 0xFF5F7560, selected = 0xFF3C5A44, onSelected = 0xFFD6EBD6,
        positiveSoft = 0xFF35503B, onPositiveSoft = 0xFFD6EBD6,
        page = 0xFF263A2D, card = 0xFF34493B, cardHigh = 0xFF3E5446, sunk = 0xFF4A6152,
        ink = 0xFFF4FAF4, muted = 0xFFCBDACD, outline = 0xFF84998A, border = 0xFF5E7566, barEdge = 0xFF536A5B,
        brand = 0xFF142A1D, lightAccent = 0xFF2E5E3E
    )
)

/** Harbour blue with a navy band; teal for highlights. Sea green fills in dark. */
val Ocean = BanyanPalette(
    lightMode(
        accent = 0xFF1F5A7A, accentSoft = 0xFFCFE3EE, onAccentSoft = 0xFF0B2433,
        avatar = 0xFF557282, selected = 0xFFC7DDE8, onSelected = 0xFF0F2430,
        positive = 0xFF1E6F61, positiveSoft = 0xFFCDEBE4, onPositiveSoft = 0xFF0B2E27,
        page = 0xFFE2EAEF, card = 0xFFF8FBFD, cardHigh = 0xFFEEF4F7, sunk = 0xFFD3DEE5,
        ink = 0xFF0F1F2A, muted = 0xFF4B6070, outline = 0xFF8FA5B3, outlineSoft = 0xFFC6D4DD, border = 0xFFC0CFD9,
        brand = 0xFF123247, brandMuted = 0xFF9DB8C9, brandAccent = 0xFFCDE6F2
    ),
    darkMode(
        fill = 0xFF8FD3C7, onFill = 0xFF0A2E28,
        avatar = 0xFF557282, selected = 0xFF2F5566, onSelected = 0xFFD3E8F2,
        positiveSoft = 0xFF24463F, onPositiveSoft = 0xFFCDEFE8,
        page = 0xFF1F3445, card = 0xFF2B4255, cardHigh = 0xFF354D61, sunk = 0xFF415A6E,
        ink = 0xFFF3F8FB, muted = 0xFFC8D6E0, outline = 0xFF8197A7, border = 0xFF577084, barEdge = 0xFF4C6478,
        brand = 0xFF10222F, lightAccent = 0xFF1F5A7A
    )
)

/** Burnt orange on warm sand with a plum band; plum for highlights. Dusk plum pages and peach fills in dark. */
val Sunset = BanyanPalette(
    lightMode(
        accent = 0xFF9E4128, accentSoft = 0xFFF6D6C8, onAccentSoft = 0xFF3A1409,
        avatar = 0xFF8C5E52, selected = 0xFFF0D2C2, onSelected = 0xFF3A1A0E,
        positive = 0xFF6E4A8E, positiveSoft = 0xFFE8DCF2, onPositiveSoft = 0xFF2A1640,
        page = 0xFFF4E4DA, card = 0xFFFFF9F5, cardHigh = 0xFFFBEFE8, sunk = 0xFFEBD5C8,
        ink = 0xFF2E1810, muted = 0xFF71554A, outline = 0xFFC19F8F, outlineSoft = 0xFFE5CDBF, border = 0xFFE0C4B4,
        brand = 0xFF4B2142, brandMuted = 0xFFC9A5BF, brandAccent = 0xFFF7CDB6
    ),
    darkMode(
        fill = 0xFFF4A77F, onFill = 0xFF3E1606,
        avatar = 0xFF8C5E52, selected = 0xFF5E3A4A, onSelected = 0xFFF6DCE4,
        positiveSoft = 0xFF5A3A30, onPositiveSoft = 0xFFFBDCCB,
        page = 0xFF3D2433, card = 0xFF4E3343, cardHigh = 0xFF5A3D4E, sunk = 0xFF67495B,
        ink = 0xFFFFF6F2, muted = 0xFFE2CBD5, outline = 0xFF9C8090, border = 0xFF7A5D6D, barEdge = 0xFF6E5262,
        brand = 0xFF2A1422, lightAccent = 0xFF9E4128
    )
)

/** Material You: the wallpaper's scheme, with brand taken from its primary colours. */
private fun materialYou(light: ColorScheme, dark: ColorScheme): BanyanPalette {
    fun mode(s: ColorScheme, container: Color, content: Color) = PaletteMode(
        s,
        Contrast(s.primary, s.onPrimary),
        BrandColors(container, content, content.copy(alpha = 0.7f), s.secondaryContainer, s.onSecondaryContainer)
    )
    return BanyanPalette(mode(light, light.primary, light.onPrimary), mode(dark, dark.primaryContainer, dark.onPrimaryContainer))
}

/** Material You needs Android 12; older phones get Espresso. */
fun materialYouAvailable() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

/** The palette behind [colors]. */
@Composable
fun paletteFor(colors: ThemeColors): BanyanPalette = when (colors) {
    ThemeColors.ESPRESSO -> Espresso
    ThemeColors.FOREST -> Forest
    ThemeColors.OCEAN -> Ocean
    ThemeColors.SUNSET -> Sunset
    ThemeColors.MATERIAL_YOU -> if (materialYouAvailable()) {
        val context = LocalContext.current
        materialYou(dynamicLightColorScheme(context), dynamicDarkColorScheme(context))
    } else {
        Espresso
    }
}

/** A dark mode on true black for OLED screens: pages and bars go black and cards sink most of the way there. */
fun PaletteMode.pureBlack(): PaletteMode {
    fun sink(c: Color) = lerp(c, Color.Black, 0.6f)
    val black = Color.Black
    return copy(
        scheme = scheme.copy(
            background = black,
            surface = black,
            surfaceContainerLowest = black,
            surfaceVariant = sink(scheme.surfaceVariant),
            surfaceContainerLow = sink(scheme.surfaceContainerLow),
            surfaceContainer = sink(scheme.surfaceContainer),
            surfaceContainerHigh = sink(scheme.surfaceContainerHigh),
            surfaceContainerHighest = sink(scheme.surfaceContainerHighest),
            inverseOnSurface = black,
            onPrimary = black
        ),
        contrast = contrast.copy(bar = black)
    )
}

/** App theme: [colors] picks the palette, [pureBlack] turns its dark mode black. */
@Composable
fun BanyanTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    colors: ThemeColors = ThemeColors.ESPRESSO,
    pureBlack: Boolean = false,
    content: @Composable () -> Unit
) {
    val palette = paletteFor(colors)
    val mode = when {
        !darkTheme -> palette.light
        pureBlack -> palette.dark.pureBlack()
        else -> palette.dark
    }
    CompositionLocalProvider(LocalBrand provides mode.brand, LocalContrast provides mode.contrast) {
        MaterialTheme(colorScheme = mode.scheme, content = content)
    }
}
