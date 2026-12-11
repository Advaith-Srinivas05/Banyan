package io.github.advaithsrinivas05.banyan.ui.tree

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.advaithsrinivas05.banyan.data.db.DateType
import io.github.advaithsrinivas05.banyan.data.db.ImportantDate
import io.github.advaithsrinivas05.banyan.data.db.LayoutPosition
import io.github.advaithsrinivas05.banyan.data.db.LayoutPositionDao
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.db.Relationship
import io.github.advaithsrinivas05.banyan.data.db.TagDao
import io.github.advaithsrinivas05.banyan.data.db.asFamilyLink
import io.github.advaithsrinivas05.banyan.data.repo.PersonRepository
import io.github.advaithsrinivas05.banyan.data.repo.RelationshipRepository
import io.github.advaithsrinivas05.banyan.domain.FamilyLayout
import io.github.advaithsrinivas05.banyan.domain.Fold
import io.github.advaithsrinivas05.banyan.domain.FoldCutter
import io.github.advaithsrinivas05.banyan.domain.RelationType
import io.github.advaithsrinivas05.banyan.domain.descendantsOf
import io.github.advaithsrinivas05.banyan.domain.familyMembers
import io.github.advaithsrinivas05.banyan.domain.layoutFamily
import io.github.advaithsrinivas05.banyan.ui.common.lifeSpan
import io.github.advaithsrinivas05.banyan.ui.person.roleLabel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** A bubble: [color] is the person's first tag colour (ARGB), or null for the theme default. */
/** [lifeSpan] is "1938 to 2016" or "Passed away" for someone who has died, else null. */
data class TreeNode(val person: Person, val label: String, val color: Int?, val lifeSpan: String? = null)

enum class TreeMode { ME, OLDEST, DESCENDANTS }

/** What the tree shows: the whole family (camera on you or on the oldest row), or [focus] and their descendants. */
data class TreeView(val mode: TreeMode = TreeMode.ME, val focus: String? = null, val folds: Map<String, Fold> = emptyMap())

/**
 * [root] is who the layout starts from (you, or the person whose descendants are shown). [hidden] counts the people
 * each fold takes away; [canFold] lists the folds that would hide anyone. [positions] are dragged spots in layout
 * units (x in pitches, y in rows). [relation] is each person's link to you, when they have a direct one. [family] is
 * everyone in your whole tree; [withChildren] are those of them with children.
 */
data class TreeState(
    val nodes: Map<String, TreeNode>,
    val layout: FamilyLayout,
    val meId: String,
    val root: String,
    val view: TreeView,
    val hidden: Map<String, Int>,
    val canFold: Set<Pair<String, Fold>>,
    val positions: Map<String, Pair<Float, Float>>,
    val relation: Map<String, String>,
    val family: Set<String>,
    val withChildren: Set<String>
)

/** Nickname first (the first one when several are listed), else first name, else whatever name there is. */
fun treeLabel(p: Person): String = p.nicknames?.split(',')?.firstOrNull()?.trim()?.takeIf { it.isNotEmpty() }
    ?: p.firstName?.takeIf { it.isNotBlank() }
    ?: p.lastName.orEmpty()

private val parentTypes = setOf(RelationType.PARENT, RelationType.ADOPTIVE_PARENT, RelationType.STEP_PARENT)

