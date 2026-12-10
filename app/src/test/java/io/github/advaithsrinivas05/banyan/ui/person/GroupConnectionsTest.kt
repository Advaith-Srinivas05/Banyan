package io.github.advaithsrinivas05.banyan.ui.person

import io.github.advaithsrinivas05.banyan.data.db.FAMILY_TAG_ID
import io.github.advaithsrinivas05.banyan.data.db.GroupLink
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.db.PersonTag
import io.github.advaithsrinivas05.banyan.data.db.Tag
import org.junit.Assert.assertEquals
import org.junit.Test

class GroupConnectionsTest {
    private val family = Tag(id = FAMILY_TAG_ID, name = "Family", color = 0, isSystem = true)
    private val friends = Tag(id = "friends", name = "Friends", color = 1, everyoneKnows = false)
    private val college = Tag(id = "college", name = "College", color = 2, parentTagId = "friends")
    private val work = Tag(id = "work", name = "Work", color = 3, everyoneKnows = false)
    private val people = listOf("me", "kabir", "sam", "neha", "mum", "boss").associateWith { Person(id = it, firstName = it) }

    private fun run(skip: Set<String> = emptySet(), apart: List<Pair<String, String>> = emptyList()) = groupConnections(
        "me",
        listOf(family, friends, college, work),
        listOf(
            PersonTag("me", "college"),
            PersonTag("kabir", "college"),
            PersonTag("sam", "friends"),
            PersonTag("me", "work"),
            PersonTag("neha", "work"),
            PersonTag("me", FAMILY_TAG_ID),
            PersonTag("mum", FAMILY_TAG_ID)
        ),
        listOf(GroupLink("boss", "work"), GroupLink("me", "friends")),
        people,
        skip,
        apart
    )

    @Test
    fun everyoneKnowsGroupsListPeopleAndOthersCountThem() {
        val g = run()
        // Everyone in College knows each other; not so in Friends and Work; Family never shows.
        assertEquals(listOf("boss" to "Knows everyone in Work", "kabir" to "College"), g.people.map { it.first.id to it.second })
        assertEquals(listOf("friends" to 2, "work" to 1), g.groups.map { it.first.id to it.second })
        assertEquals(listOf("friends" to 2), g.linked.map { it.first.id to it.second })
    }

    @Test
    fun peopleMarkedApartAreLeftOut() {
        assertEquals(listOf("boss"), run(apart = listOf("kabir" to "me")).people.map { it.first.id })
        assertEquals(listOf("kabir"), run(apart = listOf("me" to "boss")).people.map { it.first.id })
    }

    @Test
    fun peopleAlreadyListedAreSkipped() {
        assertEquals(listOf("boss"), run(skip = setOf("kabir")).people.map { it.first.id })
    }
}
