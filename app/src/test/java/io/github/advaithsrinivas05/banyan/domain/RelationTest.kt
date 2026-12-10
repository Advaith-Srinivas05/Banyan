package io.github.advaithsrinivas05.banyan.domain

import io.github.advaithsrinivas05.banyan.domain.RelationType.CHILD
import io.github.advaithsrinivas05.banyan.domain.RelationType.KNOWS
import io.github.advaithsrinivas05.banyan.domain.RelationType.PARENT
import io.github.advaithsrinivas05.banyan.domain.RelationType.SIBLING
import io.github.advaithsrinivas05.banyan.domain.RelationType.SPOUSE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RelationTest {
    @Test
    fun inversesPairUpAndRoundTrip() {
        assertEquals(CHILD, PARENT.inverse)
        assertEquals(SPOUSE, SPOUSE.inverse)
        RelationType.entries.forEach { assertEquals(it, it.inverse.inverse) }
        RelationType.entries.filter { !it.symmetric }.forEach { assertEquals(!it.isCanonical, it.inverse.isCanonical) }
    }

    @Test
    fun canonicalFormIsTheSameFromEitherSide() {
        assertEquals(Link("mom", "me", PARENT), Link("me", "mom", CHILD).canonical())
        assertEquals(Link("a", "b", SIBLING), Link("b", "a", SIBLING).canonical())
        RelationType.entries.forEach { assertEquals(true, Link("x", "y", it).canonical().type.isCanonical) }
    }

    @Test
    fun rejectsSelfLinksDuplicatesAndContradictions() {
        val existing = listOf(Link("mom", "me", PARENT), Link("a", "b", KNOWS))
        assertEquals(LinkProblem.SELF_LINK, checkLink(Link("me", "me", SIBLING), emptyList()))
        assertEquals(LinkProblem.DUPLICATE, checkLink(Link("me", "mom", CHILD), existing))
        assertEquals(LinkProblem.CONTRADICTION, checkLink(Link("me", "mom", PARENT), existing))
        assertEquals(LinkProblem.DUPLICATE, checkLink(Link("b", "a", KNOWS), existing))
        assertNull(checkLink(Link("me", "mom", SIBLING), existing))
    }
}
