package io.github.advaithsrinivas05.banyan.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.advaithsrinivas05.banyan.data.db.PersonTag
import io.github.advaithsrinivas05.banyan.data.db.Tag
import io.github.advaithsrinivas05.banyan.data.repo.KeepInTouch
import io.github.advaithsrinivas05.banyan.ui.common.peopleCount
import io.github.advaithsrinivas05.banyan.ui.groups.CardDivider
import io.github.advaithsrinivas05.banyan.ui.groups.CardRow
import io.github.advaithsrinivas05.banyan.ui.groups.SheetCard
import io.github.advaithsrinivas05.banyan.ui.groups.Value
import io.github.advaithsrinivas05.banyan.ui.groups.keepLabel
import io.github.advaithsrinivas05.banyan.ui.touch.IntervalSheet
import io.github.advaithsrinivas05.banyan.ui.touch.Often

/** A group, how many [people] are in it or its sub-groups, and how often to keep in touch with them, null when off. */
data class KeepGroup(val tag: Tag, val people: Int, val days: Int?)

/** Every group by name, leaving sub-groups to their group's page. */
fun keepGroups(k: KeepInTouch, links: List<PersonTag>): List<KeepGroup> {
    val members = links.filter { it.personId in k.people }
        .groupBy({ k.tags[it.tagId]?.parentTagId ?: it.tagId }, { it.personId })
    return k.tags.values.filter { it.parentTagId == null }.sortedBy { it.name.lowercase() }.map {
        KeepGroup(it, members[it.id].orEmpty().distinct().size, k.tagRules[it.id]?.intervalDays)
    }
}

/** Sets how often to keep in touch with each group without leaving Home. [onSet] gets null days to turn one off. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KeepInTouchSheet(groups: List<KeepGroup>, onSet: (tagId: String, days: Int?) -> Unit, onDismiss: () -> Unit) {
    var picked by remember { mutableStateOf<KeepGroup?>(null) }
    ModalBottomSheet(
        onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(Modifier.navigationBarsPadding().verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
            Text("Keep in touch", Modifier.padding(horizontal = 24.dp), style = MaterialTheme.typography.titleLarge)
            Text(
                "Choose how often to catch up with each group. Banyan tells you when someone is due a call.",
                Modifier.padding(start = 24.dp, end = 24.dp, top = 4.dp, bottom = 16.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            SheetCard(null) {
                groups.forEachIndexed { i, g ->
                    if (i > 0) CardDivider()
                    CardRow(
                        { Box(Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(Color(g.tag.color))) },
                        g.tag.name,
                        Modifier.clickable { picked = g },
                        sub = peopleCount(g.people)
                    ) { Value(keepLabel(g.days)) }
                }
            }
        }
    }
    picked?.let { g ->
        IntervalSheet(
            "Keep in touch with ${g.tag.name}",
            g.days?.let { Often.Every(it) } ?: Often.Off,
            followLabel = null,
            offLabel = "Off",
            onPick = { onSet(g.tag.id, (it as? Often.Every)?.days) },
            onDismiss = { picked = null }
        )
    }
}
