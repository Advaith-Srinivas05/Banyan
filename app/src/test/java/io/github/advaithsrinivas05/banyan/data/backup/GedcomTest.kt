package io.github.advaithsrinivas05.banyan.data.backup

import io.github.advaithsrinivas05.banyan.data.db.FAMILY_TAG_ID
import io.github.advaithsrinivas05.banyan.data.db.ImportantDate
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.db.Phone
import io.github.advaithsrinivas05.banyan.data.db.Relationship
import io.github.advaithsrinivas05.banyan.data.db.Tables
import io.github.advaithsrinivas05.banyan.data.db.asFamilyLink
import io.github.advaithsrinivas05.banyan.domain.DateType
import io.github.advaithsrinivas05.banyan.domain.RelationStatus
import io.github.advaithsrinivas05.banyan.domain.RelationType
import io.github.advaithsrinivas05.banyan.domain.Sex
import io.github.advaithsrinivas05.banyan.domain.layoutFamily
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class GedcomTest {
    private val nobody = Tables()

    private fun ged(vararg lines: String) = (listOf("0 HEAD", "1 CHAR UTF-8") + lines + "0 TRLR").joinToString("\n").toByteArray()

    private fun write(t: Tables) = buildString { writeGedcom(t, this) }

    private fun link(a: String, b: String, type: RelationType, status: RelationStatus? = null) =
        Relationship("$a$b$type", a, b, type, status)

    private val family = Tables(
        people = listOf(
            Person("me", "Asha", "Rao", "Ash, A", notes = "Private", isMe = true, sex = Sex.FEMALE),
            Person("dad", "Ravi", "Rao", sex = Sex.MALE, isDeceased = true),
            Person("mum", "Lata", "Rao", sex = Sex.FEMALE),
            Person("bro", "Arun", "Rao"),
            Person("ex", "Sam", "Old"),
            Person("step", "Nina", "New", sex = Sex.FEMALE),
            Person("son", "Dev", "Rao"),
            Person("aunt", "Uma", "S@m"),
            Person("uncle", "Hari", "Sam"),
            Person("gran", nicknames = "Granny"),
            Person("friend", "Kabir", "Shah")
        ),
        phones = listOf(Phone("p", "me", "+91 98450")),
        dates = listOf(
            ImportantDate("1", "me", DateType.BIRTHDAY, day = 14, month = 3, year = 1994),
            ImportantDate("2", "bro", DateType.BIRTHDAY, day = 9, month = 12),
            ImportantDate("3", "dad", DateType.DEATH, day = 1, month = 2, year = 2020),
            ImportantDate("4", "dad", DateType.ANNIVERSARY, day = 5, month = 6, year = 1990),
            ImportantDate("5", "mum", DateType.ANNIVERSARY, day = 5, month = 6, year = 1990)
        ),
        relationships = listOf(
            link("dad", "mum", RelationType.SPOUSE),
            link("dad", "me", RelationType.PARENT),
            link("mum", "me", RelationType.PARENT),
            link("dad", "bro", RelationType.PARENT),
            link("mum", "bro", RelationType.PARENT),
            link("ex", "me", RelationType.SPOUSE, RelationStatus.DIVORCED),
            link("bro", "step", RelationType.SPOUSE, RelationStatus.EX),
            link("me", "son", RelationType.ADOPTIVE_PARENT),
            link("step", "son", RelationType.STEP_PARENT),
            link("aunt", "uncle", RelationType.SIBLING),
            link("aunt", "dad", RelationType.SIBLING_IN_LAW),
            link("gran", "mum", RelationType.PARENT),
            link("friend", "me", RelationType.KNOWS)
        )
    )

    private fun Tables.name(id: String) = people.single { it.id == id }.let { it.firstName ?: it.nicknames }

    /** Links by name, as ids differ; a symmetric pair can be stored either way round. */
    private fun Tables.named() = relationships.map {
        val ends = listOf(name(it.personA), name(it.personB))
        Triple(if (it.type.symmetric) ends.sortedBy { n -> n } else ends, it.type, it.status)
    }.toSet()

    private fun Tables.namedDates() = dates.map { listOf(name(it.personId), it.type, it.day, it.month, it.year) }.toSet()

    @Test
    fun aFamilyComesBackTheSame() {
        val text = write(family)
        val back = readGedcom(text.toByteArray(), nobody).add
        assertEquals(family.named().filter { it.second != RelationType.KNOWS }.toSet(), back.named())
        assertEquals(family.namedDates(), back.namedDates())
        fun facts(t: Tables) = t.people.filter { it.firstName != "Kabir" }
            .map { listOf(it.firstName, it.lastName, it.nicknames, it.sex, it.isDeceased) }.toSet()
        assertEquals(facts(family), facts(back))
        assertEquals(back.people.map { it.id }, back.personTags.map { it.personId })
        assertTrue(back.personTags.all { it.tagId == FAMILY_TAG_ID })
        assertFalse(back.people.any { it.isMe })
    }

    @Test
    fun onlyFamilyFactsAreWritten() {
        val text = write(family)
        listOf("Kabir", "98450", "Private").forEach { assertFalse(it, it in text) }
        assertTrue("\r\n1 NAME Asha /Rao/\r\n" in text)
        assertTrue("\r\n2 DATE 14 MAR 1994\r\n" in text)
        assertTrue("\r\n2 DATE (9 DEC)\r\n" in text)
        assertTrue("\r\n1 NAME Uma /S@@m/\r\n" in text)
        assertTrue(text.startsWith("\uFEFF0 HEAD\r\n") && text.endsWith("0 TRLR\r\n"))
    }

    @Test
    fun namesCantAddLines() {
        val text = write(Tables(listOf(Person("me", "A\n0 @I9@ INDI", "B/C", isMe = true))))
        assertEquals(1, readGedcom(text.toByteArray(), nobody).add.people.size)
    }

    @Test
    fun readingTheSameFileAgainAddsNothing() {
        val file = write(family).toByteArray()
        val named = family.copy(
            people = family.people.filter { it.id != "gran" },
            relationships = family.relationships.filter {
                it.personA !=
                    "gran"
            }
        )
        val again = readGedcom(write(named).toByteArray(), named)
        assertTrue(again.isEmpty)
        assertEquals(9, again.matched.size)
        // A nickname alone is too little to match on.
        assertEquals(listOf("Granny"), readGedcom(file, family).add.people.map { it.nicknames })
    }

    @Test
    fun onlyASureMatchIsTheSamePerson() {
        val here = Tables(
            people = listOf(Person("a", "Ravi", "Rao"), Person("b", "Lata", "Rao"), Person("c", "Arun", "Rao"), Person("d", "Arun", "Rao")),
            dates = listOf(ImportantDate("1", "a", DateType.BIRTHDAY, day = 1, month = 1, year = 1950))
        )
        val found = readGedcom(
            ged(
                "0 @1@ INDI", "1 NAME Ravi /Rao/", "1 BIRT", "2 DATE 2 JAN 1980",
                "0 @2@ INDI", "1 NAME lata  /RAO/", "1 BIRT", "2 DATE 3 FEB 1952",
                "0 @3@ INDI", "1 NAME Arun /Rao/",
                "0 @4@ FAM", "1 WIFE @2@", "1 CHIL @1@"
            ),
            here
        )
        assertEquals(listOf("b"), found.matched.map { it.id })
        assertEquals(listOf("Ravi", "Arun"), found.add.people.map { it.firstName })
        assertEquals("b", found.add.relationships.single().personA)
        val years = found.add.dates.map { it.personId to it.year }.toSet()
        assertEquals("A missing birthday is filled in", setOf("b" to 1952, found.add.people[0].id to 1980), years)
    }

    @Test
    fun datesThatArentExactAreKeptInWords() {
        val t = readGedcom(
            ged(
                "0 @1@ INDI", "1 NAME Old /One/", "1 BIRT", "2 DATE ABT 1890", "1 DEAT", "2 DATE MAR 1950", "1 NOTE Kept a",
                "2 CONC  shop", "2 CONT in Pune",
                "0 @2@ INDI", "1 NAME Wife /One/ Sr.", "1 BIRT", "2 DATE 31 FEB 1890",
                "0 @3@ FAM", "1 HUSB @1@", "1 WIFE @2@", "1 MARR", "2 DATE MAY 1911"
            ),
            nobody
        ).add
        assertEquals("Kept a shop\nin Pune\nBorn ABT 1890\nDied MAR 1950", t.people[0].notes)
        assertTrue(t.people[0].isDeceased)
        assertEquals("One Sr.", t.people[1].lastName)
        assertEquals("Born 31 FEB 1890", t.people[1].notes)
        assertEquals(emptyList<ImportantDate>(), t.dates)
        assertEquals("1911-05", t.relationships.single().startDate)
    }

    @Test
    fun brokenFilesNeverBreakTheTree() {
        // A missing person, someone as their own parent, and three generations that go in a circle.
        val t = readGedcom(
            ged(
                "0 @1@ INDI", "1 NAME A /A/", "0 @2@ INDI", "1 NAME B /B/", "0 @3@ INDI",
                "0 @4@ FAM", "1 HUSB @1@", "1 CHIL @2@", "1 CHIL @1@", "1 CHIL @99@",
                "0 @5@ FAM", "1 HUSB @2@", "1 CHIL @3@", "1 CHIL @1@", "a line that isn't one",
                "0 @6@ FAM", "1 HUSB @3@", "1 CHIL @1@"
            ),
            nobody
        ).add
        assertEquals(listOf("A", "B", "Unknown"), t.people.map { it.firstName })
        assertEquals(
            listOf("A" to "B", "B" to "Unknown", "Unknown" to "A"),
            t.relationships.map {
                t.name(it.personA) to t.name(it.personB)
            }
        )
        val ids = t.people.map { it.id }
        assertEquals(ids.toSet(), layoutFamily(ids[0], ids, t.relationships.map { it.asFamilyLink() }).x.keys)
    }

    @Test
    fun otherFilesAndEncodings() {
        assertThrows(BackupProblem.NotAFamilyTree::class.java) { readGedcom("hello".toByteArray(), nobody) }
        assertThrows(BackupProblem.NotAFamilyTree::class.java) { readGedcom(ByteArray(0), nobody) }
        assertThrows(BackupProblem.NotAFamilyTree::class.java) { readGedcom(ged(), nobody) }
        val text = "0 HEAD\r\n1 CHAR ANSI\r\n0 @1@ INDI\r\n1 NAME José /Müller/\r\n0 TRLR"
        listOf(Charsets.UTF_8, Charsets.UTF_16, charset("windows-1252")).forEach {
            assertEquals("$it", "José", readGedcom(text.toByteArray(it), nobody).add.people.single().firstName)
        }
        val old = text.replace("ANSI", "ANSEL").toByteArray(charset("windows-1252"))
        assertThrows(BackupProblem.OldText::class.java) { readGedcom(old, nobody) }
    }
}
