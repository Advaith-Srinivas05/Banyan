package io.github.advaithsrinivas05.banyan.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.domain.Upcoming
import io.github.advaithsrinivas05.banyan.domain.WEEKS
import io.github.advaithsrinivas05.banyan.domain.monthWeeks
import io.github.advaithsrinivas05.banyan.ui.common.Avatar
import io.github.advaithsrinivas05.banyan.ui.common.Leaves
import io.github.advaithsrinivas05.banyan.ui.common.strokeIcon
import io.github.advaithsrinivas05.banyan.ui.theme.LocalBrand
import io.github.advaithsrinivas05.banyan.ui.theme.LocalContrast
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.time.temporal.WeekFields
import kotlinx.coroutines.launch

private val FIRST = YearMonth.of(1900, 1)
private const val MONTHS = 300 * 12
private val WEEK = 48.dp

/** The page [month] is on, for scrolling to. */
internal suspend fun PagerState.showMonth(month: YearMonth) = scrollToPage(pageOf(month))

/** A page per month, counted from [FIRST], so a saved page still means the same month later. */
@Composable
internal fun rememberMonths(start: YearMonth): PagerState = rememberPagerState(pageOf(start)) { MONTHS }

internal val PagerState.month: YearMonth get() = FIRST.plusMonths(currentPage.toLong())

private fun pageOf(month: YearMonth) = ChronoUnit.MONTHS.between(FIRST, month).coerceIn(0, MONTHS - 1L).toInt()

/** How far the card of days hangs over the banner's edge. */
private val OVERLAP = 44.dp

/**
 * One month at a time, always six weeks tall, changed by swiping or with the arrows: its name on the banner, which starts [above] higher, and
 * its days on a card over the edge. Days in [datesOf] a month show whose they are, and a tap on one calls [onDay].
 * [day] is the selected one.
 */
@Composable
internal fun MonthCalendar(
    months: PagerState,
    today: LocalDate,
    people: Map<String, Person>,
    datesOf: (YearMonth) -> List<Upcoming>,
    day: LocalDate?,
    above: Dp,
    onDay: (LocalDate) -> Unit
) = Column {
    val brand = LocalBrand.current
    Box(Modifier.fillMaxWidth().background(brand.container)) {
        Leaves(brand, Modifier.matchParentSize().alpha(0.35f), above)
        MonthHeader(months, today, Modifier.padding(start = 20.dp, end = 12.dp, top = 2.dp, bottom = OVERLAP + 12.dp))
    }
    Card(
        Modifier.pullUp(OVERLAP).padding(horizontal = 12.dp).fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        border = LocalContrast.current.cardBorder
    ) { Days(months, today, people, datesOf, day, onDay) }
}

@Composable
private fun MonthHeader(months: PagerState, today: LocalDate, modifier: Modifier) {
    val brand = LocalBrand.current
    val scope = rememberCoroutineScope()
    val month = months.month
    fun go(page: Int) {
        scope.launch { months.animateScrollToPage(page) }
    }
    Row(modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        val locale = LocalConfiguration.current.locales[0]
        val name = month.format(DateTimeFormatter.ofPattern("LLLL yyyy", locale))
        val year = month.format(DateTimeFormatter.ofPattern("yyyy", locale))
        Text(
            buildAnnotatedString {
                append(name)
                val at = name.indexOf(year)
                if (at >= 0) addStyle(SpanStyle(brand.muted, fontWeight = FontWeight.Medium), at, at + year.length)
            },
            Modifier.weight(1f).semantics { heading() },
            // Smaller than the page's title.
            style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp, lineHeight = 24.sp),
            fontWeight = FontWeight.SemiBold,
            color = brand.content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        val colors = IconButtonDefaults.filledIconButtonColors(brand.sunken, brand.content, brand.sunken, brand.muted)
        if (month != YearMonth.from(today)) {
            FilledIconButton({ go(pageOf(YearMonth.from(today))) }, colors = colors) { TodayIcon(today) }
        }
        // From where the pager is heading, so quick taps each count.
        FilledIconButton({ go(months.targetPage - 1) }, enabled = months.currentPage > 0, colors = colors) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Previous month")
        }
        FilledIconButton({ go(months.targetPage + 1) }, enabled = months.currentPage < MONTHS - 1, colors = colors) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Next month")
        }
    }
}

/** A calendar page with [today]'s number on it. */
@Composable
private fun TodayIcon(today: LocalDate) = Box(contentAlignment = Alignment.Center) {
    Icon(PageIcon, "Go to today", Modifier.size(26.dp))
    CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1f)) {
        Text(
            today.dayOfMonth.toString(),
            Modifier.padding(top = 6.dp).clearAndSetSemantics {},
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 12.sp),
            fontWeight = FontWeight.Bold
        )
    }
}

private val PageIcon =
    strokeIcon("Today", "M5 4h14a2 2 0 0 1 2 2v13a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2zM3 8h18M8 2v3M16 2v3")

