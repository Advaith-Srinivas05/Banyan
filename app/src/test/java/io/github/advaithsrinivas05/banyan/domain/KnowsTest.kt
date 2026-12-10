package io.github.advaithsrinivas05.banyan.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KnowsTest {
    // In Work, which has a sub-group Design, everyone knows each other; in College they don't.
    private fun knows(
        everyoneKnows: Set<String> = setOf("work"),
        groupLinks: List<Pair<String, String>> = emptyList(),
        links: List<Pair<String, String>> = emptyList(),
        apart: List<Pair<String, String>> = emptyList()
    ) = Knows(
        mapOf("raj" to listOf("work"), "leo" to listOf("design"), "mia" to listOf("college"), "ana" to listOf("college")),
        mapOf("design" to "work"),
        everyoneKnows,
        groupLinks,
        links,
        apart
    )

    @Test
    fun everyoneKnowsGroupCountsSubGroupMembers() {
        assertTrue(knows().knows("raj", "leo"))
        assertTrue(knows().knows("leo", "raj"))
        assertFalse(knows().knows("raj", "raj"))
    }

    @Test
    fun switchOffMeansNoOneKnowsByDefault() {
        assertFalse(knows().knows("mia", "ana"))
        assertFalse(knows(everyoneKnows = emptySet()).knows("raj", "leo"))
    }

    @Test
    fun linksAndGroupLinksAddPeople() {
        assertTrue(knows(links = listOf("ana" to "mia")).knows("mia", "ana"))
        assertTrue(knows(groupLinks = listOf("mia" to "work")).knows("leo", "mia"))
        assertFalse(knows(groupLinks = listOf("mia" to "design")).knows("raj", "mia"))
    }

    @Test
    fun apartWinsOverEverything() {
        val k =
            knows(groupLinks = listOf("raj" to "college"), links = listOf("raj" to "leo"), apart = listOf("leo" to "raj", "raj" to "mia"))
        assertFalse(k.knows("raj", "leo"))
        assertFalse(k.knows("mia", "raj"))
        assertTrue(k.knows("raj", "ana"))
    }
}
