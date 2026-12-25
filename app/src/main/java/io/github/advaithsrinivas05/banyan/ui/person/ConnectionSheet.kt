package io.github.advaithsrinivas05.banyan.ui.person

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.system.ContactRow
import io.github.advaithsrinivas05.banyan.domain.FamilyLink
import io.github.advaithsrinivas05.banyan.domain.Link
import io.github.advaithsrinivas05.banyan.domain.NEW_PERSON
import io.github.advaithsrinivas05.banyan.domain.RelationChoice
import io.github.advaithsrinivas05.banyan.domain.RelationStatus
import io.github.advaithsrinivas05.banyan.domain.RelationType.ADOPTED_CHILD
import io.github.advaithsrinivas05.banyan.domain.RelationType.ADOPTIVE_PARENT
import io.github.advaithsrinivas05.banyan.domain.RelationType.CHILD
import io.github.advaithsrinivas05.banyan.domain.RelationType.CHILD_IN_LAW
import io.github.advaithsrinivas05.banyan.domain.RelationType.HALF_SIBLING
import io.github.advaithsrinivas05.banyan.domain.RelationType.KNOWS
import io.github.advaithsrinivas05.banyan.domain.RelationType.PARENT
import io.github.advaithsrinivas05.banyan.domain.RelationType.PARENT_IN_LAW
import io.github.advaithsrinivas05.banyan.domain.RelationType.SIBLING
import io.github.advaithsrinivas05.banyan.domain.RelationType.SIBLING_IN_LAW
import io.github.advaithsrinivas05.banyan.domain.RelationType.SPOUSE
import io.github.advaithsrinivas05.banyan.domain.RelationType.STEP_CHILD
import io.github.advaithsrinivas05.banyan.domain.RelationType.STEP_PARENT
import io.github.advaithsrinivas05.banyan.domain.RelationType.STEP_SIBLING
import io.github.advaithsrinivas05.banyan.domain.Sex
import io.github.advaithsrinivas05.banyan.domain.followOnLinks
import io.github.advaithsrinivas05.banyan.ui.common.Avatar
import io.github.advaithsrinivas05.banyan.ui.common.displayName
import io.github.advaithsrinivas05.banyan.ui.people.Entry
import io.github.advaithsrinivas05.banyan.ui.people.PeoplePick
import io.github.advaithsrinivas05.banyan.ui.people.PeoplePicker
import io.github.advaithsrinivas05.banyan.ui.theme.accentButtonColors
import kotlinx.coroutines.launch

/** One word to pick: a relation, and the sex it implies (null for neutral words). */
data class RelationWord(val choice: RelationChoice, val sex: Sex?) {
    val label get() = roleLabel(choice.type, choice.status, sex)
}

private val common = listOf(PARENT, SIBLING, SPOUSE, CHILD)
private val rarer = listOf(STEP_PARENT, STEP_CHILD, ADOPTIVE_PARENT, ADOPTED_CHILD, HALF_SIBLING, STEP_SIBLING)
    .plus(listOf(PARENT_IN_LAW, CHILD_IN_LAW, SIBLING_IN_LAW))
    .map { RelationChoice(it) } + RelationChoice(SPOUSE, RelationStatus.DIVORCED)

private fun sexes(known: Sex?) = known?.let(::listOf) ?: listOf(Sex.MALE, Sex.FEMALE)

/** The tiles: the four common relations in [known]'s words, or in both when the sex isn't known. */
fun commonWords(known: Sex?) = common.flatMap { t -> sexes(known).map { RelationWord(RelationChoice(t), it) } }

/** Behind "More": the rarer relations the same way, ex-partner, knows, and neutral words when the sex isn't known. */
fun moreWords(known: Sex?) = rarer.flatMap { c -> sexes(known).map { RelationWord(c, it) } } +
    listOf(RelationWord(RelationChoice(SPOUSE, RelationStatus.EX), null), RelationWord(RelationChoice(KNOWS), null)) +
    if (known == null) common.map { RelationWord(RelationChoice(it), null) } else emptyList()

/**
 * Picks someone from the People list (or "New person", passed to [onSave] as null), then how they relate to [profile]
 * in [ConnectionSheet]. A phone contact picked is passed to [onSave] with a null person, to be added on save. Closing
 * the sheet goes back to the list; saving closes both.
 */
@Composable
fun AddConnection(
    profile: Person,
    people: List<Person>,
    links: List<FamilyLink>,
    onSave: suspend (Person?, RelationChoice, Sex?, List<Link>, ContactRow?) -> String?,
    onDismiss: () -> Unit
) {
    // The person or contact picked, or NEW for a new person; null while still picking.
    var picked by remember { mutableStateOf<Any?>(null) }
    var saved by remember { mutableStateOf(false) }
    PeoplePicker(
        PeoplePick.One("Add to ${profile.displayName.substringBefore(' ')}", profile.id),
        "connect",
        onPick = { e -> picked = (e as? Entry.Banyan)?.row?.person ?: (e as Entry.Phone).contact },
        onDismiss = onDismiss,
        onAdd = { picked = NEW }
    )
    picked?.let { p ->
        key(p) {
            ConnectionSheet(
                profile,
                people,
                links,
                editing = null,
                onSave = { other, choice, sex, also, contact -> onSave(other, choice, sex, also, contact).also { saved = it == null } },
                onDismiss = { if (saved) onDismiss() else picked = null },
                start = p as? Person,
                contact = p as? ContactRow
            )
        }
    }
}

private val NEW = Any()

