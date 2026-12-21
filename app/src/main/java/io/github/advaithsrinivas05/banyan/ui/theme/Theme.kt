package io.github.advaithsrinivas05.banyan.ui.theme

import android.content.Context
import android.os.Build
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import io.github.advaithsrinivas05.banyan.data.ThemeColors
import io.github.advaithsrinivas05.banyan.data.ThemeMode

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
        tertiaryContainer = Color(0xFFC3D0BC),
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
        tertiaryContainer = Color(0xFF263023),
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
) {
    /** A panel set into the brand colour, such as the next date on Home's banner. */
    val sunken get() = lerp(container, Color.Black, 0.2f)

    /** The banyan's leaves on a banner, from the back of the tree to the front. */
    val leaves get() = listOf(0.22f, 0.36f, 0.5f, 0.68f).map { lerp(container, accent, it) }
}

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
data class BanyanPalette(val light: PaletteMode, val dark: PaletteMode) {
    /** The mode [look] shows. */
    fun look(look: ThemeMode) = when (look) {
        ThemeMode.LIGHT -> light
        ThemeMode.DARK -> dark
        ThemeMode.BLACK -> dark.pureBlack()
    }
}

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
        // Set apart from the page, which the soft shade alone nearly matches.
        tertiaryContainer = lerp(Color(positiveSoft), Color(positive), 0.2f),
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

/** Neutral greys with almost no colour: near-black accents by day, near-white fills at night; amber marks favourites. */
val Graphite = BanyanPalette(
    lightMode(
        accent = 0xFF33373D, accentSoft = 0xFFDADDE2, onAccentSoft = 0xFF15171A,
        avatar = 0xFF5E636B, selected = 0xFFD5D8DD, onSelected = 0xFF15171A,
        positive = 0xFF8A5A12, positiveSoft = 0xFFF1E2C6, onPositiveSoft = 0xFF3A2706,
        page = 0xFFE9EAEC, card = 0xFFFBFBFC, cardHigh = 0xFFF2F3F5, sunk = 0xFFDDDFE3,
        ink = 0xFF17191C, muted = 0xFF50555C, outline = 0xFF9A9FA7, outlineSoft = 0xFFD0D3D8, border = 0xFFCDD0D5,
        brand = 0xFF22252A, brandMuted = 0xFFA7ACB3, brandAccent = 0xFFE2E5E9
    ),
    darkMode(
        fill = 0xFFE2E5E9, onFill = 0xFF1B1E22,
        avatar = 0xFF5E636B, selected = 0xFF454A52, onSelected = 0xFFEDEFF2,
        positiveSoft = 0xFF3F4248, onPositiveSoft = 0xFFEDEFF2,
        page = 0xFF2A2D32, card = 0xFF383C42, cardHigh = 0xFF42464D, sunk = 0xFF4E535A,
        ink = 0xFFF5F6F7, muted = 0xFFC9CDD2, outline = 0xFF8A9098, border = 0xFF565B63, barEdge = 0xFF4B5057,
        brand = 0xFF17191C, lightAccent = 0xFF33373D
    )
)

/** Cool blue-grey with one indigo accent; teal highlights. Periwinkle fills in dark. */
val Slate = BanyanPalette(
    lightMode(
        accent = 0xFF3D4F8C, accentSoft = 0xFFD5DCF2, onAccentSoft = 0xFF101A3D,
        avatar = 0xFF56627A, selected = 0xFFD3D9E6, onSelected = 0xFF141A2A,
        positive = 0xFF1E6F61, positiveSoft = 0xFFCDEBE4, onPositiveSoft = 0xFF0B2E27,
        page = 0xFFE6E9EE, card = 0xFFFAFBFD, cardHigh = 0xFFF0F2F6, sunk = 0xFFD7DCE4,
        ink = 0xFF141A24, muted = 0xFF4F5A6A, outline = 0xFF919BAB, outlineSoft = 0xFFCBD1DB, border = 0xFFC8CFDA,
        brand = 0xFF1E2533, brandMuted = 0xFFA1AABB, brandAccent = 0xFFD6DEF5
    ),
    darkMode(
        fill = 0xFFAFC0F2, onFill = 0xFF142046,
        avatar = 0xFF56627A, selected = 0xFF3A4560, onSelected = 0xFFDCE3F5,
        positiveSoft = 0xFF2E3A55, onPositiveSoft = 0xFFDCE3F5,
        page = 0xFF252B36, card = 0xFF323A47, cardHigh = 0xFF3C4452, sunk = 0xFF48515F,
        ink = 0xFFF3F5F9, muted = 0xFFC6CDD8, outline = 0xFF8590A2, border = 0xFF58627A, barEdge = 0xFF4D566A,
        brand = 0xFF161B24, lightAccent = 0xFF3D4F8C
    )
)

/** Rose and burgundy with gold highlights; pink fills in dark. */
val Berry = BanyanPalette(
    lightMode(
        accent = 0xFF8E2F4A, accentSoft = 0xFFF4D3DC, onAccentSoft = 0xFF3A0D1A,
        avatar = 0xFF84525F, selected = 0xFFEFD0D8, onSelected = 0xFF3A1420,
        positive = 0xFF8A5A12, positiveSoft = 0xFFF1E2C6, onPositiveSoft = 0xFF3A2706,
        page = 0xFFF3E3E6, card = 0xFFFFF9FA, cardHigh = 0xFFFAEEF0, sunk = 0xFFEAD3D8,
        ink = 0xFF2B1218, muted = 0xFF6A4B53, outline = 0xFFBD9BA4, outlineSoft = 0xFFE6CDD3, border = 0xFFE3C6CD,
        brand = 0xFF4A1426, brandMuted = 0xFFC99AA8, brandAccent = 0xFFF6CFDA
    ),
    darkMode(
        fill = 0xFFF2A9BC, onFill = 0xFF4A0F22,
        avatar = 0xFF84525F, selected = 0xFF5C3540, onSelected = 0xFFF8DCE3,
        positiveSoft = 0xFF553540, onPositiveSoft = 0xFFF8DCE3,
        page = 0xFF3A2229, card = 0xFF4B2F37, cardHigh = 0xFF563842, sunk = 0xFF63444E,
        ink = 0xFFFFF5F7, muted = 0xFFE6CBD2, outline = 0xFF9C7D86, border = 0xFF7A5A63, barEdge = 0xFF6C4E57,
        brand = 0xFF26111A, lightAccent = 0xFF8E2F4A
    )
)

