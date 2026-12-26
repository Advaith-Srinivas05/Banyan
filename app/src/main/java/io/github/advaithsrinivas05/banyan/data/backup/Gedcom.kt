package io.github.advaithsrinivas05.banyan.data.backup

import io.github.advaithsrinivas05.banyan.BuildConfig
import io.github.advaithsrinivas05.banyan.data.db.FAMILY_TAG_ID
import io.github.advaithsrinivas05.banyan.data.db.ImportantDate
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.db.PersonTag
import io.github.advaithsrinivas05.banyan.data.db.Relationship
import io.github.advaithsrinivas05.banyan.data.db.Tables
import io.github.advaithsrinivas05.banyan.data.db.newId
import io.github.advaithsrinivas05.banyan.domain.DateType
import io.github.advaithsrinivas05.banyan.domain.Link
import io.github.advaithsrinivas05.banyan.domain.RelationStatus
import io.github.advaithsrinivas05.banyan.domain.RelationType
import io.github.advaithsrinivas05.banyan.domain.Sex
import io.github.advaithsrinivas05.banyan.domain.checkLink
import io.github.advaithsrinivas05.banyan.domain.isValidDate
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.Charset

// GEDCOM 5.5.1, which every genealogy app reads. People are INDI records; a couple and their children are a FAM record.

private val MONTHS = listOf("JAN", "FEB", "MAR", "APR", "MAY", "JUN", "JUL", "AUG", "SEP", "OCT", "NOV", "DEC")

/** Links a FAM record can't say, written as an association of the second person with the first. */
private val ASSOCIATED = mapOf(
    RelationType.STEP_PARENT to "Step-parent",
    RelationType.PARENT_IN_LAW to "Parent-in-law",
    RelationType.SIBLING to "Sibling",
    RelationType.HALF_SIBLING to "Half-sibling",
    RelationType.STEP_SIBLING to "Step-sibling",
    RelationType.SIBLING_IN_LAW to "Sibling-in-law"
)

private const val ADOPTED = "adopted"
private const val SEPARATED = "Separated"

/** "14 MAR 1994", or "(14 MAR)" without a year, which the format allows only as a phrase. */
private fun ImportantDate.gedcom() = "$day ${MONTHS[month - 1]}".let { if (year == null) "($it)" else "$it $year" }

private class Family(val parents: Set<String>) {
    /** Each child, and whether they were adopted. */
    val children = LinkedHashMap<String, Boolean>()
    var couple: Relationship? = null
}