@Composable
private fun Days(
    months: PagerState,
    today: LocalDate,
    people: Map<String, Person>,
    datesOf: (YearMonth) -> List<Upcoming>,
    day: LocalDate?,
    onDay: (LocalDate) -> Unit
) {
    val locale = LocalConfiguration.current.locales[0]
    val firstDay = remember(locale) { WeekFields.of(locale).firstDayOfWeek }
    Column(Modifier.padding(start = 6.dp, end = 6.dp, top = 10.dp, bottom = 6.dp)) {
        val scheme = MaterialTheme.colorScheme
        Row(
            Modifier.padding(bottom = 4.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(scheme.surfaceContainerHighest)
                .padding(vertical = 6.dp).clearAndSetSemantics {}
        ) {
            repeat(7) {
                val weekday = firstDay.plus(it.toLong())
                val on = weekday == today.dayOfWeek && months.month == YearMonth.from(today)
                Text(
                    weekday.getDisplayName(TextStyle.SHORT_STANDALONE, locale),
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (on) scheme.primary else scheme.onSurface,
                    textDecoration = if (on) TextDecoration.Underline else null,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = 12.sp)
                )
            }
        }
        HorizontalPager(months, Modifier.fillMaxWidth().height(WEEK * WEEKS), verticalAlignment = Alignment.Top) { page ->
            val shown = FIRST.plusMonths(page.toLong())
            val dates = remember(shown, datesOf) {
                listOf(shown.minusMonths(1), shown, shown.plusMonths(1)).flatMap(datesOf).groupBy { it.date }
            }
            Column {
                monthWeeks(shown, firstDay).forEach { week ->
                    Row(Modifier.fillMaxWidth().height(WEEK)) {
                        week.forEach { d ->
                            Box(Modifier.weight(1f).height(WEEK), Alignment.Center) {
                                val on = dates[d].orEmpty()
                                if (YearMonth.from(d) == shown) {
                                    Day(d, today, on, people, d == day) { onDay(d) }
                                } else {
                                    OtherDay(d, on.isNotEmpty())
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** A day of the month before or after, greyed, with a dot when [dated]. */
@Composable
private fun OtherDay(d: LocalDate, dated: Boolean) {
    val ink = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
    Box(Modifier.size(36.dp).clearAndSetSemantics {}, Alignment.Center) {
        Text(d.dayOfMonth.toString(), color = ink, style = MaterialTheme.typography.bodyMedium, maxLines = 1, softWrap = false)
        if (dated) Box(Modifier.align(Alignment.BottomCenter).size(5.dp).clip(CircleShape).background(ink))
    }
}

@Composable
private fun Day(d: LocalDate, today: LocalDate, dates: List<Upcoming>, people: Map<String, Person>, picked: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val name = d.format(DateTimeFormatter.ofPattern("d MMMM", LocalConfiguration.current.locales[0]))
    val label = if (d == today) "Today, $name" else name
    if (dates.isEmpty()) {
        val fill = LocalContrast.current
        Box(
            Modifier.size(36.dp).clip(CircleShape).background(if (d == today) fill.accentFill else Color.Transparent)
                .clearAndSetSemantics { contentDescription = label },
            Alignment.Center
        ) {
            Text(
                d.dayOfMonth.toString(),
                color = when {
                    d == today -> fill.onAccentFill
                    d < today -> scheme.onSurfaceVariant
                    else -> scheme.onSurface
                },
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (d == today) FontWeight.SemiBold else null,
                maxLines = 1,
                softWrap = false
            )
        }
        return
    }
    Box(
        Modifier.size(48.dp).clip(RoundedCornerShape(14.dp))
            .background(if (picked) LocalContrast.current.accentFill else Color.Transparent)
            .clickable(onClickLabel = "Select", onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = label + dates.joinToString("") { ", ${it.title}" }
                selected = picked
            },
        Alignment.Center
    ) {
        // The circles can't grow with the phone's text size, so the text in them doesn't either.
        CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1f)) {
            // Days gone by fade, and so does someone who has passed away when nobody else shares the day.
            val faded = !picked && (d < today || dates.all { it.remembering })
            Box(Modifier.alpha(if (faded) 0.6f else 1f)) {
                Faces(dates.flatMap { it.personIds }.distinct(), people)
            }
            DayBadge(d, d == today, picked, Modifier.align(Alignment.BottomEnd))
        }
    }
}

/** One face, or two overlapping; the second counts the rest when there are more. */
@Composable
private fun Faces(ids: List<String>, people: Map<String, Person>) {
    val faces = ids.mapNotNull { people[it] }
    if (faces.size == 1) return Avatar(faces.first(), 36.dp)
    val ring = Modifier.border(1.dp, MaterialTheme.colorScheme.surfaceContainerLow, CircleShape)
    Row(Modifier.padding(bottom = 8.dp), Arrangement.spacedBy((-4).dp)) {
        faces.firstOrNull()?.let { Avatar(it, 25.dp) }
        if (faces.size == 2) Avatar(faces[1], 25.dp, ring)
        if (faces.size > 2) {
            Box(
                ring.size(25.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHighest),
                Alignment.Center
            ) {
                Text(
                    "+${faces.size - 1}",
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

/** The day's number over its face, filled for today. On a [picked] day it stands out from the fill behind it. */
@Composable
private fun DayBadge(d: LocalDate, today: Boolean, picked: Boolean, modifier: Modifier) {
    val fill = LocalContrast.current
    val scheme = MaterialTheme.colorScheme
    val back = when {
        picked -> scheme.surfaceContainerLow
        today -> fill.accentFill
        else -> scheme.surfaceContainerHighest
    }
    Box(
        modifier.size(20.dp).clip(CircleShape).background(if (picked) fill.accentFill else scheme.surfaceContainerLow).padding(1.dp)
            .clip(CircleShape).background(back),
        Alignment.Center
    ) {
        Text(
            d.dayOfMonth.toString(),
            color = if (today && !picked) fill.onAccentFill else scheme.onSurface,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false
        )
    }
}
