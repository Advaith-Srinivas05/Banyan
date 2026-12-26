package io.github.advaithsrinivas05.banyan.data.backup

import io.github.advaithsrinivas05.banyan.data.db.ImportantDate
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.db.Tables
import io.github.advaithsrinivas05.banyan.domain.DateType
import java.io.File
import java.util.Base64

private fun Person.fullName() = listOfNotNull(firstName, lastName).joinToString(" ").ifBlank { nicknames.orEmpty() }

/** "1994-03-14", or "--03-14" without a year, as vCard writes it. */
private fun ImportantDate.iso(): String {
    fun two(n: Int) = n.toString().padStart(2, '0')
    return (year?.let { it.toString().padStart(4, '0') + "-" } ?: "--") + two(month) + "-" + two(day)
}

private fun Tables.birthdays() = dates.filter { it.type == DateType.BIRTHDAY }.associateBy { it.personId }

private fun vEscape(s: String) =
    s.replace("\\", "\\\\").replace(";", "\\;").replace(",", "\\,").replace("\r\n", "\\n").replace("\n", "\\n").replace("\r", "\\n")

/** Breaks a line every 75 bytes, never inside a character, as vCard asks. */
private fun fold(line: String): String {
    val out = StringBuilder()
    var bytes = 0
    line.codePoints().forEach { c ->
        val size = when {
            c < 0x80 -> 1
            c < 0x800 -> 2
            c < 0x10000 -> 3
            else -> 4
        }
        if (bytes + size > 75) {
            out.append("\r\n ")
            bytes = 1
        }
        out.appendCodePoint(c)
        bytes += size
    }
    return out.toString()
}

/** Writes everyone to [out] as vCard 3.0, one card at a time. */
fun writeVCards(t: Tables, out: Appendable) {
    val phones = t.phones.groupBy { it.personId }
    val emails = t.emails.groupBy { it.personId }
    val addresses = t.addresses.groupBy { it.personId }
    val birthdays = t.birthdays()
    t.people.forEach { p ->
        fun line(s: String) = out.append(fold(s)).append("\r\n")
        var group = 0

        // A label vCard has no type for goes on the X-ABLabel line that contacts apps share.
        fun labelled(name: String, label: String?, value: String) {
            val type = when (label?.trim()?.lowercase()) {
                null, "" -> ""
                "mobile" -> ";TYPE=CELL"
                "home" -> ";TYPE=HOME"
                "work" -> ";TYPE=WORK"
                else -> null
            }
            if (type != null) {
                line("$name$type:$value")
            } else {
                group++
                line("item$group.$name:$value")
                line("item$group.X-ABLabel:${vEscape(label.orEmpty())}")
            }
        }
        line("BEGIN:VCARD")
        line("VERSION:3.0")
        line("N:${vEscape(p.lastName.orEmpty())};${vEscape(p.firstName.orEmpty())};;;")
        line("FN:${vEscape(p.fullName())}")
        p.nicknames?.let { line("NICKNAME:${vEscape(it)}") }
        phones[p.id].orEmpty().forEach { labelled("TEL", it.label, vEscape(it.number)) }
        emails[p.id].orEmpty().forEach { labelled("EMAIL", it.label, vEscape(it.address)) }
        addresses[p.id].orEmpty().forEach { labelled("ADR", it.label, ";;${vEscape(it.value)};;;;") }
        birthdays[p.id]?.let { line("BDAY:${it.iso()}") }
        p.notes?.let { line("NOTE:${vEscape(it)}") }
        p.photoPath?.let { runCatching { File(it).readBytes() }.getOrNull() }?.let {
            line("PHOTO;ENCODING=b;TYPE=JPEG:${Base64.getEncoder().encodeToString(it)}")
        }
        line("END:VCARD")
    }
}

// A cell starting like a formula would run as one in a spreadsheet, and names can come from other people's contact
// cards. Phone numbers and dates start with + or - and are safe.
private val formula = Regex("^(?:[=@\\t\\r]|[+-](?![\\d\\s().;+-]*$))")

private fun cell(s: String) = "\"" + (if (formula.containsMatchIn(s)) "'$s" else s).replace("\"", "\"\"") + "\""

/** Writes one row per person to [out]. */
fun writeCsv(t: Tables, out: Appendable) {
    val phones = t.phones.groupBy({ it.personId }, { it.number })
    val emails = t.emails.groupBy({ it.personId }, { it.address })
    val addresses = t.addresses.groupBy({ it.personId }, { it.value })
    val names = t.tags.associate { it.id to it.name }
    val groups = t.personTags.groupBy({ it.personId }, { names[it.tagId].orEmpty() })
    val birthdays = t.birthdays()

    fun row(cells: List<String>) = out.append(cells.joinToString(",", transform = ::cell)).append("\r\n")
    // Excel needs the mark to read the file as UTF-8.
    out.append('\uFEFF')
    row(listOf("First name", "Last name", "Nicknames", "Birthday", "Phones", "Emails", "Addresses", "Groups", "Passed away", "Notes"))
    t.people.forEach { p ->
        fun many(m: Map<String, List<String>>) = m[p.id].orEmpty().joinToString("; ")
        row(
            listOf(
                p.firstName.orEmpty(),
                p.lastName.orEmpty(),
                p.nicknames.orEmpty(),
                birthdays[p.id]?.iso().orEmpty(),
                many(phones),
                many(emails),
                many(addresses),
                many(groups),
                if (p.isDeceased) "Yes" else "",
                p.notes.orEmpty()
            )
        )
    }
}
