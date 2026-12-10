package io.github.advaithsrinivas05.banyan.domain

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/** A group's circle. Its name pill sits at [label], on the rim. A sub-group has a [parent] and is drawn inside it. */
data class VennCircle(val centre: Point, val radius: Float, val label: Point, val parent: String?)

/**
 * The groups map as a Venn diagram, in layout units ([BUBBLE] is a person's bubble radius). Everyone in [seats] sits in
 * the patch inside exactly their groups' circles, unless they're in [tethers]: then they sit in their first group and
 * are joined by a dashed line to each listed group they're outside. [counts] is how many people are in each circle.
 * People in the "also knows" row of a focus view sit in rows from [alsoRow] down.
 */
data class VennLayout(
    val circles: Map<String, VennCircle>,
    val seats: Map<String, Point>,
    val tethers: Map<String, List<String>>,
    val counts: Map<String, Int>,
    val alsoRow: Float? = null
) {
    companion object {
        val Empty = VennLayout(emptyMap(), emptyMap(), emptyMap(), emptyMap())
    }
}

const val BUBBLE = 13f
const val SEAT_GAP = 40f
private const val A0 = SEAT_GAP * SEAT_GAP
private const val CLEAR = 17f
private const val STEP = 4f
private const val ROUNDS = 40

// A mix of groups that still has no room after this many bumps is tethered instead of growing every circle further.
private const val TRIES = 12
private const val ALSO_PER_ROW = 8

// Group sets are bit masks, so at most this many groups are drawn.
private const val MAX_GROUPS = 62

/** Width and height of a group's name pill, estimated from its length; [count] leaves room for " · 12". */
fun labelSize(name: String, sub: Boolean, count: Boolean = false): Point = if (sub) {
    Point(name.length * 7f + 16, 22f)
} else {
    Point(name.length * 8f + 20 + if (count) 36 else 0, 26f)
}

private fun lensArea(a: Float, b: Float, d: Float): Float {
    if (d >= a + b) return 0f
    if (d <= abs(a - b)) return (PI * min(a, b) * min(a, b)).toFloat()
    val x = (d * d + a * a - b * b) / (2 * d)
    val y = sqrt(max(0f, a * a - x * x))
    return a * a * acos((x / a).coerceIn(-1f, 1f)) + b * b * acos(((d - x) / b).coerceIn(-1f, 1f)) - d * y
}

private class Member(val id: String, val gs: List<Int>, val top: List<Int>, val mask: Long, val topMask: Long)

/**
 * Lays out [groupsOf] (person to their groups) as overlapping circles. [names] lists the groups that may be drawn, in a
 * stable order; [parentOf] maps a sub-group to its top-level parent, and sub-groups are drawn nested one level deep.
 *
 * Overview (no [focus]): each circle's size comes from its members, and the circles are moved until each pair
 * overlaps by about as much as the people they share need, and pairs that share no one stay apart. Focus: only
 * [focus]'s groups, as equal circles that all cover the centre, where [focus] sits; only their own sub-groups are
 * nested, other sub-groups count as the parent. [also] go in a row under the circles.
 *
 * Each mix of groups someone is in gets a patch with room for them: too small, and the circles grow or overlap more,
 * then it runs again. A mix that circles can't draw gets a tether instead, from a seat in the person's first group.
 */
