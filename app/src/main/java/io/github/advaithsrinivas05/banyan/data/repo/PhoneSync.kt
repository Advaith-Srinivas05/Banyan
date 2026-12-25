package io.github.advaithsrinivas05.banyan.data.repo

import android.graphics.Bitmap
import io.github.advaithsrinivas05.banyan.data.AppSettings
import io.github.advaithsrinivas05.banyan.data.PhotoStore
import io.github.advaithsrinivas05.banyan.data.db.Address
import io.github.advaithsrinivas05.banyan.data.db.BanyanDatabase
import io.github.advaithsrinivas05.banyan.data.db.ContactLink
import io.github.advaithsrinivas05.banyan.data.db.Email
import io.github.advaithsrinivas05.banyan.data.db.ImportantDate
import io.github.advaithsrinivas05.banyan.data.db.Interaction
import io.github.advaithsrinivas05.banyan.data.db.InteractionSource
import io.github.advaithsrinivas05.banyan.data.db.InteractionType
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.db.PersonDetails
import io.github.advaithsrinivas05.banyan.data.db.PersonTag
import io.github.advaithsrinivas05.banyan.data.db.Phone
import io.github.advaithsrinivas05.banyan.data.db.SeenEventRow
import io.github.advaithsrinivas05.banyan.data.system.CalendarReader
import io.github.advaithsrinivas05.banyan.data.system.ContactAccount
import io.github.advaithsrinivas05.banyan.data.system.ContactRow
import io.github.advaithsrinivas05.banyan.data.system.ContactsReader
import io.github.advaithsrinivas05.banyan.data.system.ContactsWriter
import io.github.advaithsrinivas05.banyan.data.system.PhoneContact
import io.github.advaithsrinivas05.banyan.data.system.PhoneLogReader
import io.github.advaithsrinivas05.banyan.domain.ContactKind
import io.github.advaithsrinivas05.banyan.domain.DateSuggestion
import io.github.advaithsrinivas05.banyan.domain.DateType
import io.github.advaithsrinivas05.banyan.domain.Matchable
import io.github.advaithsrinivas05.banyan.domain.SeenEvent
import io.github.advaithsrinivas05.banyan.domain.Sex
import io.github.advaithsrinivas05.banyan.domain.SourceEvent
import io.github.advaithsrinivas05.banyan.domain.SyncWay
import io.github.advaithsrinivas05.banyan.domain.Wanted
import io.github.advaithsrinivas05.banyan.domain.YearlyDay
import io.github.advaithsrinivas05.banyan.domain.birthdayValue
import io.github.advaithsrinivas05.banyan.domain.dateSuggestions
import io.github.advaithsrinivas05.banyan.domain.logEntries
import io.github.advaithsrinivas05.banyan.domain.numberKey
import io.github.advaithsrinivas05.banyan.domain.numberLinks
import io.github.advaithsrinivas05.banyan.domain.settledEvents
import io.github.advaithsrinivas05.banyan.domain.syncWay
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** What Banyan writes to a linked contact: name, nickname, notes, numbers, emails, addresses and dates. */
fun contactWanted(d: PersonDetails): List<Wanted> = buildList {
    val p = d.person
    if (p.firstName != null || p.lastName != null) add(Wanted(ContactKind.NAME, "${p.firstName.orEmpty()}\n${p.lastName.orEmpty()}"))
    d.phones.forEach { add(Wanted(ContactKind.PHONE, it.number, it.label)) }
    d.emails.forEach { add(Wanted(ContactKind.EMAIL, it.address, it.label)) }
    d.dates.filter { it.type == DateType.BIRTHDAY && it.month in 1..12 && it.day in 1..31 }
        .minByOrNull { it.contactKey != null }
        ?.let { add(Wanted(ContactKind.BIRTHDAY, birthdayValue(YearlyDay(it.month, it.day, it.year)))) }
    d.addresses.forEach { add(Wanted(ContactKind.ADDRESS, it.value, it.label)) }
    p.nicknames?.let { add(Wanted(ContactKind.NICKNAME, it)) }
    p.notes?.let { add(Wanted(ContactKind.NOTE, it)) }
    d.dates.filter { (it.type == DateType.ANNIVERSARY || it.type == DateType.CUSTOM) && it.month in 1..12 && it.day in 1..31 }.forEach {
        val label = if (it.type == DateType.ANNIVERSARY) "Anniversary" else it.label?.takeIf { l -> l.isNotBlank() } ?: "Other"
        add(Wanted(ContactKind.EVENT, "$label\n${birthdayValue(YearlyDay(it.month, it.day, it.year))}", label))
    }
}

