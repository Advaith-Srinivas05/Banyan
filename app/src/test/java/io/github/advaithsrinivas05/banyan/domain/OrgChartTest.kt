package io.github.advaithsrinivas05.banyan.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OrgChartTest {
    private val units = mapOf("acme" to null, "eng" to "acme", "platform" to "eng", "sales" to "acme")
    private val ceo = Seat("acme", "ceo", 0)
    private val head = Seat("eng", "head", 1)
    private val lead = Seat("platform", "lead", 3)
    private val dev = Seat("platform", "dev", 4)
    private val seller = Seat("sales", "seller", 4)

    private fun chart(vararg seats: Seat) = OrgChart(units, seats.toList())

    private fun OrgChart.lines(unit: String = "acme") = rows(unit).map { it.seat.person to it.depth }

    @Test
    fun peopleReportToTheClosestRoleAboveTheirs() {
        val c = chart(ceo, head, lead, dev, seller)
        assertEquals(listOf("lead"), c.bosses(dev))
        assertEquals(listOf("head"), c.bosses(lead))
        assertEquals(listOf("ceo"), c.bosses(head))
        // Nobody is above them in Sales, so it's whoever is around it.
        assertEquals(listOf("ceo"), c.bosses(seller))
        assertTrue(c.bosses(ceo).isEmpty())
        assertEquals(listOf("ceo" to 0, "head" to 1, "lead" to 2, "dev" to 3, "seller" to 1), c.lines())
        assertEquals(listOf("head" to 0, "lead" to 1, "dev" to 2), c.lines("eng"))
    }

    @Test
    fun aPickedManagerWinsWhileTheyAreInTheOrganisation() {
        val picked = dev.copy(boss = "ceo")
        assertEquals(listOf("ceo"), chart(ceo, lead, picked).bosses(picked))
        assertEquals(listOf("lead"), chart(lead, picked).bosses(picked))
    }

    @Test
    fun twoWithTheSameRoleShareIt() {
        val other = Seat("platform", "other", 3)
        val c = chart(lead, other, dev)
        assertEquals(listOf("lead", "other"), c.bosses(dev))
        assertEquals(listOf("lead" to 0, "other" to 0, "dev" to 0), c.lines())
    }

    @Test
    fun someoneWithoutARoleReportsToTheLeastSeniorOneWithOne() {
        val new = Seat("platform", "new")
        assertEquals(listOf("dev"), chart(lead, dev, new).bosses(new))
        assertTrue(chart(new, Seat("platform", "too")).bosses(new).isEmpty())
    }

    @Test
    fun aLoopLeavesNobodyOut() {
        val a = Seat("eng", "a", boss = "b")
        val b = Seat("eng", "b", boss = "a")
        val c = chart(a, b)
        assertEquals(setOf("a", "b"), c.rows("acme").map { it.seat.person }.toSet())
        assertEquals(setOf("b"), c.below("a"))
    }

    @Test
    fun someoneInTwoUnitsIsOnTheChartOnceByTheirSeniorSeat() {
        val c = chart(head, lead, Seat("platform", "head", 4))
        assertEquals(listOf("head" to 0, "lead" to 1), c.lines())
        assertEquals(setOf("head", "lead"), c.below("head") + "head")
    }

    @Test
    fun findsWhatIsInsideAndAround() {
        val c = chart(ceo, head, dev)
        assertEquals(listOf("platform", "eng", "acme"), c.path("platform"))
        assertEquals(setOf("eng", "platform"), c.under("eng"))
        assertEquals(setOf("head", "dev"), c.peopleUnder("eng"))
    }
}
