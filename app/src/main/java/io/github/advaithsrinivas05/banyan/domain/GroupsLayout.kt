package io.github.advaithsrinivas05.banyan.domain

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Places people for the groups map, in units where 1 is the closest two bubbles may sit. [me] stays at the origin.
 * Each top-level group gets an anchor on an arc around [me], ordered so groups sharing people sit side by side, and
 * each sub-group an anchor inside its parent. Anchors of groups that share people are then pulled together, so a group
 * that lies wholly inside another sits inside it, touching its edge. A person aims for the average of their groups'
 * anchors, smaller groups pulling harder, so people in several groups land where the blobs overlap. They start on a
 * sunflower spiral around that spot and are pushed apart until no two are closer than 1.
 *
 * [groupsOf] maps each person (in a stable order) to the groups they're in, sub-groups included; [parentOf] maps a
 * sub-group to its parent. Groups missing from [parentOf] are top level.
 */
fun layoutGroups(me: String, groupsOf: Map<String, Set<String>>, parentOf: Map<String, String> = emptyMap()): Map<String, Point> {
    val people = groupsOf.filterKeys { it != me }.filterValues { it.isNotEmpty() }
    val sizes = HashMap<String, Int>()
    // A sub-group's people count towards its parent too.
    val full = people.mapValues { (_, gs) -> gs + gs.mapNotNull { parentOf[it] } }
    full.values.forEach { gs -> gs.forEach { sizes[it] = (sizes[it] ?: 0) + 1 } }
    val top = sizes.keys.filter { it !in parentOf }
    val radius = sizes.mapValues { (_, n) -> 0.6f * sqrt(n.toFloat()) + 0.5f }

    val anchors = HashMap<String, Point>()
    val ring = ringOrder(top, full)
    // Neighbours on the ring sit side by side, packed along an arc above you that closes into a full ring only when
    // there are enough groups to go all the way round.
    val gaps = ring.zipWithNext { a, b -> radius.getValue(a) + radius.getValue(b) + 1f }
    val ringR = max(gaps.sum() / (2 * PI.toFloat()), (ring.maxOfOrNull { radius.getValue(it) } ?: 0f) + ME_GAP)
    var angle = -PI.toFloat() / 2 - gaps.sum() / ringR / 2
    ring.forEachIndexed { i, g ->
        if (i > 0) angle += gaps[i - 1] / ringR
        anchors[g] = Point(ringR * cos(angle), ringR * sin(angle))
    }
    sizes.keys.filter { it in parentOf }.groupBy { parentOf.getValue(it) }.forEach { (parent, subs) ->
        val p = anchors[parent] ?: return@forEach
        val out = atan2(p.y, p.x)
        val d = radius.getValue(parent) * 0.5f
        subs.sorted().forEachIndexed { i, sg ->
            val a = out + (i - (subs.size - 1) / 2f) * 1.1f
            anchors[sg] = Point(p.x + d * cos(a), p.y + d * sin(a))
        }
    }

    settleAnchors(anchors, radius, sizes, full)

    val target = full.mapValues { (_, gs) ->
        var x = 0f
        var y = 0f
        var w = 0f
        gs.forEach { g ->
            val a = anchors[g] ?: return@forEach
            val k = 1f / sizes.getValue(g)
            x += a.x * k
            y += a.y * k
            w += k
        }
        Point(x / w, y / w)
    }

    // Sunflower start around each spot, so only the seams between clusters need pushing apart.
    val ids = target.keys.toList()
    val xs = FloatArray(ids.size)
    val ys = FloatArray(ids.size)
    val seen = HashMap<Set<String>, Int>()
    ids.forEachIndexed { i, id ->
        val k = seen.merge(full.getValue(id), 1, Int::plus)!! - 1
        val r = 0.6f * sqrt(k + 0.5f)
        val a = k * 2.39996f
        xs[i] = target.getValue(id).x + r * cos(a)
        ys[i] = target.getValue(id).y + r * sin(a)
    }
    relax(xs, ys, ids.map { target.getValue(it) })
    return ids.withIndex().associate { (i, id) -> id to Point(xs[i], ys[i]) } + (me to Point(0f, 0f))
}

/**
 * Moves group anchors so two groups' circles overlap by the share of people they have in common: apart when they share
 * none, internally touching when one lies wholly inside the other. Anchors stay clear of the origin, where [me] sits.
 */
