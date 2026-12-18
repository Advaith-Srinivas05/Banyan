package io.github.advaithsrinivas05.banyan.ui.home

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.domain.DateSuggestion
import io.github.advaithsrinivas05.banyan.domain.DateType
import io.github.advaithsrinivas05.banyan.domain.SuggestionKind
import io.github.advaithsrinivas05.banyan.domain.Upcoming
import io.github.advaithsrinivas05.banyan.domain.since
import io.github.advaithsrinivas05.banyan.ui.common.Avatar
import io.github.advaithsrinivas05.banyan.ui.common.BellIcon
import io.github.advaithsrinivas05.banyan.ui.common.displayName
import io.github.advaithsrinivas05.banyan.ui.person.open
import io.github.advaithsrinivas05.banyan.ui.settings.CalendarIcon
import io.github.advaithsrinivas05.banyan.ui.settings.CountBadge
import io.github.advaithsrinivas05.banyan.ui.settings.TextIcon
import io.github.advaithsrinivas05.banyan.ui.theme.LocalBrand
import io.github.advaithsrinivas05.banyan.ui.theme.LocalContrast
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private const val FACES = 4
private val TileShape = RoundedCornerShape(18.dp)

private val Person.shortName get() = firstName ?: displayName

/**
 * The soonest day's [dates], on Home's banner. One date opens its person, with Call and Message on the day itself;
 * several share a line and open the full list.
 */
@Composable
internal fun NextUp(
    dates: List<Upcoming>,
    today: LocalDate,
    people: Map<String, Person>,
    onOpenPerson: (String) -> Unit,
    onSeeAll: () -> Unit,
    number: @Composable (String) -> String?,
    modifier: Modifier = Modifier
) {
    val brand = LocalBrand.current
    val context = LocalContext.current
    val first = dates.first()
    val single = dates.size == 1
    val onDay = first.date == today
    val ids = dates.flatMap { it.personIds }.distinct()
    val kind = when {
        single -> first.kind
        dates.all { it.type == DateType.BIRTHDAY } -> "${dates.size} birthdays"
        else -> "${dates.size} dates"
    }
    Row(
        modifier
            .padding(top = 12.dp)
            .fillMaxWidth()
            .clip(TileShape)
            .background(brand.sunken)
            .clickable { if (single) onOpenPerson(first.personIds.first()) else onSeeAll() }
            .padding(start = 12.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy((-14).dp)) {
            ids.take(3).mapNotNull { people[it] }.forEach {
                Avatar(it, 52.dp, Modifier.background(brand.accent, CircleShape).padding(2.dp))
            }
        }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(
                if (onDay) "Today" else "Next up",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = brand.accent
            )
            Text(
                if (single) first.title else names(ids.map { people[it]?.shortName ?: first.title }),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = brand.content,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                if (onDay) kind else "$kind, ${whenLabel(first.date, today)}",
                style = MaterialTheme.typography.bodySmall,
                color = brand.muted
            )
        }
        val n = if (single && onDay) number(first.personIds.first()) else null
        if (n != null) {
            val name = people[first.personIds.first()]?.shortName.orEmpty()
            val colors = IconButtonDefaults.filledIconButtonColors(brand.content, brand.container)
            FilledIconButton({ context.open(Intent(Intent.ACTION_DIAL, "tel:$n".toUri())) }, colors = colors) {
                Icon(Icons.Default.Call, "Call $name", Modifier.size(20.dp))
            }
            FilledIconButton({ context.open(Intent(Intent.ACTION_SENDTO, "smsto:$n".toUri())) }, colors = colors) {
                Icon(TextIcon, "Message $name", Modifier.size(20.dp))
            }
        }
    }
}

/** "Meera", "Meera and Kabir", or "Meera and 2 more". */
private fun names(all: List<String>) = when (all.size) {
    1 -> all[0]
    2 -> "${all[0]} and ${all[1]}"
    else -> "${all[0]} and ${all.size - 1} more"
}

