package io.github.advaithsrinivas05.banyan.ui.settings

import android.content.Intent
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import io.github.advaithsrinivas05.banyan.R
import io.github.advaithsrinivas05.banyan.ui.common.strokeIcon
import io.github.advaithsrinivas05.banyan.ui.person.open

private const val SOURCE = "github.com/Advaith-Srinivas05/Banyan"
private val CodeIcon = strokeIcon("Source code", "M8 7l-5 5l5 5M16 7l5 5l-5 5M14 4l-4 16")

/** Where the code is, and the licences of what Banyan is built with, which have to come with the app. */
@Composable
internal fun AboutPage() {
    val context = LocalContext.current
    SettingsGroup(null) {
        ClickRow("Source code", SOURCE, CodeIcon) { context.open(Intent(Intent.ACTION_VIEW, "https://$SOURCE".toUri())) }
    }
    SettingsHeading("Licences")
    // A paragraph each, so a long licence isn't one huge piece of text to draw or to hear.
    val licences = remember {
        context.resources.openRawResource(R.raw.licences).bufferedReader().use { it.readText() }.trim().split(Regex("\\R\\s*\\R"))
    }
    licences.forEach {
        Text(
            it.trim().replace(Regex("\\s+"), " "),
            Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
