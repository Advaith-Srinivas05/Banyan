package io.github.advaithsrinivas05.banyan.data.backup

import io.github.advaithsrinivas05.banyan.data.db.Address
import io.github.advaithsrinivas05.banyan.data.db.Email
import io.github.advaithsrinivas05.banyan.data.db.ImportantDate
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.db.PersonTag
import io.github.advaithsrinivas05.banyan.data.db.Phone
import io.github.advaithsrinivas05.banyan.data.db.Tables
import io.github.advaithsrinivas05.banyan.data.db.Tag
import io.github.advaithsrinivas05.banyan.domain.DateType
import java.io.File
import java.util.Base64
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExportsTest {
    private val people = Tables(
        people = listOf(
            Person("a", "Asha", "Rao; Jr", "Ash, A", notes = "Likes \"tea\"\nand cake"),
            Person("b", nicknames = "=HYPERLINK(1)", isDeceased = true)
        ),
        phones = listOf(Phone("1", "a", "+91 98450", "Mobile"), Phone("2", "a", "080-123", "Reception")),
        emails = listOf(Email("3", "a", "a@b.c")),
        addresses = listOf(Address("4", "a", "1 Main St, Pune", "Home")),
        dates = listOf(
            ImportantDate("5", "a", DateType.BIRTHDAY, day = 3, month = 4, year = 1994),
            ImportantDate("6", "b", DateType.BIRTHDAY, day = 9, month = 12)
        ),
        tags = listOf(Tag("t", "Work", 1)),
        personTags = listOf(PersonTag("a", "t"))
    )

    @Test
    fun vCardsCarryEveryDetailEscaped() {
        val cards = buildString { writeVCards(people, this) }
        assertEquals(
            listOf(
                "BEGIN:VCARD",
                "VERSION:3.0",
                "N:Rao\\; Jr;Asha;;;",
                "FN:Asha Rao\\; Jr",
                "NICKNAME:Ash\\, A",
                "TEL;TYPE=CELL:+91 98450",
                "item1.TEL:080-123",
                "item1.X-ABLabel:Reception",
                "EMAIL:a@b.c",
                "ADR;TYPE=HOME:;;1 Main St\\, Pune;;;;",
                "BDAY:1994-04-03",
                "NOTE:Likes \"tea\"\\nand cake",
                "END:VCARD"
            ),
            cards.split("\r\n").take(13)
        )
        assertTrue("\r\nFN:=HYPERLINK(1)\r\n" in cards)
        assertTrue("\r\nBDAY:--12-09\r\n" in cards)
    }

    @Test
    fun longLinesAreFoldedWithoutSplittingCharacters() {
        val photo = File.createTempFile("photo", ".jpg").apply { writeBytes(ByteArray(200) { it.toByte() }) }
        val note = "茶".repeat(60)
        val cards = buildString { writeVCards(Tables(listOf(Person("a", "Asha", notes = note, photoPath = photo.path))), this) }
        assertTrue(cards.split("\r\n").all { it.toByteArray().size <= 75 })
        val whole = cards.replace("\r\n ", "")
        assertTrue("NOTE:$note\r\n" in whole)
        assertTrue("PHOTO;ENCODING=b;TYPE=JPEG:${Base64.getEncoder().encodeToString(photo.readBytes())}\r\n" in whole)
        photo.delete()
    }

    @Test
    fun spreadsheetCellsAreQuotedAndNeverFormulas() {
        val rows = buildString { writeCsv(people, this) }
        assertTrue(rows.startsWith("\uFEFF\"First name\","))
        assertTrue(
            (
                "\"Asha\",\"Rao; Jr\",\"Ash, A\",\"1994-04-03\",\"+91 98450; 080-123\",\"a@b.c\",\"1 Main St, Pune\",\"Work\",\"\"," +
                    "\"Likes \"\"tea\"\"\nand cake\"\r\n"
                ) in rows
        )
        assertTrue("\"\",\"\",\"'=HYPERLINK(1)\",\"--12-09\",\"\",\"\",\"\",\"\",\"Yes\",\"\"\r\n" in rows)
    }
}
