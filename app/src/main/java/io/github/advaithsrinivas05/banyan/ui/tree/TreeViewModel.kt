package io.github.advaithsrinivas05.banyan.ui.tree

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.advaithsrinivas05.banyan.data.AppSettings
import io.github.advaithsrinivas05.banyan.data.TreeLines
import io.github.advaithsrinivas05.banyan.data.db.FAMILY_TAG_ID
import io.github.advaithsrinivas05.banyan.data.db.ImportantDate
import io.github.advaithsrinivas05.banyan.data.db.LayoutPosition
import io.github.advaithsrinivas05.banyan.data.db.LayoutPositionDao
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.db.Relationship
import io.github.advaithsrinivas05.banyan.data.db.TagDao
import io.github.advaithsrinivas05.banyan.data.db.asFamilyLink
import io.github.advaithsrinivas05.banyan.data.repo.ConnectionSaver
import io.github.advaithsrinivas05.banyan.data.repo.PersonRepository
import io.github.advaithsrinivas05.banyan.data.repo.RelationshipRepository
import io.github.advaithsrinivas05.banyan.domain.DateType
import io.github.advaithsrinivas05.banyan.domain.FamilyLayout
import io.github.advaithsrinivas05.banyan.domain.FamilyLink
import io.github.advaithsrinivas05.banyan.domain.Fold
import io.github.advaithsrinivas05.banyan.domain.FoldCutter
import io.github.advaithsrinivas05.banyan.domain.Link
import io.github.advaithsrinivas05.banyan.domain.RelationChoice
import io.github.advaithsrinivas05.banyan.domain.RelationType
import io.github.advaithsrinivas05.banyan.domain.Sex
import io.github.advaithsrinivas05.banyan.domain.descendantsOf
import io.github.advaithsrinivas05.banyan.domain.familyMembers
import io.github.advaithsrinivas05.banyan.domain.layoutFamily
import io.github.advaithsrinivas05.banyan.ui.common.lifeSpan
import io.github.advaithsrinivas05.banyan.ui.groups.groupOrder
import io.github.advaithsrinivas05.banyan.ui.person.roleLabel
import javax.inject.Inject
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

/** A bubble: [color] is the person's first tag colour (ARGB), or null for the theme default. */
/** [lifeSpan] is "1938 to 2016" or "Passed away" for someone who has died, else null. */
data class TreeNode(val person: Person, val label: String, val color: Int?, val lifeSpan: String? = null)

enum class TreeMode { ME, OLDEST, DESCENDANTS }

/** What the tree shows: the whole family (camera on you or on the oldest row), or [focus] and their descendants. */
data class TreeView(val mode: TreeMode = TreeMode.ME, val focus: String? = null, val folds: Map<String, Fold> = emptyMap())

/**
 * Family outside your tree: people linked to each other but not to you, with at least one in the Family group.
 * [layout] is theirs alone; [at] is where its origin sits on the canvas in layout units, or null while it's in the drawer.
 */
data class SmallTree(val members: Set<String>, val layout: FamilyLayout, val at: Pair<Float, Float>?)

/**
 * [root] is who the layout starts from (you, or the person whose descendants are shown). [hidden] counts the people
 * each fold takes away; [canFold] lists the folds that would hide anyone. [positions] are where people in placed
 * small trees sit, in layout units (x in pitches, y in rows). [relation] is each person's link to you, when they have
 * a direct one. [family] is everyone in your whole tree; [withChildren] are those of them with children.
 * [smallTrees] maps everyone outside your tree, placed or not, to their small tree; [drawer] lists those not placed.
 * [people] and [links] are everyone and every family link, for the relation sheet.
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
    val withChildren: Set<String>,
    val smallTrees: Map<String, SmallTree> = emptyMap(),
    val drawer: List<TreeNode> = emptyList(),
    val people: List<Person> = emptyList(),
    val links: List<FamilyLink> = emptyList()
)

/** Nickname first (the first one when several are listed), else first name, else whatever name there is. */
fun treeLabel(p: Person): String = p.nicknames?.split(',')?.firstOrNull()?.trim()?.takeIf { it.isNotEmpty() }
    ?: p.firstName?.takeIf { it.isNotBlank() }
    ?: p.lastName.orEmpty()

private val parentTypes = setOf(RelationType.PARENT, RelationType.ADOPTIVE_PARENT, RelationType.STEP_PARENT)

/** The view id of small trees' saved spots. */
private const val SMALL_TREES = "island"