fun layoutVenn(
    names: Map<String, String>,
    parentOf: Map<String, String>,
    groupsOf: Map<String, List<String>>,
    focus: String? = null,
    also: List<String> = emptyList()
): VennLayout {
    // shortcut: groups past MAX_GROUPS are left off the map; switch masks to bit sets if anyone gets that many.
    val ids = names.keys.take(MAX_GROUPS)
    val n = ids.size
    val idx = ids.withIndex().associate { (i, id) -> id to i }
    val par = IntArray(n) { g -> parentOf[ids[g]]?.let { idx[it] } ?: -1 }
    fun topOf(g: Int) = if (par[g] >= 0) par[g] else g
    fun own(g: Int) = (1L shl g) or if (par[g] >= 0) 1L shl par[g] else 0L
    val raw = groupsOf.mapValues { (_, gs) -> gs.mapNotNull { idx[it] } }
    val centred = focus != null
    val focusGs = raw[focus].orEmpty()
    val tops = if (centred) {
        focusGs.map(::topOf).distinct()
    } else {
        raw.values.flatten().map(::topOf).distinct().sorted()
    }
    if (tops.isEmpty()) return VennLayout.Empty
    val topSet = tops.toSet()
    val used = BooleanArray(n) { g -> topOf(g) in topSet && (par[g] < 0 || !centred || g in focusGs) }
    val people = raw.mapNotNull { (id, gs) ->
        val mapped = gs.map { g ->
            if (used[g]) {
                g
            } else if (used[topOf(g)]) {
                topOf(g)
            } else {
                -1
            }
        }.filter { it >= 0 }.distinct()
        // Being in a sub-group already puts someone in its parent; counting both would give them the same patch twice.
        val lgs = mapped.filter { g -> mapped.none { par[it] == g } }
        if (lgs.isEmpty()) return@mapNotNull null
        val top = lgs.map(::topOf).distinct()
        Member(id, lgs, top, lgs.fold(0L) { m, g -> m or own(g) }, top.fold(0L) { m, g -> m or (1L shl g) })
    }
    val focused = people.firstOrNull { it.id == focus }
    if (centred && focused == null) return VennLayout.Empty
    val subs = (0 until n).filter { g -> par[g] >= 0 && used[g] && people.any { g in it.gs } }
    val shared = Array(n) { IntArray(n) }
    people.forEach { p -> for (a in p.top) for (b in p.top) if (a != b) shared[a][b]++ }
    val size = IntArray(n) { g ->
        if (par[g] < 0) people.count { it.topMask and (1L shl g) != 0L } else people.count { g in it.gs }
    }

    // A focus view's circles all cover the centre, in ring order; past three, only neighbours overlap away from it.
    val order = if (centred && tops.size > 3) ringOrder(tops, people, shared) else tops
    fun wanted(p: Member) = !centred || order.size <= 3 || p.top.all { a -> p.top.all { b -> a == b || adjacent(order, a, b) } }

    val frac = FloatArray(n) { 0.45f }
    var growAll = 1f
    val grow = FloatArray(n) { 1f }
    val lensMul = Array(n) { FloatArray(n) { 1f } }
    val r = FloatArray(n)
    val hx = FloatArray(n)
    val hy = FloatArray(n)
    val lx = FloatArray(n)
    val ly = FloatArray(n)
    val pill = Array(n) { g -> labelSize(names.getValue(ids[g]), par[g] >= 0, centred && par[g] < 0) }
    val grid = Grid()
    var placed = false

    fun inside(x: Float, y: Float, g: Int, pad: Float = 0f) = hypot(x - hx[g], y - hy[g]) < r[g] - pad
    fun targetD(a: Int, b: Int, s: Int): Float {
        val want = (s * A0 * 1.6f + 400) * lensMul[a][b]
        var lo = abs(r[a] - r[b])
        var hi = r[a] + r[b]
        repeat(50) {
            val m = (lo + hi) / 2
            if (lensArea(r[a], r[b], m) > want) lo = m else hi = m
        }
        return min(lo, r[a] + r[b] - 2 * CLEAR - 6)
    }
    fun rimLabel(i: Int, out: Float): Boolean {
        for (da in RIM_TRIES) {
            val a = out + da
            val qx = hx[i] + cos(a) * (r[i] - 2)
            val qy = hy[i] + sin(a) * (r[i] - 2)
            if (tops.all { j -> j == i || hypot(qx - hx[j], qy - hy[j]) > r[j] + 16 }) {
                lx[i] = qx
                ly[i] = qy
                return true
            }
        }
        lx[i] = hx[i]
        ly[i] = hy[i] - r[i] + 2
        return false
    }
    fun placeSub(s: Int, done: List<Int>) {
        val p = par[s]
        val rs = r[s]
        val want = HashMap<Long, Float>()
        people.filter { s in it.gs }.forEach { q -> want[q.topMask] = (want[q.topMask] ?: 0f) + A0 * 1.6f }
        fun topAt(x: Float, y: Float): Long {
            var m = 0L
            for (g in tops) {
                val dx = x - hx[g]
                val dy = y - hy[g]
                if (dx * dx + dy * dy < r[g] * r[g]) m = m or (1L shl g)
            }
            return m
        }
        val lim = max(0f, r[p] - rs - 6)
        var bx = hx[p]
        var by = hy[p]
        var best = Float.NEGATIVE_INFINITY
        val cov = HashMap<Long, Float>()
        // Sampling scales with the circles, so a big map takes no longer to search than a small one.
        val sample = max(6f, rs / 8)
        fun score(cx: Float, cy: Float): Float? {
            val dx = cx - hx[p]
            val dy = cy - hy[p]
            val ok = dx * dx + dy * dy <= lim * lim &&
                hypot(cx - lx[p], cy - ly[p]) >= rs + 16 &&
                done.none { o -> hypot(cx - hx[o], cy - hy[o]) < rs + r[o] + 10 } &&
                !(centred && s in focused!!.gs && hypot(cx, cy) > rs - 20)
            if (!ok) return null
            cov.clear()
            var sx = -rs
            while (sx <= rs) {
                var sy = -rs
                while (sy <= rs) {
                    if (sx * sx + sy * sy <= rs * rs) {
                        val m = topAt(cx + sx, cy + sy)
                        cov[m] = (cov[m] ?: 0f) + sample * sample
                    }
                    sy += sample
                }
                sx += sample
            }
            var score = -hypot(dx, dy) * 0.5f
            for ((m, a) in cov) {
                val w = want[m]
                val multi = java.lang.Long.bitCount(m) > 1
                if (w != null) {
                    score += min(a, w) * if (multi) 4 else 1
                } else if (multi) {
                    score -= a
                }
            }
            return score
        }
        fun search(x0: Float, y0: Float, span: Float, step: Float) {
            var dx = -span
            while (dx <= span) {
                var dy = -span
                while (dy <= span) {
                    val sc = score(x0 + dx, y0 + dy)
                    if (sc != null && sc > best) {
                        best = sc
                        bx = x0 + dx
                        by = y0 + dy
                    }
                    dy += step
                }
                dx += step
            }
        }
        // A coarse pass over the parent, then a fine one round the best spot.
        val step = max(5f, lim / 10)
        search(hx[p], hy[p], lim, step)
        if (step > 5f) search(bx, by, step, step / 4)
        hx[s] = bx
        hy[s] = by
    }
    fun afterHubs() {
        val done = ArrayList<Int>()
        for (s in subs) {
            placeSub(s, done)
            done += s
        }
        for (s in subs) {
            val p = par[s]
            val dx = hx[s] - hx[p]
            val dy = hy[s] - hy[p]
            // A sub-group's name faces its parent's centre.
            val out = if (hypot(dx, dy) > 4) atan2(-dy, -dx) else (PI / 2).toFloat()
            lx[s] = hx[s]
            ly[s] = hy[s] - r[s]
            for (da in SUB_TRIES) {
                val a = out + da
                val qx = hx[s] + cos(a) * r[s]
                val qy = hy[s] + sin(a) * r[s]
                if (tops.all { j -> j == p || hypot(qx - hx[j], qy - hy[j]) > r[j] + 12 } && inside(qx, qy, p, 14f)) {
                    lx[s] = qx
                    ly[s] = qy
                    break
                }
            }
        }
        grid.build(tops, subs, centred, hx, hy, r, lx, ly, pill)
    }
    fun build() {
        for (g in 0 until n) {
            r[g] =
                (sqrt(size[g] * A0 / PI.toFloat()) + if (par[g] < 0) 16 else 14) * grow[g] * if (centred) 1f else growAll
        }
        if (centred) {
            hx.fill(0f)
            hy.fill(0f)
            val big = tops.maxOf { sqrt(size[it] * A0 / PI.toFloat()) + 16 } * growAll
            val k = order.size
            order.forEachIndexed { i, g ->
                r[g] = big
                val ang = if (k == 2) (if (i == 0) -PI / 2 else PI / 2).toFloat() else (-PI / 2 + i * 2 * PI / k).toFloat()
                if (k > 1) {
                    hx[g] = big * (1 - frac[g]) * cos(ang)
                    hy[g] = big * (1 - frac[g]) * sin(ang)
                }
                rimLabel(g, ang)
            }
            afterHubs()
            return
        }
        // Each round starts from the last one's places, so circles that grew only shift a little.
        fit(tops, shared, r, hx, hy, placed) { a, b -> targetD(a, b, shared[a][b]) }
        placed = true
        val mx = tops.map { hx[it] }.average().toFloat()
        val my = tops.map { hy[it] }.average().toFloat()
        for (g in tops) rimLabel(g, if (tops.size == 1) (-PI / 2).toFloat() else atan2(hy[g] - my, hx[g] - mx))
        afterHubs()
    }

    val byMask = LinkedHashMap<Long, MutableList<Member>>()
    people.filter { it !== focused }.forEach { byMask.getOrPut(it.mask) { ArrayList() } += it }
    fun bump(m: Long) {
        val before = grow.sum() + frac.sum() + lensMul.sumOf { it.sum().toDouble() }.toFloat() + growAll
        val gs = (0 until n).filter { m and (1L shl it) != 0L }
        val ss = gs.filter { par[it] >= 0 }
        val ts = gs.filter { par[it] < 0 }
        when {
            // Circles that meet in the middle: a bigger circle doesn't widen the overlap, a deeper one does.
            centred && ts.size > 1 -> {
                ts.forEach { frac[it] = min(frac[it] + 0.03f, 0.7f) }
                ss.forEach { grow[it] = min(1.6f, grow[it] * 1.04f) }
            }
            ss.isNotEmpty() -> {
                ss.forEach {
                    grow[it] = min(1.6f, grow[it] * 1.06f)
                    grow[par[it]] = min(1.6f, grow[par[it]] * 1.03f)
                }
                // A sub-group can only reach into its parent's overlap with another group if that overlap is deep enough.
                for (a in ts) for (b in ts) if (a != b) lensMul[a][b] = min(4f, lensMul[a][b] * 1.15f)
                if (centred) growAll = min(1.8f, growAll * 1.03f)
            }
            centred && ts.size == 1 -> growAll = min(1.8f, growAll * 1.05f)
            ts.size == 1 -> grow[ts[0]] = min(1.6f, grow[ts[0]] * 1.06f)
            else -> for (a in ts) for (b in ts) if (a != b) lensMul[a][b] = min(4f, lensMul[a][b] * 1.15f)
        }
        // Those circles are as big or deep as they go: grow every circle instead, which makes room in every patch.
        if (grow.sum() + frac.sum() + lensMul.sumOf { it.sum().toDouble() }.toFloat() + growAll ==
            before
        ) {
            growAll = min(3f, growAll * 1.05f)
        }
    }
    val tries = HashMap<Long, Int>()
    val ownMasks = (tops + subs).map(::own).toSet()
    fun retry(m: Long): Boolean {
        val k = tries[m] ?: 0
        // Growing always makes room in one group's own patch; only a mix of groups can be impossible.
        if (k >= TRIES && m !in ownMasks) return false
        tries[m] = k + 1
        bump(m)
        return true
    }
    for (round in 0 until ROUNDS) {
        build()
        var changed = false
        val need = LinkedHashMap<Long, Int>()
        for ((m, ppl) in byMask) {
            if (ppl[0].gs.size == 1) {
                need[m] = (need[m] ?: 0) + ppl.size
                continue
            }
            val fit = if (wanted(ppl[0])) min(ppl.size, grid.spots(m).size) else 0
            if (fit < ppl.size && wanted(ppl[0]) && retry(m)) {
                changed = true
            } else {
                // Whoever doesn't fit is tethered from a seat in their first group, so that group needs the room.
                ppl.drop(fit).forEach { p -> own(p.gs[0]).let { need[it] = (need[it] ?: 0) + 1 } }
            }
        }
        for ((m, k) in need) {
            if (grid.spots(m).size < k && retry(m)) changed = true
        }
        if (!changed) break
    }

    // Seat people: their exact patch first, then tethered people, then people in one group.
    val seats = LinkedHashMap<String, Point>()
    val bridges = ArrayList<Member>()
    for ((m, ppl) in byMask) {
        if (ppl[0].gs.size == 1) continue
        val sp = if (wanted(ppl[0])) grid.spots(m) else emptyList()
        ppl.forEachIndexed { k, p -> if (k < sp.size) seats[p.id] = sp[k] else bridges += p }
    }
    val free = (tops + subs).associateWith { grid.spots(own(it)).toMutableList() }
    val tethers = LinkedHashMap<String, List<String>>()
    for (p in bridges) {
        val home = p.gs[0]
        val sp = free.getValue(home)
        val seat = if (sp.isEmpty()) {
            spiral(hx[home], hy[home], bridges.indexOf(p))
        } else {
            sp.removeAt(
                sp.indices.minBy { k ->
                    p.gs.drop(1).sumOf { g -> max(0f, hypot(sp[k].x - hx[g], sp[k].y - hy[g]) - r[g]).toDouble() }
                }
            )
        }
        seats[p.id] = seat
        tethers[p.id] = p.gs.drop(1).filter { !inside(seat.x, seat.y, it) }.map { ids[it] }
    }
    for ((_, ppl) in byMask) {
        if (ppl[0].gs.size != 1) continue
        val g = ppl[0].gs[0]
        val sp = free.getValue(g)
        // Anyone past the grow caps goes on a spiral round the circle's centre, so no two share a spot.
        ppl.forEachIndexed { k, p -> seats[p.id] = sp.getOrNull(k) ?: spiral(hx[g], hy[g], k - sp.size) }
    }
    if (focused != null) seats[focused.id] = Point(0f, 0f)
    val bottom = grid.maxY
    also.forEachIndexed { k, id ->
        val row = k / ALSO_PER_ROW
        val cols = min(ALSO_PER_ROW, also.size - row * ALSO_PER_ROW)
        seats[id] = Point((k % ALSO_PER_ROW - (cols - 1) / 2f) * SEAT_GAP, bottom + 4 + row * SEAT_GAP)
    }
    val circles = LinkedHashMap<String, VennCircle>()
    for (g in tops + subs) {
        circles[ids[g]] = VennCircle(Point(hx[g], hy[g]), r[g], Point(lx[g], ly[g]), if (par[g] >= 0) ids[par[g]] else null)
    }
    return VennLayout(
        circles,
        seats,
        tethers.filterValues { it.isNotEmpty() },
        (tops + subs).associate { ids[it] to size[it] },
        if (also.isEmpty()) null else bottom + 4
    )
}

