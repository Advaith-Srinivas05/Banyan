package io.github.advaithsrinivas05.banyan.domain

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VennLayoutTest {
    // The sample from the design prototype: six groups, Design team inside Work, Hostel inside College.
    private val names = linkedMapOf(
        "work" to "Work",
        "college" to "College",
        "school" to "School",
        "climb" to "Climbing",
        "gym" to "Gym",
        "book" to "Book club",
        "design" to "Design team",
        "hostel" to "Hostel"
    )
    private val parents = mapOf("design" to "work", "hostel" to "college")
    private val sample = linkedMapOf(
        "Arjun" to listOf("school"), "Priya" to listOf("school"), "Kiran" to listOf("school"), "Nisha" to listOf("school"),
        "Omar" to listOf("school"), "Neha" to listOf("school", "hostel"), "Rahul" to listOf("college", "school"),
        "Vikram" to listOf("school", "work"), "Aisha" to listOf("hostel"), "Ben" to listOf("hostel"), "Chitra" to listOf("college"),
        "Dan" to listOf("college"), "Kavya" to listOf("work", "college"), "Leo" to listOf("design", "college"),
        "Sam" to listOf("college", "work"), "Zoe" to listOf("climb", "college"), "Raj" to listOf("college", "work", "climb"),
        "Dev" to listOf("design"), "Meera" to listOf("design"), "Tara" to listOf("design"), "Ravi" to listOf("work"),
        "Hugo" to listOf("work"), "Ana" to listOf("gym", "work"), "Ishan" to listOf("work", "book"), "Maya" to listOf("gym"),
        "Jon" to listOf("gym"), "Lila" to listOf("gym"), "Anu" to listOf("climb", "gym"), "Theo" to listOf("gym", "climb"),
        "Ivy" to listOf("climb"), "Kabir" to listOf("climb"), "Noor" to listOf("climb"), "Ella" to listOf("book"),
        "Farid" to listOf("book"), "Gita" to listOf("book")
    )

    // The groups map example: PSBB with sub-groups gng4 and gng. Ku is in both; Rohan, Cheeba, Vishwas and Asha are
    // also in another main group.
    private val psbbNames = linkedMapOf("psbb" to "PSBB", "college" to "College", "gym" to "Gym", "gng4" to "gng4", "gng" to "gng")
    private val psbbParents = mapOf("gng4" to "psbb", "gng" to "psbb")
    private val psbb = linkedMapOf(
        "Anand" to listOf("psbb"), "Divya" to listOf("psbb"), "Arjun" to listOf("gng4"), "Ku" to listOf("gng4", "gng"),
        "Cheeba" to listOf("college", "gng4"), "Vishwas" to listOf("gng4", "gym"), "Rohan" to listOf("college", "gng"),
        "Asha" to listOf("college", "gng"), "Meera" to listOf("gng"), "Sid" to listOf("gng"), "Tara" to listOf("college"),
        "Nikhil" to listOf("college"), "Leela" to listOf("college"), "Sam" to listOf("gym"), "Joe" to listOf("gym")
    )

    private fun inside(l: VennLayout, at: Point) = l.circles.filterValues { hypot(at.x - it.centre.x, at.y - it.centre.y) < it.radius }.keys

    /** Everyone not tethered sits inside exactly their own circles (a sub-group's people inside its parent too). */
    private fun assertInOwnCircles(
        l: VennLayout,
        groupsOf: Map<String, List<String>>,
        parents: Map<String, String> = this.parents,
        mapGroup: (String) -> String = { it }
    ) {
        for ((id, gs) in groupsOf) {
            if (id in l.tethers) continue
            val own = gs.map(mapGroup).flatMap { listOfNotNull(it, parents[it]) }.filter { it in l.circles }.toSet()
            assertEquals(id, own, inside(l, l.seats.getValue(id)))
        }
    }

    /** Someone in a sub-group and another main group sits inside exactly their main groups, tethered to the sub-groups. */
    private fun assertCrossing(l: VennLayout, id: String, gs: List<String>, parents: Map<String, String>) {
        val tops = gs.map { parents[it] ?: it }.toSet()
        assertEquals(id, tops, inside(l, l.seats.getValue(id)))
        assertEquals(id, gs.filter { it in parents }, l.tethers[id])
    }

    /** Every sub-group sits inside its parent and clear of every other main group. */
    private fun assertNested(l: VennLayout) {
        for ((id, c) in l.circles) {
            val p = l.circles[c.parent ?: continue]!!
            assertTrue(id, hypot(c.centre.x - p.centre.x, c.centre.y - p.centre.y) + c.radius <= p.radius + 0.5f)
            for ((q, o) in l.circles) {
                if (q == c.parent || o.parent != null) continue
                assertTrue("$id in $q", hypot(c.centre.x - o.centre.x, c.centre.y - o.centre.y) >= c.radius + o.radius)
            }
        }
    }

    private fun assertApart(l: VennLayout) {
        val seats = l.seats.values.toList()
        for (i in seats.indices) {
            for (j in i + 1 until seats.size) {
                assertTrue(
                    "${l.seats.entries.filter { it.value == seats[i] || it.value == seats[j] }}",
                    hypot(seats[i].x - seats[j].x, seats[i].y - seats[j].y) >= 2 * BUBBLE
                )
            }
        }
    }

    /** No group's name touches a person's bubble and ring, or the name under it. */
    private fun assertNamesClear(l: VennLayout, names: Map<String, String>, focus: Boolean = false) {
        for ((g, c) in l.circles) {
            val size = labelSize(names.getValue(g), c.parent != null, focus && c.parent == null)
            val end = size.y / 2

            // Both names have round ends, so each is a line with a thickness.
            fun gap(x: Float, y: Float, half: Float, thick: Float) =
                hypot(maxOf(0f, abs(x - c.label.x) - half - (size.x / 2 - end)), y - c.label.y) - end - thick
            for ((id, at) in l.seats) {
                val text = 7f
                assertTrue("$g's name on $id's", gap(at.x, at.y + BUBBLE + NAME_DROP - text, NAME_HALF - text, text) >= 0)
                assertTrue("$g's name on $id", gap(at.x, at.y, 0f, BUBBLE + 5.5f) >= 0)
            }
        }
    }

    @Test
    fun groupNamesStayOffPeoplesNames() {
        assertNamesClear(layoutVenn(names, parents, sample), names)
        assertNamesClear(layoutVenn(psbbNames, psbbParents, psbb), psbbNames)
        for (id in sample.keys) assertNamesClear(layoutVenn(names, parents, sample, focus = id), names, focus = true)
    }

    @Test
    fun overviewSeatsEveryoneInTheirOwnPatch() {
        val l = layoutVenn(names, parents, sample)
        // Leo and Neha are in a sub-group and another main group.
        assertEquals(setOf("Leo", "Neha"), l.tethers.keys)
        assertCrossing(l, "Leo", sample.getValue("Leo"), parents)
        assertCrossing(l, "Neha", sample.getValue("Neha"), parents)
        assertEquals(sample.keys, l.seats.keys)
        assertInOwnCircles(l, sample)
        assertNested(l)
        assertApart(l)
        assertEquals("work", l.circles.getValue("design").parent)
    }

    @Test
    fun sameInputSameLayout() {
        assertEquals(layoutVenn(names, parents, sample), layoutVenn(names, parents, sample))
    }

    @Test
    fun focusShowsOnlyTheirGroupsByTheMainMapsRules() {
        val unknown = setOf("Dan", "Chitra", "Hugo", "Ivy")
        val known = sample.filterKeys { it !in unknown }
        val l = layoutVenn(names, parents, known, focus = "Raj", also = listOf("Maya"))
        assertEquals(setOf("college", "work", "climb"), l.circles.keys)
        assertEquals(l.circles.keys, inside(l, l.seats.getValue("Raj")))
        assertEquals(emptyMap<String, List<String>>(), l.tethers)
        // Sub-groups Raj isn't in count as their parent.
        assertInOwnCircles(l, known.filterKeys { it in l.seats && it != "Maya" }) { parents[it] ?: it }
        assertTrue(l.seats.getValue("Maya").y >= l.alsoRow!!)
        assertEquals(emptySet<String>(), inside(l, l.seats.getValue("Maya")))
        assertTrue(unknown.none { it in l.seats })
        assertApart(l)
    }

    @Test
    fun focusTethersThemToTheirOwnSubGroup() {
        val l = layoutVenn(names, parents, sample.filterKeys { it != "Hugo" && it != "Rahul" }, focus = "Leo")
        assertEquals(setOf("design", "college", "work"), l.circles.keys)
        assertCrossing(l, "Leo", sample.getValue("Leo"), parents)
        assertNested(l)
    }

    @Test
    fun focusOnOneOrTwoGroups() {
        val one = layoutVenn(names, parents, sample, focus = "Arjun")
        assertEquals(setOf("school"), one.circles.keys)
        assertEquals(Point(0f, 0f), one.circles.getValue("school").centre)
        val two = layoutVenn(names, parents, sample, focus = "Zoe")
        assertEquals(setOf("climb", "college"), two.circles.keys)
        assertEquals(emptyMap<String, List<String>>(), two.tethers)
        assertInOwnCircles(two, sample.filterKeys { it in two.seats }) { mapOf("design" to "work", "hostel" to "college")[it] ?: it }
    }

    @Test
    fun aMixCirclesCantDrawIsTethered() {
        // Four groups where every pair shares one person: circles can't give all six pairs a patch of their own.
        val g = linkedMapOf("a" to "A", "b" to "B", "c" to "C", "d" to "D")
        val people = buildMap {
            g.keys.forEach { x -> (1..4).forEach { put("$x$it", listOf(x)) } }
            for (x in g.keys) for (y in g.keys) if (x < y) put("$x$y", listOf(x, y))
        }
        val l = layoutVenn(g, emptyMap(), people)
        assertTrue(l.tethers.isNotEmpty())
        for ((id, to) in l.tethers) {
            val gs = people.getValue(id)
            assertEquals(id, setOf(gs[0]), inside(l, l.seats.getValue(id)))
            assertEquals(id, gs.drop(1), to)
        }
        assertInOwnCircles(l, people)
        assertApart(l)
    }

    @Test
    fun circlesStayInProportionWhenEveryGroupShares() {
        val g = linkedMapOf("a" to "A", "b" to "B", "c" to "C", "d" to "D")
        val people = buildMap {
            g.keys.forEach { x -> (1..6).forEach { put("$x$it", listOf(x)) } }
            for (x in g.keys) for (y in g.keys) if (x < y) put("$x$y", listOf(x, y))
        }
        val l = layoutVenn(g, emptyMap(), people)
        // Each group has 9 people, so about 100 units across its radius; the old ring layout drew some at 350+.
        assertTrue(l.circles.values.joinToString { "${it.radius}" }, l.circles.values.all { it.radius < 160 })
    }

    @Test
    fun beingInAGroupAndItsSubGroupSharesNoSeats() {
        val people = sample + mapOf("Dev" to listOf("work", "design"), "Geeta" to listOf("design"))
        val l = layoutVenn(names, parents, people)
        assertApart(l)
        assertInOwnCircles(l, people)
    }

    @Test
    fun twoHundredPeopleIsQuick() {
        val g = (1..10).associate { "g$it" to "Group $it" }
        val people = (1..200).associate { i ->
            "p$i" to listOfNotNull("g${i % 10 + 1}", if (i % 4 == 0) "g${(i / 4) % 10 + 1}" else null).distinct()
        }
        layoutVenn(g, emptyMap(), people)
        val start = System.nanoTime()
        val l = layoutVenn(g, emptyMap(), people)
        val ms = (System.nanoTime() - start) / 1_000_000
        println("200 people: $ms ms, ${l.tethers.size} tethered")
        assertEquals(200, l.seats.size)
        assertTrue("took $ms ms", ms < 1000)
    }

    @Test
    fun subGroupsSitSideBySideInsideTheirParent() {
        val l = layoutVenn(psbbNames, psbbParents, psbb)
        val gng4 = l.circles.getValue("gng4")
        val gng = l.circles.getValue("gng")
        // Not stacked: each has room for someone in it alone, and they overlap for Ku.
        val d = hypot(gng4.centre.x - gng.centre.x, gng4.centre.y - gng.centre.y)
        assertTrue("$d", d > maxOf(gng4.radius, gng.radius) * 0.6f && d < gng4.radius + gng.radius)
        assertEquals(setOf("psbb", "gng4", "gng"), inside(l, l.seats.getValue("Ku")))
        val pills = l.circles.map { (id, c) -> c.label to labelSize(psbbNames.getValue(id), c.parent != null) }
        for (i in pills.indices) {
            for (j in i + 1 until pills.size) {
                val (a, sa) = pills[i]
                val (b, sb) = pills[j]
                assertTrue("names $i and $j", abs(a.x - b.x) >= (sa.x + sb.x) / 2 || abs(a.y - b.y) >= (sa.y + sb.y) / 2)
            }
        }
        assertNested(l)
        assertInOwnCircles(l, psbb, psbbParents)
        assertApart(l)
    }

    @Test
    fun crossingPeopleSitInTheMainOverlapTetheredToTheirSubGroup() {
        val l = layoutVenn(psbbNames, psbbParents, psbb)
        assertEquals(setOf("Cheeba", "Vishwas", "Rohan", "Asha"), l.tethers.keys)
        for (id in l.tethers.keys) assertCrossing(l, id, psbb.getValue(id), psbbParents)
    }

    @Test
    fun subGroupsThatShareNoOneDontOverlap() {
        val l = layoutVenn(psbbNames, psbbParents, psbb - "Ku")
        val a = l.circles.getValue("gng4")
        val b = l.circles.getValue("gng")
        assertTrue(hypot(a.centre.x - b.centre.x, a.centre.y - b.centre.y) >= a.radius + b.radius)
        assertNested(l)
    }

    @Test
    fun aParentStaysInProportionWithItsSubGroups() {
        val l = layoutVenn(psbbNames, psbbParents, psbb)
        assertTrue("${l.circles.getValue("psbb").radius}", l.circles.getValue("psbb").radius < 170)
        // Six people in two sub-groups once drew their group at r = 342.
        val six = layoutVenn(
            linkedMapOf("m" to "Main", "a" to "One", "b" to "Two"),
            mapOf("a" to "m", "b" to "m"),
            listOf("a", "a", "b", "b", "m", "m").withIndex().associate { (i, g) -> "p$i" to listOf(g) }
        )
        assertTrue("${six.circles.getValue("m").radius}", six.circles.getValue("m").radius < 130)
        assertNested(six)
    }

    @Test
    fun focusOnSomeoneInTwoSubGroupsSeatsThemInBoth() {
        val l = layoutVenn(psbbNames, psbbParents, psbb, focus = "Ku")
        assertEquals(setOf("psbb", "gng4", "gng"), l.circles.keys)
        assertEquals(l.circles.keys, inside(l, l.seats.getValue("Ku")))
        assertEquals(emptyMap<String, List<String>>(), l.tethers)
        assertInOwnCircles(l, psbb.filterKeys { it in l.seats }, psbbParents)
        assertNested(l)
    }

    @Test
    fun noOneIsDrawnInACircleTheyArentIn() {
        var outside = 0
        val cases = (1..6).flatMap { mains ->
            (0..2).flatMap { subs -> listOf(4, 8, 15, 25).flatMap { n -> (1..2).map { listOf(mains, subs, n, it) } } }
        }
        for ((mains, subs, members, seed) in cases) {
            val rnd = Random(seed)
            val g = (0 until mains).associate { "m$it" to "Main $it" } + (0 until subs).associate { "s$it" to "Sub $it" }
            val parents = (0 until subs).associate { "s$it" to "m0" }
            val ku = (if (subs == 0) listOf("m0") else parents.keys.toList()) + (1 until mains).map { "m$it" }
            val people = mapOf("Ku" to ku) + (0 until mains * members).associate { i ->
                val m = i % mains
                val home = if (m == 0 && subs > 0 && i / mains % 2 == 0) "s${i / mains / 2 % subs}" else "m$m"
                val other = (0 until mains).filter { it != m }.randomOrNull(rnd)?.takeIf { rnd.nextInt(100) < 15 }
                "p$i" to listOfNotNull(home, other?.let { "m$it" })
            }
            for (focus in listOf("Ku", null)) {
                val l = layoutVenn(g, parents, people, focus)
                val case = "mains=$mains subs=$subs members=$members seed=$seed focus=$focus"
                assertEquals(case, people.keys, l.seats.keys)
                for ((id, gs) in people) {
                    val own = gs.flatMap { listOfNotNull(it, parents[it]) }.toSet()
                    val at = inside(l, l.seats.getValue(id))
                    val linked = l.tethers[id].orEmpty().flatMap { listOfNotNull(it, parents[it]) }.toSet()
                    assertEquals("$case $id", emptySet<String>(), at - own)
                    assertEquals("$case $id", emptySet<String>(), own - at - linked)
                    if (at.isEmpty()) outside++
                }
                assertNested(l)
                assertApart(l)
                assertNamesClear(l, g, focus != null)
            }
        }
        println("seated outside every circle: $outside")
    }

    @Test
    fun manySubGroupsIsQuick() {
        val g = LinkedHashMap<String, String>()
        val parents = HashMap<String, String>()
        for (i in 1..10) {
            g["g$i"] = "Group $i"
            for (j in 1..3) {
                g["g$i.$j"] = "Sub $j"
                parents["g$i.$j"] = "g$i"
            }
        }
        val people = (1..300).associate { i ->
            val main = i % 10 + 1
            "p$i" to listOfNotNull(
                if (i % 3 == 0) "g$main" else "g$main.${i % 3}",
                if (i % 5 == 0) "g${(i / 5) % 10 + 1}" else null
            ).distinct()
        }
        layoutVenn(g, parents, people)
        val start = System.nanoTime()
        val l = layoutVenn(g, parents, people)
        val ms = (System.nanoTime() - start) / 1_000_000
        println("300 people, 30 sub-groups: $ms ms, ${l.tethers.size} tethered")
        assertEquals(300, l.seats.size)
        assertNested(l)
        assertTrue("took $ms ms", ms < 1000)
    }
}
