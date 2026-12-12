package io.github.advaithsrinivas05.banyan.ui.people

import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.system.ContactRow
import io.github.advaithsrinivas05.banyan.ui.common.displayName
import java.text.Normalizer

/** One row of the People list: someone in Banyan, or a phone contact nobody is linked to. */
sealed interface Entry {
    val name: String
    val key: String

    data class Banyan(val row: PersonRow) : Entry {
        override val name get() = row.person.displayName
        override val key get() = row.person.id
    }

    /** [mightBe] is the Banyan person this contact looks like, shown only in search. */
    data class Phone(val contact: ContactRow, val mightBe: Person? = null) : Entry {
        override val name get() = contact.name
        override val key get() = "c:" + contact.key
    }
}

data class Section(val letter: String, val entries: List<Entry>)

/** The list's letter for [name]: A to Z with accents dropped, "#" for digits, symbols and other scripts. */
fun letterOf(name: String): String {
    val c = Normalizer.normalize(name.trim().take(1), Normalizer.Form.NFD).firstOrNull()?.uppercaseChar() ?: return "#"
    return if (c in 'A'..'Z') c.toString() else "#"
}

/** Favourites and A to Z sections, Banyan people and phone-only contacts merged. */
data class PeopleList(val favourites: List<Entry>, val sections: List<Section>)

/**
 * Merges [rows] with the phonebook. [linked] maps a contact's key to the person linked to it; those contacts show only
 * as that person. [lookAlikes] maps a contact's key to the person it looks like: hidden unless [searching], when it
 * shows with a "Might be" hint. [phone] is false when phone contacts are filtered out.
 */
fun peopleList(
    rows: List<PersonRow>,
    contacts: List<ContactRow>,
    linked: Map<String, String>,
    lookAlikes: Map<String, Person>,
    searching: Boolean,
    phone: Boolean
): PeopleList {
    val starredContacts = contacts.filter { it.starred }.mapNotNullTo(HashSet()) { linked[it.key] }
    val others = if (!phone) {
        emptyList()
    } else {
        contacts.filter { it.key !in linked && (searching || it.key !in lookAlikes) }
            .map { Entry.Phone(it, lookAlikes[it.key]) }
    }
    val banyan = rows.filterNot { it.person.isMe && !searching }.map(Entry::Banyan)
    val byName = compareBy<Entry, String>(String.CASE_INSENSITIVE_ORDER) { it.name }
    val all = (banyan + others).sortedWith(compareBy<Entry> { letterOf(it.name) == "#" }.then(byName))
    val favourites = if (searching) {
        emptyList()
    } else {
        all.filter { e ->
            when (e) {
                is Entry.Banyan -> e.row.person.starred || e.row.person.id in starredContacts
                is Entry.Phone -> e.contact.starred
            }
        }
    }
    val sections = all.groupBy { letterOf(it.name) }.map { (l, e) -> Section(l, e) }
    return PeopleList(favourites, sections)
}

/** Phone contacts whose name or number contains [query]; a number needs at least three digits. */
fun searchContacts(contacts: List<ContactRow>, query: String): List<ContactRow> {
    val q = query.trim()
    if (q.isEmpty()) return contacts
    val digits = q.filter(Char::isDigit)
    return contacts.filter {
        it.name.contains(q, true) || (digits.length >= 3 && it.number?.filter(Char::isDigit)?.contains(digits) == true)
    }
}
