package io.github.advaithsrinivas05.banyan.domain

import io.github.advaithsrinivas05.banyan.domain.RelationType.ADOPTIVE_PARENT
import io.github.advaithsrinivas05.banyan.domain.RelationType.HALF_SIBLING
import io.github.advaithsrinivas05.banyan.domain.RelationType.PARENT
import io.github.advaithsrinivas05.banyan.domain.RelationType.PARENT_IN_LAW
import io.github.advaithsrinivas05.banyan.domain.RelationType.SIBLING
import io.github.advaithsrinivas05.banyan.domain.RelationType.SIBLING_IN_LAW
import io.github.advaithsrinivas05.banyan.domain.RelationType.SPOUSE
import io.github.advaithsrinivas05.banyan.domain.RelationType.STEP_PARENT
import io.github.advaithsrinivas05.banyan.domain.RelationType.STEP_SIBLING

/** A stored (canonical) link, "from is [type] of to"; [ex] marks an ex-partner. */
data class FamilyLink(val from: String, val to: String, val type: RelationType, val ex: Boolean = false)

enum class LineKind { BIRTH, ADOPTED, STEP }

/** Partners drawn side by side. */
data class CoupleLine(val a: String, val b: String, val ex: Boolean)

/** A curve from one parent, or the midpoint of two, down to a child. */
data class ParentLine(val parents: List<String>, val child: String, val kind: LineKind)

/** A sibling or in-law link the tree's shape doesn't already show, e.g. siblings whose parents aren't added. */
data class LooseLine(val a: String, val b: String, val type: RelationType)

/**
 * [x] is in bubble pitches (neighbouring partners are 1 apart) and [generation] counts rows from the top (0).
 * Only people reachable from the root through family links are included.
 */
data class FamilyLayout(
    val x: Map<String, Float>,
    val generation: Map<String, Int>,
    val couples: List<CoupleLine>,
    val parentLines: List<ParentLine>,
    val looseLines: List<LooseLine>
)

private val parentKinds = mapOf(PARENT to LineKind.BIRTH, ADOPTIVE_PARENT to LineKind.ADOPTED, STEP_PARENT to LineKind.STEP)
private val siblingTypes = setOf(SIBLING, HALF_SIBLING, STEP_SIBLING)
private val familyTypes = parentKinds.keys + siblingTypes + setOf(SPOUSE, PARENT_IN_LAW, SIBLING_IN_LAW)

private const val SIBLING_GAP = 0.4f
private const val FAMILY_GAP = 0.9f
private const val SWEEPS = 4

/**
 * Lays out the family around [root] as generation rows: partners side by side, children centred under their
 * parents. [people] sets who exists and the preferred left-to-right order of siblings (e.g. oldest first).
 * Partners face their own families: each sits on the side nearer their parents and siblings.
 */
