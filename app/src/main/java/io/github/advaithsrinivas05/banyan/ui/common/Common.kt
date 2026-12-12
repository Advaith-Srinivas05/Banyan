package io.github.advaithsrinivas05.banyan.ui.common

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import io.github.advaithsrinivas05.banyan.R
import io.github.advaithsrinivas05.banyan.data.db.ImportantDate
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.system.ContactRow
import io.github.advaithsrinivas05.banyan.domain.DateType
import io.github.advaithsrinivas05.banyan.domain.Sex
import io.github.advaithsrinivas05.banyan.domain.YearlyDate
import io.github.advaithsrinivas05.banyan.domain.reminderOffsets
import io.github.advaithsrinivas05.banyan.ui.theme.LocalBrand
import io.github.advaithsrinivas05.banyan.ui.theme.LocalContrast
import java.io.File

/** First and last name, falling back to the nickname. */
val Person.displayName: String
    get() = listOfNotNull(firstName, lastName).joinToString(" ").trim().ifBlank { nicknames.orEmpty().trim() }

val Person.initials: String
    get() = initialsOf(displayName)

fun initialsOf(name: String) = name.split(' ').filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }

/** Marks someone who has passed away: "1938 to 2016" when both years are known, else "Passed away". Null for the living. */
fun lifeSpan(person: Person, dates: List<ImportantDate>): String? {
    if (!person.isDeceased) return null
    val born = dates.firstOrNull { it.type == DateType.BIRTHDAY }?.year
    val died = dates.firstOrNull { it.type == DateType.DEATH }?.year
    return if (born != null && died != null) "$born to $died" else "Passed away"
}

/** Everyone's dates with the reminders that apply to each. Dates of people not in [people] are left out. */
fun yearlyDates(people: List<Person>, dates: List<ImportantDate>, defaults: Set<Int>, rememberDeceased: Boolean): List<YearlyDate> {
    val byId = people.associateBy { it.id }
    return dates.mapNotNull { d ->
        val p = byId[d.personId] ?: return@mapNotNull null
        YearlyDate(
            d.id, p.id, p.firstName ?: p.displayName, p.isDeceased, d.type, d.label, d.day, d.month, d.year,
            reminderOffsets(d.type, d.reminderEnabled, d.reminderOffsets, p.isDeceased, defaults, rememberDeceased)
        )
    }
}

/** The launcher icon's mark on a rounded [tile]; brand colours by default, swapped on a brand background. */
@Composable
fun BanyanLogo(size: Dp, tile: Color = LocalBrand.current.container, mark: Color = LocalBrand.current.content) {
    Box(
        Modifier.size(size).clip(RoundedCornerShape(size / 4)).background(tile),
        contentAlignment = Alignment.Center
    ) {
        // The adaptive-icon foreground has a 108dp canvas around a 72dp visible area.
        Image(
            painterResource(R.drawable.ic_launcher_foreground),
            null,
            Modifier.requiredSize(size * 1.5f),
            colorFilter = ColorFilter.tint(mark)
        )
    }
}

/** The person's photo, or their initials on [color]. */
@Composable
fun Avatar(person: Person, size: Dp, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.secondary) =
    // A contact not yet saved in Banyan carries the phone's photo as a content URI rather than a file.
    Face(person.photoPath?.let { if (it.startsWith("content:")) it else File(it) }, person.initials, size, modifier, color)

/** A phone contact's thumbnail, or its initials, in tertiary by default so it reads apart from Banyan people. */
@Composable
fun ContactAvatar(
    contact: ContactRow,
    size: Dp,
    color: Color = MaterialTheme.colorScheme.tertiary,
    content: Color = MaterialTheme.colorScheme.onTertiary
) = Face(contact.photo, initialsOf(contact.name), size, Modifier, color, content)

val StarIcon = strokeIcon("Star", "M12 3l2.8 5.7l6.2.9l-4.5 4.4l1.1 6.2L12 17.3l-5.6 2.9l1.1-6.2L3 9.6l6.2-.9z")

