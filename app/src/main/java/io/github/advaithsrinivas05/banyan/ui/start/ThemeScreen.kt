package io.github.advaithsrinivas05.banyan.ui.start

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.advaithsrinivas05.banyan.data.AppSettings
import io.github.advaithsrinivas05.banyan.data.ThemeColors
import io.github.advaithsrinivas05.banyan.data.ThemeMode
import io.github.advaithsrinivas05.banyan.data.repo.PersonRepository
import io.github.advaithsrinivas05.banyan.ui.common.displayName
import io.github.advaithsrinivas05.banyan.ui.settings.ModePicker
import io.github.advaithsrinivas05.banyan.ui.theme.BanyanTheme
import io.github.advaithsrinivas05.banyan.ui.theme.BarEdge
import io.github.advaithsrinivas05.banyan.ui.theme.LocalContrast
import io.github.advaithsrinivas05.banyan.ui.theme.PaletteMode
import io.github.advaithsrinivas05.banyan.ui.theme.materialYouAvailable
import io.github.advaithsrinivas05.banyan.ui.theme.paletteFor
import javax.inject.Inject
import kotlin.math.absoluteValue
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class ThemeViewModel @Inject constructor(people: PersonRepository, private val settings: AppSettings) : ViewModel() {
    val name = people.me().map { me -> me?.let { it.firstName ?: it.displayName } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val mode = settings.themeMode
    val colors = settings.themeColors

    fun setMode(mode: ThemeMode) = settings.setThemeMode(mode)

    fun setColors(colors: ThemeColors) = settings.setThemeColors(colors)
}

/** Swipe through the themes, each shown as your own Home. A setup step after your name, and Settings' Look page. */
@Composable
fun ThemeScreen(onLeave: () -> Unit, inSettings: Boolean = false, viewModel: ThemeViewModel = hiltViewModel()) {
    val name by viewModel.name.collectAsStateWithLifecycle()
    val mode by viewModel.mode.collectAsStateWithLifecycle()
    val colors by viewModel.colors.collectAsStateWithLifecycle()
    ThemeContent(name, mode, colors, viewModel::setMode, viewModel::setColors, onLeave, inSettings)
}

/** The pager repeats the themes this many times, so a swipe past either end carries on round. */
private const val LAPS = 1000

/** How long the pager rests on a theme before the whole app takes it on, in ms. Longer than between two quick swipes. */
private const val REST = 500L

/**
 * A swipe recomposes nothing but the theme's name: the previews are pictures, and the colours around them are blended
 * while drawing. The rest of the app, which is slow to recolour, follows once the pager has rested.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ThemeContent(
    name: String?,
    mode: ThemeMode,
    colors: ThemeColors,
    onMode: (ThemeMode) -> Unit,
    onColors: (ThemeColors) -> Unit,
    onLeave: () -> Unit,
    inSettings: Boolean = false
) {
    val themes = remember { ThemeColors.entries.filter { it != ThemeColors.MATERIAL_YOU || materialYouAvailable() } }
    val looks = themes.map { paletteFor(it).look(mode) }
    val pager = rememberPagerState(themes.size * (LAPS / 2) + themes.indexOf(colors).coerceAtLeast(0)) { themes.size * LAPS }
    val scope = rememberCoroutineScope()
    val pictures = remember { mutableStateMapOf<ThemeColors, ImageBitmap>() }
    fun keep() = onColors(themes[pager.currentPage % themes.size])
    val rest by rememberUpdatedState(::keep)
    LaunchedEffect(pager) {
        // A new swipe starts the wait again, so the app never recolours under a moving finger.
        snapshotFlow { pager.isScrollInProgress to pager.settledPage }.collectLatest { (swiping, _) ->
            if (swiping) return@collectLatest
            delay(REST)
            rest()
        }
    }
    // Leaving sooner, with a back swipe or by closing the app, keeps the theme too.
    LifecycleResumeEffect(pager) { onPauseOrDispose { rest() } }

    /** Keeps the theme first, so the next page never shows in the old one. */
    fun leave() {
        keep()
        onLeave()
    }

    /** [role] blended between the two themes the swipe is between. Only for drawing, where it costs no recomposition. */
    fun blend(role: (PaletteMode) -> Color): Color {
        val off = pager.currentPageOffsetFraction
        val next = pager.currentPage + off.sign.toInt()
        return lerp(role(looks[pager.currentPage % looks.size]), role(looks[next % looks.size]), off.absoluteValue)
    }
    Surface(
        Modifier.fillMaxSize().drawBehind {
            drawRect(blend { it.scheme.background })
        },
        color = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground
    ) {
        Column {
            if (inSettings) {
                Column(Modifier.drawBehind { drawRect(blend { it.contrast.bar ?: it.scheme.surface }) }) {
                    TopAppBar(
                        title = { Text("Look") },
                        navigationIcon = { IconButton(::leave) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
                    )
                    BarEdge()
                }
            }
            // The bar already clears the status bar.
            val ends = if (inSettings) WindowInsetsSides.Bottom else WindowInsetsSides.Vertical
            Column(
                Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + ends)).padding(vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (!inSettings) SetupTitle()
                BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                    val width = minOf(maxWidth * 0.68f, maxHeight * (SCREEN_W / SCREEN_H))
                    val size = DpSize(width, width * (SCREEN_H / SCREEN_W))
                    Pictures(themes, { pager.currentPage % themes.size }, mode, name, size - DpSize(RING_GAP * 2, RING_GAP * 2), pictures)
                    HorizontalPager(
                        pager,
                        Modifier.fillMaxSize().clearAndSetSemantics {
                            val at = pager.currentPage % themes.size
                            contentDescription = "Theme"
                            stateDescription = "${themes[at].label}, ${at + 1} of ${themes.size}"
                            progressBarRangeInfo = ProgressBarRangeInfo(at.toFloat(), 0f..themes.lastIndex.toFloat(), themes.size - 2)
                            setProgress { to ->
                                val page = to.roundToInt().coerceIn(themes.indices)
                                scope.launch { pager.scrollToPage(pager.currentPage - at + page) }
                                true
                            }
                        },
                        contentPadding = PaddingValues(horizontal = (maxWidth - width) / 2)
                    ) { page ->
                        val at = page % themes.size
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Preview(
                                looks[at],
                                { pictures[themes[at]] },
                                { pager.getOffsetDistanceInPages(page).absoluteValue.coerceAtMost(1f) },
                                Modifier.size(size).clickable(remember { MutableInteractionSource() }, indication = null) {
                                    scope.launch { pager.animateScrollToPage(page) }
                                }
                            )
                        }
                    }
                }
                Column(
                    Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    ThemeName { themes[pager.currentPage % themes.size].label }
                    Box(
                        Modifier.size(14.dp * themes.size - 6.dp, 8.dp).drawBehind {
                            val at = pager.currentPage % themes.size + pager.currentPageOffsetFraction
                            themes.indices.forEach { i ->
                                val away = (at - i).absoluteValue.let { minOf(it, themes.size - it) }.coerceIn(0f, 1f)
                                val colour = blend { lerp(it.scheme.primary, it.scheme.outline, away) }
                                drawCircle(colour, 4.dp.toPx(), Offset((4 + 14 * i).dp.toPx(), size.height / 2))
                            }
                        }
                    )
                    ModePicker(mode, onMode, { blend { it.scheme.secondaryContainer } }, { blend { it.scheme.outline } })
                    if (!inSettings) {
                        Button(
                            ::leave,
                            Modifier.fillMaxWidth().height(52.dp).drawBehind {
                                drawRoundRect(blend { it.contrast.accentFill }, cornerRadius = CornerRadius(size.height / 2))
                            },
                            colors = ButtonDefaults.buttonColors(Color.Transparent, LocalContrast.current.onAccentFill)
                        ) { Text("Continue") }
                    }
                }
            }
        }
    }
}

