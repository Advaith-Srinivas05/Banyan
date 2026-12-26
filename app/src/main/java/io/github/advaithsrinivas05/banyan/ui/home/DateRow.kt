package io.github.advaithsrinivas05.banyan.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Call
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.domain.Upcoming
import io.github.advaithsrinivas05.banyan.domain.titleOn
import io.github.advaithsrinivas05.banyan.ui.common.Avatar
import io.github.advaithsrinivas05.banyan.ui.common.BellOffIcon
import io.github.advaithsrinivas05.banyan.ui.common.dial
import io.github.advaithsrinivas05.banyan.ui.common.message
import io.github.advaithsrinivas05.banyan.ui.common.shortName
import io.github.advaithsrinivas05.banyan.ui.people.Pick
import io.github.advaithsrinivas05.banyan.ui.person.open
import io.github.advaithsrinivas05.banyan.ui.settings.ContactIcon
import io.github.advaithsrinivas05.banyan.ui.settings.TextIcon
import io.github.advaithsrinivas05.banyan.ui.theme.LocalContrast
import java.time.LocalDate
import java.time.format.TextStyle
import kotlinx.coroutines.delay

/**
 * A date as a card, or with [inCard] a row of one that days share, where [showDay] is whether it's its day's first. Once [selected] it's tinted and opens up with what to do about it: the person's profile, and a call
 * or message if [number] gives one. A date two people share offers both profiles. [ticked] is for picking several, and
 * [quiet] marks a date without a reminder.
 */
@Composable
internal fun DateRow(
    u: Upcoming,
    today: LocalDate,
    people: Map<String, Person>,
    selected: Boolean,
    ticked: Boolean,
    quiet: Boolean,
    number: @Composable (String) -> String?,
    onOpenPerson: (String) -> Unit,
    onLongClick: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    inCard: Boolean = false,
    showDay: Boolean = true
) {
    val scheme = MaterialTheme.colorScheme
    val turn by animateFloatAsState(if (selected) 90f else 0f, label = "arrow")
    OpeningRow(
        selected,
        ticked,
        onLongClick,
        onClick,
        modifier,
        inCard,
        elevation = if (inCard || u.date < today) 0.dp else 2.dp,
        actions = { Actions(u, people, number, onOpenPerson) }
    ) { fill ->
        val muted = if (selected || ticked) LocalContentColor.current else scheme.onSurfaceVariant
        when {
            ticked -> Box(Modifier.size(44.dp, 46.dp), Alignment.Center) { Pick(true, 36.dp) }
            showDay || selected -> DayBlock(u.date, selected)
            else -> Spacer(Modifier.size(44.dp, 46.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                u.titleOn(today),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (u.remembering) muted else LocalContentColor.current
            )
            Row(Modifier, Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
                Text(
                    "${u.kind}, ${whenLabel(u.date, today)}",
                    Modifier.weight(1f, fill = false),
                    style = MaterialTheme.typography.bodySmall,
                    color = muted
                )
                if (quiet) Icon(BellOffIcon, "No reminder", Modifier.size(14.dp), tint = muted)
            }
        }
        // The faces don't grow with the phone's text size, so neither do their initials.
        CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1f)) {
            Row(horizontalArrangement = Arrangement.spacedBy((-11).dp)) {
                val ring = Modifier.border(1.dp, fill, CircleShape)
                u.personIds.take(2).mapNotNull { people[it] }.forEach { Avatar(it, 36.dp, ring) }
            }
        }
        val arrow = Modifier.size(20.dp).graphicsLayer { rotationZ = turn }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, arrow, tint = muted)
    }
}

/**
 * A row that's tinted and opens up its [actions] while [selected], scrolling itself into view, and is only tinted while
 * [ticked]. [content] gets the row's colour. [inCard] leaves the outline to the card around it.
 */
