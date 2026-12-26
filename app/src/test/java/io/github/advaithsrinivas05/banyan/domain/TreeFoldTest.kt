package io.github.advaithsrinivas05.banyan.domain

import io.github.advaithsrinivas05.banyan.domain.RelationType.PARENT
import io.github.advaithsrinivas05.banyan.domain.RelationType.PARENT_IN_LAW
import io.github.advaithsrinivas05.banyan.domain.RelationType.SPOUSE
import org.junit.Assert.assertEquals
import org.junit.Test

class TreeFoldTest {
    private fun parents(a: String, b: String, vararg kids: String) =
        listOf(FamilyLink(a, b, SPOUSE)) + kids.flatMap { listOf(FamilyLink(a, it, PARENT), FamilyLink(b, it, PARENT)) }

    private val family =
        parents("gma", "gpa", "mom", "aunt") + parents("mom", "dad", "me", "sis") + parents("me", "wife", "kid") +
            parents("sis", "bil", "niece") + FamilyLink("fil", "me", PARENT_IN_LAW)

    private fun foldCut(person: String, fold: Fold, root: String, links: List<FamilyLink>) = FoldCutter(links, root).cut(person, fold)

    private fun shown(vararg cuts: Set<String>): Set<String> {
        val all = family.flatMap { listOf(it.from, it.to) }.toSet()
        return familyMembers("me", all - cuts.flatMap { it }.toSet(), family)
    }

    @Test
    fun foldingMyParentsUpHidesThemAndEveryoneOnlyReachableThroughThem() {
        assertEquals(setOf("mom", "dad"), foldCut("me", Fold.UP, "me", family))
        // My sister is only linked through our parents, so she goes too; my in-law stays through his own link.
        assertEquals(setOf("me", "wife", "kid", "fil"), shown(foldCut("me", Fold.UP, "me", family)))
    }

    @Test
    fun foldingUpOnMyWifeHidesHerInLawParent() {
        assertEquals(setOf("fil"), foldCut("wife", Fold.UP, "me", family))
    }

    @Test
    fun foldingDownNeverHidesMeOrMyLine() {
        assertEquals(setOf("sis"), foldCut("mom", Fold.DOWN, "me", family))
        assertEquals(setOf("aunt"), foldCut("gma", Fold.DOWN, "me", family))
        assertEquals(emptySet<String>(), foldCut("kid", Fold.UP, "me", family))
        assertEquals(
            family.flatMap {
                listOf(it.from, it.to)
            }.toSet() - setOf("sis", "bil", "niece"),
            shown(foldCut("dad", Fold.DOWN, "me", family))
        )
    }

    @Test
    fun descendantsIncludePartners() {
        assertEquals(setOf("mom", "dad", "me", "sis", "wife", "kid", "bil", "niece"), descendantsOf("mom", family))
    }
}