/**
 * Moves [tops] so each pair that shares people has its centres [want] apart, and each pair that doesn't is at least
 * 14 apart. With [warm] it starts from where the circles are; otherwise it places them one by one, busiest first, each
 * where it best fits those already placed. Then it descends the squared error until it stops improving.
 */
private fun fit(
    tops: List<Int>,
    shared: Array<IntArray>,
    r: FloatArray,
    hx: FloatArray,
    hy: FloatArray,
    warm: Boolean,
    want: (Int, Int) -> Float
) {
    val k = tops.size
    val sh = Array(k) { i -> BooleanArray(k) { j -> i != j && shared[tops[i]][tops[j]] > 0 } }
    val t = Array(k) { i ->
        FloatArray(k) { j ->
            if (i == j) {
                0f
            } else if (sh[i][j]) {
                want(tops[i], tops[j])
            } else {
                r[tops[i]] + r[tops[j]] + 14
            }
        }
    }
    val x = FloatArray(k) { hx[tops[it]] }
    val y = FloatArray(k) { hy[tops[it]] }
    fun err(i: Int, j: Int, xi: Float, yi: Float): Float {
        val e = hypot(xi - x[j], yi - y[j]) - t[i][j]
        return if (sh[i][j] || e < 0) e * e else 0f
    }
    if (!warm) {
        val busiest = (0 until k).sortedWith(
            compareByDescending<Int> { i -> (0 until k).sumOf { j -> shared[tops[i]][tops[j]] } }.thenByDescending { r[tops[it]] }
        )
        x[busiest[0]] = 0f
        y[busiest[0]] = 0f
        for (n in 1 until k) {
            val i = busiest[n]
            val done = busiest.take(n)
            var best = Float.MAX_VALUE
            for (j in done) {
                for (a in 0 until 24) {
                    val ang = (a * PI / 12).toFloat()
                    val cx = x[j] + t[i][j] * cos(ang)
                    val cy = y[j] + t[i][j] * sin(ang)
                    // The small pull to the middle keeps groups that share no one close to the rest.
                    val e = done.sumOf { o -> err(i, o, cx, cy).toDouble() }.toFloat() + 0.01f * (cx * cx + cy * cy)
                    if (e < best) {
                        best = e
                        x[i] = cx
                        y[i] = cy
                    }
                }
            }
        }
    }
    fun total() = (0 until k).sumOf { i -> (i + 1 until k).sumOf { j -> err(i, j, x[i], y[i]).toDouble() } }
    var lr = 0.05f
    var cur = total()
    val gx = FloatArray(k)
    val gy = FloatArray(k)
    var steps = 0
    while (steps++ < 400) {
        gx.fill(0f)
        gy.fill(0f)
        for (i in 0 until k) {
            for (j in i + 1 until k) {
                val dx = x[i] - x[j]
                val dy = y[i] - y[j]
                val d = max(hypot(dx, dy), 0.01f)
                val e = d - t[i][j]
                if (!sh[i][j] && e >= 0) continue
                val f = 2 * e / d
                gx[i] += f * dx
                gy[i] += f * dy
                gx[j] -= f * dx
                gy[j] -= f * dy
            }
        }
        for (i in 0 until k) {
            x[i] -= lr * gx[i]
            y[i] -= lr * gy[i]
        }
        val next = total()
        if (next > cur) {
            for (i in 0 until k) {
                x[i] += lr * gx[i]
                y[i] += lr * gy[i]
            }
            lr /= 2
            if (lr < 1e-4f) break
        } else {
            lr *= 1.2f
            val flat = cur - next < 1e-3
            cur = next
            if (flat) break
        }
    }
    tops.forEachIndexed { i, g ->
        hx[g] = x[i]
        hy[g] = y[i]
    }
}

