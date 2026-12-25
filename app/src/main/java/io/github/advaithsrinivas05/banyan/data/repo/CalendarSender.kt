package io.github.advaithsrinivas05.banyan.data.repo

import io.github.advaithsrinivas05.banyan.data.AppSettings
import io.github.advaithsrinivas05.banyan.data.SentEvent
import io.github.advaithsrinivas05.banyan.data.db.BanyanDatabase
import io.github.advaithsrinivas05.banyan.data.db.ImportantDate
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.system.CalendarReader
import io.github.advaithsrinivas05.banyan.data.system.CalendarWriter
import io.github.advaithsrinivas05.banyan.data.system.PhoneCalendar
import io.github.advaithsrinivas05.banyan.domain.DateType
import io.github.advaithsrinivas05.banyan.domain.NO_CALENDAR
import io.github.advaithsrinivas05.banyan.domain.SendDate
import io.github.advaithsrinivas05.banyan.domain.SendRules
import io.github.advaithsrinivas05.banyan.domain.calendarEntries
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Keeps Banyan's dates as yearly events in the phone's calendars, while that's turned on. */
@Singleton
class CalendarSender
@Inject
constructor(
    private val db: BanyanDatabase,
    private val settings: AppSettings,
    private val reader: CalendarReader,
    private val writer: CalendarWriter,
    private val sync: PhoneSync
) {
    private val dao = db.phoneSyncDao()
    private val mutex = Mutex()

    fun allowed() = writer.allowed()

    fun isOn() = settings.sending.value.on && allowed()

    suspend fun calendars(): List<PhoneCalendar> = withContext(Dispatchers.IO) { reader.calendars() }

    fun rules() = settings.sending.value.run { SendRules(calendar, kinds, settings.rememberDeceased.value) }

    /** Everyone whose birthday their phone contact has too, because Banyan keeps the two the same. */
    suspend fun inContacts(): Set<String> =
        if (sync.canChangeContacts()) db.contactLinkDao().all().map { it.personId }.toSet() else emptySet()

    /** The dates matched from a calendar event. */
    suspend fun fromCalendar(): Set<String> = dao.seen().flatMap { listOfNotNull(it.dateId, it.partnerDateId) }.toSet()

    suspend fun dates(): List<SendDate> {
        val people = db.personDao().observeAll().first().associateBy { it.id }
        val contacts = inContacts()
        val calendar = fromCalendar()
        val partners = db.personDao().observeSpouses().first().partners()
        return db.personDao().observeDates().first().mapNotNull { d ->
            people[d.personId]?.let { d.toSend(it, d.personId in contacts, d.id in calendar, partners[it.id].orEmpty()) }
        }
    }

    /** Runs whenever something that decides what is added changes. Never returns. */
    @OptIn(FlowPreview::class)
    suspend fun watch() {
        val rules = settings.sending.map { it.copy(sent = emptyMap()) }.distinctUntilChanged()
        val dates = combine(db.personDao().observeAll(), db.personDao().observeDates(), db.personDao().observeSpouses()) { _, _, _ -> }
        combine(dates, rules, settings.rememberDeceased, settings.contacts) { _, _, _, _ -> }
            .debounce(500)
            .conflate()
            .collect { run() }
    }

    /** Makes the calendars match: adds what is missing, rewrites what changed, and deletes what no longer belongs. */
    suspend fun run() = mutex.withLock {
        withContext(Dispatchers.IO + NonCancellable) {
            val state = settings.sending.value
            if (!allowed() || (!state.on && state.sent.isEmpty())) return@withContext
            try {
                sendAll(state.on, state.sent)
            } catch (_: SecurityException) {
                // Access was taken away part way; the next open with it carries on.
            }
        }
    }

    private suspend fun sendAll(on: Boolean, before: Map<String, SentEvent>) {
        val calendars = reader.calendars().filter { it.canAdd }.associateBy { it.key }
        val entries = if (on) calendarEntries(dates(), rules()) else emptyList()
        val sent = before.toMutableMap()
        val alive = writer.alive(before.values.map { it.event })
        fun save() = settings.setSending { it.copy(sent = sent.toMap()) }
        try {
            val wanted = entries.map { it.key }.toSet()
            before.filterKeys { it !in wanted }.forEach { (key, old) ->
                if (old.event in alive) writer.delete(old.event)
                sent -= key
            }
            // Deleted by hand in the calendar app, so it stays deleted. If most are missing, the phone lost the calendar
            // instead, and they are added again.
            val kept = before.values.filter { it.event in alive }.groupingBy { it.calendar }.eachCount()
            val missing = before.filter { (key, old) -> key in wanted && old.event !in alive }
            val lost = missing.values.groupingBy { it.calendar }.eachCount()
            val byHand = missing.filterValues { (kept[it.calendar] ?: 0) > lost.getValue(it.calendar) }.keys
            for (e in entries) {
                val old = sent[e.key]?.takeIf { it.event in alive }
                if (e.key in byHand) {
                    e.dateIds.forEach { id -> dao.date(id)?.let { dao.insertDate(it.copy(calendar = NO_CALENDAR)) } }
                    sent -= e.key
                    continue
                }
                // A calendar that isn't on this phone now may come back, so what is in it is left alone.
                val calendar = calendars[e.calendar]?.id ?: continue
                if (old?.calendar == calendar) {
                    if (old.text != e.text) writer.change(old.event, e)
                    sent[e.key] = old.copy(text = e.text)
                } else {
                    old?.let { writer.delete(it.event) }
                    val found = writer.find(calendar, e, sent.values.map { it.event }.toSet())?.also { writer.change(it, e) }
                    val id = found ?: writer.add(calendar, e)
                    if (id == null) sent -= e.key else sent[e.key] = SentEvent(calendar, id, e.text)
                }
            }
        } finally {
            save()
        }
    }
}

fun ImportantDate.toSend(p: Person, inContacts: Boolean, fromCalendar: Boolean, partners: List<String> = emptyList()) = SendDate(
    id,
    listOfNotNull(p.firstName, p.lastName).joinToString(" ").ifBlank { p.nicknames.orEmpty().substringBefore(',').trim() },
    type,
    label,
    day,
    month,
    year,
    p.isDeceased,
    type == DateType.BIRTHDAY && (inContacts || contactKey != null),
    fromCalendar,
    calendar,
    p.id,
    partners
)