/**
 * How [start] (or [contact], or a new person when both are null) relates to [profile], as one word, which also gives
 * their sex unless it's a neutral word, plus any follow-on links worked out from [links] that are still ticked. When
 * [editing] is set, the person is fixed and only the relation changes. [onSave] returns an error to show, or null to close.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ConnectionSheet(
    profile: Person,
    people: List<Person>,
    links: List<FamilyLink>,
    editing: Connection?,
    onSave: suspend (Person?, RelationChoice, Sex?, List<Link>, ContactRow?) -> String?,
    onDismiss: () -> Unit,
    start: Person? = null,
    contact: ContactRow? = null
) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val other = editing?.other ?: start
    var word by remember { mutableStateOf(editing?.let { RelationWord(it.choice, it.other.sex) }) }
    var more by remember { mutableStateOf(word != null && word !in commonWords(editing?.other?.sex)) }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    // Follow-on links whose tick the user flipped from its default.
    var flipped by remember { mutableStateOf(setOf<Link>()) }
    val first = profile.displayName.substringBefore(' ')
    val byId = remember(people) { people.associateBy { it.id } }

    ModalBottomSheet(onDismiss, sheetState = sheet) {
        Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val known = other?.sex
            val pick = word
            // Only when adding a current relation; changing an existing one never adds others.
            val suggestions =
                if (editing != null || pick == null || pick.choice.status != null) {
                    emptyList()
                } else {
                    followOnLinks(other?.id ?: NEW_PERSON, profile.id, pick.choice.type, links)
                }
            val scroll = rememberScrollState()
            // The suggestions sit below the tiles, so bring them into view when they appear.
            LaunchedEffect(suggestions) { if (suggestions.isNotEmpty()) scroll.animateScrollTo(scroll.maxValue) }
            Sentence(other, contact?.name, first, pick?.label)
            Column(
                Modifier.weight(1f, fill = false).verticalScroll(scroll),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val choose = { w: RelationWord ->
                    word = w
                    error = null
                }
                commonWords(known).chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { w -> WordTile(w.label, w == pick, { choose(w) }, Modifier.weight(1f).height(52.dp)) }
                    }
                }
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { more = !more }.padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "More: step, half, adopted, in-law, ex, knows",
                        Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Icon(
                        if (more) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (more) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        moreWords(known).forEach { w -> WordTile(w.label, w == pick, { choose(w) }, Modifier.height(40.dp)) }
                    }
                }
                if (suggestions.isNotEmpty()) {
                    Text("Also", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.secondaryContainer).padding(vertical = 4.dp)
                    ) {
                        suggestions.forEach { sug ->
                            val ticked = sug.on != (sug.link in flipped)
                            Row(
                                Modifier.fillMaxWidth()
                                    .toggleable(ticked, role = Role.Checkbox) { flipped = flipped.symmetricToggle(sug.link) }
                                    .padding(horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(ticked, null)
                                Text(
                                    describe(sug.link, byId, pick?.sex ?: known),
                                    Modifier.padding(start = 4.dp, end = 12.dp),
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                }
            }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Button(
                {
                    saving = true
                    scope.launch {
                        val also = suggestions.filter { it.on != (it.link in flipped) }.map { it.link }
                        error = onSave(other, pick!!.choice, pick.sex, also, contact)
                        if (error == null) sheet.hide().also { onDismiss() } else saving = false
                    }
                },
                Modifier.fillMaxWidth().height(48.dp),
                enabled = pick != null && !saving,
                colors = accentButtonColors()
            ) { Text(if (other == null && contact == null) "Next" else "Save") }
        }
    }
}

/** "Ravi is Amma's brother", with the role word picked so far (or "…") underlined. */
@Composable
private fun Sentence(other: Person?, contactName: String?, to: String, role: String?) {
    val name = other?.displayName?.substringBefore(' ') ?: contactName?.substringBefore(' ') ?: "The new person"
    val positive = MaterialTheme.colorScheme.tertiary
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        other?.let { Avatar(it, 40.dp) }
        Text(
            buildAnnotatedString {
                append("$name is $to's ")
                withStyle(SpanStyle(color = positive, textDecoration = TextDecoration.Underline)) {
                    append(role?.lowercase() ?: "\u2026")
                }
            },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun WordTile(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val c = MaterialTheme.colorScheme
    Surface(
        onClick,
        modifier.semantics { this.selected = selected },
        shape = RoundedCornerShape(12.dp),
        color = if (selected) c.primaryContainer else c.surfaceContainerLow,
        contentColor = if (selected) c.onPrimaryContainer else c.onSurface,
        border = if (selected) BorderStroke(1.5.dp, c.primary) else BorderStroke(1.dp, c.outlineVariant)
    ) {
        Box(Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
            Text(label, style = MaterialTheme.typography.bodyLarge, fontWeight = if (selected) FontWeight.SemiBold else null)
        }
    }
}

private fun Set<Link>.symmetricToggle(l: Link) = if (l in this) this - l else this + l

/** "Lakshmi is Meera's mother", naming the person being added "the new person". */
private fun describe(link: Link, byId: Map<String, Person>, newSex: Sex?): String {
    fun name(id: String) = if (id == NEW_PERSON) "the new person" else byId[id]?.displayName?.substringBefore(' ').orEmpty()
    val sex = if (link.from == NEW_PERSON) newSex else byId[link.from]?.sex
    val role = roleLabel(link.type, null, sex).lowercase()
    return "${name(link.from).replaceFirstChar { it.uppercase() }} is ${name(link.to)}'s $role"
}