fun layoutFamily(root: String, people: List<String>, links: List<FamilyLink>): FamilyLayout {
    val rank = people.withIndex().associate { it.value to it.index }
    val family = links.filter { it.type in familyTypes && it.from != it.to && it.from in rank && it.to in rank }

    val generation = generations(root, family)
    val members = generation.keys
    val inTree = family.filter { it.from in members && it.to in members }
    val parentsOf = HashMap<String, MutableList<Pair<String, LineKind>>>()
    val partners = HashMap<String, MutableList<Pair<String, Boolean>>>()
    val siblings = HashMap<String, MutableList<String>>()
    for (l in inTree) {
        val kind = parentKinds[l.type]
        when {
            kind != null && generation.getValue(l.from) < generation.getValue(l.to) -> {
                parentsOf.getOrPut(l.to) { mutableListOf() } += l.from to kind
            }
            l.type == SPOUSE && generation[l.from] == generation[l.to] -> {
                partners.getOrPut(l.from) { mutableListOf() } += l.to to l.ex
                partners.getOrPut(l.to) { mutableListOf() } += l.from to l.ex
            }
            l.type in siblingTypes -> {
                siblings.getOrPut(l.from) { mutableListOf() } += l.to
                siblings.getOrPut(l.to) { mutableListOf() } += l.from
            }
        }
    }
    // Who each person is placed under: their parents, an in-law parent, or failing those a sibling's parents.
    val above = HashMap<String, List<String>>()
    parentsOf.forEach { (child, ps) -> above[child] = ps.map { it.first } }
    // An in-law parent goes above the partner it belongs to (one without parents of their own), else above the link's person.
    for (l in inTree) {
        if (l.type != PARENT_IN_LAW || generation.getValue(l.from) >= generation.getValue(l.to)) continue
        val target = partners[l.to].orEmpty().map { it.first }.firstOrNull { it !in parentsOf } ?: l.to.takeIf { it !in parentsOf }
        if (target != null) above[target] = above[target].orEmpty() + l.from
    }
    for (m in members) {
        if (m in above) continue
        val viaSiblings = siblings[m].orEmpty().flatMap { s -> parentsOf[s].orEmpty().map { it.first } }.distinct()
        if (viaSiblings.isNotEmpty()) above[m] = viaSiblings
    }
    val below = HashMap<String, MutableList<String>>()
    members.sortedBy { rank.getValue(it) }.forEach { m -> above[m]?.forEach { below.getOrPut(it) { mutableListOf() } += m } }
    // Breadth-first order from the root: in a couple, the partner nearer the root decides where the couple sits.
    val nearness = members.withIndex().associate { it.value to it.index }

    val blocks = blocks(members.sortedBy { rank.getValue(it) }, partners)
    val blockOf = HashMap<String, Block>()
    blocks.forEach { b -> b.members.forEach { blockOf[it] = b } }
    val rows = initialRows(blocks, blockOf, generation, siblings, below, rank)
    val x = HashMap<String, Float>()
    fun pack() = rows.forEach { row -> packRow(row, above, x, row.map { b -> b.left(x) }, row.map { 0.01f }) }
    pack()
    fun meanX(ids: List<String>?) = ids?.takeIf { it.isNotEmpty() }?.map { x.getValue(it) }?.average()?.toFloat()

    // Barycentre sweeps: order each row by where its children (going up) or parents (going down) sit.
    // Ending on a downward sweep keeps siblings together.
    repeat(SWEEPS) {
        for (r in rows.size - 2 downTo 0) {
            val keys = rows[r].associateWith { b -> meanX(b.members.flatMap { below[it].orEmpty() }) ?: b.centre(x) }
            rows[r].sortBy { keys.getValue(it) }
            pack()
        }
        for (r in 1 until rows.size) {
            val keys = rows[r].associateWith { b ->
                val placed = b.members.filter { above[it] != null }.sortedBy { nearness.getValue(it) }
                val primary = meanX(placed.firstOrNull()?.let { above[it] })
                    ?: meanX(b.members.flatMap { siblings[it].orEmpty() })
                    ?: b.centre(x)
                // Among siblings, one whose partner's family sits further right goes further right.
                primary to (meanX(placed.drop(1).flatMap { above.getValue(it) }) ?: primary)
            }
            rows[r].sortWith(compareBy<Block> { keys.getValue(it).first }.thenBy { keys.getValue(it).second })
            val row = rows[r]
            row.forEachIndexed { i, b -> b.sortMembers(x, above, row.getOrNull(i - 1), row.getOrNull(i + 1)) }
            pack()
        }
    }

    // Last, from the bottom up so every row below is settled: within each set of siblings, those with children move
    // towards them. A child pulled to one side by their partner's family then still has their parents close above.
    // Only siblings swap places, never whole families, so no lines cross that didn't before.
    fun home(b: Block) = b.members.filter { above[it] != null }.minByOrNull { nearness.getValue(it) }?.let { above.getValue(it).toSet() }
    for (r in rows.size - 2 downTo 0) {
        val row = rows[r]
        var i = 0
        while (i < row.size) {
            val h = home(row[i])
            var j = i + 1
            while (h != null && j < row.size && home(row[j]) == h) j++
            if (j - i > 1) row.subList(i, j).sortBy { b -> meanX(b.members.flatMap { below[it].orEmpty() }) ?: b.centre(x) }
            i = j
        }
        pack()
    }

    // Positions, from the bottom row up: each couple sits centred over their children. A couple pushed right to clear
    // the one before it takes everything below it along, so families keep the width their descendants need.
    val owned = HashMap<Block, MutableList<Block>>()
    for (b in blocks) home(b)?.let { owned.getOrPut(blockOf.getValue(it.first())) { mutableListOf() } += b }
    fun shift(b: Block, by: Float, r: Int) {
        // Everyone further right in a row moves too, so their children have to come along or they'd be left behind.
        val moving = owned[b].orEmpty().toHashSet()
        for (k in r + 1 until rows.size) {
            val from = rows[k].indexOfFirst { it in moving }
            if (from < 0) continue
            for (o in rows[k].drop(from)) {
                o.members.forEach { x[it] = x.getValue(it) + by }
                moving += owned[o].orEmpty()
            }
        }
    }
    for (r in rows.indices.reversed()) {
        val row = rows[r]
        fun want(b: Block) = b.members.mapIndexedNotNull { i, m ->
            below[m]?.let { c -> (c.minOf(x::getValue) + c.maxOf(x::getValue)) / 2 - i }
        }.takeIf { it.isNotEmpty() }?.average()?.toFloat()
        fun set(b: Block, left: Float) = b.members.forEachIndexed { k, m -> x[m] = left + k }
        val start = if (row.none { want(it) != null }) 0f else Float.NaN
        var right = Float.NaN
        row.forEachIndexed { i, b ->
            val lo = if (right.isNaN()) start else right + 1 + gap(row[i - 1], b, above)
            val w = want(b)
            val at = if (w == null || lo > w) lo else w
            if (w != null && at > w) shift(b, at - w, r)
            set(b, at)
            right = at + b.members.size - 1
        }
        // Someone without children goes next to the sibling on their right when they have none on their left.
        for (i in row.size - 2 downTo 0) {
            val (b, next) = row[i] to row[i + 1]
            val at = b.left(x)
            val toNext = gap(b, next, above)
            if (!at.isNaN() && (want(b) != null || toNext != SIBLING_GAP || (i > 0 && gap(row[i - 1], b, above) == SIBLING_GAP))) continue
            val left = next.left(x) - toNext - b.members.size
            if (at.isNaN() || left > at) set(b, left)
        }
    }
    val minX = x.values.minOrNull() ?: 0f
    x.replaceAll { _, v -> v - minX }

    return FamilyLayout(
        x,
        generation,
        couples(blocks, partners),
        parentLines(members, parentsOf, partners),
        looseLines(inTree, parentsOf, partners, generation)
    )
}

