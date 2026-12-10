package io.github.advaithsrinivas05.banyan.ui

import io.github.advaithsrinivas05.banyan.data.db.FAMILY_TAG_ID
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.db.PersonTag
import io.github.advaithsrinivas05.banyan.data.db.Relationship
import io.github.advaithsrinivas05.banyan.data.db.Tag
import io.github.advaithsrinivas05.banyan.domain.RelationType
import io.github.advaithsrinivas05.banyan.ui.groups.Base
import io.github.advaithsrinivas05.banyan.ui.groups.groupsMap
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GroupsMapTest {
    private val people = listOf("me", "raj", "kavya", "sam", "leo", "maya", "mum").map {
        Person(id = it, firstName = it, isMe = it == "me")
    }
    private val tags = listOf(
        Tag(id = FAMILY_TAG_ID, name = "Family", color = 0, isSystem = true),
        Tag(id = "work", name = "Work", color = 1),
        Tag(id = "design", name = "Design", color = 2, parentTagId = "work"),
        Tag(id = "college", name = "College", color = 3, everyoneKnows = false),
        Tag(id = "gym", name = "Gym", color = 4)
    )
    private val links = listOf(
        PersonTag("me", "work"),
        PersonTag("raj", "work"),
        PersonTag("raj", "college"),
        PersonTag("kavya", "design"),
        PersonTag("sam", "work"),
        PersonTag("leo", "college"),
        PersonTag("maya", "gym"),
        PersonTag("mum", FAMILY_TAG_ID)
    )
    private val relationships = listOf(
        Relationship(personA = "raj", personB = "sam", type = RelationType.NOT_KNOWS),
        Relationship(personA = "maya", personB = "raj", type = RelationType.KNOWS)
    )
    private val base = Base(people, tags, links, relationships, emptyList())

    @Test
    fun overviewLeavesOutMeAndFamilyOnly() {
        val m = groupsMap(base, emptySet(), null)
        assertEquals(setOf("raj", "kavya", "sam", "leo", "maya"), m.layout.seats.keys)
        assertEquals(setOf("work", "design", "college", "gym"), m.layout.circles.keys)
        assertEquals(setOf("mum", "me").intersect(m.familyIds), setOf("mum"))
        assertNull(m.focus)
    }

    @Test
    fun focusShowsOnlyPeopleTheyKnow() {
        val m = groupsMap(base, emptySet(), "raj")
        assertEquals("raj", m.focus)
        // Sam is marked apart, Leo shares only College, where not everyone knows each other.
        assertEquals(setOf("raj", "kavya", "maya"), m.layout.seats.keys)
        assertEquals(listOf("maya"), m.also)
        // Design is folded into Work: Raj isn't in it.
        assertEquals(setOf("work", "college"), m.layout.circles.keys)
    }

    @Test
    fun groupsAreListedBiggestFirstCountingSubGroupMembers() {
        // Work: Raj, Sam, and Kavya and Leo through Design; Me doesn't count. Gym: Maya, Raj, Sam. College: Raj, Leo.
        val links = base.links + PersonTag("leo", "design") + PersonTag("raj", "gym") + PersonTag("sam", "gym")
        val m = groupsMap(Base(people, tags, links, relationships, emptyList()), emptySet(), null)
        assertEquals(listOf("work", "gym", "college"), m.groupsOf["raj"])
    }

    @Test
    fun hiddenGroupsAndSomeoneOffTheMapDropTheFocus() {
        val m = groupsMap(base, setOf("gym"), "maya")
        assertNull(m.focus)
        assertEquals(setOf("work", "design", "college"), m.layout.circles.keys)
    }
}