@Composable
private fun Face(photo: Any?, initials: String, size: Dp, modifier: Modifier, color: Color, content: Color = Color.White) {
    val shape = Modifier.size(size).clip(CircleShape)
    if (photo != null) {
        AsyncImage(photo, null, modifier.then(shape), contentScale = ContentScale.Crop)
    } else {
        Box(modifier.then(shape).background(color), contentAlignment = Alignment.Center) {
            Text(initials, color = content, fontWeight = FontWeight.SemiBold, fontSize = (size.value * 0.38f).sp)
        }
    }
}

/** A tab's own header: a large title in primary under the status bar, with any [actions] on the right. */
@Composable
fun TabTitle(title: String, actions: @Composable RowScope.() -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().heightIn(min = 64.dp).padding(start = 20.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            title,
            Modifier.weight(1f),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary
        )
        actions()
    }
}

@Composable
fun ComingLater(text: String) {
    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Text(
            text,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

internal fun strokeIcon(name: String, path: String) = ImageVector
    .Builder(name, 24.dp, 24.dp, 24f, 24f)
    .addPath(
        addPathNodes(path),
        stroke = SolidColor(Color.Black),
        strokeLineWidth = 2f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round
    ).build()

val FemaleIcon = strokeIcon("Female", "M17 9a5 5 0 1 1-10 0a5 5 0 1 1 10 0M12 14v7M9 18h6")
val MaleIcon = strokeIcon("Male", "M15 14a5 5 0 1 1-10 0a5 5 0 1 1 10 0M13.5 10.5L19 5M14 5h5v5")
val BellIcon = strokeIcon("Reminder", "M6 8a6 6 0 0 1 12 0c0 7 3 9 3 9H3s3-2 3-9M10.3 21a1.94 1.94 0 0 0 3.4 0")
val BellRingIcon = strokeIcon(
    "Custom reminder",
    "M6 8a6 6 0 0 1 12 0c0 7 3 9 3 9H3s3-2 3-9M10.3 21a1.94 1.94 0 0 0 3.4 0M22 8c0-2.3-.8-4.3-2-6M4 2C2.8 3.7 2 5.7 2 8"
)
val BellOffIcon = strokeIcon("No reminder", "M6 8a6 6 0 0 1 12 0c0 7 3 9 3 9H3s3-2 3-9M10.3 21a1.94 1.94 0 0 0 3.4 0M2 2l20 20")
private val SexUnsetIcon = strokeIcon("Sex", "M15.5 12a4.5 4.5 0 1 1-9 0a4.5 4.5 0 1 1 9 0M14.2 8.8L19 4M15 4h4v4M11 16.5V22M8.5 19.5h5")

/** One button that cycles blank → female → male → blank; the caption under it names the state. */
@Composable
fun SexPicker(sex: Sex?, onChange: (Sex?) -> Unit, modifier: Modifier = Modifier) {
    val (icon, label, next) =
        when (sex) {
            null -> Triple(SexUnsetIcon, "Sex", Sex.FEMALE)
            Sex.FEMALE -> Triple(FemaleIcon, "Female", Sex.MALE)
            Sex.MALE -> Triple(MaleIcon, "Male", null)
        }
    val c = LocalContrast.current
    val outline = MaterialTheme.colorScheme.outline
    Column(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClickLabel = "Change", role = Role.Button) { onChange(next) }
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Box(
            Modifier
                .size(44.dp)
                .clip(CircleShape)
                .then(
                    if (sex != null) {
                        Modifier.background(c.accentFill)
                    } else {
                        // Dashed until set, so it reads as something still to fill in.
                        Modifier.drawBehind {
                            val w = 1.5.dp.toPx()
                            drawCircle(
                                outline,
                                size.minDimension / 2 - w,
                                style = Stroke(w, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx())))
                            )
                        }
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, Modifier.size(22.dp), tint = if (sex != null) c.onAccentFill else MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Set by a tab that needs the whole screen, such as People in select mode, to hide the bottom bar. */
val LocalBarHidden = compositionLocalOf { mutableStateOf(false) }