/** Who [layoutFamily] would include: everyone in [people] reachable from [root] through family links. */
fun familyMembers(root: String, people: Set<String>, links: List<FamilyLink>): Set<String> =
    generations(root, links.filter { it.type in familyTypes && it.from != it.to && it.from in people && it.to in people }).keys

/** People joined by partner links, kept side by side in one row. */
private class Block(var members: List<String>) {
    fun left(x: Map<String, Float>) = x[members.first()] ?: 0f

    fun centre(x: Map<String, Float>) = left(x) + (members.size - 1) / 2f

    /**
     * Orders a couple: when both have parents in the tree, in the order of those parents; when only one does,
     * that one sits next to their siblings so the partner goes on the outside.
     */
    fun sortMembers(x: Map<String, Float>, above: Map<String, List<String>>, left: Block?, right: Block?) {
        if (members.size != 2) return
        val keys = members.map { m -> above[m]?.map { x.getValue(it) }?.average() }
        when {
            keys.all { it != null } -> if (keys[0]!! > keys[1]!!) members = members.reversed()
            keys.any { it != null } -> {
                val home = members.first { above[it] != null }
                fun kin(b: Block?) = b != null && b.members.any { m -> above[m].orEmpty().any { it in above.getValue(home) } }
                val homeRight = kin(right) && !kin(left)
                if ((members.last() == home) != homeRight && (kin(left) || kin(right))) members = members.reversed()
            }
        }
    }
}

