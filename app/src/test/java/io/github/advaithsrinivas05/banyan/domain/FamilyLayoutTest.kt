package io.github.advaithsrinivas05.banyan.domain

import io.github.advaithsrinivas05.banyan.domain.RelationType.FRIEND
import io.github.advaithsrinivas05.banyan.domain.RelationType.PARENT
import io.github.advaithsrinivas05.banyan.domain.RelationType.PARENT_IN_LAW
import io.github.advaithsrinivas05.banyan.domain.RelationType.SIBLING
import io.github.advaithsrinivas05.banyan.domain.RelationType.SPOUSE
import io.github.advaithsrinivas05.banyan.domain.RelationType.STEP_PARENT
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FamilyLayoutTest {
    private fun parents(a: String, b: String, vararg kids: String) =
        listOf(FamilyLink(a, b, SPOUSE)) + kids.flatMap { listOf(FamilyLink(a, it, PARENT), FamilyLink(b, it, PARENT)) }

    private fun layout(links: List<FamilyLink>, root: String = "me", people: List<String>? = null) =
        layoutFamily(root, people ?: links.flatMap { listOf(it.from, it.to) }.distinct(), links).also(::assertNoOverlaps)

    /** No two people in a row closer than one bubble pitch. */
    private fun assertNoOverlaps(l: FamilyLayout) {
        l.generation.entries.groupBy({ it.value }, { l.x.getValue(it.key) }).values.forEach { row ->
            row.sorted().zipWithNext().forEach { (a, b) -> assertTrue("overlap at $a and $b", b - a >= 0.999f) }
        }
    }

    @Test
    fun childrenSitCentredUnderTheirParents() {
        val l = layout(parents("mom", "dad", "me", "sis"))
        assertEquals(mapOf("mom" to 0, "dad" to 0, "me" to 1, "sis" to 1), l.generation)
        val parentsMid = (l.x.getValue("mom") + l.x.getValue("dad")) / 2
        val kidsMid = (l.x.getValue("me") + l.x.getValue("sis")) / 2
        assertEquals(parentsMid, kidsMid, 0.01f)
        assertEquals(listOf(CoupleLine("mom", "dad", false)), l.couples)
        assertEquals(
            setOf(ParentLine(listOf("mom", "dad"), "me", LineKind.BIRTH), ParentLine(listOf("mom", "dad"), "sis", LineKind.BIRTH)),
            l.parentLines.toSet()
        )
        assertEquals(emptyList<LooseLine>(), l.looseLines)
    }

    @Test
    fun generationsCountFromTheOldest() {
        val l = layout(listOf(FamilyLink("gran", "dad", PARENT), FamilyLink("dad", "me", PARENT), FamilyLink("me", "kid", PARENT)))
        assertEquals(mapOf("gran" to 0, "dad" to 1, "me" to 2, "kid" to 3), l.generation)
    }

    @Test
    fun partnersSitOnTheSideOfTheirOwnParents() {
        val links = parents("mom", "dad", "me") + parents("inLawMom", "inLawDad", "wife") + FamilyLink("me", "wife", SPOUSE)
        // List the in-laws first so the starting order is the wrong way round.
        val l = layout(links, people = listOf("inLawMom", "inLawDad", "wife", "mom", "dad", "me"))
        val myParentsLeft = l.x.getValue("mom") < l.x.getValue("inLawMom")
        assertEquals(myParentsLeft, l.x.getValue("me") < l.x.getValue("wife"))
        assertEquals(1f, kotlin.math.abs(l.x.getValue("me") - l.x.getValue("wife")), 0.01f)
    }

    @Test
    fun marriedInPartnerSitsOnTheOutsideOfTheSiblings() {
        listOf(listOf("me", "sis"), listOf("sis", "me")).forEach { order ->
            val l = layout(parents("mom", "dad", *order.toTypedArray()) + FamilyLink("me", "wife", SPOUSE))
            val gap = { a: String, b: String -> kotlin.math.abs(l.x.getValue(a) - l.x.getValue(b)) }
            assertTrue("wife between siblings for $order", gap("me", "sis") < gap("wife", "sis"))
        }
    }

    @Test
    fun womenSitLeftSoTheMaternalSideIsOnTheLeft() {
        val links = parents("dad", "mom", "me") + parents("dadsDad", "dadsMom", "dad") + parents("momsDad", "momsMom", "mom")
        val sex = mapOf("mom" to Sex.FEMALE, "dad" to Sex.MALE, "dadsMom" to Sex.FEMALE, "dadsDad" to Sex.MALE)
        val l = layoutFamily("me", links.flatMap { listOf(it.from, it.to) }.distinct(), links, sex).also(::assertNoOverlaps)
        val x = { id: String -> l.x.getValue(id) }
        assertTrue(x("mom") < x("dad"))
        assertTrue(x("dadsMom") < x("dadsDad"))
        assertTrue("maternal grandparents on the left", x("momsDad") < x("dadsMom") && x("momsMom") < x("dadsMom"))
    }

    @Test
    fun aCoupleWithTheWifeOnTheLeftMovesToTheLeftEndOfHisSiblings() {
        val links = parents("mom", "dad", "sis", "me") + FamilyLink("me", "wife", SPOUSE)
        val sex = mapOf("me" to Sex.MALE, "wife" to Sex.FEMALE)
        val l = layoutFamily("me", listOf("mom", "dad", "sis", "me", "wife"), links, sex).also(::assertNoOverlaps)
        val x = { id: String -> l.x.getValue(id) }
        assertTrue(x("wife") < x("me") && x("me") < x("sis"))
    }

    @Test
    fun exPartnerSitsLeftAndCurrentRight() {
        val links = listOf(FamilyLink("ex", "dad", SPOUSE, ex = true), FamilyLink("dad", "wife", SPOUSE)) +
            listOf(FamilyLink("ex", "me", PARENT), FamilyLink("dad", "me", PARENT)) +
            listOf(FamilyLink("dad", "half", PARENT), FamilyLink("wife", "half", PARENT), FamilyLink("wife", "me", STEP_PARENT))
        val l = layout(links)
        assertTrue(l.x.getValue("ex") < l.x.getValue("dad") && l.x.getValue("dad") < l.x.getValue("wife"))
        assertEquals(setOf(CoupleLine("ex", "dad", true), CoupleLine("dad", "wife", false)), l.couples.toSet())
        assertTrue(ParentLine(listOf("ex", "dad"), "me", LineKind.BIRTH) in l.parentLines)
        assertTrue(ParentLine(listOf("wife"), "me", LineKind.STEP) in l.parentLines)
        assertTrue(l.x.getValue("me") < l.x.getValue("half"))
    }

    @Test
    fun siblingsWithoutParentsGetALooseLine() {
        val l = layout(listOf(FamilyLink("me", "bro", SIBLING)))
        assertEquals(listOf(LooseLine("me", "bro", SIBLING)), l.looseLines)
        assertEquals(l.generation["me"], l.generation["bro"])
    }

    @Test
    fun inLawLinkIsOnlyDrawnWhenThePartnersParentsArentLinked() {
        val shown = layout(listOf(FamilyLink("me", "wife", SPOUSE), FamilyLink("fil", "me", PARENT_IN_LAW)))
        assertEquals(listOf(LooseLine("fil", "me", PARENT_IN_LAW)), shown.looseLines)
        assertEquals(0, shown.generation["fil"])
        val implied = layout(
            listOf(FamilyLink("me", "wife", SPOUSE), FamilyLink("fil", "wife", PARENT), FamilyLink("fil", "me", PARENT_IN_LAW))
        )
        assertEquals(emptyList<LooseLine>(), implied.looseLines)
    }

    @Test
    fun skipsFriendsAndPeopleOutsideTheFamily() {
        val links = parents("mom", "dad", "me") + FamilyLink("me", "pal", FRIEND) + parents("x", "y", "z")
        assertEquals(setOf("mom", "dad", "me"), layout(links).x.keys)
    }

    @Test
    fun aLoneRootStillGetsAPlace() {
        assertEquals(mapOf("me" to 0f), layoutFamily("me", listOf("me"), emptyList()).x)
    }

    @Test
    fun twoThousandPeopleLayOutQuicklyWithoutOverlaps() {
        val (people, links) = bigFamily(2000)
        val start = System.nanoTime()
        val l = layout(links, root = people.last(), people = people)
        val ms = (System.nanoTime() - start) / 1_000_000
        assertEquals(people.size, l.x.size)
        assertTrue("took $ms ms", ms < 2000)
    }

    /** A random family: couples with 0 to 4 children, about a third of whom marry someone from outside. */
    private fun bigFamily(size: Int): Pair<List<String>, List<FamilyLink>> {
        val rnd = Random(42)
        val people = mutableListOf("p0", "p1")
        val links = mutableListOf(FamilyLink("p0", "p1", SPOUSE))
        var couples = ArrayDeque(listOf("p0" to "p1"))
        while (people.size < size && couples.isNotEmpty()) {
            val (a, b) = couples.removeFirst()
            repeat(rnd.nextInt(5)) {
                if (people.size >= size) return@repeat
                val kid = "p${people.size}".also { people += it }
                links += FamilyLink(a, kid, PARENT)
                links += FamilyLink(b, kid, PARENT)
                if (rnd.nextInt(3) > 0 && people.size < size) {
                    val mate = "p${people.size}".also { people += it }
                    links += FamilyLink(kid, mate, SPOUSE)
                    couples += kid to mate
                }
            }
            if (couples.isEmpty() && people.size < size) couples = ArrayDeque(listOf(a to b))
        }
        return people to links
    }
}
