package io.github.advaithsrinivas05.banyan.ui.start

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.domain.DAY_MS
import io.github.advaithsrinivas05.banyan.domain.DateType
import io.github.advaithsrinivas05.banyan.domain.Due
import io.github.advaithsrinivas05.banyan.domain.Interval
import io.github.advaithsrinivas05.banyan.domain.Upcoming
import io.github.advaithsrinivas05.banyan.ui.home.HomeContent
import io.github.advaithsrinivas05.banyan.ui.home.HomeState
import io.github.advaithsrinivas05.banyan.ui.nav.BottomBar
import java.time.LocalDate

/** The size, in dp, screens are laid out at before being shrunk to a preview. */
internal const val SCREEN_W = 384f
internal const val SCREEN_H = 780f

// Relation words rather than names, so nobody mistakes the preview for people already in the app.
internal val Mum = Person(id = "mum", firstName = "Mum")
internal val Dad = Person(id = "dad", firstName = "Dad")
internal val Grandma = Person(id = "grandma", firstName = "Grandma")
internal val Grandpa = Person(id = "grandpa", firstName = "Grandpa")
internal val Sister = Person(id = "sister", firstName = "Sister")
private val Uncle = Person(id = "uncle", firstName = "Uncle")

/**
 * Shows [content] as a whole phone screen shrunk to this box's width. It is a picture: text ignores the phone's text
 * size, and screen readers skip it.
 */
@Composable
internal fun MiniScreen(modifier: Modifier, content: @Composable () -> Unit) = BoxWithConstraints(modifier.clearAndSetSemantics {}) {
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density * (maxWidth / SCREEN_W.dp), fontScale = 1f)) {
        Surface(
            Modifier.fillMaxSize().consumeWindowInsets(WindowInsets.safeDrawing),
            color = MaterialTheme.colorScheme.background,
            content = content
        )
    }
}

/** Home as it looks with a few people in it, greeting [name]. */
@Composable
internal fun SampleHome(name: String?) {
    val today = remember { LocalDate.now() }
    val state = remember(name) { sampleHome(name, today) }
    Column {
        Box(Modifier.weight(1f)) { HomeContent(state, onOpenPerson = {}, today = today, calendars = true, still = true) }
        BottomBar(0, { 0f }) {}
    }
}

private fun sampleHome(name: String?, today: LocalDate): HomeState {
    val now = System.currentTimeMillis()
    val month = Interval(30, 0, null)
    return HomeState(
        coming = listOf(Mum to 3L, Dad to 17L, Grandma to 35L, Sister to 53L, Uncle to 73L).map { (p, days) ->
            Upcoming(
                p.id,
                today.plusDays(days),
                "${p.firstName}'s birthday",
                "Birthday",
                DateType.BIRTHDAY,
                listOf(p.id),
                remembering = false,
                offsets = emptySet()
            )
        },
        anyDates = true,
        firstName = name,
        people = listOf(Mum, Dad, Grandma, Sister, Uncle).associateBy { it.id },
        keepsInTouch = true,
        due = listOf(Grandma, Uncle).map { Due(it.id, month, now - 35 * DAY_MS, now, snoozed = false) }
    )
}
