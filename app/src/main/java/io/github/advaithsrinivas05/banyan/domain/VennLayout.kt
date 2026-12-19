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

/** How far a person's name reaches below their bubble, and to each side of its middle. */
const val NAME_DROP = 18f
const val NAME_HALF = 27f
private const val A0 = SEAT_GAP * SEAT_GAP
private const val CLEAR = 17f

// How far the ring of group colours reaches past the bubble.
private const val RING = 5.5f

private const val STEP = 4f
private const val ROUNDS = 40

// A mix of groups that still has no room after this many bumps is tethered instead of growing every circle further.
private const val TRIES = 12
private const val ALSO_PER_ROW = 8

// A cluster of sub-groups this far clear of other circles has room enough; past it the nearest spot wins.
private const val ROOM = 30f
private const val GAP = 10f
private const val SUB_MIN = 30f
private const val MAX_GROW = 2f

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

private class Member(val id: String, val gs: List<Int>, val top: List<Int>, val mask: Long, val topMask: Long, val crossing: Boolean)

/**
 * Lays out [groupsOf] (person to their groups) as overlapping circles. [names] lists the groups that may be drawn, in a
 * stable order; [parentOf] maps a sub-group to its top-level parent, and sub-groups are drawn inside it, one level deep.
 *
 * Built inside out. Each main group's sub-groups are packed first, overlapping only where they
 * share people, and the main group is sized round them and its other members. Then the main groups are moved until
 * each pair overlaps by about as much as the people they share need, and each set of sub-groups is turned to keep
 * clear of the other main groups. Someone in a sub-group and another main group sits where the main groups overlap,
 * tethered to their sub-groups. With a [focus], only that person's groups are drawn, by the same rules; sub-groups
 * they aren't in count as the parent. [also] go in a row under the circles.
 *
 * Each mix of groups someone is in gets a patch with room for them: too small, and the circle that owns it grows or
 * overlaps more, then it runs again. A mix that circles can't draw gets a tether instead, from a seat in the person's
 * first group. No one is ever seated in a circle they aren't in: if there's no room at all, they go outside every
 * circle, tethered to their groups.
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
    val focusGs = raw[focus].orEmpty()
    val tops = (if (focus == null) raw.values.flatten() else focusGs).map(::topOf).distinct().sorted()
    if (tops.isEmpty()) return VennLayout.Empty
    val topSet = tops.toSet()
    val used = BooleanArray(n) { g -> topOf(g) in topSet && (par[g] < 0 || focus == null || g in focusGs) }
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
        val topMask = top.fold(0L) { m, g -> m or (1L shl g) }
        // A sub-group stays inside its parent, so someone also in another main group sits where the
        // main groups overlap, outside the sub-group.
        val crossing = top.size > 1 && lgs.any { par[it] >= 0 }
        Member(id, lgs, top, if (crossing) topMask else lgs.fold(0L) { m, g -> m or own(g) }, topMask, crossing)
    }.sortedByDescending { it.id == focus } // The focused person gets first pick of the seats.
    val subs = (0 until n).filter { g -> par[g] >= 0 && used[g] && people.any { g in it.gs } }
    val subsOf = tops.associateWith { t -> subs.filter { par[it] == t } }
    val shared = Array(n) { IntArray(n) }
    people.forEach { p -> for (a in p.top) for (b in p.top) if (a != b) shared[a][b]++ }
    // Sub-groups are sized and overlapped for the people seated inside them, which leaves out crossing people.
    val inner = Array(n) { IntArray(n) }
    people.filter { !it.crossing }.forEach { p ->
        for (a in p.gs) for (b in p.gs) if (a != b && par[a] >= 0 && par[b] >= 0) inner[a][b]++
    }
    val size = IntArray(n) { g ->
        if (par[g] < 0) people.count { it.topMask and (1L shl g) != 0L } else people.count { g in it.gs }
    }
    val seated = IntArray(n) { g -> people.count { g in it.gs && !it.crossing } }
    // People in a main group who sit outside all of its sub-groups.
    val direct = IntArray(n) { t -> people.count { t in it.top && (it.crossing || it.gs.none { g -> par[g] == t }) } }

    val grow = FloatArray(n) { 1f }
    val lensMul = Array(n) { FloatArray(n) { 1f } }
    val r = FloatArray(n)
    val hx = FloatArray(n)
    val hy = FloatArray(n)
    val lx = FloatArray(n)
    val ly = FloatArray(n)
    // A sub-group's centre relative to its cluster's centre, and each cluster's radius.
    val sx = FloatArray(n)
    val sy = FloatArray(n)
    val rc = FloatArray(n)
    val pill = Array(n) { g -> labelSize(names.getValue(ids[g]), par[g] >= 0, focus != null && par[g] < 0) }
    val grid = Grid()
    var placed = false
    val cramped = ArrayList<Int>()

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

    // Packs [t]'s sub-groups as a small Venn of their own, then centres them on their enclosing circle.
    fun packSubs(t: Int) {
        val ss = subsOf.getValue(t)
        if (ss.size == 1) {
            sx[ss[0]] = 0f
            sy[ss[0]] = 0f
            rc[t] = r[ss[0]]
            return
        }
        fit(ss, inner, r, hx, hy, false) { a, b -> targetD(a, b, inner[a][b]) }
        var cx = ss.map { hx[it] }.average().toFloat()
        var cy = ss.map { hy[it] }.average().toFloat()
        // Badoiu-Clarkson: step toward the farthest point by less each time, which settles on the enclosing circle.
        for (i in 1..80) {
            val far = ss.maxBy { hypot(hx[it] - cx, hy[it] - cy) + r[it] }
            val d = hypot(hx[far] - cx, hy[far] - cy)
            val px = if (d < 1e-3f) hx[far] + r[far] else hx[far] + (hx[far] - cx) / d * r[far]
            val py = if (d < 1e-3f) hy[far] else hy[far] + (hy[far] - cy) / d * r[far]
            cx += (px - cx) / (i + 1)
            cy += (py - cy) / (i + 1)
        }
        rc[t] = ss.maxOf { hypot(hx[it] - cx, hy[it] - cy) + r[it] }
        for (g in ss) {
            sx[g] = hx[g] - cx
            sy[g] = hy[g] - cy
        }
    }

    // Turns and shifts [t]'s sub-groups inside it to keep clear of the other main groups and its name; false if they
    // can't keep [GAP] clear.
    fun orient(t: Int): Boolean {
        val ss = subsOf.getValue(t)
        val lim = max(0f, r[t] - rc[t] - 6)
        var best = Float.NEGATIVE_INFINITY
        var bx = 0f
        var by = 0f
        var ba = 0f
        for (ring in 0..4) {
            val d = lim * ring / 4
            for (k in 0 until if (ring == 0) 1 else 12) {
                val ox = d * cos(k * PI.toFloat() / 6)
                val oy = d * sin(k * PI.toFloat() / 6)
                for (a in 0 until 24) {
                    val ang = a * PI.toFloat() / 12
                    val c = cos(ang)
                    val s = sin(ang)
                    // Past ROOM more space doesn't help, so the nearest, least turned spot wins.
                    var m = ROOM
                    for (g in ss) {
                        val x = hx[t] + ox + c * sx[g] - s * sy[g]
                        val y = hy[t] + oy + s * sx[g] + c * sy[g]
                        for (q in tops) if (q != t) m = min(m, hypot(x - hx[q], y - hy[q]) - r[q] - r[g])
                        m = min(m, hypot(x - lx[t], y - ly[t]) - r[g] - 16)
                    }
                    if (m > best) {
                        best = m
                        bx = ox
                        by = oy
                        ba = ang
                    }
                }
            }
        }
        val c = cos(ba)
        val s = sin(ba)
        for (g in ss) {
            hx[g] = hx[t] + bx + c * sx[g] - s * sy[g]
            hy[g] = hy[t] + by + s * sx[g] + c * sy[g]
        }
        return best >= GAP
    }

    fun subLabels() {
        // Names already placed, so sub-groups that both face their parent's centre don't put their names on each other.
        val taken = tops.toMutableList()
        fun clear(g: Int, x: Float, y: Float) = taken.none { o ->
            abs(x - lx[o]) < (pill[g].x + pill[o].x) / 2 + 4 && abs(y - ly[o]) < (pill[g].y + pill[o].y) / 2 + 4
        }
        for (s in subs) {
            val p = par[s]
            val sibs = subs.filter { it != s && par[it] == p }
            // A lone sub-group's name faces its parent's centre; with siblings it faces away from them, so it isn't
            // read as theirs.
            val dx = if (sibs.isEmpty()) hx[p] - hx[s] else hx[s] - sibs.map { hx[it] }.average().toFloat()
            val dy = if (sibs.isEmpty()) hy[p] - hy[s] else hy[s] - sibs.map { hy[it] }.average().toFloat()
            val out = if (hypot(dx, dy) > 4) atan2(dy, dx) else (PI / 2).toFloat()
            lx[s] = hx[s]
            ly[s] = hy[s] - r[s]
            for (da in SUB_TRIES) {
                val a = out + da
                val qx = hx[s] + cos(a) * r[s]
                val qy = hy[s] + sin(a) * r[s]
                if (tops.all { j -> j == p || hypot(qx - hx[j], qy - hy[j]) > r[j] + 12 } &&
                    sibs.all { o -> hypot(qx - hx[o], qy - hy[o]) > r[o] + 8 } &&
                    inside(qx, qy, p, max(14f, pill[s].x / 2 + 4)) &&
                    clear(s, qx, qy)
                ) {
                    lx[s] = qx
                    ly[s] = qy
                    break
                }
            }
            taken += s
        }
        grid.build(tops, subs, hx, hy, r, lx, ly, pill)
    }
    fun build() {
        for (g in subs) r[g] = max(SUB_MIN, sqrt(seated[g] * A0 / PI.toFloat()) + 14) * grow[g]
        cramped.clear()
        for (t in tops) {
            val base = if (subsOf.getValue(t).isEmpty()) {
                sqrt(size[t] * A0 / PI.toFloat()) + 16
            } else {
                // Built round its sub-groups, a parent can't end up smaller than they need.
                packSubs(t)
                max(sqrt(rc[t] * rc[t] + direct[t] * A0 * 1.6f / PI.toFloat()) + 16, rc[t] + 24)
            }
            r[t] = base * grow[t]
        }
        // Each round starts from the last one's places, so circles that grew only shift a little.
        fit(tops, shared, r, hx, hy, placed) { a, b -> targetD(a, b, shared[a][b]) }
        placed = true
        val mx = tops.map { hx[it] }.average().toFloat()
        val my = tops.map { hy[it] }.average().toFloat()
        for (g in tops) rimLabel(g, if (tops.size == 1) (-PI / 2).toFloat() else atan2(hy[g] - my, hx[g] - mx))
        for (t in tops) if (subsOf.getValue(t).isNotEmpty() && !orient(t)) cramped += t
        subLabels()
    }

    val byMask = LinkedHashMap<Long, MutableList<Member>>()
    people.forEach { byMask.getOrPut(it.mask) { ArrayList() } += it }
    // Makes more room in patch [m] by growing or deepening only the circles that own it; false once they're capped.
    fun bump(m: Long): Boolean {
        val gs = (0 until n).filter { m and (1L shl it) != 0L }
        val ss = gs.filter { par[it] >= 0 }
        val ts = gs.filter { par[it] < 0 }
        var changed = false
        fun up(g: Int, k: Float) {
            if (grow[g] < MAX_GROW) {
                grow[g] = min(MAX_GROW, grow[g] * k)
                changed = true
            }
        }
        fun deepen(xs: List<Int>) {
            for (a in xs) {
                for (b in xs) {
                    if (a != b && lensMul[a][b] < 4f) {
                        lensMul[a][b] = min(4f, lensMul[a][b] * 1.15f)
                        changed = true
                    }
                }
            }
        }
        when {
            // A sub-group's own patch or an overlap of two: its parent is sized round it, so it grows with it.
            ss.isNotEmpty() -> {
                ss.forEach { up(it, 1.06f) }
                deepen(ss)
            }
            ts.size == 1 -> up(ts[0], 1.06f)
            else -> deepen(ts)
        }
        return changed
    }
    val tries = HashMap<Long, Int>()
    fun retry(m: Long): Boolean {
        val k = tries[m] ?: 0
        if (k >= TRIES) return false
        tries[m] = k + 1
        return bump(m)
    }
    for (round in 0 until ROUNDS) {
        build()
        var changed = false
        // Sub-groups that can't keep clear of the groups their parent overlaps need a bigger parent.
        for (t in cramped) {
            if (grow[t] < MAX_GROW) {
                grow[t] = min(MAX_GROW, grow[t] * 1.06f)
                changed = true
            }
        }
        val need = LinkedHashMap<Long, Int>()
        for ((m, ppl) in byMask) {
            if (ppl[0].gs.size == 1) {
                need[m] = (need[m] ?: 0) + ppl.size
                continue
            }
            val fit = min(ppl.size, grid.spots(m).size)
            if (fit < ppl.size && retry(m)) {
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
        val sp = grid.spots(m)
        ppl.forEachIndexed { k, p -> if (k < sp.size) seats[p.id] = sp[k] else bridges += p }
    }
    val tethers = LinkedHashMap<String, List<String>>()
    for (p in people) if (p.crossing && p.id in seats) tethers[p.id] = p.gs.filter { par[it] >= 0 }.map { ids[it] }
    val free = (tops + subs).associateWith { grid.spots(own(it)).toMutableList() }
    // Anyone no patch has room for goes outside every circle and name, as near their first group as there's space.
    val outside = ArrayList<Point>()
    fun seatOutside(p: Member) {
        val g = p.gs[0]
        var d = r[g] + SEAT_GAP
        while (true) {
            val k = ceil(2 * PI.toFloat() * d / SEAT_GAP).toInt()
            for (i in 0 until k) {
                val x = hx[g] + d * cos(i * 2 * PI.toFloat() / k)
                val y = hy[g] + d * sin(i * 2 * PI.toFloat() / k)
                val clear = (tops + subs).all { o ->
                    !inside(x, y, o, -CLEAR) &&
                        (abs(x - lx[o]) > pill[o].x / 2 + NAME_HALF || abs(y - ly[o]) > pill[o].y / 2 + BUBBLE + NAME_DROP)
                }
                if (clear && outside.none { hypot(x - it.x, y - it.y) < SEAT_GAP }) {
                    outside += Point(x, y)
                    seats[p.id] = outside.last()
                    tethers[p.id] = p.gs.map { ids[it] }
                    return
                }
            }
            d += SEAT_GAP / 2
        }
    }
    for (p in bridges) {
        val sp = free.getValue(p.gs[0])
        if (sp.isEmpty()) {
            seatOutside(p)
            continue
        }
        val seat = sp.removeAt(
            sp.indices.minBy { k ->
                p.gs.drop(1).sumOf { g -> max(0f, hypot(sp[k].x - hx[g], sp[k].y - hy[g]) - r[g]).toDouble() }
            }
        )
        seats[p.id] = seat
        tethers[p.id] = p.gs.drop(1).filter { !inside(seat.x, seat.y, it) }.map { ids[it] }
    }
    for ((_, ppl) in byMask) {
        if (ppl[0].gs.size != 1) continue
        val sp = free.getValue(ppl[0].gs[0])
        ppl.forEachIndexed { k, p -> if (k < sp.size) seats[p.id] = sp[k] else seatOutside(p) }
    }
    val bottom = max(grid.maxY, outside.maxOfOrNull { it.y + SEAT_GAP } ?: grid.maxY)
    val middle = (tops.minOf { hx[it] - r[it] } + tops.maxOf { hx[it] + r[it] }) / 2
    also.forEachIndexed { k, id ->
        val row = k / ALSO_PER_ROW
        val cols = min(ALSO_PER_ROW, also.size - row * ALSO_PER_ROW)
        seats[id] = Point(middle + (k % ALSO_PER_ROW - (cols - 1) / 2f) * SEAT_GAP, bottom + 4 + row * SEAT_GAP)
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

/**
 * The map sampled every [STEP] units: each cell holds the set of circles it's inside (-1 under a name pill), and how
 * far it is from the edge of that patch.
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
        // No one is seated under a name pill, nor so close above or beside it that their own name runs into it. Seats
        // already keep CLEAR of these cells, to the nearest half step.
        for (g in drawn) {
            val pw = pill[g].x / 2 + NAME_HALF - CLEAR + STEP / 2
            val above = pill[g].y / 2 + BUBBLE + NAME_DROP - CLEAR + STEP / 2
            val below = pill[g].y / 2 + BUBBLE + RING - CLEAR + STEP / 2
            box(lx[g] - pw + 0.01f, ly[g] - above + 0.01f, lx[g] + pw - 0.01f, ly[g] + below - 0.01f) { i, _, _ -> cells[i] = -1 }
        }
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