private val RIM_TRIES =
    floatArrayOf(0f, 0.3f, -0.3f, 0.6f, -0.6f, 0.9f, -0.9f, 1.2f, -1.2f, 1.6f, -1.6f, 2f, -2f, 2.5f, -2.5f, PI.toFloat())
private val SUB_TRIES = floatArrayOf(0f, 0.4f, -0.4f, 0.8f, -0.8f, 1.2f, -1.2f, 1.6f, -1.6f, PI.toFloat())

/** The [k]th spot on a spiral round (x, y), [SEAT_GAP] apart. */
private fun spiral(x: Float, y: Float, k: Int): Point {
    val d = SEAT_GAP * sqrt(k.toFloat())
    val a = k * 2.4f
    return Point(x + d * cos(a), y + d * sin(a))
}

private fun adjacent(order: List<Int>, a: Int, b: Int): Boolean {
    val i = order.indexOf(a)
    val j = order.indexOf(b)
    if (i < 0 || j < 0) return false
    val d = abs(i - j)
    return d == 1 || d == order.size - 1
}

/**
 * The cyclic order of [ring] that puts the most people's groups side by side, then the
 * most shared people between neighbours. Every order up to 8 groups, a 2-opt search above that.
 */
private fun ringOrder(ring: List<Int>, people: List<Member>, shared: Array<IntArray>): List<Int> {
    if (ring.size <= 2) return ring
    // People with the same groups score the same, so count each mix once.
    val mixes = people.filter { it.top.size > 1 }.groupingBy { it.top }.eachCount()
    fun score(o: List<Int>): Long {
        fun near(a: Int, b: Int) = a == b || adjacent(o, a, b)
        val fits = mixes.entries.sumOf { (top, k) -> if (top.all { a -> top.all { b -> near(a, b) } }) k else 0 }
        val w = o.indices.sumOf { k -> shared[o[k]][o[(k + 1) % o.size]] }
        return fits.toLong() * 1_000_000 + w
    }
    if (ring.size <= 8) {
        var best = ring
        var bestScore = Long.MIN_VALUE
        permutations(ring.drop(1)).forEach { rest ->
            // Each cycle and its mirror image are the same layout; try one of them.
            if (rest.size > 1 && rest.first() > rest.last()) return@forEach
            val o = listOf(ring[0]) + rest
            val s = score(o)
            if (s > bestScore) {
                bestScore = s
                best = o
            }
        }
        return best
    }
    val o = ring.toMutableList()
    var bestScore = score(o)
    var improved = true
    var passes = 0
    while (improved && passes++ < 50) {
        improved = false
        for (i in 1 until o.size - 1) {
            for (j in i + 1 until o.size) {
                o.subList(i, j + 1).reverse()
                val s = score(o)
                if (s > bestScore) {
                    bestScore = s
                    improved = true
                } else {
                    o.subList(i, j + 1).reverse()
                }
            }
        }
    }
    return o
}