/**
 * Breadth-first from the root: parents one row up, partners and siblings on the same row. Sibling links are followed
 * last, so someone who married into their sibling's family sits beside their partner.
 */
private fun generations(root: String, links: List<FamilyLink>): Map<String, Int> {
    val next = HashMap<String, MutableList<Triple<String, Int, Boolean>>>()
    for (l in links) {
        val step = if (l.type in parentKinds || l.type == PARENT_IN_LAW) 1 else 0
        val weak = l.type in siblingTypes
        next.getOrPut(l.from) { mutableListOf() } += Triple(l.to, step, weak)
        next.getOrPut(l.to) { mutableListOf() } += Triple(l.from, -step, weak)
    }
    val gen = linkedMapOf(root to 0)
    val queue = ArrayDeque(listOf(root))
    val later = ArrayDeque<Pair<String, Int>>()
    while (queue.isNotEmpty() || later.isNotEmpty()) {
        if (queue.isEmpty()) {
            val (q, g) = later.removeFirst()
            if (q !in gen) {
                gen[q] = g
                queue += q
            }
            continue
        }
        val p = queue.removeFirst()
        for ((q, step, weak) in next[p].orEmpty()) {
            if (q in gen) continue
            if (weak) {
                later += q to gen.getValue(p) + step
            } else {
                gen[q] = gen.getValue(p) + step
                queue += q
            }
        }
    }
    val top = gen.values.min()
    return gen.mapValues { it.value - top }
}

/** Groups partners. Someone with several partners sits in the middle: exes to the left, current ones to the right. */
private fun blocks(ordered: List<String>, partners: Map<String, List<Pair<String, Boolean>>>): List<Block> {
    val seen = HashSet<String>()
    return ordered.mapNotNull { start ->
        if (start in seen) return@mapNotNull null
        val group = mutableListOf(start)
        seen += start
        var i = 0
        while (i < group.size) {
            partners[group[i++]].orEmpty().forEach { (p, _) -> if (seen.add(p)) group += p }
        }
        val centre = group.maxBy { partners[it].orEmpty().size }
        val (exes, current) = partners[centre].orEmpty().partition { it.second }
        val arranged = exes.map { it.first } + centre + current.map { it.first }
        Block(arranged + (group - arranged.toSet()))
    }
}

/** Depth-first from the top row so siblings, then each one's children, land next to each other. */
private fun initialRows(
    blocks: List<Block>,
    blockOf: Map<String, Block>,
    generation: Map<String, Int>,
    siblings: Map<String, List<String>>,
    below: Map<String, List<String>>,
    rank: Map<String, Int>
): List<MutableList<Block>> {
    val rows = List(generation.values.max() + 1) { mutableListOf<Block>() }
    val visited = HashSet<Block>()
    fun visit(b: Block) {
        if (!visited.add(b)) return
        rows[generation.getValue(b.members.first())] += b
        b.members.flatMap { siblings[it].orEmpty() }.sortedBy { rank.getValue(it) }.forEach { visit(blockOf.getValue(it)) }
        b.members.flatMap { below[it].orEmpty() }.forEach { visit(blockOf.getValue(it)) }
    }
    blocks.sortedBy { generation.getValue(it.members.first()) }.forEach(::visit)
    return rows
}

/**
 * Places a row's blocks as close as possible to their [wanted] left edges (weighted least squares) without
 * changing their order or squeezing gaps. Pool-adjacent-violators on positions shifted by the minimum offsets.
 */
