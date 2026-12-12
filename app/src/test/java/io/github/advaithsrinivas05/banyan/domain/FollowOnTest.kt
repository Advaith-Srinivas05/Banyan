package io.github.advaithsrinivas05.banyan.domain

import io.github.advaithsrinivas05.banyan.domain.RelationType.CHILD
import io.github.advaithsrinivas05.banyan.domain.RelationType.HALF_SIBLING
import io.github.advaithsrinivas05.banyan.domain.RelationType.PARENT
import io.github.advaithsrinivas05.banyan.domain.RelationType.SIBLING
import io.github.advaithsrinivas05.banyan.domain.RelationType.SPOUSE
import org.junit.Assert.assertEquals
import org.junit.Test

class FollowOnTest {
    private val family =
        listOf(
            FamilyLink("mom", "me", PARENT),
            FamilyLink("dad", "me", PARENT),
            FamilyLink("me", "wife", SPOUSE)
        )

    @Test
    fun aNewSiblingGetsBothParents() {
        assertEquals(
            listOf(Suggestion(Link("mom", NEW_PERSON, PARENT)), Suggestion(Link("dad", NEW_PERSON, PARENT))),
            followOnLinks(NEW_PERSON, "me", SIBLING, family)
        )
    }

    @Test
    fun halfSiblingsGetNothing() {
        assertEquals(emptyList<Suggestion>(), followOnLinks("bro", "me", HALF_SIBLING, family))
    }

    @Test
    fun aSecondParentIsOfferedAsTheFirstOnesPartnerAndParentOfFullSiblings() {
        val links = listOf(FamilyLink("mom", "me", PARENT), FamilyLink("me", "sis", SIBLING))
        assertEquals(
            listOf(Suggestion(Link("dad", "sis", PARENT)), Suggestion(Link("mom", "dad", SPOUSE))),
            followOnLinks("dad", "me", PARENT, links)
        )
    }

    @Test
    fun noPartnerOfferWhenTheyAreAlreadyPartners() {
        val links = listOf(FamilyLink("mom", "me", PARENT), FamilyLink("mom", "dad", SPOUSE, ex = true))
        assertEquals(emptyList<Suggestion>(), followOnLinks("dad", "me", PARENT, links))
    }

    @Test
    fun aChildGetsTheCurrentPartnerAsOtherParent() {
        assertEquals(listOf(Suggestion(Link("wife", "kid", PARENT))), followOnLinks("kid", "me", CHILD, family))
        val exOnly = listOf(FamilyLink("me", "ex", SPOUSE, ex = true))
        assertEquals(emptyList<Suggestion>(), followOnLinks("kid", "me", CHILD, exOnly))
    }

    @Test
    fun aNewPartnerIsOfferedUntickedForChildrenWithOneParent() {
        val links = listOf(FamilyLink("me", "kid", PARENT), FamilyLink("me", "kid2", PARENT), FamilyLink("ex", "kid2", PARENT))
        assertEquals(listOf(Suggestion(Link("wife", "kid", PARENT), on = false)), followOnLinks("wife", "me", SPOUSE, links))
    }

    @Test
    fun siblingsWithoutParentsLinkToEachOther() {
        val links = listOf(FamilyLink("me", "sis", SIBLING))
        assertEquals(listOf(Suggestion(Link("bro", "sis", SIBLING))), followOnLinks("bro", "me", SIBLING, links))
    }

    @Test
    fun aNewSiblingIsOfferedAsSiblingOfEveryChildOfTheSameParents() {
        val links = family + FamilyLink("mom", "sis", PARENT) + FamilyLink("dad", "sis", PARENT)
        assertEquals(
            listOf(
                Suggestion(Link("mom", NEW_PERSON, PARENT)),
                Suggestion(Link("dad", NEW_PERSON, PARENT)),
                Suggestion(Link(NEW_PERSON, "sis", SIBLING))
            ),
            followOnLinks(NEW_PERSON, "me", SIBLING, links)
        )
    }

    @Test
    fun aNewChildIsOfferedAsSiblingOfTheCouplesOtherChildrenButNotHalfSiblings() {
        val links = family + listOf("me", "wife").map { FamilyLink(it, "kid", PARENT) } +
            FamilyLink("me", "half", PARENT) + FamilyLink("ex", "half", PARENT)
        assertEquals(
            listOf(Suggestion(Link("wife", "new", PARENT)), Suggestion(Link("new", "kid", SIBLING))),
            followOnLinks("new", "me", CHILD, links)
        )
    }
}