/** Soft violet with a deep indigo band; teal highlights. Lilac fills in dark. */
val Lavender = BanyanPalette(
    lightMode(
        accent = 0xFF5A4A9A, accentSoft = 0xFFDDD6F3, onAccentSoft = 0xFF1C1245,
        avatar = 0xFF675F8A, selected = 0xFFDAD4EC, onSelected = 0xFF1E1830,
        positive = 0xFF1E6F61, positiveSoft = 0xFFCDEBE4, onPositiveSoft = 0xFF0B2E27,
        page = 0xFFE9E5F2, card = 0xFFFCFBFF, cardHigh = 0xFFF3F0FA, sunk = 0xFFDCD6EA,
        ink = 0xFF1E1830, muted = 0xFF585170, outline = 0xFFA29BB9, outlineSoft = 0xFFD6D0E6, border = 0xFFCFC8E2,
        brand = 0xFF2E2550, brandMuted = 0xFFABA2CC, brandAccent = 0xFFDCD3F7
    ),
    darkMode(
        fill = 0xFFC9BCF5, onFill = 0xFF261A5A,
        avatar = 0xFF675F8A, selected = 0xFF463E66, onSelected = 0xFFE4DEFA,
        positiveSoft = 0xFF3C3558, onPositiveSoft = 0xFFE4DEFA,
        page = 0xFF2C2740, card = 0xFF3A3452, cardHigh = 0xFF443D5E, sunk = 0xFF50496C,
        ink = 0xFFF7F5FF, muted = 0xFFD0CAE6, outline = 0xFF8F88AD, border = 0xFF625A80, barEdge = 0xFF554E73,
        brand = 0xFF1C1830, lightAccent = 0xFF5A4A9A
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

/** White or near black with no colour of its own, like most widgets on a phone. Offered for widgets only. */
val Plain = BanyanPalette(
    lightMode(
        accent = 0xFF1F1F23, accentSoft = 0xFFE4E4E8, onAccentSoft = 0xFF1B1B1F,
        avatar = 0xFF6B6B73, selected = 0xFFEDEDF0, onSelected = 0xFF1B1B1F,
        positive = 0xFF8A5A12, positiveSoft = 0xFFF1E2C6, onPositiveSoft = 0xFF3A2706,
        page = 0xFFF2F2F4, card = 0xFFFFFFFF, cardHigh = 0xFFF4F4F6, sunk = 0xFFE6E6EA,
        ink = 0xFF1B1B1F, muted = 0xFF5E5E66, outline = 0xFFA0A0A8, outlineSoft = 0xFFE2E2E6, border = 0xFFDCDCE0,
        brand = 0xFF1B1B1F, brandMuted = 0xFFA8A8B0, brandAccent = 0xFFE6E6EA
    ),
    darkMode(
        fill = 0xFFF2F2F4, onFill = 0xFF1E1F22,
        avatar = 0xFF5C5E64, selected = 0xFF2B2C30, onSelected = 0xFFF2F2F4,
        positiveSoft = 0xFF3F4248, onPositiveSoft = 0xFFF2F2F4,
        page = 0xFF141416, card = 0xFF1E1F22, cardHigh = 0xFF26272B, sunk = 0xFF303136,
        ink = 0xFFF2F2F4, muted = 0xFFB4B6BB, outline = 0xFF8A8C92, border = 0xFF3A3B3F, barEdge = 0xFF3A3B3F,
        brand = 0xFF0E0E10, lightAccent = 0xFF1F1F23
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
fun paletteFor(colors: ThemeColors): BanyanPalette = paletteFor(colors, LocalContext.current)

/** The palette behind [colors], for drawing outside the app's own screens. */
fun paletteFor(colors: ThemeColors, context: Context): BanyanPalette = when (colors) {
    ThemeColors.ESPRESSO -> Espresso
    ThemeColors.GRAPHITE -> Graphite
    ThemeColors.SLATE -> Slate
    ThemeColors.FOREST -> Forest
    ThemeColors.BERRY -> Berry
    ThemeColors.LAVENDER -> Lavender
    ThemeColors.SUNSET -> Sunset
    ThemeColors.MATERIAL_YOU -> if (materialYouAvailable()) {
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

/** This colour, made just light or dark enough to read as text on [background] (WCAG AA), for colours the user picked. */
fun Color.readableOn(background: Color): Color {
    val under = background.luminance() + 0.05f
    // Black and white text contrast equally with a background of luminance 0.18.
    val end = if (under > 0.23f) Color.Black else Color.White
    return (0..20).map { lerp(this, end, it / 20f) }.firstOrNull {
        val ink = it.luminance() + 0.05f
        maxOf(ink, under) / minOf(ink, under) >= 4.5f
    } ?: end
}

/** App theme: [colors] picks the palette, [pureBlack] turns its dark mode black (the Black look). */
@Composable
fun BanyanTheme(
    darkTheme: Boolean = false,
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
