package io.github.advaithsrinivas05.banyan.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.advaithsrinivas05.banyan.ui.theme.LocalContrast

/** A tile on the help page, which opens its [scenes]. The tile shows [cover] standing still. */
enum class HelpTopic(val title: String, internal val scenes: List<HelpScene>, internal val cover: HelpScene = scenes.last()) {
    TREE("Tree", listOf(HelpScene.LINK, HelpScene.ZOOM, HelpScene.TAP), HelpScene.ZOOM),
    GROUPS("Groups", listOf(HelpScene.GROUPS)),
    PEOPLE("People", listOf(HelpScene.PEOPLE)),
    DATES("Dates", listOf(HelpScene.ADD_DATE, HelpScene.DATES)),
    KEEP_IN_TOUCH("Keep in touch", listOf(HelpScene.OFTEN, HelpScene.LOG)),
    WIDGETS("Widgets", listOf(HelpScene.WIDGETS)),
    NEW_PHONE("A new phone", listOf(HelpScene.PHONE))
}

/** A tile per topic: the first across the page, the rest in twos. Then a row to see the pages' tutorials again. */
@Composable
internal fun HelpPage(onTutorials: () -> Unit, onOpen: (HelpTopic) -> Unit) = Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    (listOf(HelpTopic.entries.take(1)) + HelpTopic.entries.drop(1).chunked(2)).forEach { row ->
        Row(Modifier.height(IntrinsicSize.Max), Arrangement.spacedBy(12.dp)) {
            row.forEach { t ->
                Card(
                    { onOpen(t) },
                    Modifier.weight(1f).fillMaxHeight(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = LocalContrast.current.cardBorder
                ) {
                    HelpPicture(t.cover)
                    Text(
                        t.title,
                        Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
    SettingsGroup(null) { ClickRow("Show tutorials again", "Each page's, the next time you open it", SyncIcon, onClick = onTutorials) }
}

/** A topic's moving pictures, each over what it shows. */
@Composable
fun HelpTopicScreen(topic: HelpTopic, onBack: () -> Unit) = SettingsFrame(topic.title, onBack) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        topic.scenes.forEach {
            SettingsGroup(null) {
                MovingHelpPicture(it)
                Text(it.caption, Modifier.fillMaxWidth().padding(16.dp), style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}
