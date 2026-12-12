package io.github.advaithsrinivas05.banyan.ui.people

import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.repo.CONTACT_PREFIX
import io.github.advaithsrinivas05.banyan.data.system.ContactRow
import io.github.advaithsrinivas05.banyan.ui.common.displayName
import java.text.Normalizer

/** One row of the People list: someone in Banyan, or a phone contact nobody is linked to. */
sealed interface Entry {
    val name: String
    val key: String
    val starred: Boolean

    data class Banyan(val row: PersonRow) : Entry {
        override val name get() = row.person.displayName
        override val key get() = row.person.id
        override val starred get() = row.person.starred
    }

    /** [mightBe] is the Banyan person this contact looks like by name, shown in search and Favourites. */
    data class Phone(val contact: ContactRow, val mightBe: Person? = null) : Entry {
        override val name get() = contact.name
        override val key get() = CONTACT_PREFIX + contact.key
        override val starred get() = contact.starred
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
 * as that person. [lookAlikes] maps a contact's key to the person it looks like by name: hidden from A to Z unless
 * [searching], and shown with a "Might be" hint. [phone] is false when phone contacts are filtered out.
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
    // A starred look-alike is left out of A to Z but still shows here, with its hint, to match the phone's favourites.
    val favourites = if (searching) {
        emptyList()
    } else {
        val phoneStars = if (phone) {
            contacts.filter { it.starred && it.key !in linked }.map { Entry.Phone(it, lookAlikes[it.key]) }
        } else {
            emptyList()
        }
        (banyan.filter { it.row.person.starred || it.row.person.id in starredContacts } + phoneStars)
            .sortedWith(compareBy<Entry> { letterOf(it.name) == "#" }.then(byName))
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

/** Everyone [list] shows who can be picked in select mode: all but you. */
fun pickable(list: PeopleList): List<Entry> =
    (list.favourites + list.sections.flatMap { it.entries }).distinctBy { it.key }.filterNot { it is Entry.Banyan && it.row.person.isMe }

/** Favourite in select mode stars everyone picked, unless they all are already; then it unstars them. */
fun starsPicked(picked: Collection<Entry>) = !picked.all { it.starred }