/** Writes the people with family links, and you, to [out] as GEDCOM. Contact details, notes and photos stay out of it. */
fun writeGedcom(t: Tables, out: Appendable) {
    val links = t.relationships.filter { it.type.isFamily }
    val related = links.flatMap { listOf(it.personA, it.personB) }.toSet()
    val people = t.people.filter { it.isMe || it.id in related }
    val sexes = people.associate { it.id to it.sex }
    val dates = t.dates.groupBy { it.personId }

    val families = LinkedHashMap<Set<String>, Family>()
    fun family(parents: Set<String>) = families.getOrPut(parents) { Family(parents) }
    links.filter { it.type == RelationType.SPOUSE }.forEach { family(setOf(it.personA, it.personB)).couple = it }
    fun addChildren(type: RelationType) =
        links.filter { it.type == type }.groupBy({ it.personB }, { it.personA }).forEach { (child, parents) ->
            parents.chunked(2).forEach { family(it.toSet()).children.putIfAbsent(child, type != RelationType.PARENT) }
        }
    addChildren(RelationType.PARENT)
    addChildren(RelationType.ADOPTIVE_PARENT)

    // Siblings whose parents aren't known share a family without any.
    val parentsOf = links.filter { it.type == RelationType.PARENT }.groupBy({ it.personB }, { it.personA }).mapValues { it.value.toSet() }
    val siblings = links.filter { it.type == RelationType.SIBLING }
    val orphans = HashMap<String, MutableSet<String>>()
    siblings.filter { it.personA !in parentsOf && it.personB !in parentsOf }.forEach {
        val all = orphans[it.personA].orEmpty() + orphans[it.personB].orEmpty() + it.personA + it.personB
        all.toMutableSet().let { set -> all.forEach { id -> orphans[id] = set } }
    }
    val groups = orphans.values.distinct().map { ids -> Family(emptySet()).apply { ids.sorted().forEach { children[it] = false } } }

    val all = families.values + groups
    val indi = people.withIndex().associate { (i, p) -> p.id to "@I${i + 1}@" }
    val fam = all.withIndex().associate { (i, f) -> f to "@F${i + 1}@" }
    val asChild = all.flatMap { f -> f.children.map { (id, adopted) -> id to (f to adopted) } }.groupBy({ it.first }, { it.second })
    val asParent = all.flatMap { f -> f.parents.map { it to f } }.groupBy({ it.first }, { it.second })
    val associated = links.filter {
        it.type in ASSOCIATED &&
            (it.type != RelationType.SIBLING || (parentsOf[it.personA] != parentsOf[it.personB] && it.personA !in orphans))
    }.groupBy { it.personB }

    fun line(s: String) = out.append(s).append("\r\n")

    /** Keeps [s] on one line, with "@" doubled as the format asks. */
    fun text(s: String) = s.replace(Regex("\\s+"), " ").trim().replace("@", "@@")

    // Some apps read the file as Latin letters without the mark.
    out.append('\uFEFF')
    line("0 HEAD")
    line("1 SOUR Banyan")
    line("2 VERS ${BuildConfig.VERSION_NAME}")
    line("1 SUBM @U1@")
    line("1 GEDC")
    line("2 VERS 5.5.1")
    line("2 FORM LINEAGE-LINKED")
    line("1 CHAR UTF-8")
    line("0 @U1@ SUBM")
    line("1 NAME Banyan")
    people.forEach { p ->
        val first = p.firstName?.replace('/', ' ')?.let(::text).orEmpty()
        val last = p.lastName?.replace('/', ' ')?.let(::text).orEmpty()
        val nick = p.nicknames?.let(::text).orEmpty()
        line("0 ${indi[p.id]} INDI")
        // A surname sits between slashes. Someone with only a nickname goes by that.
        line("1 NAME " + if (first.isEmpty() && last.isEmpty()) nick.replace('/', ' ') else "$first /$last/".trim())
        if (first.isNotEmpty()) line("2 GIVN $first")
        if (last.isNotEmpty()) line("2 SURN $last")
        if (nick.isNotEmpty()) line("2 NICK $nick")
        p.sex?.let { line("1 SEX ${it.name.first()}") }
        fun date(type: DateType) = dates[p.id]?.firstOrNull { it.type == type }
        date(DateType.BIRTHDAY)?.let {
            line("1 BIRT")
            line("2 DATE ${it.gedcom()}")
        }
        val died = date(DateType.DEATH)
        if (died != null) {
            line("1 DEAT")
            line("2 DATE ${died.gedcom()}")
        } else if (p.isDeceased) {
            line("1 DEAT Y")
        }
        asChild[p.id]?.forEach { (f, adopted) ->
            line("1 FAMC ${fam[f]}")
            if (adopted) line("2 PEDI $ADOPTED")
        }
        asParent[p.id]?.forEach { line("1 FAMS ${fam[it]}") }
        associated[p.id]?.forEach {
            line("1 ASSO ${indi[it.personA]}")
            line("2 RELA ${ASSOCIATED[it.type]}")
        }
    }
    all.forEach { f ->
        line("0 ${fam[f]} FAM")
        val parents = f.parents.sortedBy { listOf(Sex.MALE, null, Sex.FEMALE).indexOf(sexes[it]) }
        // The format has one place for each, so a couple of the same sex takes both, as other apps do.
        if (parents.size == 1 && sexes[parents[0]] == Sex.FEMALE) {
            line("1 WIFE ${indi[parents[0]]}")
        } else {
            parents.zip(listOf("HUSB", "WIFE")).forEach { (id, tag) -> line("1 $tag ${indi[id]}") }
        }
        f.children.keys.forEach { line("1 CHIL ${indi[it]}") }
        f.couple?.let { c ->
            fun anniversaries(id: String) = dates[id].orEmpty().filter { it.type == DateType.ANNIVERSARY }
            val shared = anniversaries(c.personA).firstOrNull { a -> anniversaries(c.personB).any { it.gedcom() == a.gedcom() } }
            (shared?.gedcom() ?: c.startDate?.let(::fromIso))?.let {
                line("1 MARR")
                line("2 DATE $it")
            }
            if (c.status == RelationStatus.DIVORCED) line("1 DIV Y")
            if (c.status == RelationStatus.EX) {
                line("1 EVEN")
                line("2 TYPE $SEPARATED")
            }
        }
    }
    line("0 TRLR")
}