/** "Me at centre" and "Oldest at top" share one layout, so they share dragged positions too. */
private fun TreeView.positionsKey() = if (mode == TreeMode.DESCENDANTS) "tree:descendants:$focus" else "tree"

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TreeViewModel
@Inject
constructor(
    private val people: PersonRepository,
    relationships: RelationshipRepository,
    tagDao: TagDao,
    private val positionDao: LayoutPositionDao
) : ViewModel() {
    private val view = MutableStateFlow(TreeView())

    // A view arrives together with its dragged positions, so the tree never draws it without them first.
    private val viewWithPositions = view.flatMapLatest { v ->
        positionDao.observe(v.positionsKey()).map { list -> v to list.associate { it.personId to (it.x to it.y) } }
    }

    private val data = combine(people.people(), relationships.all(), people.personTags(), tagDao.observeAll(), people.dates()) {
            all,
            links,
            personTags,
            tags,
            dates
        ->
        val colorOf = tags.associate { it.id to it.color }
        Data(all, links, personTags.groupBy({ it.personId }, { colorOf[it.tagId] }), dates.groupBy { it.personId })
    }

    private class Data(
        val all: List<Person>,
        val links: List<Relationship>,
        val tagColors: Map<String, List<Int?>>,
        val dates: Map<String, List<ImportantDate>>
    )

    /** Null while loading or before the user's own profile exists. */
    val state =
        combine(data, viewWithPositions) { d, (v, saved) ->
            val me = d.all.firstOrNull { it.isMe } ?: return@combine null
            val links = d.links.map { it.asFamilyLink() }
            val ids = d.all.map { it.id }.toSet()
            val family = familyMembers(me.id, ids, links)
            val focus = v.focus?.takeIf { v.mode == TreeMode.DESCENDANTS && it in family }
            val root = focus ?: me.id
            val pool = focus?.let { descendantsOf(it, links) } ?: ids
            val base = familyMembers(root, pool, links)
            val cutter = FoldCutter(links, root)
            val cuts = v.folds.filterKeys { it in base }.mapValues { (p, f) -> cutter.cut(p, f) }
            val shown = pool - cuts.values.flatten().toSet()
            val hidden = cuts.mapValues { (_, cut) -> base.size - familyMembers(root, pool - cut, links).size }
            val born = d.dates.mapValues { (_, ds) ->
                ds.firstOrNull { it.type == DateType.BIRTHDAY }?.let { (it.year ?: 9999) * 10_000 + it.month * 100 + it.day }
            }
            // Siblings read oldest first; people without a birthday keep the list's name order after them.
            val byAge = d.all.sortedBy { born[it.id] ?: Int.MAX_VALUE }
            val ordered = byAge.filter { it.id in shown }
            val layout = layoutFamily(root, ordered.map { it.id }, links, d.all.mapNotNull { p -> p.sex?.let { p.id to it } }.toMap())
            val byId = d.all.associateBy { it.id }
            val canFold = layout.x.keys.flatMap { p ->
                Fold.entries.filter { f -> v.folds[p] != f && cutter.cut(p, f).any { it in layout.x } }.map { p to it }
            }.toSet()
            val relation = d.links.mapNotNull { r ->
                val other = when (me.id) {
                    r.personB -> r.personA
                    r.personA -> r.personB
                    else -> return@mapNotNull null
                }
                // Stored as "personA is <type> of personB", so personA's role is the type itself.
                val type = if (r.personA == other) r.type else r.type.inverse
                byId[other]?.let { other to roleLabel(type, r.status, it.sex) }
            }.toMap()
            TreeState(
                layout.x.keys.associateWith { id ->
                    val p = byId.getValue(id)
                    TreeNode(p, treeLabel(p), d.tagColors[id]?.firstNotNullOfOrNull { it }, lifeSpan(p, d.dates[id].orEmpty()))
                },
                layout,
                me.id,
                root,
                v.copy(focus = focus, mode = if (focus == null && v.mode == TreeMode.DESCENDANTS) TreeMode.ME else v.mode),
                hidden.filterValues { it > 0 },
                canFold,
                saved,
                relation,
                family,
                links.filter { it.type in parentTypes && it.from in family && it.to in family }.map { it.from }.toSet()
            )
        }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun details(id: String) = people.details(id)

    fun show(mode: TreeMode, focus: String? = null) = view.update { it.copy(mode = mode, focus = focus) }

    fun fold(id: String, fold: Fold?) = view.update { v -> v.copy(folds = if (fold == null) v.folds - id else v.folds + (id to fold)) }

    fun unfoldAll() = view.update { it.copy(folds = emptyMap()) }

    /** Makes [id] visible if they're in the family: back to the whole family, nothing folded. */
    fun reveal() = view.update { TreeView(if (it.mode == TreeMode.OLDEST) TreeMode.OLDEST else TreeMode.ME) }

    fun move(id: String, x: Float, y: Float) {
        val key = view.value.positionsKey()
        viewModelScope.launch { positionDao.upsert(LayoutPosition(id, key, x, y)) }
    }

    fun resetPositions() {
        val key = view.value.positionsKey()
        viewModelScope.launch { positionDao.reset(key) }
    }
}
