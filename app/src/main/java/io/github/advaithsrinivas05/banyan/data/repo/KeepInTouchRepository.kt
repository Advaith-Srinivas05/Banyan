package io.github.advaithsrinivas05.banyan.data.repo

import io.github.advaithsrinivas05.banyan.data.db.BanyanDatabase
import io.github.advaithsrinivas05.banyan.data.db.ImportSkip
import io.github.advaithsrinivas05.banyan.data.db.Interaction
import io.github.advaithsrinivas05.banyan.data.db.NudgeRule
import io.github.advaithsrinivas05.banyan.data.db.Person
import io.github.advaithsrinivas05.banyan.data.db.Tag
import io.github.advaithsrinivas05.banyan.data.db.newId
import io.github.advaithsrinivas05.banyan.domain.Due
import io.github.advaithsrinivas05.banyan.domain.Interval
import io.github.advaithsrinivas05.banyan.domain.Nudge
import io.github.advaithsrinivas05.banyan.domain.intervalFor
import io.github.advaithsrinivas05.banyan.domain.overdue
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

/**
 * Everything keep-in-touch: [intervals] for everyone with one (never you or people who have passed away), what their
 * groups alone would give them ([fromGroups]), when each person was [last] talked to, and the settings behind them.
 */
data class KeepInTouch(
    val people: Map<String, Person>,
    val tags: Map<String, Tag>,
    val intervals: Map<String, Interval>,
    val fromGroups: Map<String, Interval>,
    val last: Map<String, Long>,
    val personRules: Map<String, NudgeRule>,
    val tagRules: Map<String, NudgeRule>
) {
    fun overdue(now: Long): List<Due> = overdue(
        intervals,
        last,
        people.mapValues { it.value.createdAt },
        personRules.mapNotNull { (id, r) -> r.snoozedUntil?.let { id to it } }.toMap(),
        now
    )

    /** Everyone with an interval as things stand at [now]. */
    fun schedule(now: Long): Schedule {
        val (snoozed, rest) = overdue(Long.MAX_VALUE).partition { (personRules[it.personId]?.snoozedUntil ?: 0) > now }
        val (due, next) = rest.partition { it.dueAt <= now }
        return Schedule(due, next, snoozed)
    }
}

/** Who it's time to catch up with, who comes after them, both soonest first, and who is [snoozed] whether due or not. */
data class Schedule(val due: List<Due>, val next: List<Due>, val snoozed: List<Due>)

private fun NudgeRule.toNudge() = Nudge(intervalDays, enabled, since)