private fun permutations(xs: List<Int>): Sequence<List<Int>> = if (xs.size <= 1) {
    sequenceOf(xs)
} else {
    xs.asSequence().flatMapIndexed { i, x -> permutations(xs.take(i) + xs.drop(i + 1)).map { listOf(x) + it } }
}

/**
 * The map sampled every [STEP] units: each cell holds the set of circles it's inside (-1 under a name pill or the
 * focused person), and how far it is from the edge of that patch.
 */
private class Grid {
    var minX = 0f
    var minY = 0f
    var maxY = 0f
    private var w = 0
    private var h = 0
    private var cells = LongArray(0)
    private var clear = FloatArray(0)

    // Each patch's bounding box in cells (min x, min y, max x, max y) and its deepest cell.
    private val box = HashMap<Long, IntArray>()
    private val cache = HashMap<Long, List<Point>>()

    private fun x(i: Int) = minX + (i % w) * STEP
    private fun y(i: Int) = minY + (i / w) * STEP

    fun build(
        tops: List<Int>,
        subs: List<Int>,
        centred: Boolean,
        hx: FloatArray,
        hy: FloatArray,
        r: FloatArray,
        lx: FloatArray,
        ly: FloatArray,
        pill: Array<Point>
    ) {
        minX = tops.minOf { hx[it] - r[it] } - 30
        minY = tops.minOf { hy[it] - r[it] } - 30
        val maxX = tops.maxOf { hx[it] + r[it] } + 30
        maxY = tops.maxOf { hy[it] + r[it] } + 30
        w = ceil((maxX - minX) / STEP).toInt()
        h = ceil((maxY - minY) / STEP).toInt()
        cells = LongArray(w * h)
        clear = FloatArray(w * h) { Float.MAX_VALUE }
        box.clear()
        cache.clear()
        val drawn = tops + subs

        // Each shape only touches the cells in its own box, so a round costs the circles' area, not the map's.
        fun box(x0: Float, y0: Float, x1: Float, y1: Float, f: (Int, Float, Float) -> Unit) {
            for (cy in max(0, ceil((y0 - minY) / STEP).toInt())..min(h - 1, floor((y1 - minY) / STEP).toInt())) {
                for (cx in max(0, ceil((x0 - minX) / STEP).toInt())..min(w - 1, floor((x1 - minX) / STEP).toInt())) {
                    f(cy * w + cx, minX + cx * STEP, minY + cy * STEP)
                }
            }
        }
        for (g in drawn) {
            val rr = r[g] * r[g]
            val bit = 1L shl g
            box(hx[g] - r[g], hy[g] - r[g], hx[g] + r[g], hy[g] + r[g]) { i, px, py ->
                val dx = px - hx[g]
                val dy = py - hy[g]
                if (dx * dx + dy * dy < rr) cells[i] = cells[i] or bit
            }
        }
        // Name pills and the focused person: no one is seated under them.
        for (g in drawn) {
            val pw = pill[g].x / 2 + 6
            val ph = pill[g].y / 2 + 8
            box(lx[g] - pw + 0.01f, ly[g] - ph + 0.01f, lx[g] + pw - 0.01f, ly[g] + ph - 0.01f) { i, _, _ -> cells[i] = -1 }
        }
        if (centred) box(-24f, -24f, 24f, 24f) { i, px, py -> if (px * px + py * py < 576) cells[i] = -1 }
        // Distance to the patch's edge: zero on the edge, then two chamfer passes within the same patch.
        for (i in cells.indices) {
            val m = cells[i]
            if (m <= 0) continue
            val cx = i % w
            val cy = i / w
            val edge = cx == 0 ||
                cy == 0 ||
                cx == w - 1 ||
                cy == h - 1 ||
                cells[i - 1] != m ||
                cells[i + 1] != m ||
                cells[i - w] != m ||
                cells[i + w] != m
            if (edge) clear[i] = 0f
        }
        val d = STEP * sqrt(2f)
        fun relax(i: Int, j: Int, cost: Float) {
            if (cells[j] == cells[i] && clear[j] + cost < clear[i]) clear[i] = clear[j] + cost
        }
        for (cy in 1 until h - 1) {
            for (cx in 1 until w - 1) {
                val i = cy * w + cx
                if (cells[i] <= 0) continue
                relax(i, i - 1, STEP)
                relax(i, i - w, STEP)
                relax(i, i - w - 1, d)
                relax(i, i - w + 1, d)
            }
        }
        for (cy in h - 2 downTo 1) {
            for (cx in w - 2 downTo 1) {
                val i = cy * w + cx
                if (cells[i] <= 0) continue
                relax(i, i + 1, STEP)
                relax(i, i + w, STEP)
                relax(i, i + w + 1, d)
                relax(i, i + w - 1, d)
            }
        }
        var last = 0L
        var b = IntArray(0)
        for (i in cells.indices) {
            val m = cells[i]
            if (m <= 0) continue
            // Neighbouring cells are nearly always in the same patch, so look it up only when it changes.
            if (m != last) {
                last = m
                b = box.getOrPut(m) { intArrayOf(w, h, -1, -1, i) }
            }
            if (clear[i] > clear[b[4]]) b[4] = i
            b[0] = min(b[0], i % w)
            b[1] = min(b[1], i / w)
            b[2] = max(b[2], i % w)
            b[3] = max(b[3], i / w)
        }
    }