private fun packRow(
    row: List<Block>,
    above: Map<String, List<String>>,
    x: MutableMap<String, Float>,
    wanted: List<Float>,
    weights: List<Float>
) {
    if (row.isEmpty()) return
    val offset = FloatArray(row.size)
    for (i in 1 until row.size) offset[i] = offset[i - 1] + row[i - 1].members.size + gap(row[i - 1], row[i], above)
    // Each pool: (weighted mean, total weight, block count).
    val pools = ArrayList<Triple<Float, Float, Int>>()
    for (i in row.indices) {
        var pool = Triple(wanted[i] - offset[i], weights[i], 1)
        while (pools.isNotEmpty() && pools.last().first >= pool.first) {
            val p = pools.removeAt(pools.lastIndex)
            val w = p.second + pool.second
            pool = Triple((p.first * p.second + pool.first * pool.second) / w, w, p.third + pool.third)
        }
        pools += pool
    }
    var i = 0
    for ((value, _, count) in pools) {
        repeat(count) {
            row[i].members.forEachIndexed { k, m -> x[m] = value + offset[i] + k }
            i++
        }
    }
}

private fun parentSet(b: Block, above: Map<String, List<String>>) = b.members.flatMap { above[it].orEmpty() }.toSet()

/** Space between neighbouring blocks: small within a set of siblings, larger between families. */
private fun gap(a: Block, b: Block, above: Map<String, List<String>>) =
    if (parentSet(a, above).let { it.isNotEmpty() && it == parentSet(b, above) }) SIBLING_GAP else FAMILY_GAP

private fun couples(blocks: List<Block>, partners: Map<String, List<Pair<String, Boolean>>>) = blocks.flatMap { b ->
    b.members.zipWithNext().mapNotNull { (l, r) -> partners[l]?.firstOrNull { it.first == r }?.let { CoupleLine(l, r, it.second) } }
}

/** Two parents who are partners (or a child's only two birth parents) share one curve from their midpoint. */
private fun parentLines(
    members: Set<String>,
    parentsOf: Map<String, List<Pair<String, LineKind>>>,
    partners: Map<String, List<Pair<String, Boolean>>>
) = members.flatMap { child ->
    val left = parentsOf[child].orEmpty().toMutableList()
    val lines = mutableListOf<ParentLine>()
    while (left.isNotEmpty()) {
        val (p, kind) = left.removeAt(0)
        val births = parentsOf.getValue(child).count { it.second == LineKind.BIRTH }
        val mate = left.firstOrNull { (q, k) ->
            partners[p].orEmpty().any { it.first == q } || (births == 2 && kind == LineKind.BIRTH && k == LineKind.BIRTH)
        }
        if (mate != null) left -= mate
        val kinds = listOfNotNull(kind, mate?.second)
        val lineKind = if (LineKind.STEP in kinds) {
            LineKind.STEP
        } else if (LineKind.ADOPTED in kinds) {
            LineKind.ADOPTED
        } else {
            LineKind.BIRTH
        }
        lines += ParentLine(listOfNotNull(p, mate?.first), child, lineKind)
    }
    lines
}

private fun looseLines(
    links: List<FamilyLink>,
    parentsOf: Map<String, List<Pair<String, LineKind>>>,
    partners: Map<String, List<Pair<String, Boolean>>>,
    generation: Map<String, Int>
): List<LooseLine> {
    fun parents(p: String) = parentsOf[p].orEmpty().map { it.first }.toSet()
    fun mates(p: String) = partners[p].orEmpty().map { it.first }
    fun siblingsByParents(a: String, b: String) = parents(a).any { it in parents(b) }
    return links.filter { l ->
        when (l.type) {
            in siblingTypes -> !siblingsByParents(l.from, l.to)
            PARENT_IN_LAW -> mates(l.to).none { l.from in parents(it) }
            SIBLING_IN_LAW ->
                mates(l.to).none { siblingsByParents(l.from, it) } && mates(l.from).none { siblingsByParents(it, l.to) }
            // A parent link that ended up level or upside down (contradictory data) is still worth showing.
            in parentKinds -> generation.getValue(l.from) >= generation.getValue(l.to)
            else -> false
        }
    }.map { LooseLine(it.from, it.to, it.type) }
}
