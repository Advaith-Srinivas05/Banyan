package io.github.advaithsrinivas05.banyan.data.system

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract.Calendars
import android.provider.CalendarContract.Events
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.advaithsrinivas05.banyan.domain.SourceEvent
import io.github.advaithsrinivas05.banyan.domain.YearlyDay
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import javax.inject.Inject

/** A calendar on the phone, e.g. a Google account's calendar that the Calendar app keeps in sync. */
data class PhoneCalendar(
    val id: Long,
    val name: String,
    val account: String,
    val key: String = "$account/$name",
    val color: Int = 0,
    val canAdd: Boolean = true
)

/** Ends the notes of every event Banyan adds, to tell them from the person's own. */
const val ADDED_BY = "Added by Banyan."

/** Yearly events still there that Banyan didn't add, since reading its own back would offer them as new dates. */
private const val YEARLY = "${Events.DELETED} = 0 AND ${Events.RRULE} LIKE '%FREQ=YEARLY%' AND " +
    "(${Events.DESCRIPTION} IS NULL OR ${Events.DESCRIPTION} NOT LIKE '%$ADDED_BY%')"

/** Reads the phone's calendar store. Read-only, no sign-in or internet. Returns nothing without the permission. */
class CalendarReader
@Inject
constructor(@ApplicationContext private val context: Context) {
    fun allowed() = context.checkSelfPermission(Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED

    fun calendars(): List<PhoneCalendar> {
        if (!allowed()) return emptyList()
        val columns = arrayOf(
            Calendars._ID,
            Calendars.CALENDAR_DISPLAY_NAME,
            Calendars.ACCOUNT_NAME,
            Calendars.ACCOUNT_TYPE,
            Calendars.OWNER_ACCOUNT,
            Calendars.CALENDAR_COLOR,
            Calendars.CALENDAR_ACCESS_LEVEL
        )
        return context.contentResolver.query(Calendars.CONTENT_URI, columns, null, null, Calendars.ACCOUNT_NAME)?.use { c ->
            buildList {
                while (c.moveToNext()) {
                    val name = c.getString(1).orEmpty()
                    val account = c.getString(2).orEmpty()
                    // Row ids differ between phones. Google's owner is one calendar's own address, which outlives a rename;
                    // other accounts repeat theirs on every calendar.
                    val own = c.getString(4).takeIf { c.getString(3) == "com.google" } ?: name
                    add(
                        PhoneCalendar(
                            c.getLong(0),
                            name,
                            account,
                            "$account/$own",
                            c.getInt(5),
                            c.getInt(6) >= Calendars.CAL_ACCESS_CONTRIBUTOR
                        )
                    )
                }
            }
        }.orEmpty()
    }

    /** How many yearly events each calendar holds, to help pick the ones worth syncing. */
    fun yearlyCounts(): Map<Long, Int> {
        if (!allowed()) return emptyMap()
        return context.contentResolver.query(Events.CONTENT_URI, arrayOf(Events.CALENDAR_ID), YEARLY, null, null)?.use { c ->
            buildMap { while (c.moveToNext()) merge(c.getLong(0), 1, Int::plus) }
        }.orEmpty()
    }

    /** Events repeating every year in calendars [ids]. Keys use the synced event id, which outlives a local resync. */
    fun yearlyEvents(ids: Set<Long>): List<SourceEvent> {
        if (!allowed() || ids.isEmpty()) return emptyList()
        val columns = arrayOf(Events._ID, Events._SYNC_ID, Events.CALENDAR_ID, Events.TITLE, Events.DTSTART, Events.ALL_DAY)
        val where = "${Events.CALENDAR_ID} IN (${ids.joinToString()}) AND $YEARLY"
        return context.contentResolver.query(Events.CONTENT_URI, columns, where, null, null)?.use { c ->
            buildList {
                while (c.moveToNext()) {
                    val title = c.getString(3)?.trim().orEmpty()
                    if (title.isEmpty()) continue
                    // All-day events are stored at UTC midnight; timed ones in the phone's zone.
                    val zone = if (c.getInt(5) == 1) ZoneOffset.UTC else ZoneId.systemDefault()
                    val day = Instant.ofEpochMilli(c.getLong(4)).atZone(zone).toLocalDate()
                    val calendar = c.getLong(2)
                    add(
                        SourceEvent(
                            key = "cal:$calendar:${c.getString(1) ?: "_" + c.getLong(0)}",
                            source = "cal:$calendar",
                            title = title,
                            date = YearlyDay(day.monthValue, day.dayOfMonth, day.year)
                        )
                    )
                }
            }
        }.orEmpty()
    }
}