/** "2001", "2001-05" or "2001-05-14" as GEDCOM writes it, or null for anything else. */
private fun fromIso(iso: String): String? {
    val parts = iso.split('-').map { it.toIntOrNull() ?: return null }
    val month = parts.getOrNull(1)?.let { MONTHS.getOrNull(it - 1) ?: return null }
    return listOfNotNull(parts.getOrNull(2), month, parts[0]).joinToString(" ")
}

/** A line of the file with the lines under it. */
private class Node(val id: String?, val tag: String, val value: String) {
    val under = ArrayList<Node>()

    fun all(tag: String) = under.filter { it.tag == tag }

    fun first(tag: String) = under.firstOrNull { it.tag == tag }

    /** The record [value] points to. */
    val target get() = value.trim().takeIf { it.length > 2 && it.startsWith("@") && it.endsWith("@") }?.trim('@')

    /** The whole text, with its continued lines. */
    val text: String
        get() = buildString {
            append(value)
            under.forEach {
                when (it.tag) {
                    "CONT" -> append('\n').append(it.value)
                    "CONC" -> append(it.value)
                }
            }
        }.replace("@@", "@").trim()
}

private val LINE = Regex("^\\s*(\\d{1,2})\\s+(?:@([^@]+)@\\s+)?([A-Za-z0-9_]+)(?: (.*))?$")

private fun parse(text: String): List<Node> {
    val top = ArrayList<Node>()
    val path = ArrayList<Node>()
    text.lineSequence().forEach { raw ->
        val (level, id, tag, value) = LINE.find(raw)?.destructured ?: return@forEach
        val node = Node(id.ifEmpty { null }, tag.uppercase(), value)
        while (path.size > level.toInt()) path.removeAt(path.lastIndex)
        (path.lastOrNull()?.under ?: top).add(node)
        path.add(node)
    }
    return top
}

private fun decodeStrict(bytes: ByteArray, charset: Charset): String? = try {
    charset.newDecoder().decode(ByteBuffer.wrap(bytes)).toString()
} catch (_: CharacterCodingException) {
    null
}

/** The text of a GEDCOM file, which says in its own header how it is written. */
private fun decode(bytes: ByteArray): String {
    fun starts(vararg mark: Int) = bytes.size >= mark.size && mark.withIndex().all { (i, b) -> bytes[i] == b.toByte() }
    val text = when {
        starts(0xFF, 0xFE) || starts(0xFE, 0xFF) -> bytes.toString(Charsets.UTF_16)
        starts('0'.code, 0) -> bytes.toString(Charsets.UTF_16LE)
        else -> decodeStrict(bytes, Charsets.UTF_8) ?: bytes.toString(Charset.forName("windows-1252")).also {
            // ANSEL puts accents before their letters, so reading it as anything else would spoil names.
            if (Regex("(?m)^\\s*1 CHAR ANSEL").containsMatchIn(it)) throw BackupProblem.OldText()
        }
    }
    return text.removePrefix("\uFEFF")
}

private val DATE = Regex("(?:(\\d{1,2}) )?(?:(${MONTHS.joinToString("|")})[A-Z]* )?(\\d{3,4})")
private val YEARLESS = Regex("(\\d{1,2}) (${MONTHS.joinToString("|")})[A-Z]*")

/** A date, or part of one. */
private class Read(val year: Int?, val month: Int?, val day: Int?) {
    val full get() = day != null && month != null
    val iso get() = year?.let { y -> listOfNotNull(y, month, day).joinToString("-") { it.toString().padStart(if (it == y) 4 else 2, '0') } }
}

/** Reads [value] if it is one exact date; "ABT 1950", ranges and other calendars give null. */
private fun readDate(value: String): Read? {
    val s = value.uppercase().replace("@#DGREGORIAN@", "").replace(Regex("[()]"), "").trim().replace(Regex("\\s+"), " ")
    fun month(name: String) = MONTHS.indexOf(name).takeIf { it >= 0 }?.plus(1)
    val read = DATE.matchEntire(s)?.destructured?.let { (d, m, y) -> Read(y.toInt(), month(m), d.toIntOrNull()) }
        ?: YEARLESS.matchEntire(s)?.destructured?.let { (d, m) -> Read(null, month(m), d.toInt()) }
        ?: return null
    if (read.day != null && (read.month == null || !isValidDate(read.day, read.month, read.year))) return null
    return read
}

