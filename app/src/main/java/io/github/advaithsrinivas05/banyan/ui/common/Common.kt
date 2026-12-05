package io.github.advaithsrinivas05.banyan.ui.common

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import io.github.advaithsrinivas05.banyan.R
import io.github.advaithsrinivas05.banyan.data.db.Person
import java.io.File

/** First and last name, falling back to the nickname. */
val Person.displayName: String
    get() = listOfNotNull(firstName, lastName).joinToString(" ").trim().ifBlank { nicknames.orEmpty().trim() }

val Person.initials: String
    get() =
        displayName
            .split(' ')
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercase() }

/** The brand espresso stays fixed in both themes so the logo always matches the launcher icon. */
val Espresso = Color(0xFF3E2A1C)

@Composable
fun BanyanLogo(size: Dp) {
    Box(
        Modifier.size(size).clip(RoundedCornerShape(size / 4)).background(Espresso),
        contentAlignment = Alignment.Center
    ) {
        // The adaptive-icon foreground has a 108dp canvas around a 72dp visible area.
        Image(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.requiredSize(size * 1.5f))
    }
}

/** The person's photo, or their initials on [color]. */
@Composable
fun Avatar(person: Person, size: Dp, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.secondary) {
    val shape = Modifier.size(size).clip(CircleShape)
    if (person.photoPath != null) {
        AsyncImage(File(person.photoPath), null, modifier.then(shape), contentScale = ContentScale.Crop)
    } else {
        Box(modifier.then(shape).background(color), contentAlignment = Alignment.Center) {
            Text(
                person.initials,
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                fontSize = (size.value * 0.38f).sp
            )
        }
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
