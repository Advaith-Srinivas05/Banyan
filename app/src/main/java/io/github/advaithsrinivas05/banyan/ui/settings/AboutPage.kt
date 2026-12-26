package io.github.advaithsrinivas05.banyan.ui.settings

import android.content.Intent
import androidx.annotation.RawRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import io.github.advaithsrinivas05.banyan.R
import io.github.advaithsrinivas05.banyan.ui.common.strokeIcon
import io.github.advaithsrinivas05.banyan.ui.person.open

private const val SOURCE = "github.com/Advaith-Srinivas05/Banyan"
private const val REPO = "Advaith-Srinivas05/Banyan"
private val CodeIcon = strokeIcon("Source code", "M8 7l-5 5l5 5M16 7l5 5l-5 5M14 4l-4 16")
private val LicenceIcon = strokeIcon("Licence", "M7 3h7l5 5v11a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2zM14 3v5h5M9 13h6M9 17h6")

/** A licence some of Banyan comes under; [usedBy] fits the row, [intro] says it in full on the licence's page. */
enum class Licence(val title: String, val usedBy: String, val intro: String, @RawRes val text: Int) {
    MIT("MIT License", "Banyan itself", "Banyan is open source under the MIT License.", R.raw.licence_mit),
    BSD(
        "BSD licence",
        "SQLCipher",
        "SQLCipher, which encrypts the database, is used under this licence. SQLite and LibTomCrypt, which it contains, are in the public domain.",
        R.raw.licence_bsd
    ),
    APACHE(
        "Apache License 2.0",
        "AndroidX, Room and 10 more",
        "AndroidX, Jetpack Compose, Glance, Room, Kotlin, the kotlinx libraries, Dagger, Hilt, Coil, Okio, Accompanist and Guava are used under this licence.",
        R.raw.licence_apache
    )
}

/** Where the code is, and a row per licence that opens its text with [onLicence]. */
@Composable
internal fun AboutPage(onLicence: (Licence) -> Unit) {
    val context = LocalContext.current
    SettingsGroup(null) {
        ClickRow("Source code on GitHub", REPO, CodeIcon) { context.open(Intent(Intent.ACTION_VIEW, "https://$SOURCE".toUri())) }
        ClickRow("Privacy policy", "What Banyan uses and where it stays", ShieldIcon) {
            context.open(Intent(Intent.ACTION_VIEW, "https://$SOURCE/blob/release/PRIVACY.md".toUri()))
        }
    }
    SettingsGroup("Licences") {
        Licence.entries.forEach { l ->
            ClickRow(l.title, l.usedBy, LicenceIcon, trailing = {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }) { onLicence(l) }
        }
    }
}

/** A piece of a licence's text, so it can be laid out rather than shown as one block. */
sealed interface LicencePart {
    data class Heading(val text: String, val centred: Boolean = false) : LicencePart

    /** A numbered section: "2. Grant of Copyright License." in bold, then the rest. */
    data class Section(val title: String, val body: String) : LicencePart

    data class Paragraph(val text: String, val indent: Boolean = false) : LicencePart

    data class Bullet(val text: String) : LicencePart
}

private val SECTION = Regex("""^(\d+\.\s+[^.]*\.)\s*(.*)$""")

/** Splits a plain-text licence into headings, numbered sections, paragraphs and bullets, joining its wrapped lines. */
internal fun licenceParts(text: String): List<LicencePart> = text.trim('\n', '\r').split(Regex("""\n\s*\n""")).flatMap { block ->
    val lines = block.lines().filter { it.isNotBlank() }
    val indent = lines.minOf { it.length - it.trimStart().length }
    // A list's items start with "* " and run on over the lines under them.
    val groups = mutableListOf<MutableList<String>>()
    lines.forEach { l -> if (groups.isEmpty() || l.trimStart().startsWith("* ")) groups += mutableListOf(l) else groups.last() += l }
    groups.map { g ->
        val joined = g.joinToString(" ") { it.trim() }
        val letters = joined.filter { it.isLetter() }
        when {
            joined.startsWith("* ") -> LicencePart.Bullet(joined.removePrefix("* "))
            indent >= 10 -> LicencePart.Heading(g.joinToString("\n") { it.trim() }, centred = true)
            SECTION.matches(joined) -> SECTION.find(joined)!!.destructured.let { (t, b) -> LicencePart.Section(t, b) }
            letters.isNotEmpty() && letters.none { it.isLowerCase() } && joined.length <= 80 -> LicencePart.Heading(joined)
            g.size == 1 &&
                joined.length <= 40 &&
                !joined.endsWith(
                    "."
                ) &&
                !joined.endsWith(":") &&
                !joined.startsWith("Copyright") -> LicencePart.Heading(joined)
            else -> LicencePart.Paragraph(joined, indent = joined.startsWith("("))
        }
    }
}

/** A licence's full text under what it covers, on a card that fits the page and scrolls inside. */
@Composable
fun LicenceScreen(licence: Licence, onBack: () -> Unit) {
    val context = LocalContext.current
    val parts = remember(licence) { licenceParts(context.resources.openRawResource(licence.text).bufferedReader().use { it.readText() }) }
    val scroll = rememberScrollState()
    val card = MaterialTheme.colorScheme.surfaceContainerLow
    SettingsFrame(licence.title, onBack, scrolls = false) {
        Text(
            licence.intro,
            Modifier.padding(start = 4.dp, end = 4.dp, bottom = 12.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        SettingsGroup(null, modifier = Modifier.weight(1f, fill = false)) {
            // The last lines fade while there's more under them.
            val fade = Modifier.drawWithContent {
                drawContent()
                if (scroll.canScrollForward) {
                    drawRect(
                        Brush.verticalGradient(listOf(card.copy(alpha = 0f), card), size.height - 44.dp.toPx())
                    )
                }
            }
            Column(fade.verticalScroll(scroll).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val body = MaterialTheme.typography.bodyMedium
                parts.forEach { p ->
                    when (p) {
                        is LicencePart.Heading -> Text(
                            p.text,
                            if (p.centred) Modifier.fillMaxWidth() else Modifier,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = if (p.centred) TextAlign.Center else null
                        )
                        is LicencePart.Section -> Text(
                            buildAnnotatedString {
                                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(p.title) }
                                if (p.body.isNotEmpty()) append(" ${p.body}")
                            },
                            style = body
                        )
                        is LicencePart.Paragraph -> Text(p.text, if (p.indent) Modifier.padding(start = 16.dp) else Modifier, style = body)
                        is LicencePart.Bullet -> Row(Modifier.padding(start = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("•", style = body)
                            Text(p.text, style = body)
                        }
                    }
                }
            }
        }
    }
}