/** Reads the [label] here, so a new one recomposes nothing else. */
@Composable
private fun ThemeName(label: () -> String) = Text(label(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)

@Composable
private fun SetupTitle() = Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
    Text("Pick your look", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
    Text("Swipe to see more.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

private val RING_GAP = 5.dp

/** A theme's [picture], on its page colour until the picture is ready. [away] is how far it is from the middle, 0 to 1. */
@Composable
private fun Preview(look: PaletteMode, picture: () -> ImageBitmap?, away: () -> Float, modifier: Modifier) = Box(
    modifier
        .graphicsLayer {
            scaleX = 1f - 0.1f * away()
            scaleY = scaleX
        }
        .drawBehind {
            val line = 2.dp.toPx()
            drawRoundRect(
                look.scheme.primary,
                Offset(line / 2, line / 2),
                Size(size.width - line, size.height - line),
                CornerRadius(25.dp.toPx()),
                alpha = (1f - 2 * away()).coerceAtLeast(0f),
                style = Stroke(line)
            )
        }
        .padding(RING_GAP)
        .clip(RoundedCornerShape(21.dp))
        .drawBehind {
            drawRect(look.scheme.background)
            picture()?.let { drawImage(it, dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt())) }
        }
)

private data class Shot(val theme: ThemeColors, val mode: ThemeMode, val name: String?, val size: DpSize)

/** Draws Home out of sight in each of [themes], one at a time from the one showing outwards, and keeps it in [pictures]. */
@Composable
private fun Pictures(
    themes: List<ThemeColors>,
    at: () -> Int,
    mode: ThemeMode,
    name: String?,
    size: DpSize,
    pictures: MutableMap<ThemeColors, ImageBitmap>
) {
    var taking by remember { mutableStateOf<Shot?>(null) }
    val drawn = remember { Channel<Shot>(Channel.CONFLATED) }
    val layer = rememberGraphicsLayer()
    LaunchedEffect(mode, name, size) {
        val n = themes.size
        themes.indices.sortedBy { minOf((it - at()).mod(n), (at() - it).mod(n)) }.forEachIndexed { i, theme ->
            val shot = Shot(themes[theme], mode, name, size)
            taking = shot
            drawn.receiveAsFlow().first { it == shot }
            pictures[shot.theme] = layer.toImageBitmap()
            // Lets the page finish opening before the rest.
            if (i == 0) delay(300)
        }
        taking = null
    }
    taking?.let { shot ->
        Box(
            Modifier.size(shot.size).drawWithContent {
                layer.record { this@drawWithContent.drawContent() }
                drawn.trySend(shot)
            }
        ) {
            BanyanTheme(shot.mode != ThemeMode.LIGHT, shot.theme, shot.mode == ThemeMode.BLACK) {
                MiniScreen(Modifier.fillMaxSize()) { SampleHome(shot.name) }
            }
        }
    }
}