    /** Seats in patch [m] on a hex grid [SEAT_GAP] apart, each with room round it, nearest the patch's deepest point first. */
    fun spots(m: Long): List<Point> = cache.getOrPut(m) {
        val deep = box[m]?.get(4) ?: return@getOrPut emptyList()
        if (clear[deep] < CLEAR) return@getOrPut emptyList()
        val cx = x(deep)
        val cy = y(deep)
        fun ok(px: Float, py: Float): Boolean {
            val gx = ((px - minX) / STEP).roundToInt()
            val gy = ((py - minY) / STEP).roundToInt()
            if (gx < 0 || gy < 0 || gx >= w || gy >= h) return false
            val i = gy * w + gx
            return cells[i] == m && clear[i] >= CLEAR
        }
        val rowH = SEAT_GAP * sqrt(3f) / 2
        val b = box.getValue(m)
        val row0 = floor((minY + b[1] * STEP - cy - rowH) / rowH).toInt()
        val row1 = ceil((minY + b[3] * STEP - cy) / rowH).toInt()
        val col0 = floor((minX + b[0] * STEP - cx - SEAT_GAP * 1.5f) / SEAT_GAP).toInt()
        val col1 = ceil((minX + b[2] * STEP - cx) / SEAT_GAP).toInt()
        var best = emptyList<Point>()
        var ox = 0f
        while (ox < SEAT_GAP) {
            var oy = 0f
            while (oy < rowH) {
                val pts = ArrayList<Point>()
                for (row in row0..row1) {
                    val py = cy + oy + row * rowH
                    for (col in col0..col1) {
                        val px = cx + ox + col * SEAT_GAP + if (row and 1 != 0) SEAT_GAP / 2 else 0f
                        if (ok(px, py)) pts += Point(px, py)
                    }
                }
                if (pts.size > best.size) best = pts
                oy += rowH / 5
            }
            ox += SEAT_GAP / 5
        }
        best.sortedBy { hypot(it.x - cx, it.y - cy) }
    }
}