/**
 * [p] with the name, nickname and notes of contact [c]. A blank phone value never clears Banyan's, and someone known
 * here only by a nickname keeps having no name.
 */
fun withContactNames(p: Person, c: PhoneContact): Person {
    fun take(mine: String?, theirs: String?) = theirs?.trim()?.takeIf { it.isNotEmpty() } ?: mine
    val first = c.given ?: c.name.takeIf { c.family == null }
    val named = (p.firstName != null || p.lastName != null) && (first != null || c.family != null)
    return p.copy(
        firstName = if (named) first else p.firstName,
        lastName = if (named) c.family else p.lastName,
        nicknames = take(p.nicknames, c.nickname),
        notes = take(p.notes, c.note)
    )
}

/** What reading a contact does to the person's photo: leave it, clear it, or fetch the contact's. */
enum class PhotoStep { KEEP, CLEAR, FETCH }

/**
 * [p]'s photo step for a contact whose photo is [version] (null when it has none). A photo removed on the phone goes
 * here too, a photo set in Banyan wins, and [force] (a merge) always takes the phone's.
 */
fun photoStep(p: Person, version: String?, force: Boolean): PhotoStep = when {
    version == null -> if (p.contactPhoto != null) PhotoStep.CLEAR else PhotoStep.KEEP
    force -> PhotoStep.FETCH
    p.contactPhoto == version || (p.photoPath != null && p.contactPhoto == null) -> PhotoStep.KEEP
    else -> PhotoStep.FETCH
}

/** Whether [p]'s photo was removed in Banyan and so goes from the contact too: none here, but one still marked as its. */
fun photoRemoved(p: Person) = p.photoPath == null && p.contactPhoto != null

/** What one read added: new [calls], new days of [texts], and how many [people] they were with. */
data class ReadResult(val calls: Int = 0, val texts: Int = 0, val people: Int = 0)

/**
 * Everything read from the phone: synced copies of linked contacts, calls and texts as Activity entries, and yearly
 * dates from calendars and contacts to match. Each part does nothing unless its setting is on and Android allows it.
 */
/** Prefix of a phone contact's key where a person id is expected, for a contact not yet saved in Banyan. */
const val CONTACT_PREFIX = "c:"

