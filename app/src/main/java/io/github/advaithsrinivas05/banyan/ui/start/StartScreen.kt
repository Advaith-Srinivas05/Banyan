package io.github.advaithsrinivas05.banyan.ui.start

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.ui.common.Avatar
import io.github.advaithsrinivas05.banyan.ui.common.BanyanLogo
import io.github.advaithsrinivas05.banyan.ui.edit.tagPalette
import io.github.advaithsrinivas05.banyan.ui.theme.LocalBrand
import io.github.advaithsrinivas05.banyan.ui.theme.LocalContrast
import io.github.advaithsrinivas05.banyan.ui.theme.accentButtonColors

/** The first thing a new install shows: Home, Tree and Groups as small screens, the name and a way in. */
@Composable
fun StartScreen(onRestore: () -> Unit = {}, onBegin: () -> Unit) {
    val brand = LocalBrand.current.container
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .clipToBounds()
            .drawBehind { drawOval(brand, Offset(-size.width * 0.2f, -size.height * 0.2f), Size(size.width * 1.4f, size.height * 0.64f)) }
            .safeDrawingPadding()
            .padding(bottom = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            val width = minOf(maxWidth * 0.52f, maxHeight * 0.84f * (SCREEN_W / SCREEN_H))
            Screen(width, Modifier.offset(x = -width * 0.64f, y = width * 0.18f).rotate(-9f)) { SampleTree() }
            Screen(width, Modifier.offset(x = width * 0.64f, y = width * 0.18f).rotate(9f)) { SampleGroups() }
            Screen(width, Modifier) { SampleHome(null) }
        }
        BanyanLogo(56.dp)
        Text(
            "Banyan",
            Modifier.padding(top = 12.dp),
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            "Family tree, birthdays and groups.",
            Modifier.padding(horizontal = 24.dp),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(28.dp))
        Button(onBegin, Modifier.fillMaxWidth().padding(horizontal = 24.dp).height(52.dp), colors = accentButtonColors()) { Text("Begin") }
        TextButton(onRestore, Modifier.padding(top = 8.dp)) { Text("Restore a backup") }
    }
}

@Composable
private fun Screen(width: Dp, modifier: Modifier, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    MiniScreen(
        modifier
            .size(width, width * (SCREEN_H / SCREEN_W))
            .shadow(8.dp, shape)
            .border(3.dp, LocalBrand.current.content, shape)
            .padding(3.dp)
            .clip(RoundedCornerShape(21.dp))
    ) {
        content()
        // Takes the taps, so the buttons in the picture don't react.
        Box(Modifier.fillMaxSize().pointerInput(Unit) {})
    }
}

/** [person] centred on [x], [y] of the small screen, with their name under them if [named]. */
@Composable
private fun At(x: Int, y: Int, person: Person, size: Dp, named: Boolean = false, color: Color = MaterialTheme.colorScheme.secondary) =
    Column(
        Modifier.offset(x.dp - 50.dp, y.dp - size / 2).width(100.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Avatar(person, size, color = color)
        if (named) Text(person.firstName.orEmpty(), Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodyLarge)
    }

private val links = Path().apply {
    // Each couple, then the line down to their child.
    moveTo(90f, 190f)
    lineTo(210f, 190f)
    moveTo(150f, 190f)
    cubicTo(150f, 280f, 130f, 270f, 130f, 340f)
    moveTo(130f, 360f)
    lineTo(270f, 360f)
    moveTo(200f, 360f)
    cubicTo(200f, 450f, 110f, 430f, 110f, 520f)
    moveTo(200f, 360f)
    cubicTo(200f, 450f, 270f, 430f, 270f, 520f)
}

@Composable
private fun SampleTree() = Box(Modifier.fillMaxSize()) {
    val line = MaterialTheme.colorScheme.outline
    Canvas(Modifier.fillMaxSize()) { scale(density, Offset.Zero) { drawPath(links, line, style = Stroke(3f)) } }
    Text(
        "Find in tree",
        Modifier
            .padding(start = 20.dp, end = 20.dp, top = 36.dp)
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerLow, CircleShape)
            .padding(horizontal = 24.dp, vertical = 14.dp),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    At(90, 190, Grandma, 68.dp, named = true)
    At(210, 190, Grandpa, 68.dp, named = true)
    At(130, 360, Mum, 68.dp, named = true)
    At(270, 360, Dad, 68.dp, named = true)
    At(110, 540, Person(id = "you", firstName = "You"), 68.dp, named = true, LocalContrast.current.accentFill)
    At(270, 540, Sister, 68.dp, named = true)
}

private class Bubble(val name: String, val x: Float, val y: Float, val r: Float, val color: Color)

private val bubbles = listOf(
    Bubble("Family", 170f, 260f, 140f, Color(tagPalette[1])),
    Bubble("School", 240f, 470f, 130f, Color(tagPalette[2])),
    Bubble("Work", 120f, 620f, 96f, Color(tagPalette[4]))
)

@Composable
private fun SampleGroups() = Box(Modifier.fillMaxSize()) {
    Canvas(Modifier.fillMaxSize()) {
        bubbles.forEach {
            val centre = Offset(it.x * density, it.y * density)
            drawCircle(it.color, it.r * density, centre, alpha = 0.32f)
            drawCircle(it.color, it.r * density, centre, style = Stroke(3 * density))
        }
    }
    Text("Groups", Modifier.padding(start = 24.dp, top = 40.dp), style = MaterialTheme.typography.headlineMedium)
    bubbles.forEach {
        Text(
            it.name,
            Modifier.offset((it.x - 50).dp, (it.y - it.r + 14).dp).width(100.dp),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center
        )
    }
    At(120, 240, Mum, 48.dp)
    At(200, 220, Dad, 48.dp)
    At(110, 310, Grandma, 48.dp)
    At(180, 378, Sister, 48.dp)
    listOf(Triple(260, 470, "K"), Triple(310, 520, "R"), Triple(100, 620, "A"), Triple(160, 650, "T")).forEach { (x, y, name) ->
        At(x, y, Person(id = name, firstName = name), 48.dp)
    }
}