/**
 * What a family file would add: [add] holds only new rows. [matched] are people in it who are in Banyan already; their
 * details stay as they are and only missing links and dates are added.
 */
class FamilyImport(val add: Tables, val matched: List<Person>) {
    val isEmpty get() = add.people.isEmpty() && add.relationships.isEmpty() && add.dates.isEmpty()
}

private fun Person.matchName() = listOfNotNull(firstName, lastName).joinToString(" ").lowercase().replace(Regex("\\s+"), " ").trim()

/** Reads the GEDCOM file [bytes] against what Banyan has [now]. Throws a [BackupProblem] if it isn't one. */
fun readGedcom(bytes: ByteArray, now: Tables, at: Long = System.currentTimeMillis()): FamilyImport {
    val records = parse(decode(bytes))
    if (records.firstOrNull()?.tag != "HEAD") throw BackupProblem.NotAFamilyTree()
    val byId = records.filter { it.id != null }.associateBy { it.id!! }
    val indis = records.filter { it.tag == "INDI" && it.id != null }
    if (indis.isEmpty()) throw BackupProblem.NotAFamilyTree()

    val dates = ArrayList<ImportantDate>()
    val read = indis.associate { node ->
        val id = newId()
        val notes = node.all("NOTE").mapNotNull { n -> (n.target?.let { byId[it]?.text } ?: n.text).ifBlank { null } }.toMutableList()
        fun event(tag: String, type: DateType, word: String) {
            val value = node.all(tag).firstNotNullOfOrNull { it.first("DATE")?.text?.ifBlank { null } } ?: return
            val d = readDate(value)
            if (d?.full == true) {
                dates += ImportantDate(personId = id, type = type, day = d.day!!, month = d.month!!, year = d.year)
            } else {
                // Banyan's dates need a day, so part of one is kept in words.
                notes += "$word $value"
            }
        }
        event("BIRT", DateType.BIRTHDAY, "Born")
        event("DEAT", DateType.DEATH, "Died")
        node.id!! to node.toPerson(id, notes, at)
    }

    val same = match(read.values, dates, now)
    fun idOf(pointer: String?) = pointer?.let { read[it] }?.let { same[it.id]?.id ?: it.id }

    val known = now.relationships.groupBy {
        setOf(it.personA, it.personB)
    }.mapValues { (_, l) -> l.map { Link(it.personA, it.personB, it.type) } }
    val links = LinkedHashMap<Link, Relationship>()
    val between = HashMap<Set<String>, MutableList<Link>>()
    fun link(from: String?, to: String?, type: RelationType, status: RelationStatus? = null, start: String? = null) {
        if (from == null || to == null) return
        val l = Link(from, to, type).canonical()
        val pair = setOf(from, to)
        val there = between.getOrPut(pair) { known[pair].orEmpty().toMutableList() }
        if (checkLink(l, there) != null) return
        there += l
        links[l] = Relationship(personA = l.from, personB = l.to, type = l.type, status = status, startDate = start)
    }

    records.filter { it.tag == "FAM" }.forEach { f ->
        val parents = (f.all("HUSB") + f.all("WIFE")).mapNotNull { p -> idOf(p.target)?.let { p.tag to it } }.distinctBy { it.second }
        val children = (
            f.all("CHIL").mapNotNull { it.target } +
                indis.filter { i -> i.all("FAMC").any { it.target == f.id } }.map { it.id!! }
            )
            .distinct()
        if (parents.size == 2) {
            val (a, b) = parents.map { it.second }
            val status = when {
                f.first("DIV") != null -> RelationStatus.DIVORCED
                f.all("EVEN").any { it.first("TYPE")?.value.equals(SEPARATED, ignoreCase = true) } -> RelationStatus.EX
                else -> null
            }
            val wed = f.all("MARR").firstNotNullOfOrNull { it.first("DATE") }?.let { readDate(it.text) }
            link(a, b, RelationType.SPOUSE, status, wed?.iso)
            if (wed?.full == true && status == null) {
                listOf(a, b).forEach {
                    dates +=
                        ImportantDate(personId = it, type = DateType.ANNIVERSARY, day = wed.day!!, month = wed.month!!, year = wed.year)
                }
            }
        }
        children.forEach { child ->
            val famc = byId[child]?.all("FAMC")?.firstOrNull { it.target == f.id }
            parents.forEach { (tag, parent) ->
                // Family Tree Maker and others say it for each parent.
                val each = f.all("CHIL").firstOrNull { it.target == child }?.first(if (tag == "HUSB") "_FREL" else "_MREL")
                val type = when ((each ?: famc?.first("PEDI"))?.value?.trim()?.lowercase()) {
                    ADOPTED, "foster" -> RelationType.ADOPTIVE_PARENT
                    "step" -> RelationType.STEP_PARENT
                    else -> RelationType.PARENT
                }
                link(parent, idOf(child), type)
            }
        }
        // With a parent in common they are siblings without a link.
        if (parents.isEmpty()) {
            children.forEachIndexed { i, a -> children.drop(i + 1).forEach { link(idOf(a), idOf(it), RelationType.SIBLING) } }
        }
    }
    val types = ASSOCIATED.entries.associate { (type, word) -> word.lowercase() to type }
    indis.forEach { node ->
        node.all("ASSO").forEach { a ->
            types[a.first("RELA")?.value?.trim()?.lowercase()]?.let { link(idOf(a.target), idOf(node.id), it) }
        }
    }

    val people = read.values.filter { it.id !in same }
    val have = now.dates.map { it.personId to it.type }.toSet()
    return FamilyImport(
        Tables(
            people = people,
            dates = dates.map { d -> d.copy(personId = same[d.personId]?.id ?: d.personId) }
                .filter { (it.personId to it.type) !in have }
                // A wedding read from two records of the same couple.
                .distinctBy { listOf(it.personId, it.type, it.day, it.month, it.year) },
            relationships = links.values.toList(),
            personTags = people.map { PersonTag(it.id, FAMILY_TAG_ID) }
        ),
        read.values.mapNotNull { same[it.id] }
    )
}