@Composable
internal fun OpeningRow(
    selected: Boolean,
    ticked: Boolean,
    onLongClick: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    inCard: Boolean = true,
    elevation: Dp = 0.dp,
    actions: @Composable () -> Unit,
    content: @Composable RowScope.(fill: Color) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val accent = LocalContrast.current
    val tinted = selected || ticked
    val fill by animateColorAsState(if (tinted) scheme.secondaryContainer else scheme.surfaceContainerLow, label = "date fill")
    val under = with(LocalDensity.current) { 12.dp.toPx() + WindowInsets.navigationBars.getBottom(this) }
    val view = remember { BringIntoViewRequester() }
    var size by remember { mutableStateOf(IntSize.Zero) }
    LaunchedEffect(selected) {
        if (selected) {
            // Once it has opened, so the buttons come into view as well.
            delay(OPENING)
            view.bringIntoView(Rect(0f, -under, size.width.toFloat(), size.height + under))
        }
    }
    Surface(
        modifier.fillMaxWidth().bringIntoViewRequester(view).onSizeChanged { size = it },
        shape = RoundedCornerShape(if (inCard) 15.dp else 18.dp),
        color = fill,
        contentColor = if (tinted) scheme.onSecondaryContainer else scheme.onSurface,
        border = if (selected) BorderStroke(2.dp, accent.accentFill) else accent.cardBorder.takeIf { !inCard },
        shadowElevation = elevation
    ) {
        Column {
            Row(
                Modifier.fillMaxWidth()
                    .combinedClickable(onClickLabel = if (selected) "Close" else "Select", onLongClick = onLongClick, onClick = onClick)
                    .semantics { this.selected = tinted }
                    .padding(9.dp),
                Arrangement.spacedBy(12.dp),
                Alignment.CenterVertically
            ) { content(fill) }
            AnimatedVisibility(selected) { actions() }
        }
    }
}

private const val OPENING = 300L

@Composable
internal fun DayBlock(date: LocalDate, selected: Boolean) {
    val accent = LocalContrast.current
    val scheme = MaterialTheme.colorScheme
    val ink = if (selected) accent.onAccentFill else scheme.onSurface
    Column(
        Modifier.clip(RoundedCornerShape(12.dp)).background(if (selected) accent.accentFill else scheme.surfaceContainerHighest)
            .widthIn(min = 44.dp).heightIn(min = 46.dp).padding(horizontal = 4.dp, vertical = 3.dp),
        Arrangement.Center,
        Alignment.CenterHorizontally
    ) {
        Text(date.dayOfMonth.toString(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = ink)
        Text(
            date.dayOfWeek.getDisplayName(TextStyle.SHORT, LocalConfiguration.current.locales[0]),
            style = MaterialTheme.typography.labelSmall,
            color = ink
        )
    }
}

@Composable
private fun Actions(u: Upcoming, people: Map<String, Person>, number: @Composable (String) -> String?, onOpenPerson: (String) -> Unit) {
    val context = LocalContext.current
    FlowRow(
        Modifier.fillMaxWidth().padding(start = 9.dp, end = 9.dp, bottom = 9.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val id = u.personIds.singleOrNull()
        if (id == null) {
            u.personIds.forEach { p ->
                Action(ContactIcon, people[p]?.let { it.shortName } ?: "Profile", Modifier.weight(1f)) { onOpenPerson(p) }
            }
            return@FlowRow
        }
        Action(ContactIcon, "Profile", Modifier.weight(1f)) { onOpenPerson(id) }
        val n = if (people[id]?.isDeceased == true) null else number(id)
        if (n != null) {
            Action(Icons.Default.Call, "Call", Modifier.weight(1f)) { context.open(dial(n)) }
            Action(TextIcon, "Message", Modifier.weight(1f)) { context.open(message(n)) }
        }
    }
}

@Composable
private fun Action(icon: ImageVector, label: String, modifier: Modifier, onClick: () -> Unit) = Button(
    onClick,
    modifier.heightIn(min = 44.dp),
    colors = ButtonDefaults.buttonColors(MaterialTheme.colorScheme.surfaceContainerLow, MaterialTheme.colorScheme.onSurface),
    contentPadding = PaddingValues(horizontal = 8.dp)
) {
    Icon(icon, null, Modifier.size(18.dp))
    Text(label, Modifier.padding(start = 6.dp), maxLines = 1, softWrap = false)
}