private fun settleAnchors(
    anchors: HashMap<String, Point>,
    radius: Map<String, Float>,
    sizes: Map<String, Int>,
    full: Map<String, Set<String>>
) {
    val ids = anchors.keys.sorted()
    val index = ids.withIndex().associate { (i, id) -> id to i }
    val n = ids.size
    val xs = FloatArray(n) { anchors.getValue(ids[it]).x }
    val ys = FloatArray(n) { anchors.getValue(ids[it]).y }
    val r = FloatArray(n) { radius.getValue(ids[it]) }
    val shared = Array(n) { IntArray(n) }
    full.values.forEach { gs ->
        val idx = gs.mapNotNull { index[it] }
        for (a in idx) for (b in idx) if (a < b) shared[a][b]++
    }
    repeat(200) {
        for (i in 0 until n) {
            for (j in i + 1 until n) {
                val f = shared[i][j].toFloat() / min(sizes.getValue(ids[i]), sizes.getValue(ids[j]))
                val apart = r[i] + r[j] + 1f
                val want = apart + (abs(r[i] - r[j]) - apart) * f
                val dx = xs[j] - xs[i]
                val dy = ys[j] - ys[i]
                val d = max(sqrt(dx * dx + dy * dy), 1e-3f)
                if (f == 0f && d >= want) continue
                val move = (d - want) * 0.05f
                xs[i] += dx / d * move
                ys[i] += dy / d * move
                xs[j] -= dx / d * move
                ys[j] -= dy / d * move
            }
        }
        for (i in 0 until n) {
            val d = sqrt(xs[i] * xs[i] + ys[i] * ys[i])
            val least = r[i] + ME_GAP
            if (d < 1e-3f) {
                ys[i] = -least
            } else if (d < least) {
                xs[i] *= least / d
                ys[i] *= least / d
            }
        }
    }
    ids.forEachIndexed { i, id -> anchors[id] = Point(xs[i], ys[i]) }
}

/** Largest group first, then each next one the group sharing the most people with the one before. */
private fun ringOrder(top: List<String>, full: Map<String, Set<String>>): List<String> {
    if (top.isEmpty()) return top
    val size = top.associateWith { g -> full.values.count { g in it } }
    fun shared(a: String, b: String) = full.values.count { a in it && b in it }
    val left = top.sortedWith(compareByDescending<String> { size.getValue(it) }.thenBy { it }).toMutableList()
    val out = mutableListOf(left.removeAt(0))
    while (left.isNotEmpty()) {
        val next = left.maxBy { shared(out.last(), it) }
        left.remove(next)
        out += next
    }
    return out
}

private const val ME_GAP = 1.6f
private const val PULL = 0.04f

/** Pushes people at least 1 apart (and [ME_GAP] from the origin) while gently pulling each back to their spot. */
private fun relax(xs: FloatArray, ys: FloatArray, target: List<Point>, rounds: Int = 150) {
    val n = xs.size
    val grid = HashMap<Long, MutableList<Int>>()
    repeat(rounds) {
        for (i in 0 until n) {
            xs[i] += (target[i].x - xs[i]) * PULL
            ys[i] += (target[i].y - ys[i]) * PULL
        }
        grid.values.forEach { it.clear() }
        for (i in 0 until n) grid.getOrPut(cell(xs[i], ys[i])) { ArrayList() }.add(i)
        for (i in 0 until n) {
            val cx = floor(xs[i]).toLong()
            val cy = floor(ys[i]).toLong()
            for (dx in -1L..1L) {
                for (dy in -1L..1L) {
                    val list = grid[key(cx + dx, cy + dy)] ?: continue
                    for (j in list) {
                        if (j <= i) continue
                        var ddx = xs[j] - xs[i]
                        var ddy = ys[j] - ys[i]
                        var d = sqrt(ddx * ddx + ddy * ddy)
                        if (d >= 1f) continue
                        if (d < 1e-4f) {
                            // Same spot: split along a fixed direction that differs per pair.
                            val a = (i * 31 + j) * 0.7f
                            ddx = cos(a)
                            ddy = sin(a)
                            d = 1e-4f
                        } else {
                            ddx /= d
                            ddy /= d
                        }
                        val push = (1f - d) / 2
                        xs[i] -= ddx * push
                        ys[i] -= ddy * push
                        xs[j] += ddx * push
                        ys[j] += ddy * push
                    }
                }
            }
            val d = sqrt(xs[i] * xs[i] + ys[i] * ys[i])
            if (d < 1e-4f) {
                xs[i] = ME_GAP
                ys[i] = 0f
            } else if (d < ME_GAP) {
                xs[i] *= ME_GAP / d
                ys[i] *= ME_GAP / d
            }
        }
    }
}

private fun cell(x: Float, y: Float) = key(floor(x).toLong(), floor(y).toLong())

private fun key(x: Long, y: Long) = (x shl 32) xor (y and 0xffffffffL)