private fun Node.toPerson(id: String, notes: List<String>, at: Long): Person {
    val name = first("NAME")
    val parts = name?.text.orEmpty().split('/').map { it.trim() }
    fun piece(tag: String) = name?.first(tag)?.text?.ifBlank { null }
    var first = parts[0].ifEmpty { null } ?: piece("GIVN")
    // What follows the surname is a suffix such as "Jr."
    val last = parts.drop(1).filter { it.isNotEmpty() }.joinToString(" ").ifEmpty { null } ?: piece("SURN")
    val nick = piece("NICK")
    if (last == null && first == nick && piece("GIVN") == null) first = null
    // Placeholders still hold a family together.
    if (first == null && last == null && nick == null) first = "Unknown"
    return Person(
        id = id,
        firstName = first,
        lastName = last,
        nicknames = nick,
        notes = notes.joinToString("\n").ifEmpty { null },
        isDeceased = listOf("DEAT", "BURI", "CREM").any { first(it) != null },
        createdAt = at,
        updatedAt = at,
        sex = when (first("SEX")?.value?.trim()?.uppercase()) {
            "M" -> Sex.MALE
            "F" -> Sex.FEMALE
            else -> null
        }
    )
}

/**
 * People in the file who are in Banyan already, by the file person's id: the only one of that full name on both sides,
 * with no different birthday.
 */
private fun match(read: Collection<Person>, dates: List<ImportantDate>, now: Tables): Map<String, Person> {
    fun Iterable<ImportantDate>.birthdays() = filter { it.type == DateType.BIRTHDAY }.associateBy { it.personId }
    val here = now.people.groupBy { it.matchName() }
    val births = dates.birthdays()
    val birthsHere = now.dates.birthdays()
    return read.groupBy { it.matchName() }.mapNotNull { (name, them) ->
        val a = them.singleOrNull() ?: return@mapNotNull null
        val b = here[name]?.singleOrNull() ?: return@mapNotNull null
        // A first name alone is too little to go by.
        if (a.firstName == null || a.lastName == null) return@mapNotNull null
        val x = births[a.id]
        val y = birthsHere[b.id]
        val differ = x != null &&
            y != null &&
            (x.day != y.day || x.month != y.month || (x.year != null && y.year != null && x.year != y.year))
        if (differ) null else a.id to b
    }.toMap()
}
