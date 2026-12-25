package io.github.advaithsrinivas05.banyan.domain

/** The kinds of phone contact row Banyan writes. */
enum class ContactKind { NAME, PHONE, EMAIL, BIRTHDAY, ADDRESS, NICKNAME, NOTE, EVENT }

/**
 * A value Banyan wants on the phone contact. A [ContactKind.NAME] is "given\nfamily", a birthday is "yyyy-MM-dd" or
 * "--MM-dd", and an [ContactKind.EVENT] is "label\ndate" ("Anniversary", "Other" or a custom label). [label] is the
 * phone, email, address or event label.
 */
data class Wanted(val kind: ContactKind, val value: String, val label: String? = null)

/** A row already on the contact, in the same form as [Wanted.value]; [writable] when its raw contact can be changed. */
data class ExistingRow(val id: Long, val kind: ContactKind, val value: String, val writable: Boolean) {
    /** Whether Banyan can read it. A date in another form never reached Banyan, so its absence there means nothing. */
    val readable
        get() = (kind != ContactKind.BIRTHDAY && kind != ContactKind.EVENT) || parseContactDate(value.substringAfter('\n')) != null
}

/** What to do to the contact's rows: [insert] goes in the raw contact Banyan writes to. */
data class WritePlan(val delete: List<Long>, val update: List<Pair<Long, Wanted>>, val insert: List<Wanted>) {
    val isEmpty get() = delete.isEmpty() && update.isEmpty() && insert.isEmpty()
}

fun birthdayValue(day: YearlyDay) = (day.year?.toString()?.padStart(4, '0') ?: "-") + "-%02d-%02d".format(day.month, day.day)

private fun same(kind: ContactKind, a: String, b: String): Boolean = when (kind) {
    ContactKind.PHONE -> (numberKey(a) ?: a.filter(Char::isDigit)) == (numberKey(b) ?: b.filter(Char::isDigit))
    ContactKind.EMAIL -> a.trim().equals(b.trim(), ignoreCase = true)
    ContactKind.ADDRESS -> a.split(Regex("\\s+")).joinToString(" ").trim().equals(b.split(Regex("\\s+")).joinToString(" ").trim(), true)
    ContactKind.BIRTHDAY -> (parseContactDate(a) ?: a) == (parseContactDate(b) ?: b)
    ContactKind.NAME, ContactKind.NICKNAME, ContactKind.NOTE -> a.trim() == b.trim()
    ContactKind.EVENT -> {
        val (la, da) = a.split('\n', limit = 2) + ""
        val (lb, db) = b.split('\n', limit = 2) + ""
        la.trim().equals(lb.trim(), true) && (parseContactDate(da) ?: da) == (parseContactDate(db) ?: db)
    }
}

/** A dated event on a phone contact other than its birthday: [type] is ANNIVERSARY or CUSTOM with its [label]. */
data class PhoneEvent(val type: DateType, val label: String?, val day: YearlyDay)

/**
 * Makes the contact match [wanted], touching only writable rows. Phones, emails, addresses, events and the birthday
 * are copied into Banyan when it reads the contact, so one missing from [wanted] was removed in Banyan and goes from
 * the phone too, unless it's a date Banyan can't read. A name, nickname or note is never removed. A value already on
 * any row, writable or not, isn't added again.
 */
fun planWrite(wanted: List<Wanted>, rows: List<ExistingRow>): WritePlan {
    val delete = mutableListOf<Long>()
    val update = mutableListOf<Pair<Long, Wanted>>()
    val insert = mutableListOf<Wanted>()
    for (kind in ContactKind.entries) {
        val want = wanted.filter { it.kind == kind }
        val have = rows.filter { it.kind == kind }
        when (kind) {
            ContactKind.PHONE, ContactKind.EMAIL, ContactKind.ADDRESS, ContactKind.EVENT -> {
                have.filter { r -> r.writable && r.readable && want.none { same(kind, it.value, r.value) } }.forEach { delete += it.id }
                want.filter { w -> have.none { same(kind, w.value, it.value) } }
                    .distinctBy { it.value.lowercase() }
                    .forEach { insert += it }
            }
            // shortcut: clearing a nickname or note on either side doesn't reach the other; only a new value does.
            ContactKind.NAME, ContactKind.NICKNAME, ContactKind.NOTE -> {
                val w = want.firstOrNull() ?: continue
                if (have.isEmpty()) insert += w
                have.filter { it.writable && !same(kind, w.value, it.value) }.forEach { update += it.id to w }
            }
            ContactKind.BIRTHDAY -> {
                val w = want.firstOrNull()
                val writable = have.filter { it.writable && it.readable }
                when {
                    w == null -> writable.forEach { delete += it.id }
                    have.any { same(kind, w.value, it.value) } ->
                        writable.filterNot { same(kind, w.value, it.value) }.forEach { delete += it.id }
                    writable.isEmpty() -> insert += w
                    else -> {
                        update += writable.first().id to w
                        writable.drop(1).forEach { delete += it.id }
                    }
                }
            }
        }
    }
    return WritePlan(delete, update, insert)
}

/** Which way a linked person and contact sync: push Banyan's copy or pull the phone's. */
enum class SyncWay { PUSH, PULL }

/**
 * The newer edit wins. [writes] is whether Banyan may write to Contacts; without it, it always pulls, as a read-only
 * sync does. Banyan pushes only when the person changed after [lastSynced] and after the contact last did.
 */
fun syncWay(writes: Boolean, personUpdated: Long, contactUpdated: Long, lastSynced: Long): SyncWay =
    if (writes && personUpdated > lastSynced && personUpdated >= contactUpdated) SyncWay.PUSH else SyncWay.PULL
