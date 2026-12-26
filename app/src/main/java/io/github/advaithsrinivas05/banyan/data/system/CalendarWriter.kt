package io.github.advaithsrinivas05.banyan.data.system

import android.Manifest
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract.Events
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.advaithsrinivas05.banyan.domain.CalendarEntry
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import javax.inject.Inject

/**
 * Adds, changes and deletes Banyan's own events in the phone's calendar store. Ids can come to mean other events once the
 * phone clears its calendars, so only [change] or [delete] ids that [alive] or [find] just returned.
 */
class CalendarWriter
@Inject
constructor(@ApplicationContext private val context: Context) {
    private val resolver get() = context.contentResolver

    fun allowed() = listOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR)
        .all { context.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }

    /** Those of [ids] that are still there. */
    fun alive(ids: Collection<Long>): Set<Long> = ids.chunked(500).flatMap { some ->
        resolver.query(
            Events.CONTENT_URI,
            arrayOf(Events._ID),
            "${Events._ID} IN (${some.joinToString()}) AND $OURS",
            null,
            null
        )?.use { c ->
            buildList { while (c.moveToNext()) add(c.getLong(0)) }
        }.orEmpty()
    }.toSet()

    /** An event like [e] already in [calendar], as after a reinstall, leaving out those in [taken]. */
    fun find(calendar: Long, e: CalendarEntry, taken: Set<Long>): Long? {
        val where = "${Events.CALENDAR_ID} = $calendar AND ${Events.TITLE} = ? AND $OURS"
        return resolver.query(Events.CONTENT_URI, arrayOf(Events._ID, Events.DTSTART), where, arrayOf(e.title), null)?.use { c ->
            generateSequence { c.takeIf { it.moveToNext() } }.firstOrNull {
                val start = Instant.ofEpochMilli(it.getLong(1)).atZone(ZoneOffset.UTC).toLocalDate()
                start == e.inYear(start.year) && it.getLong(0) !in taken
            }?.getLong(0)
        }
    }

    /** Adds [e] to [calendar] and returns the event's id. */
    fun add(calendar: Long, e: CalendarEntry): Long? =
        resolver.insert(Events.CONTENT_URI, values(e).apply { put(Events.CALENDAR_ID, calendar) })?.let(ContentUris::parseId)

    fun change(id: Long, e: CalendarEntry) = resolver.update(uri(id), values(e), null, null)

    fun delete(id: Long) = resolver.delete(uri(id), null, null)

    private fun uri(id: Long) = ContentUris.withAppendedId(Events.CONTENT_URI, id)

    // Starts this year rather than in the year itself, which some calendars refuse when it's long ago. The notes say it.
    private fun values(e: CalendarEntry) = ContentValues().apply {
        put(Events.TITLE, e.title)
        put(Events.DESCRIPTION, listOf(e.note, ADDED_BY).filter { it.isNotEmpty() }.joinToString("\n"))
        put(Events.DTSTART, e.inYear(LocalDate.now().year).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
        put(Events.DURATION, "P1D")
        put(Events.ALL_DAY, 1)
        put(Events.EVENT_TIMEZONE, "UTC")
        put(Events.RRULE, e.rule)
        put(Events.AVAILABILITY, Events.AVAILABILITY_FREE)
    }

    private companion object {
        const val OURS = "${Events.DELETED} = 0 AND ${Events.DESCRIPTION} LIKE '%$ADDED_BY%'"
    }
}