class KeepInTouchRepository
@Inject
constructor(db: BanyanDatabase) {
    private val interactions = db.interactionDao()
    private val phoneSync = db.phoneSyncDao()
    private val rules = db.nudgeRuleDao()
    private val personDao = db.personDao()
    private val tagDao = db.tagDao()

    fun forPerson(id: String) = interactions.observeFor(id)

    /** When each person was last talked to. */
    val lastContacts: Flow<Map<String, Long>> = interactions.observeLastContacts().map { l -> l.associate { it.personId to it.at } }

    suspend fun log(i: Interaction) = interactions.upsert(i)

    /** Everyone's entries for the catch-ups [personId] shared with others. */
    fun sharedBy(personId: String) = interactions.observeSharedBy(personId)

    /** [i] with the entries of everyone else in the same catch-up. */
    suspend fun together(i: Interaction): List<Interaction> = i.sharedId?.let { interactions.shared(it) }?.ifEmpty { null } ?: listOf(i)

    /**
     * Logs [what] as one catch-up with [people], in place of [old] when editing: whoever was in it keeps their entry and
     * whoever is no longer in it loses theirs. Returns the entries.
     */
    suspend fun logTogether(what: Interaction, people: List<String>, old: List<Interaction> = emptyList()): List<Interaction> {
        val shared = if (people.size > 1) old.firstNotNullOfOrNull { it.sharedId } ?: newId() else null
        val entries = people.map { p ->
            what.copy(id = old.firstOrNull { it.personId == p }?.id ?: newId(), personId = p, sharedId = shared)
        }
        interactions.replace(old, entries)
        return entries
    }

    /** Takes a whole catch-up off everyone's Activity. */
    suspend fun deleteTogether(entries: List<Interaction>) = interactions.deleteAll(entries.map { it.id })

    /** Puts back what [deleteTogether] took away. */
    suspend fun restoreTogether(entries: List<Interaction>) = interactions.upsertAll(entries)

    /** Deletes an entry; one read from the phone is remembered, so the next read doesn't bring it back. */
    suspend fun delete(id: String) {
        interactions.delete(id)
        if (id.startsWith("call:") || id.startsWith("text:")) phoneSync.skip(ImportSkip(id))
    }

    val state: Flow<KeepInTouch> = combine(
        personDao.observeAll(),
        personDao.observePersonTags(),
        tagDao.observeAll(),
        rules.observeAll(),
        interactions.observeLastContacts()
    ) { all, links, tags, ruleList, lastList ->
        val parent = tags.associate { it.id to it.parentTagId }
        val byPerson = ruleList.filter { it.personId != null }.associateBy { it.personId!! }
        val byTag = ruleList.filter { it.tagId != null }.associateBy { it.tagId!! }
        val tagsOf = links.groupBy({ it.personId }, { it.tagId })
        val counted = all.filter { !it.isMe && !it.isDeceased }
        val groupsOf = counted.associate { p ->
            val ids = tagsOf[p.id].orEmpty().flatMap { listOfNotNull(it, parent[it]) }
            p.id to ids.mapNotNull { id -> byTag[id]?.let { id to it.toNudge() } }.toMap()
        }
        val intervals = counted.mapNotNull { p -> intervalFor(byPerson[p.id]?.toNudge(), groupsOf[p.id]!!)?.let { p.id to it } }.toMap()
        val fromGroups = groupsOf.mapNotNull { (id, g) -> intervalFor(null, g)?.let { id to it } }.toMap()
        KeepInTouch(
            all.associateBy { it.id },
            tags.associateBy { it.id },
            intervals,
            fromGroups,
            lastList.associate { it.personId to it.at },
            byPerson,
            byTag
        )
    }

    /** Sets how often to keep in touch with a group, or turns it off with null. Returns the old setting, for undo. */
    suspend fun setGroup(tagId: String, days: Int?, now: Long = System.currentTimeMillis()): NudgeRule? {
        val old = rules.forTag(tagId)
        when {
            days == null -> old?.let { rules.delete(it.id) }
            old == null -> rules.upsert(NudgeRule(tagId = tagId, intervalDays = days, since = now))
            else -> rules.upsert(old.copy(intervalDays = days))
        }
        return old
    }

    /** Puts back a group's setting as it was before [setGroup]. */
    suspend fun restoreGroup(old: NudgeRule) {
        rules.forTag(old.tagId!!)?.let { rules.delete(it.id) }
        rules.upsert(old)
    }

    /** Gives someone their own interval, or with null makes them follow their groups again. Either way they're back on. */
    suspend fun setPerson(personId: String, days: Int?, now: Long = System.currentTimeMillis()) {
        val old = rules.forPerson(personId)
        val since = old?.takeIf { it.enabled && it.intervalDays != null }?.since ?: now
        when {
            days == null && old?.snoozedUntil == null -> old?.let { rules.delete(it.id) }
            old == null -> rules.upsert(NudgeRule(personId = personId, intervalDays = days, since = since))
            else -> rules.upsert(old.copy(intervalDays = days, enabled = true, since = since))
        }
    }

    /** Never remind about this person, which also takes them off the overdue list. Returns the old setting, for undo. */
    suspend fun turnOff(personId: String): NudgeRule? {
        val old = rules.forPerson(personId)
        rules.upsert((old ?: NudgeRule(personId = personId, intervalDays = null)).copy(enabled = false, snoozedUntil = null))
        return old
    }

    /** Puts back a person's setting as it was before [turnOff]. */
    suspend fun restore(personId: String, old: NudgeRule?) {
        val now = rules.forPerson(personId)
        if (old == null) now?.let { rules.delete(it.id) } else rules.upsert(old)
    }

    /** Snoozes someone until [until], or ends a snooze with null. */
    suspend fun snooze(personId: String, until: Long?) {
        val old = rules.forPerson(personId)
        when {
            old == null -> until?.let { rules.upsert(NudgeRule(personId = personId, intervalDays = null, snoozedUntil = it)) }
            until == null && old.intervalDays == null && old.enabled -> rules.delete(old.id)
            else -> rules.upsert(old.copy(snoozedUntil = until))
        }
    }
}