@Singleton
class PhoneSync
@Inject
constructor(
    db: BanyanDatabase,
    private val settings: AppSettings,
    private val contacts: ContactsReader,
    private val calendars: CalendarReader,
    private val logs: PhoneLogReader,
    private val photos: PhotoStore,
    private val people: PersonRepository,
    private val writer: ContactsWriter
) {
    private val dao = db.phoneSyncDao()
    private val links = db.contactLinkDao()
    private val mutex = Mutex()
    private val suggestions = MutableStateFlow<List<DateSuggestion>>(emptyList())
    private val settledList = MutableStateFlow<List<Pair<SourceEvent, SeenEvent>>>(emptyList())

    /** The "Dates to match" list as of the last [run]. */
    val dateSuggestions: StateFlow<List<DateSuggestion>> = suggestions

    /** Events already matched or skipped, as of the last [run], for the Matched tab. */
    val settled: StateFlow<List<Pair<SourceEvent, SeenEvent>>> = settledList

    /** How many Activity entries came from the phone. */
    val importedCount: Flow<Int> = dao.observeImportedCount()

    val contactLinks = links.observeAll()

    /** The whole phonebook, live, while contacts are on and allowed. Nothing from it is stored. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val phoneContacts: Flow<List<ContactRow>> =
        settings.contacts.flatMapLatest { on -> if (on && contacts.allowed()) contacts.observe() else flowOf(emptyList()) }
            .onEach { followKeys(it) }

    // Android can give a contact a new lookup key, as when its account first syncs it. Links follow it, so the contact
    // doesn't show up beside its own person.
    private suspend fun followKeys(rows: List<ContactRow>) = mutex.withLock {
        withContext(Dispatchers.IO) {
            val live = rows.mapTo(HashSet()) { it.key }
            links.all().filter { it.lookupKey !in live }.forEach { l ->
                contacts.byKey(l.lookupKey)?.key?.takeIf { it != l.lookupKey }?.let { dao.rekey(l.lookupKey, it) }
            }
        }
    }

    /** Reads whatever is turned on. Called on every app open and before the daily reminders; runs one at a time. */
    suspend fun run(): ReadResult = mutex.withLock {
        withContext(Dispatchers.IO) {
            // Access can be revoked mid-read; the next open tries again.
            try {
                syncContacts()
                syncLogs().also { refreshDates() }
            } catch (_: SecurityException) {
                ReadResult()
            }
        }
    }

    /** Runs [block] with no sync under way, for replacing all the data. */
    suspend fun <T> paused(block: suspend () -> T): T = mutex.withLock { block() }

    /** Whether contacts are turned on here and allowed by Android. */
    fun contactsOn() = settings.contacts.value && contacts.allowed()

    /** Turns contacts on once Android has allowed them. */
    fun turnOnContacts() = settings.setContacts(true)

    // Whether edits go both ways for [link]: its sync is on and Android lets Banyan change contacts.
    private fun writes(link: ContactLink) = link.sync && canChangeContacts()

    /** Whether edits to [personId] reach their contact: sync on, writing allowed, and a copy Banyan can change. */
    suspend fun writesFor(personId: String): Boolean = withContext(Dispatchers.IO) {
        links.all().any { it.personId == personId && writes(it) && writer.canWrite(it.lookupKey) }
    }

    /**
     * Turns sync for [personId]'s contact [key] off, keeping what Banyan has as its own, or back on, merging the two:
     * numbers, emails, addresses and dates from both stay, and the phone's name, nickname, notes, birthday and photo win.
     */
    suspend fun setSync(personId: String, key: String, on: Boolean) = mutex.withLock {
        withContext(Dispatchers.IO) {
            val l = links.all().firstOrNull { it.personId == personId && it.lookupKey == key } ?: return@withContext
            if (!on) {
                dao.detach(key)
                return@withContext links.upsert(l.copy(sync = false))
            }
            links.upsert(merge(l.copy(sync = true)) ?: l.copy(sync = true))
        }
    }

    private val writeProblems = MutableSharedFlow<String>(extraBufferCapacity = 1)

    /** Messages for writes to Contacts that failed; the Banyan change is kept and tried again on the next sync. */
    val problems: SharedFlow<String> = writeProblems

    /** Accounts new contacts can go in, once reading and writing are allowed. */
    suspend fun contactAccounts(): List<ContactAccount> = withContext(Dispatchers.IO) {
        if (contacts.allowed() && writer.allowed()) writer.accounts() else emptyList()
    }

    /** Labels of accounts on the phone Banyan can't write to. */
    suspend fun readOnlyAccounts(): List<String> = withContext(Dispatchers.IO) {
        if (contacts.allowed()) writer.readOnly() else emptyList()
    }

    /** After [personId] was edited in Banyan: pushes the edit to their contact while writes are on. */
    suspend fun saved(personId: String) = mutex.withLock {
        withContext(Dispatchers.IO) {
            if (contactsOn()) links.all().filter { it.personId == personId && it.sync }.forEach { l -> sync(l)?.let { links.upsert(it) } }
        }
    }

    /** Creates a phone contact for new person [personId] in account [accountId] (the default when null), linked to them. */
    suspend fun createContact(personId: String, accountId: String?) = mutex.withLock {
        withContext(Dispatchers.IO) {
            if (!canChangeContacts()) return@withContext
            val d = people.details(personId).first() ?: return@withContext
            val all = writer.accounts()
            val account = all.firstOrNull { it.matches(accountId ?: settings.contactsAccount.value) } ?: all.firstOrNull()
            val photo = d.person.photoPath?.let { runCatching { File(it).readBytes() }.getOrNull() }
            val key = written { writer.create(contactWanted(d), photo, account) } ?: return@withContext
            val made = contacts.byKey(key)
            links.upsert(ContactLink(personId, key, maxOf(System.currentTimeMillis(), made?.updated ?: 0)))
            made?.let { dao.adopt(personId, key, it.phones, it.emails, it.addresses) }
            if (photo != null) made?.photoVersion?.let { dao.setPhoto(personId, d.person.photoPath, "$key:$it") }
        }
    }

    /** Whether Banyan may change phone contacts at all: reading on and writing allowed. */
    fun canChangeContacts() = contactsOn() && writer.allowed()

    /** Whether Android must first let Banyan change contacts before starring or deleting [ids]: people, or contacts not saved yet. */
    suspend fun needsWrite(ids: Collection<String>) = contactsOn() &&
        !writer.allowed() &&
        (ids.any { it.startsWith(CONTACT_PREFIX) } || links.all().any { it.personId in ids })

    /** Before [personId] is deleted: deletes their linked contact too. */
    suspend fun deleting(personId: String) = mutex.withLock {
        withContext(Dispatchers.IO) {
            if (canChangeContacts()) links.all().filter { it.personId == personId }.forEach { written { writer.delete(it.lookupKey) } }
        }
    }

    /** Stars or unstars [personId]'s linked contact, so the phone's favourites match Banyan's. */
    suspend fun star(personId: String, on: Boolean) = withContext(Dispatchers.IO) {
        if (canChangeContacts()) links.all().filter { it.personId == personId }.forEach { written { writer.star(it.lookupKey, on) } }
    }

    /** Stars or unstars contact [key], which nobody in Banyan is linked to yet. */
    suspend fun starContact(key: String, on: Boolean) = withContext(Dispatchers.IO) {
        if (canChangeContacts()) written { writer.star(key, on) }
    }

    /** Deletes contact [key] from the phone. */
    suspend fun deleteContact(key: String) = withContext(Dispatchers.IO) {
        if (canChangeContacts()) written { writer.delete(key) }
    }

    /** Whether contact [key] has a copy Banyan can change. */
    suspend fun canWrite(key: String) = withContext(Dispatchers.IO) { contactsOn() && writer.canWrite(key) }

    /** Who contact [key] is linked to, if anyone. */
    suspend fun personFor(key: String): String? = links.all().firstOrNull { it.lookupKey == key }?.personId

    /**
     * Contact [key] shown as a person before anything saves it: what importing it would make, under the id
     * "[CONTACT_PREFIX]<key>". Null if contacts are off or it's gone.
     */
    suspend fun draft(key: String): PersonDetails? = withContext(Dispatchers.IO) {
        if (!contactsOn()) return@withContext null
        val c = contacts.byKey(key) ?: return@withContext null
        val id = CONTACT_PREFIX + key
        PersonDetails(
            Person(
                id,
                firstName = c.given ?: c.name.takeIf { c.family == null },
                lastName = c.family,
                photoPath = c.photoUri,
                starred = c.starred,
                nicknames = c.nickname,
                notes = c.note
            ),
            phones = c.phones.map { (n, label) -> Phone(personId = id, number = n, label = label, contactKey = key) },
            emails = c.emails.map { (a, label) -> Email(personId = id, address = a, label = label, contactKey = key) },
            addresses = c.addresses.map { (a, label) -> Address(personId = id, value = a, label = label, contactKey = key) },
            dates = listOfNotNull(
                c.birthday?.let {
                    ImportantDate(personId = id, type = DateType.BIRTHDAY, day = it.day, month = it.month, year = it.year, contactKey = key)
                }
            ) + c.events.map {
                ImportantDate(
                    personId = id,
                    type = it.type,
                    label = it.label,
                    day = it.day.day,
                    month = it.day.month,
                    year = it.day.year,
                    contactKey = key
                )
            }
        )
    }

    // Runs a write to Contacts; a failure is reported and gives null.
    private fun <T> written(write: () -> T): T? = try {
        write()
    } catch (e: Exception) {
        writeProblems.tryEmit("Couldn't update Contacts. Banyan will try again next time it opens.")
        null
    }

    /** The phone contact [personId] is linked to, if contacts are on and it still exists. */
    suspend fun linkedContact(personId: String): PhoneContact? = withContext(Dispatchers.IO) {
        if (!contactsOn()) return@withContext null
        links.all().firstOrNull { it.personId == personId }?.let { contacts.byKey(it.lookupKey) }
    }

    /** Links [personId] to the contact the system picker returned, merging the two as turning sync back on does. */
    suspend fun linkPicked(personId: String, uri: android.net.Uri) = mutex.withLock {
        withContext(Dispatchers.IO) {
            val key = contacts.lookupKey(uri) ?: return@withContext
            val l = linkByHand(personId, key)
            if (contactsOn()) merge(l)?.let { links.upsert(it) }
        }
    }

    private suspend fun syncContacts() {
        // Access turned off, here or in Android settings: the last copy stays, still marked as the contact's, so it is
        // replaced rather than added to once access is back.
        if (!contactsOn()) return
        links.upsert(links.all().mapNotNull { sync(it) })
        linkByNumber()
    }

    // A contact that shares a number with exactly one unlinked person is them, unless they were unlinked by hand. Marked
    // in step first, so the contact's details are copied in rather than Banyan's pushed over them.
    private suspend fun linkByNumber() {
        val linked = links.all()
        val people = linked.map { it.personId }.toSet() + settings.unlinked.value
        val keys = linked.map { it.lookupKey }.toSet()
        val owners = dao.allPhones().filter { it.personId !in people }
            .mapNotNull { p -> numberKey(p.number)?.let { it to p.personId } }
            .groupBy({ it.first }, { it.second })
            .mapValues { it.value.toSet() }
        if (owners.isEmpty()) return
        val unlinked = contacts.all().filter { it.key !in keys }.associate { c -> c.key to c.phones.map { it.first } }
        numberLinks(unlinked, owners).forEach { (key, personId) ->
            sync(ContactLink(personId, key, System.currentTimeMillis()))?.let { links.upsert(it) }
        }
    }

    /**
     * Brings [link]'s person and contact into step: the newer edit wins (see [syncWay]). Returns the link stamped with
     * the time they agreed, or null if the contact is gone (then unlinked) or a push failed (tried again next time).
     */
    private suspend fun sync(found: ContactLink): ContactLink? {
        val c = contacts.byKey(found.lookupKey)
        if (c == null) {
            dao.detach(found.lookupKey)
            links.delete(found.personId, found.lookupKey)
            return null
        }
        if (c.key != found.lookupKey) dao.rekey(found.lookupKey, c.key)
        val link = found.copy(lookupKey = c.key)
        if (!link.sync) return link
        val p = dao.person(link.personId) ?: return null
        if (syncWay(writes(link), p.updatedAt, c.updated, link.lastSynced) == SyncWay.PUSH) return push(link)
        // The phone's name, nickname and notes come over only when it was edited last.
        pull(link, c, names = c.updated > link.lastSynced && c.updated >= p.updatedAt)
        return link.copy(lastSynced = maxOf(System.currentTimeMillis(), c.updated))
    }

    // Copies contact [c] into [link]'s person; [force] also lets the phone's birthday and photo replace Banyan's own.
    private suspend fun pull(link: ContactLink, c: PhoneContact, names: Boolean, force: Boolean = false) {
        val key = link.lookupKey
        dao.syncContact(link.personId, key, c.phones, c.emails, c.birthday, c.addresses, c.events, phoneWins = force, adopt = writes(link))
        if (names || force) {
            val p = dao.person(link.personId)?.let { withContactNames(it, c) }
            if (p != null) dao.setNames(p.id, p.firstName, p.lastName, p.nicknames, p.notes)
        }
        syncPhoto(link, c, force)
    }

    // Writes [link]'s person to their contact; null if it failed (tried again next time).
    private suspend fun push(link: ContactLink): ContactLink? {
        val d = people.details(link.personId).first() ?: return null
        val p = d.person
        // A photo set in Banyan goes once; after that the person carries the contact's copy.
        val photo = p.photoPath?.takeIf { p.contactPhoto == null }?.let { runCatching { File(it).readBytes() }.getOrNull() }
        val removed = photoRemoved(p)
        written { writer.update(link.lookupKey, contactWanted(d), photo, settings.contactsAccount.value, removed) } ?: return null
        val after = contacts.byKey(link.lookupKey)
        // What Banyan just wrote is now on the contact, so a change to it on the phone replaces it.
        after?.let { dao.adopt(p.id, link.lookupKey, it.phones, it.emails, it.addresses) }
        // A copy that stays, such as WhatsApp's, is marked seen so it isn't pulled back in.
        if (photo != null || removed) dao.setPhoto(p.id, p.photoPath, after?.photoVersion?.let { "${link.lookupKey}:$it" })
        return link.copy(lastSynced = maxOf(System.currentTimeMillis(), after?.updated ?: 0))
    }

    // Brings both sides together: the phone's copy comes in, its single values winning, then the union goes back.
    private suspend fun merge(link: ContactLink): ContactLink? {
        val c = contacts.byKey(link.lookupKey) ?: return null
        pull(link, c, names = true, force = true)
        val pulled = link.copy(lastSynced = maxOf(System.currentTimeMillis(), c.updated))
        return if (writes(link)) push(pulled) ?: pulled else pulled
    }

    private suspend fun syncPhoto(link: ContactLink, c: PhoneContact, force: Boolean = false) {
        val p = dao.person(link.personId) ?: return
        val version = c.photoVersion?.let { "${link.lookupKey}:$it" }
        when (photoStep(p, version, force)) {
            PhotoStep.KEEP -> Unit
            PhotoStep.CLEAR -> {
                photos.delete(p.photoPath)
                dao.setPhoto(p.id, null, null)
            }
            PhotoStep.FETCH -> {
                val bitmap = contacts.photo(c.id) ?: return
                val path = photos.save(bitmap.centerSquare())
                dao.setPhoto(p.id, path, version)
                photos.delete(p.photoPath)
            }
        }
    }

    private suspend fun linkByHand(personId: String, key: String): ContactLink {
        settings.setUnlinked(settings.unlinked.value - personId)
        return ContactLink(personId, key).also { links.upsert(it) }
    }

    /** Links [personId] to phone contact [key] and copies its details at once. */
    suspend fun link(personId: String, key: String) = mutex.withLock {
        withContext(Dispatchers.IO) {
            val l = linkByHand(personId, key)
            if (contactsOn()) sync(l)?.let { links.upsert(it) }
        }
    }

    /** Unlinks for good: a shared number won't link them again. What was copied stays as plain Banyan data. */
    suspend fun unlink(personId: String, key: String) = mutex.withLock {
        dao.detach(key)
        links.delete(personId, key)
        settings.setUnlinked(settings.unlinked.value + personId)
    }

    /** Creates a person for each contact in [keys], linked to it, and adds them to group [tagId] if given. */
    suspend fun importContacts(keys: Set<String>, tagId: String?) = mutex.withLock {
        withContext(Dispatchers.IO) { contacts.all().filter { it.key in keys }.forEach { create(it, tagId) } }
    }

    /** Creates a person from contact [key], linked to it; null if the contact is gone. */
    suspend fun importContact(key: String, tagId: String?, sex: Sex?): String? = mutex.withLock {
        withContext(Dispatchers.IO) { contacts.byKey(key)?.let { create(it, tagId, sex) } }
    }

    // The new person is a copy of the contact, so everything is pulled and nothing pushed.
    private suspend fun create(c: PhoneContact, tagId: String?, sex: Sex? = null): String {
        val p = Person(firstName = c.given ?: c.name.takeIf { c.family == null }, lastName = c.family, sex = sex)
        people.save(PersonDetails(p, tags = listOfNotNull(tagId?.let { PersonTag(p.id, it) })))
        val l = ContactLink(p.id, c.key)
        links.upsert(l)
        pull(l, c, names = true, force = true)
        links.upsert(l.copy(lastSynced = maxOf(System.currentTimeMillis(), c.updated)))
        return p.id
    }

    /** Everyone, with their numbers, for name and number matching. */
    suspend fun matchables(): List<Matchable> {
        val numbers = dao.allPhones().groupBy({ it.personId }, { it.number })
        return people.people().first().map { Matchable(it.id, it.firstName, it.lastName, it.nicknames, numbers[it.id].orEmpty()) }
    }

    private suspend fun syncLogs(): ReadResult {
        val calls = if (settings.callLog.value) logs.calls() else emptyList()
        val texts = if (settings.texts.value) logs.texts() else emptyList()
        if (calls.isEmpty() && texts.isEmpty()) return ReadResult()
        val owners = dao.allPhones()
            .mapNotNull { p -> numberKey(p.number)?.let { it to p.personId } }
            .groupBy({ it.first }, { it.second })
            .mapValues { it.value.toSet() }
        val have = dao.imported().associateBy { it.id }
        val skipped = dao.skips().toSet()
        val rows = logEntries(calls, texts, owners)
            .filter { e -> e.id !in skipped && have[e.id].let { it == null || it.timestamp != e.at || it.direction != e.direction.name } }
            .map { e ->
                Interaction(
                    id = e.id,
                    personId = e.personId,
                    type = if (e.call) InteractionType.CALL else InteractionType.SMS,
                    timestamp = e.at,
                    source = if (e.call) InteractionSource.CALL_LOG else InteractionSource.SMS_LOG,
                    direction = e.direction,
                    durationSec = e.seconds
                )
            }
        if (rows.isNotEmpty()) dao.upsert(rows)
        val added = rows.filter { it.id !in have }
        return ReadResult(
            added.count { it.type == InteractionType.CALL },
            added.count { it.type == InteractionType.SMS },
            added.map { it.personId }.toSet().size
        )
    }

    /** Puts back a phone entry deleted by mistake, and forgets that it was deleted. */
    suspend fun restore(entry: Interaction) {
        dao.unskip(entry.id)
        dao.upsert(listOf(entry))
    }

    /** Deletes every Activity entry read from the phone. With reading still on, the next open brings them back. */
    suspend fun deleteImported() = dao.deleteImported()

    /** The phone's calendars with how many yearly events each has, once calendar access is allowed. */
    suspend fun calendars() = withContext(Dispatchers.IO) {
        val counts = calendars.yearlyCounts()
        calendars.calendars().map { it to (counts[it.id] ?: 0) }
    }

    fun calendarsAllowed() = calendars.allowed()

    /** Reads the chosen calendars again, after the choice changed. */
    suspend fun refresh() = mutex.withLock { withContext(Dispatchers.IO) { refreshDates() } }

    private suspend fun refreshDates() {
        val chosen = settings.dateSources.value
        val ids = chosen.mapNotNull { it.removePrefix("cal:").takeIf { s -> s != it }?.toLongOrNull() }.toSet()
        val readable = buildSet {
            if (calendars.allowed()) addAll(ids.map { "cal:$it" })
            if (AppSettings.CONTACT_BIRTHDAYS in chosen && contactsOn()) add(AppSettings.CONTACT_BIRTHDAYS)
        }
        val events = calendars.yearlyEvents(ids) + if (AppSettings.CONTACT_BIRTHDAYS in readable) contactBirthdays() else emptyList()
        val seen = dao.seen().map { SeenEvent(it.key, it.source, it.title, it.fingerprint, it.dateId, it.partnerDateId) }
        val live = dao.dateIds().toSet()
        suggestions.value = dateSuggestions(events, seen, live, readable)
        settledList.value = settledEvents(events, seen, live)
    }

    // Linked contacts already bring their birthday with them, so only unlinked ones are offered.
    private suspend fun contactBirthdays(): List<SourceEvent> {
        val linked = links.all().map { it.lookupKey }.toSet()
        return contacts.all().filter { it.key !in linked }.mapNotNull { c ->
            c.birthday?.let { SourceEvent("contact:${c.key}", AppSettings.CONTACT_BIRTHDAYS, "${c.name}'s birthday", it) }
        }
    }

    /** Adds [event] to [personId], and to [partnerId] for a shared anniversary, as a [type] date, with its year only if [withYear]. */
    suspend fun match(event: SourceEvent, personId: String, type: DateType, withYear: Boolean, partnerId: String? = null) = settle {
        val dates = listOfNotNull(personId, partnerId).map { event.dateFor(it, type, withYear) }
        dates.forEach { dao.insertDate(it) }
        dao.upsertSeen(event.seen(dates[0].id, dates.getOrNull(1)?.id))
    }

    private fun SourceEvent.dateFor(personId: String, type: DateType, withYear: Boolean) = ImportantDate(
        personId = personId,
        type = type,
        label = title.takeIf { type == DateType.CUSTOM },
        day = date.day,
        month = date.month,
        year = date.year.takeIf { withYear }
    )

    /** Creates a person called [name] and gives them [event] as a [type] date. */
    suspend fun matchNewPerson(event: SourceEvent, name: String, type: DateType, withYear: Boolean) {
        val words = name.trim().split(Regex("\\s+"))
        val p = Person(firstName = words.first(), lastName = words.drop(1).joinToString(" ").ifEmpty { null })
        people.save(PersonDetails(p))
        match(event, p.id, type, withYear)
    }

    /**
     * Points [seen]'s matched date at [personId] as a [type] date instead, keeping the date's id, and its second copy at
     * [partnerId]: made, moved or deleted to suit.
     */
    suspend fun rematch(event: SourceEvent, seen: SeenEvent, personId: String, type: DateType, withYear: Boolean, partnerId: String?) =
        settle {
            fun ImportantDate.forPerson(who: String) = copy(
                personId = who,
                type = type,
                label = event.title.takeIf { type == DateType.CUSTOM },
                year = event.date.year.takeIf { withYear }
            )
            val date = seen.dateId?.let { dao.date(it) } ?: return@settle
            dao.insertDate(date.forPerson(personId))
            val old = seen.partnerDateId?.let { dao.date(it) }
            val partner = partnerId?.let { old?.forPerson(it) ?: event.dateFor(it, type, withYear) }
            if (partner == null) old?.let { dao.deleteDate(it.id) } else dao.insertDate(partner)
            dao.upsertSeen(event.seen(date.id, partner?.id))
        }

    /** Deletes [seen]'s matched dates and asks about the event again. */
    suspend fun unmatch(seen: SeenEvent) = settle {
        listOfNotNull(seen.dateId, seen.partnerDateId).forEach { dao.deleteDate(it) }
        dao.deleteSeen(seen.key)
    }

    /** Never asks about [event] again. */
    suspend fun skip(event: SourceEvent) = settle { dao.upsertSeen(event.seen(null)) }

    /** A changed event: [apply] moves the matched date to the event's new day, otherwise the date stays as it is. */
    suspend fun settleChange(s: DateSuggestion, apply: Boolean) = settle {
        val e = s.event!!
        val seen = s.seen!!
        if (apply) {
            listOfNotNull(seen.dateId, seen.partnerDateId).mapNotNull { dao.date(it) }.forEach { date ->
                dao.insertDate(date.copy(day = e.date.day, month = e.date.month, year = date.year?.let { e.date.year }))
            }
        }
        dao.upsertSeen(e.seen(seen.dateId, seen.partnerDateId))
    }

    /** An event gone from its calendar: [remove] deletes the matched date too, otherwise it stays as plain Banyan data. */
    suspend fun settleRemoval(s: DateSuggestion, remove: Boolean) = settle {
        val seen = s.seen!!
        if (remove) listOfNotNull(seen.dateId, seen.partnerDateId).forEach { dao.deleteDate(it) }
        dao.deleteSeen(seen.key)
    }

    private suspend fun settle(block: suspend () -> Unit) = mutex.withLock {
        withContext(Dispatchers.IO) {
            block()
            refreshDates()
        }
    }

    private fun SourceEvent.seen(dateId: String?, partnerDateId: String? = null) =
        SeenEventRow(key, source, title, fingerprint, dateId, partnerDateId)
}

private fun Bitmap.centerSquare(): Bitmap {
    val s = minOf(width, height)
    return if (width == height) this else Bitmap.createBitmap(this, (width - s) / 2, (height - s) / 2, s, s)
}