@HiltViewModel
class TreeViewModel
@Inject
constructor(
    private val people: PersonRepository,
    private val relationships: RelationshipRepository,
    tagDao: TagDao,
    private val positionDao: LayoutPositionDao,
    private val settings: AppSettings,
    private val connections: ConnectionSaver
) : ViewModel() {
    val lines = settings.treeLines

    fun setLines(lines: TreeLines) = settings.setTreeLines(lines)

    private val view = MutableStateFlow(TreeView())

    private val data = combine(people.people(), relationships.all(), people.personTags(), tagDao.observeAll(), people.dates()) {
            all,
            links,
            personTags,
            tags,
            dates
        ->
        val order = groupOrder(tags, personTags)
        val tagsOf = personTags.groupBy({ it.personId }, { it.tagId })
        Data(
            all,
            links,
            tagsOf.mapValues { (_, mine) -> order.filter { it.id in mine }.map { it.color } },
            dates.groupBy { it.personId },
            personTags.filter { it.tagId == FAMILY_TAG_ID }.map { it.personId }.toSet()
        )
    }.distinctUntilChanged()

    private data class Data(
        val all: List<Person>,
        val links: List<Relationship>,
        val tagColors: Map<String, List<Int>>,
        val dates: Map<String, List<ImportantDate>>,
        val familyGroup: Set<String>
    )

    /**
     * Everything that depends on who is in the family and how they're linked: the main layout, folds, and each
     * small tree's own layout. It is the slow part, so moving a small tree doesn't redo it.
     */
    private class Structure(
        val me: String,
        val layout: FamilyLayout,
        val root: String,
        val view: TreeView,
        val hidden: Map<String, Int>,
        val canFold: Set<Pair<String, Fold>>,
        val relation: Map<String, String>,
        val family: Set<String>,
        val withChildren: Set<String>,
        // Each small tree once, with its members oldest first; the first member with a saved spot places it.
        val small: List<Pair<List<String>, FamilyLayout>>,
        val nodes: Map<String, TreeNode>,
        val people: List<Person>,
        val links: List<FamilyLink>
    )

    private val structure = combine(data, view) { d, v ->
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
        val layout = layoutFamily(root, byAge.filter { it.id in shown }.map { it.id }, links)
        val byId = d.all.associateBy { it.id }
        // Small trees only show with the whole family, not in one person's line.
        val small = ArrayList<Pair<List<String>, FamilyLayout>>()
        if (focus == null) {
            val seen = HashSet<String>()
            for (p in byAge) {
                if (p.id !in d.familyGroup || p.id in family || p.id in seen) continue
                val members = familyMembers(p.id, ids, links)
                seen += members
                val order = byAge.map { it.id }.filter { it in members }
                small += order to layoutFamily(order.first(), order, links)
            }
        }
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
        val inTree = layout.x.keys + small.flatMap { it.first }
        Structure(
            me.id,
            layout,
            root,
            v.copy(focus = focus, mode = if (focus == null && v.mode == TreeMode.DESCENDANTS) TreeMode.ME else v.mode),
            hidden.filterValues { it > 0 },
            canFold,
            relation,
            family,
            links.filter { it.type in parentTypes && it.from in family && it.to in family }.map { it.from }.toSet(),
            small,
            inTree.associateWith { id ->
                val p = byId.getValue(id)
                TreeNode(p, treeLabel(p), d.tagColors[id]?.firstOrNull(), lifeSpan(p, d.dates[id].orEmpty()))
            },
            d.all,
            links
        )
    }.flowOn(Dispatchers.Default)

    /** Spot changes not yet read back from the database, applied over what it holds so a drop shows at once. */
    private val pending = MutableStateFlow<List<SpotEdit>>(emptyList())

    private class SpotEdit(val members: Set<String>, val spot: LayoutPosition?) {
        fun applyTo(spots: Map<String, Pair<Float, Float>>) =
            (spots - members).let { s -> spot?.let { s + (it.personId to (it.x to it.y)) } ?: s }

        fun isIn(spots: Map<String, Pair<Float, Float>>) = applyTo(spots) == spots
    }

    private val saved = positionDao.observe(SMALL_TREES).map { rows -> rows.associate { it.personId to (it.x to it.y) } }

    private val spots = combine(saved, pending) { db, edits -> edits.fold(db) { s, e -> e.applyTo(s) } }.distinctUntilChanged()

    /** Null while loading or before the user's own profile exists. */
    val state =
        combine(structure, spots) { st, spots ->
            st ?: return@combine null
            val small = HashMap<String, SmallTree>()
            for ((order, layout) in st.small) {
                val tree = SmallTree(order.toSet(), layout, order.firstNotNullOfOrNull { spots[it] })
                order.forEach { small[it] = tree }
            }
            val positions = HashMap<String, Pair<Float, Float>>()
            for (t in small.values.distinct()) {
                val (ax, ay) = t.at ?: continue
                t.members.forEach { positions[it] = ax + t.layout.x.getValue(it) to ay + t.layout.generation.getValue(it) }
            }
            TreeState(
                (st.layout.x.keys + positions.keys).associateWith(st.nodes::getValue),
                st.layout,
                st.me,
                st.root,
                st.view,
                st.hidden,
                st.canFold,
                positions,
                st.relation,
                st.family,
                st.withChildren,
                small,
                st.people.filter { it.id in small && it.id !in positions }.map { st.nodes.getValue(it.id) },
                st.people,
                st.links
            )
        }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun details(id: String) = people.details(id)

    fun show(mode: TreeMode, focus: String? = null) = view.update { it.copy(mode = mode, focus = focus) }

    fun fold(id: String, fold: Fold?) = view.update { v -> v.copy(folds = if (fold == null) v.folds - id else v.folds + (id to fold)) }

    fun unfoldAll() = view.update { it.copy(folds = emptyMap()) }

    /** Makes [id] visible if they're in the family: back to the whole family, nothing folded. */
    fun reveal() = view.update { TreeView(if (it.mode == TreeMode.OLDEST) TreeMode.OLDEST else TreeMode.ME) }

    /** Writes spots one at a time in the order they were made, so the last move is the one that stays. */
    private val writing = Mutex()

    /**
     * Shows [edit] at once, saves it, and drops it from [pending] once the database reads back the same. The ones before
     * it go too: they were written first, and one left behind would show an old spot over the new one.
     */
    private fun save(edit: SpotEdit, write: suspend () -> Unit) {
        pending.update { it + edit }
        viewModelScope.launch {
            try {
                writing.withLock { write() }
                withTimeoutOrNull(5_000) { saved.first { edit.isIn(it) } }
            } finally {
                pending.update { it.drop(it.indexOf(edit) + 1) }
            }
        }
    }

    /**
     * Places [id]'s small tree so that [id] sits at [x], [y] in layout units, or moves it there if it's already placed.
     * It snaps to the rows and half columns the layout uses, then slides along its row to the nearest spot where it
     * doesn't land on anyone. Returns where [id] ends up, as [TreeState.positions] will have it, or null if [id] isn't
     * in a small tree.
     */
    fun place(id: String, x: Float, y: Float): Pair<Float, Float>? {
        val s = state.value ?: return null
        val tree = s.smallTrees[id] ?: return null
        val lx = tree.layout.x
        val lg = tree.layout.generation
        val others = (s.nodes.keys - tree.members).map { o ->
            s.positions[o] ?: (s.layout.x.getValue(o) to s.layout.generation.getValue(o).toFloat())
        }
        val row = (y - lg.getValue(id)).roundToInt().toFloat()
        val col = ((x - lx.getValue(id)) * 2).roundToInt() / 2f
        fun clear(at: Float) = tree.members.none { m ->
            others.any { (ox, oy) -> abs(oy - (row + lg.getValue(m))) < 1 && abs(ox - (at + lx.getValue(m))) < 1.5f }
        }
        // Half a column at a time, right then left: 0, 0.5, -0.5, 1, -1 ...
        val at = generateSequence(0) { if (it > 0) -it else -it + 1 }.take(2_000).map { col + it / 2f }.firstOrNull(::clear) ?: col
        val spot = LayoutPosition(id, SMALL_TREES, at, row)
        save(SpotEdit(tree.members, spot)) { positionDao.replace(SMALL_TREES, tree.members, spot) }
        return at + lx.getValue(id) to row + lg.getValue(id)
    }

    /** Puts [id]'s small tree back in the drawer. */
    fun unplace(id: String) {
        val tree = state.value?.smallTrees?.get(id) ?: return
        save(SpotEdit(tree.members, null)) { positionDao.delete(SMALL_TREES, tree.members) }
    }

    /**
     * Links [a] to [b] as the relation sheet chose, keeping a [sex] picked with the relation. When both are in placed
     * small trees, [a]'s gives up its spot, so the joined tree stays where [b]'s was. Returns an error to show, or null.
     */
    suspend fun link(a: Person, b: String, choice: RelationChoice, sex: Sex?, also: List<Link>): String? {
        val s = state.value
        val from = s?.smallTrees?.get(a.id)
        val to = s?.smallTrees?.get(b)
        val error = connections.link(a, b, choice, sex, also)
        if (error == null && from != null && to != null && from !== to && to.at != null) {
            writing.withLock { positionDao.delete(SMALL_TREES, from.members) }
        }
        return error
    }
}