/** The next few dates after the banner's, as faces. Empty places offer to add a date. */
@Composable
internal fun ComingUpTile(
    later: List<Upcoming>,
    today: LocalDate,
    people: Map<String, Person>,
    onOpenPerson: (String) -> Unit,
    onSeeAll: () -> Unit,
    onAddDate: () -> Unit,
    modifier: Modifier
) {
    Card(
        modifier.fillMaxWidth(),
        shape = TileShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        border = LocalContrast.current.cardBorder
    ) {
        Row(Modifier.padding(start = 16.dp, end = 4.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Coming up",
                Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            TextButton(onSeeAll) { Text("See all") }
        }
        Row(Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, bottom = 12.dp)) {
            later.take(FACES).forEach { DateFace(it, today, people, Modifier.weight(1f)) { onOpenPerson(it.personIds.first()) } }
            if (later.size < FACES) AddFace(Modifier.weight(1f), onAddDate)
            when (val free = FACES - 1 - later.size) {
                FACES - 1 -> Text(
                    "Nothing else yet. Birthdays and anniversaries you add show here.",
                    Modifier.weight(free.toFloat()).align(Alignment.CenterVertically).padding(start = 8.dp, end = 8.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                in 1 until FACES -> Spacer(Modifier.weight(free.toFloat()))
            }
        }
    }
}

@Composable
private fun DateFace(u: Upcoming, today: LocalDate, people: Map<String, Person>, modifier: Modifier, onClick: () -> Unit) {
    val person = people[u.personIds.first()]
    val away = whenLabel(u.date, today)
    Column(
        modifier.clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .clearAndSetSemantics { contentDescription = "${u.title}, ${u.kind}, $away" }
            .padding(vertical = 4.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        person?.let { Avatar(it, 48.dp) }
        Text(
            (person?.shortName ?: u.title) + if (u.personIds.size > 1) " +${u.personIds.size - 1}" else "",
            Modifier.padding(top = 8.dp),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            u.date.format(DateTimeFormatter.ofPattern("d MMM", LocalConfiguration.current.locales[0])),
            style = MaterialTheme.typography.labelMedium
        )
        Text(
            away,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun AddFace(modifier: Modifier, onClick: () -> Unit) {
    val ring = MaterialTheme.colorScheme.outline
    Column(
        modifier.clip(RoundedCornerShape(12.dp)).clickable(onClickLabel = "Add a date", onClick = onClick).padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier.size(48.dp).drawBehind {
                val w = 2.dp.toPx()
                val dash = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()))
                drawCircle(ring, (size.minDimension - w) / 2, style = Stroke(w, pathEffect = dash))
            },
            contentAlignment = Alignment.Center
        ) { Icon(Icons.Default.Add, null, tint = MaterialTheme.colorScheme.primary) }
        Text(
            "Add one",
            Modifier.padding(top = 8.dp),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

/** Who is due a call, or who is next; a way to set it up while nobody has a keep-in-touch reminder. */
@Composable
internal fun DueTile(state: HomeState, today: LocalDate, modifier: Modifier, onSeeOverdue: () -> Unit, onSetUp: () -> Unit) {
    val container = MaterialTheme.colorScheme.secondaryContainer
    val due = state.due
    val (title, detail) = when {
        !state.keepsInTouch -> "Keep in touch" to "Pick a group to start"
        due.isEmpty() -> "All caught up" to (
            state.nextDue?.let { n ->
                val day = Instant.ofEpochMilli(n.dueAt).atZone(ZoneId.systemDefault()).toLocalDate()
                state.people[n.personId]?.let { "${it.shortName} next, ${whenLabel(day, today)}" }
            } ?: "Nobody is due a call"
            )
        else -> "${due.size} due a call" to state.people[due.first().personId]?.shortName.orEmpty() + ", " + ago(due.first().last)
    }
    Tile(
        title,
        detail,
        container,
        MaterialTheme.colorScheme.onSecondaryContainer,
        modifier,
        if (state.keepsInTouch) onSeeOverdue else onSetUp
    ) {
        when {
            !state.keepsInTouch -> Icon(BellIcon, null, Modifier.size(28.dp))
            due.isEmpty() -> Icon(Icons.Default.Check, null, Modifier.size(28.dp))
            else -> Row(horizontalArrangement = Arrangement.spacedBy((-10).dp)) {
                due.take(3).mapNotNull { state.people[it.personId] }.forEach {
                    Avatar(it, 40.dp, Modifier.background(container, CircleShape).padding(2.dp))
                }
            }
        }
    }
}

private fun ago(last: Long?): String {
    val since = since(last ?: return "never logged", System.currentTimeMillis())
    return if (since == "yesterday") since else "$since ago"
}

/** Calendar dates waiting for a person, or that none are; a way to pick calendars while none are. */
@Composable
internal fun DatesTile(
    toMatch: List<DateSuggestion>,
    calendars: Boolean,
    modifier: Modifier,
    onMatchDates: () -> Unit,
    onCalendars: () -> Unit
) {
    val waiting = toMatch.isNotEmpty()
    Tile(
        if (waiting) "Dates to match" else "Calendar dates",
        when {
            waiting -> SuggestionKind.entries.mapNotNull { k ->
                toMatch.count { it.kind == k }.takeIf { it > 0 }?.let { "$it ${k.name.lowercase()}" }
            }.joinToString(", ")
            calendars -> "All matched"
            else -> "Connect a calendar"
        },
        MaterialTheme.colorScheme.tertiaryContainer,
        MaterialTheme.colorScheme.onTertiaryContainer,
        modifier,
        if (waiting || calendars) onMatchDates else onCalendars
    ) {
        Icon(CalendarIcon, null, Modifier.size(28.dp))
        Spacer(Modifier.weight(1f))
        if (waiting) {
            CountBadge(toMatch.size)
        } else if (calendars) {
            Icon(Icons.Default.Check, null)
        }
    }
}

/** A raised button as tall as its row: [top] draws its icon or faces beside an arrow, with the words at the bottom. */
@Composable
private fun Tile(
    title: String,
    detail: String,
    container: Color,
    content: Color,
    modifier: Modifier,
    onClick: () -> Unit,
    top: @Composable RowScope.() -> Unit
) = Surface(
    onClick,
    modifier.fillMaxHeight(),
    shape = TileShape,
    color = container,
    contentColor = content,
    border = LocalContrast.current.cardBorder?.let { BorderStroke(it.width, content.copy(alpha = 0.16f)) },
    shadowElevation = 3.dp
) {
    Column(Modifier.heightIn(min = 104.dp).padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.SpaceBetween) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 44.dp).padding(bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, content = top)
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, Modifier.offset(x = 6.dp))
        }
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(detail, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
internal fun ActionTile(icon: ImageVector, label: String, modifier: Modifier, onClick: () -> Unit) = Surface(
    onClick,
    modifier.fillMaxHeight(),
    shape = TileShape,
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    border = LocalContrast.current.cardBorder
) {
    Row(
        Modifier.heightIn(min = 56.dp).padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(icon, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
        Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
    }
}
