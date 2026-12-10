package io.github.advaithsrinivas05.banyan.domain

import kotlin.math.hypot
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

    private fun inside(l: VennLayout, at: Point) = l.circles.filterValues { hypot(at.x - it.centre.x, at.y - it.centre.y) < it.radius }.keys

    /** Everyone not tethered sits inside exactly their own circles (a sub-group's people inside its parent too). */
    private fun assertInOwnCircles(l: VennLayout, groupsOf: Map<String, List<String>>, mapGroup: (String) -> String = { it }) {
        for ((id, gs) in groupsOf) {
            if (id in l.tethers) continue
            val own = gs.map(mapGroup).flatMap { listOfNotNull(it, parents[it]) }.filter { it in l.circles }.toSet()
            assertEquals(id, own, inside(l, l.seats.getValue(id)))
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

    @Test
    fun overviewSeatsEveryoneInTheirOwnPatch() {
        val l = layoutVenn(names, parents, sample)
        assertEquals(emptyMap<String, List<String>>(), l.tethers)
        assertEquals(sample.keys, l.seats.keys)
        assertInOwnCircles(l, sample)
        assertApart(l)
        assertEquals("work", l.circles.getValue("design").parent)
    }

    @Test
    fun sameInputSameLayout() {
        assertEquals(layoutVenn(names, parents, sample), layoutVenn(names, parents, sample))
    }

    @Test
    fun focusIsCentredOnThePersonWithEqualCircles() {
        val unknown = setOf("Dan", "Chitra", "Hugo", "Ivy")
        val known = sample.filterKeys { it !in unknown }
        val l = layoutVenn(names, parents, known, focus = "Raj", also = listOf("Maya"))
        assertEquals(setOf("college", "work", "climb"), l.circles.keys)
        assertEquals(Point(0f, 0f), l.seats["Raj"])
        assertEquals(1, l.circles.values.map { it.radius }.distinct().size)
        assertTrue(l.circles.values.all { hypot(it.centre.x, it.centre.y) < it.radius })
        assertEquals(emptyMap<String, List<String>>(), l.tethers)
        // Sub-groups Raj isn't in count as their parent.
        assertInOwnCircles(l, known.filterKeys { it in l.seats && it != "Maya" }) {
            mapOf("design" to "work", "hostel" to "college")[it]
                ?: it
        }
        assertTrue(l.seats.getValue("Maya").y >= l.alsoRow!!)
        assertTrue(unknown.none { it in l.seats })
        assertApart(l)
    }

    @Test
    fun focusNestsTheirOwnSubGroup() {
        val l = layoutVenn(names, parents, sample.filterKeys { it != "Hugo" && it != "Rahul" }, focus = "Leo")
        assertEquals(setOf("design", "college", "work"), l.circles.keys)
        assertEquals(emptyMap<String, List<String>>(), l.tethers)
        val design = l.circles.getValue("design")
        assertTrue(hypot(design.centre.x, design.centre.y) < design.radius)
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
}
