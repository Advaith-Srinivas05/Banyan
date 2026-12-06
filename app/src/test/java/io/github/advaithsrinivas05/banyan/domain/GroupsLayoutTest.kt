package io.github.advaithsrinivas05.banyan.domain

import kotlin.math.hypot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GroupsLayoutTest {
    private fun dist(a: Point, b: Point) = hypot(a.x - b.x, a.y - b.y)

    private fun centroid(ps: List<Point>) = Point(ps.map { it.x }.average().toFloat(), ps.map { it.y }.average().toFloat())

    private val groups = buildMap {
        (1..8).forEach { put("fam$it", setOf("family")) }
        (1..6).forEach { put("work$it", setOf("work")) }
        put("both", setOf("family", "work"))
    }

    @Test
    fun meSitsAtTheOriginAndNobodyOverlaps() {
        val pos = layoutGroups("me", groups)
        assertEquals(Point(0f, 0f), pos["me"])
        val all = pos.values.toList()
        for (i in all.indices) for (j in i + 1 until all.size) assertTrue(dist(all[i], all[j]) > 0.9f)
    }

    @Test
    fun groupsClusterAndSharedPeopleSitBetween() {
        val pos = layoutGroups("me", groups)
        val fam = centroid((1..8).map { pos.getValue("fam$it") })
        val work = centroid((1..6).map { pos.getValue("work$it") })
        (1..8).forEach { assertTrue(dist(pos.getValue("fam$it"), fam) < dist(pos.getValue("fam$it"), work)) }
        (1..6).forEach { assertTrue(dist(pos.getValue("work$it"), work) < dist(pos.getValue("work$it"), fam)) }
        val both = pos.getValue("both")
        assertTrue(dist(both, fam) < dist(fam, work) && dist(both, work) < dist(fam, work))
    }

    @Test
    fun subGroupSitsInsideItsParent() {
        val g = buildMap {
            (1..10).forEach { put("f$it", setOf("friends")) }
            (1..4).forEach { put("c$it", setOf("college")) }
        }
        val pos = layoutGroups("me", g, mapOf("college" to "friends"))
        val friends = centroid((1..10).map { pos.getValue("f$it") })
        val college = centroid((1..4).map { pos.getValue("c$it") })
        assertTrue(dist(friends, college) < 3f)
    }

    @Test
    fun ungroupedPeopleAreLeftOutAndTheResultIsStable() {
        val g = groups + ("loner" to emptySet())
        val a = layoutGroups("me", g)
        assertTrue("loner" !in a)
        assertEquals(a, layoutGroups("me", g))
    }

    @Test
    fun twoThousandPeopleLayOutQuickly() {
        val g = (1..2000).associate { "p$it" to setOf("g${it % 12}") + if (it % 7 == 0) setOf("g${(it + 1) % 12}") else emptySet() }
        val start = System.nanoTime()
        layoutGroups("me", g)
        val ms = (System.nanoTime() - start) / 1_000_000
        assertTrue("took $ms ms", ms < 3_000)
    }
}
